package com.kairoplay.app.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.PagedResult
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.SocialRepository
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Keadaan cuplikan "Top Leveling": 3 pengguna XP tertinggi (data asli dari Supabase, bukan dummy). */
data class TopLevelingState(
    val loading: Boolean = false,
    val top: List<Profile> = emptyList(),
)

/**
 * Jelajahi: carousel trending, "Kejutkan aku" (judul acak), chip kategori (Donghua/Anime/Movie),
 * dan baris-baris (Ongoing Terpopuler, Segera Tayang, Top Leveling, Baru Update, Siap Maraton,
 * Film Terpopuler, Rating Tertinggi, Jelajah per Tahun) plus tab "A-Z". Tiap baris punya state
 * sendiri sehingga satu baris gagal tidak menghalangi baris lain.
 */
class ExploreViewModel(
    private val repository: AnimeRepository,
    private val social: SocialRepository,
    library: LibraryRepository,
) : ViewModel() {

    val watchlistIds: StateFlow<Set<Int>> = library.watchlistIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val historyIds: StateFlow<Set<Int>> = library.historyIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _trending = MutableStateFlow(PagedState())
    val trending: StateFlow<PagedState> = _trending.asStateFlow()

    private val _ongoing = MutableStateFlow(PagedState())
    val ongoing: StateFlow<PagedState> = _ongoing.asStateFlow()

    private val _upcoming = MutableStateFlow(PagedState())
    val upcoming: StateFlow<PagedState> = _upcoming.asStateFlow()

    private val _newUpdates = MutableStateFlow(PagedState())
    val newUpdates: StateFlow<PagedState> = _newUpdates.asStateFlow()

    private val _marathon = MutableStateFlow(PagedState())
    val marathon: StateFlow<PagedState> = _marathon.asStateFlow()

    private val _movies = MutableStateFlow(PagedState())
    val movies: StateFlow<PagedState> = _movies.asStateFlow()

    private val _topRated = MutableStateFlow(PagedState())
    val topRated: StateFlow<PagedState> = _topRated.asStateFlow()

    private val _alphabetical = MutableStateFlow(PagedState())
    val alphabetical: StateFlow<PagedState> = _alphabetical.asStateFlow()

    private val _topLeveling = MutableStateFlow(TopLevelingState())
    val topLeveling: StateFlow<TopLevelingState> = _topLeveling.asStateFlow()

    init {
        loadTrending()
        loadOngoing()
        loadUpcoming()
        loadNewUpdates()
        loadMarathon()
        loadMovies()
        loadTopRated()
        loadTopLeveling()
    }

    fun loadTrending() = loadInto(_trending, append = false) { page -> repository.trending(page, perPage = ROW_PER_PAGE) }
    fun loadOngoing() = loadInto(_ongoing, append = false) { page -> repository.hot(page, perPage = ROW_PER_PAGE) }
    fun loadUpcoming() = loadInto(_upcoming, append = false) { page -> repository.upcoming(page, perPage = ROW_PER_PAGE) }
    fun loadNewUpdates() = loadInto(_newUpdates, append = false) { page -> repository.recentUpdates(page, perPage = ROW_PER_PAGE) }
    fun loadMarathon() = loadInto(_marathon, append = false) { page -> repository.completed(page, perPage = ROW_PER_PAGE) }
    fun loadMovies() = loadInto(_movies, append = false) { page -> repository.top(page, type = "movie") }
    fun loadTopRated() = loadInto(_topRated, append = false) { page -> repository.topRated(page, perPage = ROW_PER_PAGE) }

    fun ensureAlphabetical() {
        if (_alphabetical.value.items.isEmpty() && !_alphabetical.value.loading) loadAlphabetical(append = false)
    }

    fun loadAlphabetical(append: Boolean) = loadInto(_alphabetical, append) { page ->
        repository.alphabetical(page, perPage = AZ_PER_PAGE)
    }

    fun loadTopLeveling() {
        viewModelScope.launch {
            _topLeveling.update { it.copy(loading = true) }
            social.topByXp(limit = 3)
                .onSuccess { list -> _topLeveling.value = TopLevelingState(loading = false, top = list) }
                .onFailure { _topLeveling.update { it.copy(loading = false) } }
        }
    }

    /** "Kejutkan aku": pilih satu judul acak dari baris-baris yang sudah termuat (tidak pernah mengarang data). */
    fun surpriseMe(): Anime? {
        val pool = (_ongoing.value.items + _newUpdates.value.items + _marathon.value.items + _topRated.value.items + _trending.value.items)
            .distinctBy { it.malId }
        return pool.randomOrNull()
    }

    private fun loadInto(
        target: MutableStateFlow<PagedState>,
        append: Boolean,
        fetch: suspend (page: Int) -> Result<PagedResult<Anime>>,
    ) {
        val current = target.value
        if (current.loading || current.appending) return
        if (append && (!current.hasNext || current.items.isEmpty())) return

        viewModelScope.launch {
            val page = if (append) current.page + 1 else 1
            target.update { cur ->
                if (append) cur.copy(appending = true, appendError = null) else cur.copy(loading = true, error = null)
            }
            fetch(page)
                .onSuccess { paged ->
                    target.update { cur ->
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
                    target.update { cur ->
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
        const val ROW_PER_PAGE = 10
        const val AZ_PER_PAGE = 24
    }
}
