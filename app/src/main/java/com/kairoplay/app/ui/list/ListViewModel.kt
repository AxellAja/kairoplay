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

/** Jenis daftar penuh yang dibuka dari tombol "Lihat Lainnya" di Beranda. */
enum class ListKind(val title: String) {
    RECENT("New Update Anime"),
    HOT("Hot Anime"),
    COMPLETED("Completed Anime"),
    GENRE("Genre"),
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

    private val genreLabel: String = handle.get<String>("genre").orEmpty()

    val title: String = if (kind == ListKind.GENRE) genreLabel.ifBlank { kind.title } else kind.title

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
        ListKind.GENRE -> {
            val spec = Genres.byLabel(genreLabel)
            if (spec == null) {
                Result.failure<PagedResult<Anime>>(ApiException("Genre tidak dikenal."))
            } else {
                repository.byGenre(spec, page, perPage = PAGE_SIZE)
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
