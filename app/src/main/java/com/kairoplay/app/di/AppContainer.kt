package com.kairoplay.app.di

import android.content.Context
import androidx.room.Room
import com.kairoplay.app.ads.RewardedAdManager
import com.kairoplay.app.data.local.KairoDatabase
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.remote.AniListSource
import com.kairoplay.app.data.remote.NetworkModule
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.ProfileRepository
import com.kairoplay.app.data.repository.SubscriptionRepository
import com.kairoplay.app.data.social.AuthRepository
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

    val profileRepository = ProfileRepository(database.libraryDao(), database.subscriptionDao())

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val supabase = SupabaseClient(settings)

    val authRepository = AuthRepository(supabase, appScope)

    val socialRepository = SocialRepository(supabase)

    /** Dompet lokal (diamond, key, episode terbuka, klaim harian) dan status Premium gabungan. */
    val walletRepository = WalletRepository(appContext)

    val premiumRepository = PremiumRepository(walletRepository, authRepository, appScope)

    /** Iklan reward: baru dimulai saat dibutuhkan. */
    val rewardedAds = RewardedAdManager(appContext, appScope)

    init {
        // XP lokal (tonton menit + episode selesai) disinkronkan ke profil server setelah login.
        authRepository.startXpSync(profileRepository.stats.map { it.xp })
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
