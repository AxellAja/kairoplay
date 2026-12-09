package com.kairoplay.app.ui.subscribed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.SubscriptionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SubscribedFilter(val label: String) {
    ALL("Semua"),
    ONGOING("Ongoing"),
    COMPLETED("Completed"),
}

enum class SubscribedSort(val label: String) {
    NEW_UPDATE("New Update"),
    TITLE("Judul A-Z"),
    SCORE("Rating"),
}

/** Keadaan tab Subscribed: hitungan, filter/urutan aktif, dan dua kelompok yang sudah difilter + diurutkan. */
data class SubscribedState(
    val loading: Boolean = true,
    val total: Int = 0,
    val newCount: Int = 0,
    val ongoingCount: Int = 0,
    val completedCount: Int = 0,
    val filter: SubscribedFilter = SubscribedFilter.ALL,
    val sort: SubscribedSort = SubscribedSort.NEW_UPDATE,
    val ongoing: List<Anime> = emptyList(),
    val completed: List<Anime> = emptyList(),
)

/**
 * Tab Subscribed: gabungan watchlist (bookmark) dan subscribe (lonceng) di perangkat ini. Data lokal
 * ditampilkan segera; lalu disegarkan dari AniList (status, episode terbaru, lencana "New") bila bisa.
 */
class SubscribedViewModel(
    private val animeRepository: AnimeRepository,
    library: LibraryRepository,
    subscriptions: SubscriptionRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(SubscribedFilter.ALL)
    private val sort = MutableStateFlow(SubscribedSort.NEW_UPDATE)
    private val fresh = MutableStateFlow<Map<Int, Anime>>(emptyMap())

    private val local: StateFlow<List<Anime>?> = combine(library.watchlist, subscriptions.subscriptions) { saved, subs ->
        val known = saved.map { it.malId }.toSet()
        saved + subs.filter { it.malId !in known }.map { sub ->
            Anime(malId = sub.malId, title = sub.title, imageUrl = sub.imageUrl)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val state: StateFlow<SubscribedState> = combine(local, fresh, filter, sort) { saved, updated, f, s ->
        if (saved == null) return@combine SubscribedState()
        val merged = saved.map { updated[it.malId] ?: it }
        val ongoingAll = merged.filter { it.isOngoingLike() }
        val completedAll = merged.filterNot { it.isOngoingLike() }
        SubscribedState(
            loading = false,
            total = merged.size,
            newCount = merged.count { it.isNew },
            ongoingCount = ongoingAll.size,
            completedCount = completedAll.size,
            filter = f,
            sort = s,
            ongoing = if (f == SubscribedFilter.COMPLETED) emptyList() else ongoingAll.sortedWith(comparator(s)),
            completed = if (f == SubscribedFilter.ONGOING) emptyList() else completedAll.sortedWith(comparator(s)),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SubscribedState())

    init {
        // Setiap daftar id berubah -> ambil data terbaru dari AniList (gagal = tetap pakai data lokal).
        viewModelScope.launch {
            local
                .map { list -> list?.map { it.malId }?.toSet() }
                .distinctUntilChanged()
                .collectLatest { ids ->
                    if (ids.isNullOrEmpty()) return@collectLatest
                    animeRepository.byIds(ids.toList()).onSuccess { list ->
                        fresh.value = fresh.value + list.associateBy { it.malId }
                    }
                }
        }
    }

    fun setFilter(value: SubscribedFilter) {
        filter.value = value
    }

    fun setSort(value: SubscribedSort) {
        sort.value = value
    }

    private fun Anime.isOngoingLike(): Boolean =
        isAiring || status?.contains("Not yet", ignoreCase = true) == true

    private fun comparator(sort: SubscribedSort): Comparator<Anime> = when (sort) {
        SubscribedSort.NEW_UPDATE -> compareByDescending<Anime> { it.isNew }
            .thenByDescending { it.airingAt ?: 0L }
            .thenBy { it.title.lowercase() }

        SubscribedSort.TITLE -> compareBy<Anime> { it.title.lowercase() }

        SubscribedSort.SCORE -> compareByDescending<Anime> { it.score ?: 0.0 }
            .thenBy { it.title.lowercase() }
    }
}
