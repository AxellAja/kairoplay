package com.kairoplay.app.data.repository

import com.kairoplay.app.data.local.LibraryDao
import com.kairoplay.app.data.local.SubscriptionDao
import com.kairoplay.app.data.model.ProfileStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Statistik & level profil, dihitung lokal dari database (tidak butuh server atau akun). */
class ProfileRepository(
    private val libraryDao: LibraryDao,
    private val subscriptionDao: SubscriptionDao,
) {
    val stats: Flow<ProfileStats> = combine(
        libraryDao.observeCompletedEpisodes(),
        libraryDao.observeWatchedTitles(),
        libraryDao.observeWatchedMs(),
        libraryDao.observeWatchlistCount(),
        subscriptionDao.observeAll(),
    ) { completed, titles, watchedMs, watchlistCount, subscriptions ->
        ProfileStats(
            completedEpisodes = completed,
            watchedTitles = titles,
            watchedMs = watchedMs,
            watchlistCount = watchlistCount,
            subscriptionCount = subscriptions.size,
        )
    }
}
