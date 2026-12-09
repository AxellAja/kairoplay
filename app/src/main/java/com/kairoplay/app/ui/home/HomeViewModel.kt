package com.kairoplay.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.GenreSpec
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.PagedResult
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.ProfileRepository
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Beranda: semua bagian (New Update, Hot, Completed, genre) dimuat terpisah sehingga satu bagian
 * yang gagal tidak menghalangi bagian lain, dan masing-masing punya tombol "Coba lagi".
 * Bagian genre baru dimuat saat digulir sampai ke sana (hemat permintaan).
 */
class HomeViewModel(
    private val repository: AnimeRepository,
    library: LibraryRepository,
    profile: ProfileRepository,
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

    val history: StateFlow<List<HistoryItem>> = library.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val watchlistIds: StateFlow<Set<Int>> = library.watchlistIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val historyIds: StateFlow<Set<Int>> = library.historyIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _banner = MutableStateFlow(PagedState())
    val banner: StateFlow<PagedState> = _banner.asStateFlow()

    private val _recent = MutableStateFlow(PagedState())
    val recent: StateFlow<PagedState> = _recent.asStateFlow()

    private val _hot = MutableStateFlow(PagedState())
    val hot: StateFlow<PagedState> = _hot.asStateFlow()

    private val _completed = MutableStateFlow(PagedState())
    val completed: StateFlow<PagedState> = _completed.asStateFlow()

    private val _genres = MutableStateFlow<Map<String, PagedState>>(emptyMap())
    val genres: StateFlow<Map<String, PagedState>> = _genres.asStateFlow()

    init {
        loadBanner()
        loadRecent(append = false)
        loadHot()
        loadCompleted()
    }

    fun loadBanner() = loadInto(_banner, append = false) { page -> repository.trending(page, perPage = BANNER_PER_PAGE) }

    fun loadRecent(append: Boolean) = loadInto(_recent, append) { page ->
        repository.recentUpdates(page, perPage = RECENT_PER_PAGE)
    }

    fun loadHot() = loadInto(_hot, append = false) { page -> repository.hot(page, perPage = HOT_PER_PAGE) }

    fun loadCompleted() = loadInto(_completed, append = false) { page ->
        repository.completed(page, perPage = COMPLETED_PER_PAGE)
    }

    /** Memuat bagian genre jika belum pernah dimuat. */
    fun ensureGenre(spec: GenreSpec) {
        if (_genres.value[spec.label] == null) loadGenre(spec)
    }

    fun loadGenre(spec: GenreSpec) {
        val label = spec.label
        loadPaged(
            read = { _genres.value[label] ?: PagedState() },
            write = { change -> _genres.update { map -> map + (label to change(map[label] ?: PagedState())) } },
            append = false,
        ) { page -> repository.byGenre(spec, page, perPage = GENRE_PER_PAGE) }
    }

    // ---------------- Mesin pemuat ----------------

    private fun loadInto(
        target: MutableStateFlow<PagedState>,
        append: Boolean,
        fetch: suspend (page: Int) -> Result<PagedResult<Anime>>,
    ) = loadPaged(
        read = { target.value },
        write = { change -> target.update(change) },
        append = append,
        fetch = fetch,
    )

    private fun loadPaged(
        read: () -> PagedState,
        write: (change: (PagedState) -> PagedState) -> Unit,
        append: Boolean,
        fetch: suspend (page: Int) -> Result<PagedResult<Anime>>,
    ) {
        val current = read()
        if (current.loading || current.appending) return
        if (append && (!current.hasNext || current.items.isEmpty())) return

        viewModelScope.launch {
            val page = if (append) current.page + 1 else 1
            write { cur ->
                if (append) cur.copy(appending = true, appendError = null) else cur.copy(loading = true, error = null)
            }
            fetch(page)
                .onSuccess { paged ->
                    write { cur ->
                        val base = if (append) cur else PagedState()
                        base.copy(
                            items = (base.items + paged.items).distinctBy { it.malId },
                            page = page,
                            hasNext = paged.hasNext,
                            loading = false,
                            appending = false,
                            error = null,
                            appendError = null,
                        )
                    }
                }
                .onFailure { e ->
                    write { cur ->
                        if (append) {
                            cur.copy(appending = false, appendError = e.toUserMessage())
                        } else {
                            cur.copy(loading = false, error = e.toUserMessage())
                        }
                    }
                }
        }
    }

    private companion object {
        const val BANNER_PER_PAGE = 8
        const val RECENT_PER_PAGE = 30
        const val HOT_PER_PAGE = 8
        const val COMPLETED_PER_PAGE = 15
        const val GENRE_PER_PAGE = 9
    }
}
