package com.kairoplay.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.model.Subscription
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.ProfileRepository
import com.kairoplay.app.data.repository.SubscriptionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Profil lokal: level/XP, statistik, daftar subscribe, dan riwayat terbaru. */
class ProfileViewModel(
    profile: ProfileRepository,
    library: LibraryRepository,
    private val subscriptionRepository: SubscriptionRepository,
) : ViewModel() {

    val stats: StateFlow<ProfileStats> = profile.stats
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ProfileStats(
                completedEpisodes = 0,
                watchedTitles = 0,
                watchedMs = 0L,
                watchlistCount = 0,
                subscriptionCount = 0,
            ),
        )

    val subscriptions: StateFlow<List<Subscription>> = subscriptionRepository.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recent: StateFlow<List<HistoryItem>> = library.history
        .map { list -> list.take(RECENT_LIMIT) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun unsubscribe(malId: Int) {
        viewModelScope.launch { subscriptionRepository.unsubscribe(malId) }
    }

    private companion object {
        const val RECENT_LIMIT = 5
    }
}
