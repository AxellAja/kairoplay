package com.kairoplay.app.data.social

import com.kairoplay.app.BuildConfig
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.remote.NetworkModule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Error dari server akun dengan pesan Bahasa Indonesia yang siap ditampilkan. */
class SupabaseException(message: String, val status: Int = 0) : Exception(message)

data class SupabaseConfig(val url: String, val anonKey: String) {
    val isConfigured: Boolean
        get() = url.startsWith("http") && anonKey.length >= 20
}

/** Menjalankan [block] dan membungkus error jaringan/server menjadi Result (pembatalan coroutine tetap dilempar). */
suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: SupabaseException) {
    Result.failure(e)
} catch (e: kotlinx.serialization.SerializationException) {
    Result.failure(SupabaseException("Data dari server tidak bisa dibaca."))
} catch (e: Exception) {
    Result.failure(SupabaseException(e.message ?: "Terjadi kesalahan yang tidak terduga."))
}

/**
 * Klien HTTP ringan untuk Supabase (Auth + PostgREST). Alamat server dan kunci anon dibaca dari Pengaturan
 * (atau nilai bawaan saat build). Token masuk disimpan di DataStore dan diperbarui otomatis sebelum kedaluwarsa.
 */
class SupabaseClient(private val settings: SettingsStore) {

    private val json = NetworkModule.json
    private val refreshMutex = Mutex()

    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    // ---------------- Konfigurasi ----------------

    val configFlow: Flow<SupabaseConfig> = combine(settings.supabaseUrl, settings.supabaseKey) { url, key ->
        buildConfig(url, key)
    }.distinctUntilChanged()

    suspend fun config(): SupabaseConfig = configFlow.first()

    private fun buildConfig(url: String, key: String): SupabaseConfig {
        var address = url.ifBlank { BuildConfig.SUPABASE_URL }.trim().trimEnd('/')
        if (address.isNotEmpty() && !address.startsWith("http")) address = "https://$address"
        return SupabaseConfig(address, key.ifBlank { BuildConfig.SUPABASE_ANON_KEY }.trim())
    }

    // ---------------- Sesi ----------------

    val sessionFlow: Flow<StoredSession?> = settings.session
        .map { raw -> raw?.let { decodeSession(it) } }
        .distinctUntilChanged()

    suspend fun storedSession(): StoredSession? = settings.session.first()?.let { decodeSession(it) }

    suspend fun saveSession(session: StoredSession?) {
        settings.setSession(session?.let { json.encodeToString(StoredSession.serializer(), it) })
    }

    private fun decodeSession(raw: String): StoredSession? =
        try {
            json.decodeFromString(StoredSession.serializer(), raw)
        } catch (e: Exception) {
            null
        }

    /** Membaca balasan Auth (signup/token) menjadi sesi; null jika tidak berisi token (mis. perlu konfirmasi email). */
    fun parseSession(text: String, fallbackEmail: String): StoredSession? = try {
        val obj = json.parseToJsonElement(text).jsonObject
        val access = obj["access_token"]?.jsonPrimitive?.contentOrNull
        val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull
        val user = obj["user"]?.jsonObject
        val id = user?.get("id")?.jsonPrimitive?.contentOrNull
        if (access == null || refresh == null || id == null) {
            null
        } else {
            val expiresIn = obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
            StoredSession(
                accessToken = access,
                refreshToken = refresh,
                expiresAt = nowSeconds() + expiresIn,
                userId = id,
                email = user?.get("email")?.jsonPrimitive?.contentOrNull ?: fallbackEmail,
            )
        }
    } catch (e: Exception) {
        null
    }

    /** Token pengguna yang masih berlaku (diperbarui bila hampir habis); null jika belum masuk. */
    suspend fun accessToken(): String? {
        val session = storedSession() ?: return null
        if (session.expiresAt - nowSeconds() > 60L) return session.accessToken
        return refresh(session)?.accessToken
    }

    private suspend fun refresh(old: StoredSession): StoredSession? {
        return refreshMutex.withLock {
            val current = storedSession() ?: return@withLock null
            // Sudah diperbarui oleh pemanggil lain saat menunggu kunci.
            if (current.accessToken != old.accessToken && current.expiresAt - nowSeconds() > 60L) {
                return@withLock current
            }
            try {
                val body = """{"refresh_token":"${current.refreshToken}"}"""
                val text = rawRequest(
                    method = "POST",
                    path = "auth/v1/token",
                    query = listOf("grant_type" to "refresh_token"),
                    body = body,
                    token = null,
                    prefer = null,
                )
                val renewed = parseSession(text, current.email)
                if (renewed != null) saveSession(renewed)
                renewed
            } catch (e: SupabaseException) {
                // Token penyegar ditolak server -> sesi tidak berlaku lagi.
                if (e.status in 400..499) saveSession(null)
                null
            }
        }
    }

    // ---------------- Permintaan ----------------

    /** Permintaan ke Auth (tanpa token pengguna). */
    suspend fun auth(path: String, query: List<Pair<String, String>>, body: String): String =
        rawRequest("POST", "auth/v1/$path", query, body, token = null, prefer = null)

    /**
     * Permintaan ke PostgREST / RPC. Memakai token pengguna bila ada ([requireAuth] = wajib masuk).
     * Jika server menjawab 401 (token kedaluwarsa), token diperbarui lalu dicoba sekali lagi.
     */
    suspend fun rest(
        method: String,
        path: String,
        query: List<Pair<String, String>> = emptyList(),
        body: String? = null,
        requireAuth: Boolean = false,
        prefer: String? = null,
    ): String {
        val token = accessToken()
        if (requireAuth && token == null) throw SupabaseException("Masuk dulu untuk melakukan ini.", 401)
        return try {
            rawRequest(method, "rest/v1/$path", query, body, token, prefer)
        } catch (e: SupabaseException) {
            if (e.status == 401 && token != null) {
                val renewed = storedSession()?.let { refresh(it) } ?: throw e
                rawRequest(method, "rest/v1/$path", query, body, renewed.accessToken, prefer)
            } else {
                throw e
            }
        }
    }

    private suspend fun rawRequest(
        method: String,
        path: String,
        query: List<Pair<String, String>>,
        body: String?,
        token: String?,
        prefer: String?,
    ): String {
        val cfg = config()
        if (!cfg.isConfigured) {
            throw SupabaseException("Server akun belum diatur. Buka Pengaturan lalu isi alamat server dan kunci.")
        }
        val base = "${cfg.url}/$path".toHttpUrlOrNull()
            ?: throw SupabaseException("Alamat server tidak valid. Periksa lagi di Pengaturan.")
        val url = base.newBuilder().apply { query.forEach { (k, v) -> addQueryParameter(k, v) } }.build()

        val builder = Request.Builder()
            .url(url)
            .header("apikey", cfg.anonKey)
            .header("Accept", "application/json")
        // Kunci anon lama berbentuk JWT dan boleh dikirim sebagai Bearer; kunci "publishable" baru tidak.
        val bearer = token ?: cfg.anonKey.takeIf { it.startsWith("eyJ") }
        if (bearer != null) builder.header("Authorization", "Bearer $bearer")
        if (prefer != null) builder.header("Prefer", prefer)

        val jsonType = "application/json".toMediaType()
        when (method) {
            "GET" -> builder.get()
            "DELETE" -> builder.delete()
            else -> builder.method(method, (body ?: "").toRequestBody(jsonType))
        }

        val response = try {
            http.newCall(builder.build()).await()
        } catch (e: IOException) {
            throw SupabaseException("Tidak bisa terhubung ke server. Periksa koneksi internet Anda.")
        }
        return response.use { r ->
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw SupabaseException(friendlyError(r.code, text), r.code)
            text
        }
    }

    private fun friendlyError(status: Int, text: String): String {
        val obj = try {
            json.parseToJsonElement(text).jsonObject
        } catch (e: Exception) {
            null
        }
        fun field(name: String): String? = try {
            obj?.get(name)?.jsonPrimitive?.contentOrNull
        } catch (e: Exception) {
            null
        }

        val raw = listOf("msg", "message", "error_description", "error").firstNotNullOfOrNull { field(it) }.orEmpty()
        val lower = raw.lowercase()
        val code = field("code")
        val errorCode = field("error_code")

        return when {
            errorCode == "invalid_credentials" || "invalid login credentials" in lower ->
                "Email atau kata sandi salah."

            errorCode == "user_already_exists" || "already registered" in lower ->
                "Email ini sudah terdaftar. Silakan masuk."

            errorCode == "email_not_confirmed" || "email not confirmed" in lower ->
                "Email belum dikonfirmasi. Cek kotak masuk Anda."

            errorCode == "weak_password" || "password should be" in lower ->
                "Kata sandi terlalu lemah (minimal 6 karakter)."

            "valid email" in lower || "invalid email" in lower -> "Format email tidak valid."

            errorCode == "over_email_send_rate_limit" || "rate limit" in lower || status == 429 ->
                "Terlalu banyak percobaan. Coba lagi beberapa menit lagi."

            code == "PGRST301" || "jwt" in lower || status == 401 -> "Sesi berakhir. Silakan masuk lagi."

            code == "42501" -> "Anda tidak punya izin untuk melakukan ini."

            code == "23505" -> "Data tersebut sudah ada."

            code == "PGRST205" || code == "42P01" || "could not find the table" in lower ->
                "Tabel server belum dibuat. Jalankan file SQL skema di Supabase."

            code == "PGRST202" || "could not find the function" in lower ->
                "Fungsi server belum dibuat. Jalankan file SQL skema di Supabase."

            code == "P0001" && raw.isNotBlank() -> raw

            status >= 500 -> "Server sedang bermasalah (HTTP $status). Coba lagi nanti."

            raw.isNotBlank() -> raw

            else -> "Permintaan gagal (HTTP $status)."
        }
    }

    private fun nowSeconds(): Long = System.currentTimeMillis() / 1000L
}

private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { cancel() }
    enqueue(
        object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!cont.isCancelled) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response)
            }
        },
    )
}
