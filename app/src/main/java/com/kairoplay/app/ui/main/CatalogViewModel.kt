package com.kairoplay.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.util.toUserMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Dua daftar katalog utama. */
enum class Feed { NOW, TOP }

/** Filter cepat jenis tayangan; [api] adalah nilai parameter Jikan (null = semua). */
enum class TypeFilter(val label: String, val api: String?) {
    ALL("Semua", null),
    TV("TV", "tv"),
    MOVIE("Movie", "movie"),
    OVA("OVA", "ova"),
    ONA("ONA", "ona"),
}

data class FeedKey(val feed: Feed, val filter: TypeFilter)

/** Keadaan satu daftar berpaginasi (halaman pertama, halaman lanjutan, error). */
data class PagedState(
    val items: List<Anime> = emptyList(),
    val page: Int = 0,
    val hasNext: Boolean = true,
    val loading: Boolean = false,
    val appending: Boolean = false,
    val error: String? = null,
    val appendError: String? = null,
)

@OptIn(FlowPreview::class)
class CatalogViewModel(
    private val repository: AnimeRepository,
    library: LibraryRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow(TypeFilter.ALL)
    val filter: StateFlow<TypeFilter> = _filter.asStateFlow()

    private val _feeds = MutableStateFlow<Map<FeedKey, PagedState>>(emptyMap())
    val feeds: StateFlow<Map<FeedKey, PagedState>> = _feeds.asStateFlow()

    private val _search = MutableStateFlow(PagedState())
    val search: StateFlow<PagedState> = _search.asStateFlow()

    val watchlistIds: StateFlow<Set<Int>> = library.watchlistIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val historyIds: StateFlow<Set<Int>> = library.historyIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val feedJobs = mutableMapOf<FeedKey, Job>()
    private var searchMoreJob: Job? = null
    private var lastTrimmed = ""
    private var activeSearch: Pair<String, TypeFilter>? = null

    init {
        // Live search: tunggu pengguna berhenti mengetik ±450 ms sebelum memanggil Jikan.
        viewModelScope.launch {
            combine(
                _query.map { it.trim() }.distinctUntilChanged().debounce(SEARCH_DEBOUNCE_MS),
                _filter,
            ) { q, f -> q to f }
                .collectLatest { (q, f) -> runSearch(q, f) }
        }
    }

    // ---------------- Input pengguna ----------------

    fun onQueryChange(text: String) {
        _query.value = text
        val trimmed = text.trim()
        if (trimmed != lastTrimmed) {
            lastTrimmed = trimmed
            // Tampilkan skeleton segera selama menunggu debounce.
            _search.value = if (trimmed.length >= MIN_QUERY_LENGTH) PagedState(loading = true) else PagedState()
        }
    }

    fun onFilterChange(filter: TypeFilter) {
        if (filter == _filter.value) return
        _filter.value = filter
        if (lastTrimmed.length >= MIN_QUERY_LENGTH) _search.value = PagedState(loading = true)
    }

    // ---------------- Pencarian ----------------

    private suspend fun runSearch(q: String, f: TypeFilter) {
        searchMoreJob?.cancel()
        if (q.length < MIN_QUERY_LENGTH) {
            activeSearch = null
            _search.value = PagedState()
            return
        }
        activeSearch = q to f
        _search.value = PagedState(loading = true)
        repository.search(q, page = 1, type = f.api)
            .onSuccess { result ->
                _search.value = PagedState(
                    items = result.items.distinctBy { it.malId },
                    page = 1,
                    hasNext = result.hasNext,
                )
            }
            .onFailure { e ->
                _search.value = PagedState(hasNext = false, error = e.toUserMessage())
            }
    }

    fun retrySearch() {
        val (q, f) = activeSearch ?: (lastTrimmed to _filter.value)
        viewModelScope.launch { runSearch(q, f) }
    }

    fun loadMoreSearch() {
        val current = _search.value
        val searchKey = activeSearch ?: return
        if (current.loading || current.appending || !current.hasNext || current.items.isEmpty()) return

        searchMoreJob?.cancel()
        searchMoreJob = viewModelScope.launch {
            val page = current.page + 1
            _search.update { it.copy(appending = true, appendError = null) }
            repository.search(searchKey.first, page = page, type = searchKey.second.api)
                .onSuccess { result ->
                    _search.update { cur ->
                        if (activeSearch != searchKey) {
                            cur
                        } else {
                            cur.copy(
                                items = (cur.items + result.items).distinctBy { it.malId },
                                page = page,
                                hasNext = result.hasNext,
                                appending = false,
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _search.update { it.copy(appending = false, appendError = e.toUserMessage()) }
                }
        }
    }

    // ---------------- Daftar Sedang Tayang / Terpopuler ----------------

    /** Memuat halaman pertama untuk kombinasi (feed, filter aktif) jika belum pernah dimuat. */
    fun ensureFeed(feed: Feed) {
        val key = FeedKey(feed, _filter.value)
        if (_feeds.value[key] == null) loadFeed(key, append = false)
    }

    fun retryFeed(feed: Feed) = loadFeed(FeedKey(feed, _filter.value), append = false)

    fun loadMoreFeed(feed: Feed) = loadFeed(FeedKey(feed, _filter.value), append = true)

    private fun loadFeed(key: FeedKey, append: Boolean) {
        val current = _feeds.value[key] ?: PagedState()
        if (current.loading || current.appending) return
        if (append && (!current.hasNext || current.items.isEmpty())) return

        feedJobs[key]?.cancel()
        feedJobs[key] = viewModelScope.launch {
            val page = if (append) current.page + 1 else 1
            val loadingState = if (append) {
                current.copy(appending = true, appendError = null)
            } else {
                PagedState(loading = true)
            }
            _feeds.update { it + (key to loadingState) }

            val result = when (key.feed) {
                Feed.NOW -> repository.seasonNow(page, key.filter.api)
                Feed.TOP -> repository.top(page, key.filter.api)
            }

            result
                .onSuccess { paged ->
                    _feeds.update { map ->
                        val base = if (append) (map[key] ?: current) else PagedState()
                        val merged = base.copy(
                            items = (base.items + paged.items).distinctBy { it.malId },
                            page = page,
                            hasNext = paged.hasNext,
                            loading = false,
                            appending = false,
                            error = null,
                            appendError = null,
                        )
                        map + (key to merged)
                    }
                }
                .onFailure { e ->
                    _feeds.update { map ->
                        val base = map[key] ?: PagedState()
                        val failed = if (append) {
                            base.copy(appending = false, appendError = e.toUserMessage())
                        } else {
                            base.copy(loading = false, error = e.toUserMessage())
                        }
                        map + (key to failed)
                    }
                }
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 450L
        const val MIN_QUERY_LENGTH = 2
    }
}
