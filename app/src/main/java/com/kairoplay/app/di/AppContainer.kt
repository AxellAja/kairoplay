package com.kairoplay.app.di

import android.content.Context
import androidx.room.Room
import com.kairoplay.app.data.local.KairoDatabase
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.remote.AniListSource
import com.kairoplay.app.data.remote.NetworkModule
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.ProfileRepository
import com.kairoplay.app.data.repository.SubscriptionRepository
import com.kairoplay.app.data.stream.DemoStreamSource
import com.kairoplay.app.data.stream.StreamProvider
import com.kairoplay.app.data.stream.TemplateStreamSource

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

    /**
     * Urutan sumber stream: tambahkan sumber Anda sendiri DI ANTARA keduanya
     * (implementasikan StreamSource lalu masukkan ke daftar ini). DemoStreamSource harus tetap terakhir.
     */
    val streamProvider = StreamProvider(
        sources = listOf(
            TemplateStreamSource(settings),
            DemoStreamSource(),
        ),
    )
}
