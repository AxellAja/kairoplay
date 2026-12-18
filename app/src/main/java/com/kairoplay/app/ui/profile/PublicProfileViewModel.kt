package com.kairoplay.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.ProfileRepository
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.Clan
import com.kairoplay.app.data.social.Comment
import com.kairoplay.app.data.social.MyRank
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.SocialRepository
import com.kairoplay.app.data.social.UserCosmetic
import com.kairoplay.app.ui.leaderboard.LeaderboardKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Data yang dimuat sekali per sesi login (bukan per-tab), dipakai tab Peringkat/Kolektor/Achievement/Aktivitas. */
data class PublicProfileUiState(
    val loggedIn: Boolean = false,
    val clan: Clan? = null,
    val commentsCount: Int = 0,
    val ownedCosmetics: List<UserCosmetic> = emptyList(),
    val catalogTotal: Int = 0,
    val ranks: Map<LeaderboardKind, MyRank?> = emptyMap(),
    val comments: List<Comment> = emptyList(),
    val claiming: Set<String> = emptySet(),
    val claimError: String? = null,
)

/**
 * Profil Publik: tab Peringkat (6 kategori leaderboard), Kolektor (kosmetik dimiliki vs katalog),
 * Achievement (klaim koin, divalidasi server) dan Aktivitas (riwayat nonton, komentar, watchlist).
 * Semua data nyata dari server/lokal — tidak ada yang dipalsukan di sini.
 */
class PublicProfileViewModel(
    private val auth: AuthRepository,
    private val social: SocialRepository,
    library: LibraryRepository,
    profile: ProfileRepository,
) : ViewModel() {

    val me: StateFlow<Profile?> = auth.profile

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

    val history: StateFlow<List<HistoryItem>> = library.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val watchlist: StateFlow<List<Anime>> = library.watchlist
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow(PublicProfileUiState())
    val state: StateFlow<PublicProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            social.cosmetics(null).fold(
                onSuccess = { list -> _state.update { it.copy(catalogTotal = list.size) } },
                onFailure = {},
            )
        }
        viewModelScope.launch {
            auth.session.map { it?.userId }.distinctUntilChanged().collect { userId ->
                if (userId == null) {
                    _state.update {
                        it.copy(
                            loggedIn = false,
                            clan = null,
                            ownedCosmetics = emptyList(),
                            commentsCount = 0,
                            comments = emptyList(),
                            ranks = emptyMap(),
                        )
                    }
                    return@collect
                }
                _state.update { it.copy(loggedIn = true) }

                val clan = social.myMembership(userId).getOrNull()?.clans
                val cosmetics = social.myCosmetics(userId).getOrNull().orEmpty()
                val count = social.commentCount(userId)
                _state.update { it.copy(clan = clan, ownedCosmetics = cosmetics, commentsCount = count) }

                social.myComments(userId).fold(
                    onSuccess = { list -> _state.update { it.copy(comments = list) } },
                    onFailure = {},
                )

                val ranks = LeaderboardKind.values().associateWith { kind ->
                    social.myRank(kind.apiValue, "all").getOrNull()
                }
                _state.update { it.copy(ranks = ranks) }
            }
        }
    }

    fun claimAchievement(id: String) {
        if (_state.value.claiming.contains(id)) return
        _state.update { it.copy(claiming = it.claiming + id, claimError = null) }
        viewModelScope.launch {
            social.claimAchievement(id).fold(
                onSuccess = {
                    _state.update { it.copy(claiming = it.claiming - id) }
                    auth.refreshProfile()
                },
                onFailure = { e ->
                    _state.update {
                        it.copy(claiming = it.claiming - id, claimError = e.message ?: "Gagal klaim achievement.")
                    }
                },
            )
        }
    }

    fun clearClaimError() = _state.update { it.copy(claimError = null) }
}
