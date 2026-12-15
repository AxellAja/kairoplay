package com.kairoplay.app.data.social

import com.kairoplay.app.data.remote.NetworkModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class SignUpResult { SIGNED_IN, CONFIRM_EMAIL }

/** Akun pengguna: daftar, masuk, keluar, lupa kata sandi, dan profil (disinkronkan dengan server). */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class AuthRepository(
    private val client: SupabaseClient,
    private val scope: CoroutineScope,
) {
    private val json = NetworkModule.json

    val session: Flow<StoredSession?> = client.sessionFlow

    val configFlow: Flow<SupabaseConfig> = client.configFlow

    suspend fun isConfigured(): Boolean = client.config().isConfigured

    private val _profile = MutableStateFlow<Profile?>(null)

    /** Profil akun yang sedang masuk; null jika belum masuk atau belum berhasil dimuat. */
    val profile: StateFlow<Profile?> = _profile.asStateFlow()

    @Volatile
    private var localXp = 0L

    @Volatile
    private var localWatchMinutes = 0L

    init {
        // Setiap pengguna berganti (masuk/keluar) -> muat ulang profil.
        scope.launch {
            session.map { it?.userId }.distinctUntilChanged().collectLatest { userId ->
                if (userId == null) {
                    _profile.value = null
                } else {
                    refreshProfile()
                }
            }
        }
    }

    /** XP lokal dikirim ke server (hanya naik) setelah berhenti berubah ±15 detik, selama sudah masuk. */
    fun startXpSync(xp: Flow<Long>) {
        scope.launch {
            xp.debounce(15_000L).collect { value ->
                localXp = value
                syncXp(value)
            }
        }
    }

    /** Menit nonton lokal dikirim ke server (hanya naik), untuk kategori leaderboard "Waktu Nonton". */
    fun startWatchMinutesSync(minutes: Flow<Long>) {
        scope.launch {
            minutes.debounce(15_000L).collect { value ->
                localWatchMinutes = value
                syncWatchMinutes(value)
            }
        }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = attempt {
        val body = buildJsonObject {
            put("email", email.trim())
            put("password", password)
        }.toString()
        val text = client.auth("token", listOf("grant_type" to "password"), body)
        val stored = client.parseSession(text, email.trim())
            ?: throw SupabaseException("Balasan server tidak dikenali.")
        client.saveSession(stored)
    }

    suspend fun signUp(email: String, password: String, username: String): Result<SignUpResult> = attempt {
        val body = buildJsonObject {
            put("email", email.trim())
            put("password", password)
            put("data", buildJsonObject { put("username", username.trim()) })
        }.toString()
        val text = client.auth("signup", emptyList(), body)
        val stored = client.parseSession(text, email.trim())
        if (stored != null) {
            client.saveSession(stored)
            SignUpResult.SIGNED_IN
        } else {
            SignUpResult.CONFIRM_EMAIL
        }
    }

    suspend fun recover(email: String): Result<Unit> = attempt {
        client.auth("recover", emptyList(), buildJsonObject { put("email", email.trim()) }.toString())
        Unit
    }

    /**
     * Menghapus akun beserta data milik akun (profil, komentar, pesan, keanggotaan clan) di server,
     * lalu keluar. Data lokal di perangkat (riwayat, watchlist, dompet) tidak ikut terhapus.
     */
    suspend fun deleteAccount(): Result<Unit> = attempt {
        client.rest("POST", "rpc/delete_my_account", body = "{}", requireAuth = true)
        client.saveSession(null)
        _profile.value = null
    }

    suspend fun signOut() {
        client.saveSession(null)
        _profile.value = null
    }

    suspend fun refreshProfile(): Result<Profile> = attempt {
        val stored = client.storedSession() ?: throw SupabaseException("Belum masuk.")
        val text = client.rest(
            method = "GET",
            path = "profiles",
            query = listOf("select" to "*", "id" to "eq.${stored.userId}"),
            requireAuth = true,
        )
        val found = json.decodeFromString(ListSerializer(Profile.serializer()), text).firstOrNull()
            ?: throw SupabaseException("Profil tidak ditemukan. Pastikan file SQL skema sudah dijalankan.")
        _profile.value = found
        found
    }.also { result ->
        if (result.isSuccess && localXp > 0L) syncXp(localXp)
    }

    suspend fun updateUsername(name: String): Result<Profile> = attempt {
        val stored = client.storedSession() ?: throw SupabaseException("Belum masuk.")
        val text = client.rest(
            method = "PATCH",
            path = "profiles",
            query = listOf("id" to "eq.${stored.userId}"),
            body = buildJsonObject { put("username", name.trim()) }.toString(),
            requireAuth = true,
            prefer = "return=representation",
        )
        val updated = json.decodeFromString(ListSerializer(Profile.serializer()), text).firstOrNull()
            ?: throw SupabaseException("Gagal menyimpan nama.")
        _profile.value = updated
        updated
    }

    /** Ganti bio profil (maksimal 160 karakter), dipakai dari layar Edit Profil. */
    suspend fun updateBio(bio: String): Result<Profile> = attempt {
        val stored = client.storedSession() ?: throw SupabaseException("Belum masuk.")
        val text = client.rest(
            method = "PATCH",
            path = "profiles",
            query = listOf("id" to "eq.${stored.userId}"),
            body = buildJsonObject { put("bio", bio.trim().take(160)) }.toString(),
            requireAuth = true,
            prefer = "return=representation",
        )
        val updated = json.decodeFromString(ListSerializer(Profile.serializer()), text).firstOrNull()
            ?: throw SupabaseException("Gagal menyimpan bio.")
        _profile.value = updated
        updated
    }

    private suspend fun syncXp(xp: Long) {
        val current = _profile.value ?: return
        val delta = xp - current.xp
        if (delta <= 0) return
        attempt {
            val stored = client.storedSession() ?: return@attempt
            client.rest(
                method = "PATCH",
                path = "profiles",
                query = listOf("id" to "eq.${stored.userId}"),
                body = buildJsonObject { put("xp", xp) }.toString(),
                requireAuth = true,
            )
            _profile.value = current.copy(xp = xp)
            logPointEvent("xp", delta)
        }
    }

    private suspend fun syncWatchMinutes(minutes: Long) {
        val current = _profile.value ?: return
        val delta = minutes - current.watchMinutes
        if (delta <= 0) return
        attempt {
            val stored = client.storedSession() ?: return@attempt
            client.rest(
                method = "PATCH",
                path = "profiles",
                query = listOf("id" to "eq.${stored.userId}"),
                body = buildJsonObject { put("watch_minutes", minutes) }.toString(),
                requireAuth = true,
            )
            _profile.value = current.copy(watchMinutes = minutes)
            logPointEvent("watch_minutes", delta)
        }
    }

    /** Jejak kenaikan untuk leaderboard berbasis rentang waktu (Hari Ini/Minggu Ini/Bulan Ini). Gagal diam-diam. */
    private suspend fun logPointEvent(kind: String, amount: Long) {
        try {
            client.rest(
                method = "POST",
                path = "point_events",
                body = buildJsonObject { put("kind", kind); put("amount", amount.coerceAtMost(100_000L)) }.toString(),
                requireAuth = true,
            )
        } catch (e: Exception) {
            // Leaderboard periode tidak kritis; total profil tetap tersinkron.
        }
    }
}
