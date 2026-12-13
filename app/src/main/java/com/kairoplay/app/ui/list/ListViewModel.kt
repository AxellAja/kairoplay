package com.kairoplay.app.ui.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.Genres
import com.kairoplay.app.data.model.PagedResult
import com.kairoplay.app.data.remote.ApiException
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.util.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Jenis daftar penuh yang dibuka dari tombol "Lihat Lainnya" di Beranda atau baris di Jelajahi. */
enum class ListKind(val title: String) {
    RECENT("Baru Update"),
    HOT("Ongoing Terpopuler"),
    COMPLETED("Siap Maraton"),
    GENRE("Genre"),
    UPCOMING("Segera Tayang"),
    TOP_RATED("Rating Tertinggi"),
    MOVIES("Film Terpopuler"),
    /** Filter tahun rilis; nilai tahun dibawa lewat argumen "genre" pada rute (dipakai ulang sebagai nilai filter generik). */
    YEAR("Jelajah per Tahun"),
    /** Filter negara asal (CN = donghua, JP = anime, KR = Korea); kode negara dibawa lewat argumen "genre". */
    COUNTRY("Negara"),
}

/** Daftar penuh berpaginasi (infinite scroll) untuk satu [ListKind]; argumen "kind" dan "genre" dari rute. */
class ListViewModel(
    handle: SavedStateHandle,
    private val repository: AnimeRepository,
    library: LibraryRepository,
) : ViewModel() {

    val kind: ListKind = handle.get<String>("kind")
        ?.let { name -> ListKind.entries.firstOrNull { it.name == name } }
        ?: ListKind.RECENT

    /** Dibawa lewat argumen "genre" rute; dipakai ulang sebagai nilai filter generik (nama genre, tahun, atau kode negara). */
    private val filterValue: String = handle.get<String>("genre").orEmpty()

    val title: String = when (kind) {
        ListKind.GENRE -> filterValue.ifBlank { kind.title }
        ListKind.YEAR -> filterValue.toIntOrNull()?.let { "Rilis $it" } ?: kind.title
        ListKind.COUNTRY -> countryLabel(filterValue) ?: kind.title
        else -> kind.title
    }

    private val _state = MutableStateFlow(PagedState())
    val state: StateFlow<PagedState> = _state.asStateFlow()

    val watchlistIds: StateFlow<Set<Int>> = library.watchlistIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val historyIds: StateFlow<Set<Int>> = library.historyIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private var job: Job? = null

    init {
        load(append = false)
    }

    fun retry() = load(append = false)

    fun loadMore() = load(append = true)

    private suspend fun fetch(page: Int): Result<PagedResult<Anime>> = when (kind) {
        ListKind.RECENT -> repository.recentUpdates(page, perPage = PAGE_SIZE)
        ListKind.HOT -> repository.hot(page, perPage = PAGE_SIZE)
        ListKind.COMPLETED -> repository.completed(page, perPage = PAGE_SIZE)
        ListKind.UPCOMING -> repository.upcoming(page, perPage = PAGE_SIZE)
        ListKind.TOP_RATED -> repository.topRated(page, perPage = PAGE_SIZE)
        ListKind.MOVIES -> repository.top(page, type = "movie")
        ListKind.GENRE -> {
            val spec = Genres.byLabel(filterValue)
            if (spec == null) {
                Result.failure<PagedResult<Anime>>(ApiException("Genre tidak dikenal."))
            } else {
                repository.byGenre(spec, page, perPage = PAGE_SIZE)
            }
        }
        ListKind.YEAR -> {
            val year = filterValue.toIntOrNull()
            if (year == null) {
                Result.failure<PagedResult<Anime>>(ApiException("Tahun tidak dikenal."))
            } else {
                repository.byYear(year, page, perPage = PAGE_SIZE)
            }
        }
        ListKind.COUNTRY -> {
            if (filterValue.isBlank()) {
                Result.failure<PagedResult<Anime>>(ApiException("Negara tidak dikenal."))
            } else {
                repository.byCountry(filterValue, page, perPage = PAGE_SIZE)
            }
        }
    }

    private fun load(append: Boolean) {
        val current = _state.value
        if (current.loading || current.appending) return
        if (append && (!current.hasNext || current.items.isEmpty())) return

        job?.cancel()
        job = viewModelScope.launch {
            val page = if (append) current.page + 1 else 1
            _state.value = if (append) {
                current.copy(appending = true, appendError = null)
            } else {
                PagedState(loading = true)
            }

            fetch(page)
                .onSuccess { paged ->
                    _state.update { cur ->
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
                    _state.update { cur ->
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
        const val PAGE_SIZE = 30
    }
}

/** Label tampilan untuk kode negara asal AniList yang dipakai sebagai filter "Negara" di Jelajahi. */
fun countryLabel(code: String): String? = when (code.uppercase()) {
    "CN" -> "Donghua"
    "JP" -> "Anime"
    "KR" -> "Animasi Korea"
    "TW" -> "Donghua Taiwan"
    else -> null
}
