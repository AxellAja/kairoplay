package com.kairoplay.app.di

import android.content.Context
import androidx.room.Room
import com.kairoplay.app.ads.RewardedAdManager
import com.kairoplay.app.billing.PlayBilling
import com.kairoplay.app.data.local.KairoDatabase
import com.kairoplay.app.data.local.MinigameStatsStore
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.remote.AniListSource
import com.kairoplay.app.data.remote.NetworkModule
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.ProfileRepository
import com.kairoplay.app.data.repository.SubscriptionRepository
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.BlockedUsersStore
import com.kairoplay.app.data.social.SocialRepository
import com.kairoplay.app.data.social.SupabaseClient
import com.kairoplay.app.data.stream.StreamProvider
import com.kairoplay.app.data.stream.TemplateStreamSource
import com.kairoplay.app.data.wallet.PremiumRepository
import com.kairoplay.app.data.wallet.WalletRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map

/** Penampung dependensi sederhana (tanpa Hilt) yang hidup selama proses aplikasi. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val settings = SettingsStore(appContext)

    private val database: KairoDatabase = Room
        .databaseBuilder(appContext, KairoDatabase::class.java, "kairoplay.db")
        .addMigrations(KairoDatabase.MIGRATION_1_2)
        .fallbackToDestructiveMigration()
        .build()

    val animeRepository = AnimeRepository(
        aniList = AniListSource(NetworkModule.createAniListApi()),
        jikan = NetworkModule.createJikanApi(appContext.cacheDir),
    )

    val libraryRepository = LibraryRepository(database.libraryDao())

    val subscriptionRepository = SubscriptionRepository(database.subscriptionDao())

    /** Dompet lokal (diamond, key, episode terbuka, klaim harian, masa Premium, chip Minigame). */
    val walletRepository = WalletRepository(appContext)

    /** Rekor skor lokal tiap Minigame. */
    val minigameStats = MinigameStatsStore(appContext)

    val profileRepository = ProfileRepository(
        libraryDao = database.libraryDao(),
        subscriptionDao = database.subscriptionDao(),
        premiumUntilMs = walletRepository.premiumUntilMs,
    )

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val supabase = SupabaseClient(settings)

    val authRepository = AuthRepository(supabase, appScope)

    val blockedUsers = BlockedUsersStore(appContext)

    val socialRepository = SocialRepository(supabase, blockedUsers)

    /** Status Premium gabungan (akun + pembelian Google Play). */
    val premiumRepository = PremiumRepository(walletRepository, authRepository, appScope)

    /** Pembelian Premium lewat Google Play (terhubung saat layar Premium dibuka atau aplikasi dari Play). */
    val playBilling = PlayBilling(appContext, walletRepository, appScope)

    /** Iklan reward: baru dimulai saat dibutuhkan. */
    val rewardedAds = RewardedAdManager(appContext, appScope)

    init {
        // XP dan menit nonton lokal disinkronkan ke profil server setelah login (untuk leaderboard).
        authRepository.startXpSync(profileRepository.stats.map { it.xp })
        authRepository.startWatchMinutesSync(profileRepository.stats.map { it.watchedMs / 60_000L })
    }

    /**
     * Urutan sumber stream: tambahkan sumber Anda sendiri (server pribadi / layanan berlisensi) ke daftar ini
     * dengan mengimplementasikan StreamSource. Tidak ada video demo: tanpa sumber, pemutar menampilkan petunjuk.
     */
    val streamProvider = StreamProvider(
        sources = listOf(
            TemplateStreamSource(settings),
        ),
    )
}
