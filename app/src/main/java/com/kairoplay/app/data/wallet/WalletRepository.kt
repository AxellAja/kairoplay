package com.kairoplay.app.data.wallet

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import kotlin.random.Random

private val Context.walletDataStore: DataStore<Preferences> by preferencesDataStore(name = "kairoplay_wallet")

/** Aturan ekonomi Key dan Diamond. */
object WalletRules {
    /** Harga normal 1 key (dicoret di tampilan). */
    const val KEY_LIST_PRICE = 100

    /** Harga diskon 1 key yang sebenarnya dibayar. */
    const val KEY_PRICE = 75

    /** Batas saldo agar tidak meluap. */
    const val MAX_BALANCE = 999_999

    /** Harga 1 kali gacha banner (dipotong dari diamond lokal). */
    const val BANNER_GACHA_PRICE = 300

    /** Setiap kelipatan hari beruntun ini mendapat bonus 1 key. */
    const val STREAK_BONUS_EVERY = 7

    /** Pengguna gratis dibatasi sekian komentar per hari; Premium tanpa batas. */
    const val FREE_COMMENTS_PER_DAY = 10

    /** Saldo chip Minigame (Poker, Ludo, dll) untuk pengguna baru. Bukan uang asli, tidak bisa dibeli. */
    const val STARTER_CHIPS = 2_000

    /** Bonus chip gratis sekali klaim. */
    const val CHIP_BONUS_AMOUNT = 500

    /** Jeda antar klaim bonus chip gratis. */
    const val CHIP_BONUS_COOLDOWN_MS = 4L * 60L * 60L * 1000L
}

data class WalletState(
    val diamonds: Int = 0,
    val keys: Int = 0,
    val streak: Int = 0,
    val lastClaimDay: Long = -1L,
    val lastClaimMs: Long = 0L,
    /** Saldo chip Minigame (Poker, Ludo, dll) — bukan uang asli, tidak tersambung ke pembelian. */
    val chips: Int = WalletRules.STARTER_CHIPS,
    val lastChipClaimMs: Long = 0L,
) {
    /**
     * Klaim harian tersedia bila hari kalender sudah berganti sejak klaim terakhir.
     * Jam yang dimundurkan (now < klaim terakhir) tidak membuka klaim baru.
     */
    fun canClaim(
        now: Long = System.currentTimeMillis(),
        today: Long = LocalDate.now().toEpochDay(),
    ): Boolean = today > lastClaimDay && now >= lastClaimMs

    /** Sisa waktu (ms) sebelum bonus chip gratis berikutnya bisa diklaim; 0 = bisa klaim sekarang. */
    fun chipBonusCooldownMs(now: Long = System.currentTimeMillis()): Long =
        (lastChipClaimMs + WalletRules.CHIP_BONUS_COOLDOWN_MS - now).coerceAtLeast(0L)
}

enum class UnlockResult { UNLOCKED, ALREADY_UNLOCKED, NOT_ENOUGH_KEYS }

/** Hadiah dari kotak harian. */
data class DailyReward(
    val diamonds: Int,
    val keys: Int,
    val streak: Int,
    /** Key tambahan karena hari beruntun mencapai kelipatan 7 (sudah termasuk di [keys]). */
    val streakBonusKeys: Int,
)

/** Undian hadiah kotak harian: 100–1000 diamond atau 1–4 key. */
object DailyBox {
    /** Jumlah ketukan yang dibutuhkan untuk membuka kotak. */
    const val TAPS_TO_OPEN = 5

    fun roll(random: Random): Pair<Int, Int> {
        val r = random.nextInt(100)
        return when {
            r < 68 -> rollDiamonds(random) to 0
            r < 86 -> 0 to 1
            r < 94 -> 0 to 2
            r < 99 -> 0 to 3
            else -> 0 to 4
        }
    }

    /** Diamond 100–1000 kelipatan 50; nilai kecil lebih sering muncul. */
    private fun rollDiamonds(random: Random): Int {
        val tier = random.nextInt(100)
        val (low, high) = when {
            tier < 50 -> 100 to 200
            tier < 80 -> 200 to 400
            tier < 95 -> 400 to 700
            else -> 700 to 1000
        }
        val steps = (high - low) / 50
        return low + 50 * random.nextInt(steps + 1)
    }
}

/**
 * Dompet lokal: diamond, key, daftar episode yang sudah dibuka, dan status klaim harian.
 * Disimpan di DataStore perangkat (tidak butuh akun).
 */
class WalletRepository(context: Context) {

    private val store = context.applicationContext.walletDataStore

    private val prefs: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val state: Flow<WalletState> = prefs.map { p ->
        WalletState(
            diamonds = p[DIAMONDS] ?: 0,
            keys = p[KEYS] ?: 0,
            streak = p[STREAK] ?: 0,
            lastClaimDay = p[LAST_CLAIM_DAY] ?: -1L,
            lastClaimMs = p[LAST_CLAIM_MS] ?: 0L,
            chips = p[CHIPS] ?: WalletRules.STARTER_CHIPS,
            lastChipClaimMs = p[LAST_CHIP_CLAIM_MS] ?: 0L,
        )
    }.distinctUntilChanged()

    suspend fun current(): WalletState = state.first()

    /** Waktu berakhir Premium yang berlaku (server atau pembelian lokal), 0 jika tidak ada. */
    val premiumUntilMs: Flow<Long> = prefs.map { p ->
        maxOf(p[SERVER_PREMIUM_UNTIL] ?: 0L, p[LOCAL_PREMIUM_UNTIL] ?: 0L)
    }.distinctUntilChanged()

    suspend fun isUnlocked(malId: Int, episode: Int): Boolean =
        unlockId(malId, episode) in (prefs.first()[UNLOCKED].orEmpty())

    /** Membuka episode dengan 1 key. Episode yang sudah terbuka tidak memakai key lagi. */
    suspend fun unlockWithKey(malId: Int, episode: Int): UnlockResult {
        var result = UnlockResult.NOT_ENOUGH_KEYS
        store.edit { p ->
            val id = unlockId(malId, episode)
            val set = p[UNLOCKED].orEmpty()
            if (id in set) {
                result = UnlockResult.ALREADY_UNLOCKED
                return@edit
            }
            val keys = p[KEYS] ?: 0
            if (keys >= 1) {
                p[KEYS] = keys - 1
                p[UNLOCKED] = set + id
                result = UnlockResult.UNLOCKED
            }
        }
        return result
    }

    /** Menukar diamond dengan key (harga diskon [WalletRules.KEY_PRICE] per key). */
    suspend fun buyKeys(count: Int): Boolean {
        if (count < 1) return false
        var ok = false
        store.edit { p ->
            val cost = count.toLong() * WalletRules.KEY_PRICE
            val diamonds = p[DIAMONDS] ?: 0
            if (diamonds >= cost) {
                p[DIAMONDS] = (diamonds - cost).toInt()
                p[KEYS] = ((p[KEYS] ?: 0).toLong() + count).coerceAtMost(WalletRules.MAX_BALANCE.toLong()).toInt()
                ok = true
            }
        }
        return ok
    }

    suspend fun addKeys(count: Int) {
        if (count <= 0) return
        store.edit { p ->
            p[KEYS] = ((p[KEYS] ?: 0).toLong() + count).coerceAtMost(WalletRules.MAX_BALANCE.toLong()).toInt()
        }
    }

    /** Memotong diamond untuk gacha banner (atau kebutuhan lain). Gagal (false) bila saldo kurang. */
    suspend fun spendDiamonds(amount: Int): Boolean {
        if (amount <= 0) return false
        var ok = false
        store.edit { p ->
            val diamonds = p[DIAMONDS] ?: 0
            if (diamonds >= amount) {
                p[DIAMONDS] = diamonds - amount
                ok = true
            }
        }
        return ok
    }

    suspend fun addDiamonds(count: Int) {
        if (count <= 0) return
        store.edit { p ->
            p[DIAMONDS] = ((p[DIAMONDS] ?: 0).toLong() + count).coerceAtMost(WalletRules.MAX_BALANCE.toLong()).toInt()
        }
    }

    /**
     * Klaim kotak harian. Mengembalikan null bila hari ini sudah diklaim.
     * Hari beruntun bertambah bila klaim terakhir kemarin; kelipatan 7 memberi bonus 1 key.
     */
    suspend fun claimDaily(random: Random = Random.Default): DailyReward? {
        var reward: DailyReward? = null
        store.edit { p ->
            val now = System.currentTimeMillis()
            val today = LocalDate.now().toEpochDay()
            val lastDay = p[LAST_CLAIM_DAY] ?: -1L
            val lastMs = p[LAST_CLAIM_MS] ?: 0L
            if (today <= lastDay || now < lastMs) return@edit

            val streak = if (lastDay == today - 1) (p[STREAK] ?: 0) + 1 else 1
            val (diamonds, keys) = DailyBox.roll(random)
            val bonus = if (streak % WalletRules.STREAK_BONUS_EVERY == 0) 1 else 0

            p[DIAMONDS] = ((p[DIAMONDS] ?: 0).toLong() + diamonds).coerceAtMost(WalletRules.MAX_BALANCE.toLong()).toInt()
            p[KEYS] = ((p[KEYS] ?: 0).toLong() + keys + bonus).coerceAtMost(WalletRules.MAX_BALANCE.toLong()).toInt()
            p[STREAK] = streak
            p[LAST_CLAIM_DAY] = today
            p[LAST_CLAIM_MS] = now
            reward = DailyReward(diamonds = diamonds, keys = keys + bonus, streak = streak, streakBonusKeys = bonus)
        }
        return reward
    }

    /** Status Premium dari server (0 = tidak premium, [Long.MAX_VALUE] = tanpa batas waktu). */
    suspend fun setServerPremiumUntil(untilMs: Long) {
        store.edit { p ->
            if (untilMs <= 0L) p.remove(SERVER_PREMIUM_UNTIL) else p[SERVER_PREMIUM_UNTIL] = untilMs
        }
    }

    /** Menambah masa Premium lokal (dari pembelian Google Play) sebanyak [days] hari. */
    suspend fun extendLocalPremium(days: Int) {
        if (days <= 0) return
        store.edit { p ->
            val now = System.currentTimeMillis()
            val base = maxOf(now, p[LOCAL_PREMIUM_UNTIL] ?: 0L)
            p[LOCAL_PREMIUM_UNTIL] = base + days * DAY_MS
        }
    }

    /**
     * Memberikan hasil pembelian Premium dari Google Play tepat satu kali per pesanan:
     * menambah masa Premium dan diamond bonus. Mengembalikan false bila pesanan ini sudah pernah diberikan.
     */
    suspend fun grantPurchase(orderKey: String, days: Int, bonusDiamonds: Int): Boolean {
        var granted = false
        store.edit { p ->
            val done = p[GRANTED_ORDERS].orEmpty()
            if (orderKey in done) return@edit
            val now = System.currentTimeMillis()
            val base = maxOf(now, p[LOCAL_PREMIUM_UNTIL] ?: 0L)
            p[LOCAL_PREMIUM_UNTIL] = base + days * DAY_MS
            p[DIAMONDS] = ((p[DIAMONDS] ?: 0).toLong() + bonusDiamonds).coerceAtMost(WalletRules.MAX_BALANCE.toLong()).toInt()
            p[GRANTED_ORDERS] = done + orderKey
            granted = true
        }
        return granted
    }

    /**
     * Memakai jatah komentar harian untuk akun gratis. Mengembalikan false bila batas [limit] hari ini
     * sudah habis. Premium tidak memanggil fungsi ini.
     */
    suspend fun tryUseComment(limit: Int): Boolean {
        var allowed = false
        store.edit { p ->
            val today = LocalDate.now().toEpochDay()
            val count = if ((p[COMMENT_DAY] ?: -1L) == today) (p[COMMENT_COUNT] ?: 0) else 0
            if (count < limit) {
                p[COMMENT_DAY] = today
                p[COMMENT_COUNT] = count + 1
                allowed = true
            }
        }
        return allowed
    }

    /** Memotong chip Minigame untuk taruhan. Gagal (false) bila saldo kurang. */
    suspend fun spendChips(amount: Int): Boolean {
        if (amount <= 0) return false
        var ok = false
        store.edit { p ->
            val chips = p[CHIPS] ?: WalletRules.STARTER_CHIPS
            if (chips >= amount) {
                p[CHIPS] = chips - amount
                ok = true
            }
        }
        return ok
    }

    /** Menambah chip Minigame (menang taruhan, hadiah, dll). */
    suspend fun addChips(amount: Int) {
        if (amount <= 0) return
        store.edit { p ->
            val chips = p[CHIPS] ?: WalletRules.STARTER_CHIPS
            p[CHIPS] = (chips.toLong() + amount).coerceAtMost(WalletRules.MAX_BALANCE.toLong()).toInt()
        }
    }

    /**
     * Klaim bonus chip gratis bila jeda [WalletRules.CHIP_BONUS_COOLDOWN_MS] sejak klaim terakhir
     * sudah lewat. Mengembalikan jumlah chip yang didapat, atau null bila masih dalam masa jeda.
     */
    suspend fun claimChipBonus(): Int? {
        var granted: Int? = null
        store.edit { p ->
            val now = System.currentTimeMillis()
            val last = p[LAST_CHIP_CLAIM_MS] ?: 0L
            if (now - last < WalletRules.CHIP_BONUS_COOLDOWN_MS) return@edit
            val chips = p[CHIPS] ?: WalletRules.STARTER_CHIPS
            p[CHIPS] = (chips.toLong() + WalletRules.CHIP_BONUS_AMOUNT).coerceAtMost(WalletRules.MAX_BALANCE.toLong()).toInt()
            p[LAST_CHIP_CLAIM_MS] = now
            granted = WalletRules.CHIP_BONUS_AMOUNT
        }
        return granted
    }

    /** Mengembalikan jatah komentar bila pengiriman ke server gagal. */
    suspend fun refundComment() {
        store.edit { p ->
            val today = LocalDate.now().toEpochDay()
            if ((p[COMMENT_DAY] ?: -1L) == today) p[COMMENT_COUNT] = ((p[COMMENT_COUNT] ?: 0) - 1).coerceAtLeast(0)
        }
    }

    private fun unlockId(malId: Int, episode: Int) = "$malId:$episode"

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
        val DIAMONDS = intPreferencesKey("diamonds")
        val KEYS = intPreferencesKey("keys")
        val STREAK = intPreferencesKey("claim_streak")
        val LAST_CLAIM_DAY = longPreferencesKey("last_claim_day")
        val LAST_CLAIM_MS = longPreferencesKey("last_claim_ms")
        val UNLOCKED = stringSetPreferencesKey("unlocked_episodes")
        val SERVER_PREMIUM_UNTIL = longPreferencesKey("server_premium_until")
        val LOCAL_PREMIUM_UNTIL = longPreferencesKey("local_premium_until")
        val GRANTED_ORDERS = stringSetPreferencesKey("granted_orders")
        val COMMENT_DAY = longPreferencesKey("comment_day")
        val COMMENT_COUNT = intPreferencesKey("comment_count")
        val CHIPS = intPreferencesKey("minigame_chips")
        val LAST_CHIP_CLAIM_MS = longPreferencesKey("last_chip_claim_ms")
    }
}
