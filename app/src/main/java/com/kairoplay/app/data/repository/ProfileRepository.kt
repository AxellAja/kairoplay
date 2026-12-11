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
    private val premiumUntilMs: Flow<Long>,
) {
    private val baseStats: Flow<ProfileStats> = combine(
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

    /** Statistik; pengguna Premium mendapat bonus EXP +50%. */
    val stats: Flow<ProfileStats> = combine(baseStats, premiumUntilMs) { base, until ->
        if (until > System.currentTimeMillis()) base.copy(premiumBonus = true) else base
    }
}
