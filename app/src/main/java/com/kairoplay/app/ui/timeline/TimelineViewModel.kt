package com.kairoplay.app.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.repository.ProfileRepository
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.Clan
import com.kairoplay.app.data.social.Comment
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TimelineUiState(
    val configured: Boolean = true,
    val loggedIn: Boolean = false,
    val me: Profile? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: String? = null,
    val items: List<Comment> = emptyList(),
    val replyCounts: Map<Long, Int> = emptyMap(),
    val myComments: Int = 0,
    val myClan: Clan? = null,
    val notice: String? = null,
)

/** Timeline sosial: komentar terbaru dari semua anime + header akun (level, jumlah komentar, clan). */
class TimelineViewModel(
    private val auth: AuthRepository,
    private val social: SocialRepository,
    profileRepository: ProfileRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TimelineUiState())
    val state: StateFlow<TimelineUiState> = _state.asStateFlow()

    val stats: StateFlow<ProfileStats> = profileRepository.stats.stateIn(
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

    init {
        viewModelScope.launch {
            auth.configFlow.collect { cfg ->
                _state.update { it.copy(configured = cfg.isConfigured) }
            }
        }
        viewModelScope.launch {
            auth.profile.collect { profile -> _state.update { it.copy(me = profile) } }
        }
        viewModelScope.launch {
            auth.session.map { it?.userId }.distinctUntilChanged().collect { userId ->
                _state.update { it.copy(loggedIn = userId != null) }
                refreshAccount(userId)
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            if (!auth.isConfigured()) {
                _state.update { it.copy(loading = false, error = null, items = emptyList()) }
                return@launch
            }
            _state.update { it.copy(loading = true, error = null) }
            social.timeline(limit = PAGE).fold(
                onSuccess = { list ->
                    val counts = social.replyCounts(list.map { it.id })
                    _state.update {
                        it.copy(
                            loading = false,
                            items = list,
                            replyCounts = counts,
                            canLoadMore = list.size >= PAGE,
                        )
                    }
                },
                onFailure = { e ->
                    _state.update { it.copy(loading = false, error = e.message ?: "Gagal memuat Timeline.") }
                },
            )
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || !current.canLoadMore) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            social.timeline(limit = PAGE, offset = current.items.size).fold(
                onSuccess = { list ->
                    val counts = social.replyCounts(list.map { it.id })
                    _state.update { st ->
                        val known = st.items.map { it.id }.toSet()
                        st.copy(
                            loadingMore = false,
                            items = st.items + list.filter { it.id !in known },
                            replyCounts = st.replyCounts + counts,
                            canLoadMore = list.size >= PAGE,
                        )
                    }
                },
                onFailure = { e -> _state.update { it.copy(loadingMore = false, notice = e.message) } },
            )
        }
    }

    private suspend fun refreshAccount(userId: String?) {
        if (userId == null) {
            _state.update { it.copy(myComments = 0, myClan = null) }
            return
        }
        val count = social.commentCount(userId)
        val clan = social.myMembership(userId).getOrNull()?.clans
        _state.update { it.copy(myComments = count, myClan = clan) }
    }

    fun delete(comment: Comment) {
        viewModelScope.launch {
            social.deleteComment(comment.id).fold(
                onSuccess = {
                    _state.update { st ->
                        st.copy(
                            items = st.items.filterNot { it.id == comment.id },
                            myComments = if (comment.userId == st.me?.id) (st.myComments - 1).coerceAtLeast(0) else st.myComments,
                        )
                    }
                },
                onFailure = { e -> _state.update { it.copy(notice = e.message) } },
            )
        }
    }

    fun blockAuthor(comment: Comment) {
        val name = comment.profiles?.username?.takeIf { it.isNotBlank() } ?: "Pengguna"
        viewModelScope.launch {
            social.blockUser(comment.userId, name)
            _state.update { st ->
                st.copy(
                    items = st.items.filter { it.userId != comment.userId },
                    notice = "$name diblokir. Kelola di Pengaturan.",
                )
            }
        }
    }

    fun report(comment: Comment) {
        viewModelScope.launch {
            social.report("comment", comment.id, "").fold(
                onSuccess = { _state.update { it.copy(notice = "Laporan terkirim. Terima kasih.") } },
                onFailure = { e -> _state.update { it.copy(notice = e.message) } },
            )
        }
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    private companion object {
        const val PAGE = 30
    }
}
