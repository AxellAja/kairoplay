package com.kairoplay.app.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.SubscriptionRepository
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.util.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Filter jadwal: semua anime, atau hanya yang ada di Subscribed (watchlist + lonceng). */
enum class ScheduleMode(val label: String) {
    ALL("Semua"),
    SUBSCRIBED("Subscribed"),
}

/**
 * Jadwal tayang mingguan (Minggu - Sabtu, minggu berjalan) yang dibaca per tanggal dari AniList.
 * Satu hari bisa lebih dari 50 episode, jadi halaman dimuat berurutan (maks. [MAX_PAGES]) sampai habis.
 */
class ScheduleViewModel(
    private val repository: AnimeRepository,
    library: LibraryRepository,
    subscriptions: SubscriptionRepository,
) : ViewModel() {

    val today: LocalDate = LocalDate.now()

    /** Tujuh tanggal minggu ini, mulai Minggu. */
    val week: List<LocalDate> = today
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        .let { start -> (0L..6L).map { start.plusDays(it) } }

    private val _selected = MutableStateFlow(today)
    val selected: StateFlow<LocalDate> = _selected.asStateFlow()

    private val _mode = MutableStateFlow(ScheduleMode.ALL)
    val mode: StateFlow<ScheduleMode> = _mode.asStateFlow()

    private val _days = MutableStateFlow<Map<LocalDate, PagedState>>(emptyMap())
    val days: StateFlow<Map<LocalDate, PagedState>> = _days.asStateFlow()

    /** Id anime yang tersimpan di perangkat (watchlist + subscribe). */
    val savedIds: StateFlow<Set<Int>> = combine(library.watchlistIds, subscriptions.subscriptions) { saved, subs ->
        saved + subs.map { it.malId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val jobs = mutableMapOf<LocalDate, Job>()

    init {
        load(today)
    }

    fun select(date: LocalDate) {
        _selected.value = date
        if (_days.value[date] == null) load(date)
    }

    fun setMode(value: ScheduleMode) {
        _mode.value = value
    }

    fun retry(date: LocalDate) = load(date)

    private fun load(date: LocalDate) {
        jobs[date]?.cancel()
        jobs[date] = viewModelScope.launch {
            _days.update { it + (date to PagedState(loading = true)) }
            var page = 1
            var items = emptyList<Anime>()
            while (true) {
                val result = repository.schedule(date, page)
                val paged = result.getOrNull()
                if (paged == null) {
                    val message = result.exceptionOrNull()?.toUserMessage() ?: "Jadwal tidak bisa dimuat."
                    _days.update { map ->
                        map + (date to PagedState(items = items, page = page - 1, hasNext = false, error = if (items.isEmpty()) message else null))
                    }
                    return@launch
                }
                items = (items + paged.items).distinctBy { it.malId }
                val more = paged.hasNext && page < MAX_PAGES
                _days.update { map -> map + (date to PagedState(items = items, page = page, hasNext = more)) }
                if (!more) return@launch
                page++
            }
        }
    }

    private companion object {
        const val MAX_PAGES = 4
    }
}
