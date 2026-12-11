package com.kairoplay.app.ui.comments

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.Comment
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.SocialRepository
import com.kairoplay.app.data.wallet.PremiumRepository
import com.kairoplay.app.data.wallet.WalletRepository
import com.kairoplay.app.data.wallet.WalletRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CommentsUiState(
    val configured: Boolean = true,
    val loggedIn: Boolean = false,
    val me: Profile? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val comments: List<Comment> = emptyList(),
    val replyCounts: Map<Long, Int> = emptyMap(),
    val expanded: Set<Long> = emptySet(),
    val replies: Map<Long, List<Comment>> = emptyMap(),
    val loadingReplies: Set<Long> = emptySet(),
    val draft: String = "",
    val episodeText: String = "",
    val replyTarget: Comment? = null,
    val posting: Boolean = false,
    val notice: String? = null,
    val noticeIsError: Boolean = false,
)

/** Komentar untuk satu anime (id dari argumen rute "malId"). */
class CommentsViewModel(
    handle: SavedStateHandle,
    private val auth: AuthRepository,
    private val social: SocialRepository,
    private val wallet: WalletRepository,
    private val premium: PremiumRepository,
) : ViewModel() {

    private val animeId: Int = handle.get<Int>("malId") ?: 0
    private var animeTitle: String = ""
    private var animeImage: String? = null

    private val _state = MutableStateFlow(CommentsUiState())
    val state: StateFlow<CommentsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.configFlow.collect { cfg -> _state.update { it.copy(configured = cfg.isConfigured) } }
        }
        viewModelScope.launch {
            auth.session.collect { session -> _state.update { it.copy(loggedIn = session != null) } }
        }
        viewModelScope.launch {
            auth.profile.collect { profile -> _state.update { it.copy(me = profile) } }
        }
        load()
    }

    /** Judul dan poster anime disimpan bersama komentar supaya Timeline bisa menampilkannya. */
    fun bind(title: String, image: String?) {
        animeTitle = title
        animeImage = image
    }

    fun load() {
        if (animeId == 0) return
        viewModelScope.launch {
            if (!auth.isConfigured()) {
                _state.update { it.copy(loading = false, error = null, comments = emptyList()) }
                return@launch
            }
            _state.update { it.copy(loading = true, error = null) }
            social.rootComments(animeId).fold(
                onSuccess = { list ->
                    val counts = social.replyCounts(list.map { it.id })
                    _state.update { it.copy(loading = false, comments = list, replyCounts = counts) }
                },
                onFailure = { e -> _state.update { it.copy(loading = false, error = e.message ?: "Gagal memuat komentar.") } },
            )
        }
    }

    fun setDraft(value: String) = _state.update { it.copy(draft = value.take(500), notice = null) }

    fun setEpisode(value: String) = _state.update { it.copy(episodeText = value.filter { c -> c.isDigit() }.take(4)) }

    fun replyTo(comment: Comment) = _state.update { it.copy(replyTarget = comment, notice = null) }

    fun cancelReply() = _state.update { it.copy(replyTarget = null) }

    fun toggleReplies(rootId: Long) {
        val current = _state.value
        if (rootId in current.expanded) {
            _state.update { it.copy(expanded = it.expanded - rootId) }
            return
        }
        _state.update { it.copy(expanded = it.expanded + rootId) }
        if (current.replies.containsKey(rootId)) return
        _state.update { it.copy(loadingReplies = it.loadingReplies + rootId) }
        viewModelScope.launch {
            social.replies(rootId).fold(
                onSuccess = { list ->
                    _state.update {
                        it.copy(
                            replies = it.replies + (rootId to list),
                            loadingReplies = it.loadingReplies - rootId,
                        )
                    }
                },
                onFailure = { e ->
                    _state.update {
                        it.copy(
                            loadingReplies = it.loadingReplies - rootId,
                            expanded = it.expanded - rootId,
                            notice = e.message,
                            noticeIsError = true,
                        )
                    }
                },
            )
        }
    }

    fun post() {
        val s = _state.value
        if (s.posting) return
        val text = s.draft.trim()
        if (text.isEmpty()) return
        val target = s.replyTarget
        val parentId = target?.let { it.parentId ?: it.id }
        val episode = target?.episode ?: (s.episodeText.toIntOrNull() ?: 0)
        _state.update { it.copy(posting = true, notice = null) }
        viewModelScope.launch {
            // Akun gratis dibatasi jatah komentar harian; Premium tanpa batas.
            val limited = !premium.isPremiumNow()
            if (limited && !wallet.tryUseComment(WalletRules.FREE_COMMENTS_PER_DAY)) {
                _state.update {
                    it.copy(
                        posting = false,
                        notice = "Batas ${WalletRules.FREE_COMMENTS_PER_DAY} komentar per hari untuk akun gratis tercapai. " +
                            "Premium: komentar tanpa batas.",
                        noticeIsError = true,
                    )
                }
                return@launch
            }
            social.postComment(animeId, animeTitle, animeImage, episode, text, parentId).also { result ->
                if (result.isFailure && limited) wallet.refundComment()
            }.fold(
                onSuccess = { created ->
                    _state.update { st ->
                        if (parentId == null) {
                            st.copy(
                                comments = listOf(created) + st.comments,
                                draft = "",
                                posting = false,
                                replyTarget = null,
                            )
                        } else {
                            val loaded = st.replies[parentId]
                            st.copy(
                                replies = if (loaded != null) st.replies + (parentId to (loaded + created)) else st.replies,
                                replyCounts = st.replyCounts + (parentId to ((st.replyCounts[parentId] ?: 0) + 1)),
                                expanded = st.expanded + parentId,
                                draft = "",
                                posting = false,
                                replyTarget = null,
                            )
                        }
                    }
                    // Balasan pada komentar yang belum pernah dibuka: muat daftar lengkapnya.
                    if (parentId != null && _state.value.replies[parentId] == null) {
                        social.replies(parentId).getOrNull()?.let { list ->
                            _state.update { it.copy(replies = it.replies + (parentId to list)) }
                        }
                    }
                },
                onFailure = { e ->
                    _state.update { it.copy(posting = false, notice = e.message, noticeIsError = true) }
                },
            )
        }
    }

    fun delete(comment: Comment) {
        viewModelScope.launch {
            social.deleteComment(comment.id).fold(
                onSuccess = {
                    _state.update { st ->
                        val parent = comment.parentId
                        if (parent == null) {
                            st.copy(
                                comments = st.comments.filterNot { it.id == comment.id },
                                replies = st.replies - comment.id,
                                expanded = st.expanded - comment.id,
                                replyTarget = if (st.replyTarget?.id == comment.id) null else st.replyTarget,
                            )
                        } else {
                            st.copy(
                                replies = st.replies + (parent to st.replies[parent].orEmpty().filterNot { it.id == comment.id }),
                                replyCounts = st.replyCounts + (parent to ((st.replyCounts[parent] ?: 1) - 1).coerceAtLeast(0)),
                            )
                        }
                    }
                },
                onFailure = { e -> _state.update { it.copy(notice = e.message, noticeIsError = true) } },
            )
        }
    }

    /** Blokir penulis komentar: komentarnya (dan balasannya) disembunyikan di perangkat ini. */
    fun blockAuthor(comment: Comment) {
        val name = comment.profiles?.username?.takeIf { it.isNotBlank() } ?: "Pengguna"
        viewModelScope.launch {
            social.blockUser(comment.userId, name)
            _state.update { st ->
                st.copy(
                    comments = st.comments.filter { it.userId != comment.userId },
                    replies = st.replies.mapValues { (_, list) -> list.filter { it.userId != comment.userId } },
                    notice = "$name diblokir. Kelola di Pengaturan.",
                    noticeIsError = false,
                )
            }
        }
    }

    fun report(comment: Comment) {
        viewModelScope.launch {
            social.report("comment", comment.id, "").fold(
                onSuccess = { _state.update { it.copy(notice = "Laporan terkirim. Terima kasih.", noticeIsError = false) } },
                onFailure = { e -> _state.update { it.copy(notice = e.message, noticeIsError = true) } },
            )
        }
    }
}
