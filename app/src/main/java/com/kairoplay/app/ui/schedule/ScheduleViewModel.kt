package com.kairoplay.app.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import java.time.LocalDate

/** Hari dalam jadwal rilis mingguan; [api] adalah nilai parameter Jikan. */
enum class ScheduleDay(val short: String, val label: String, val api: String) {
    MONDAY("Sen", "Senin", "monday"),
    TUESDAY("Sel", "Selasa", "tuesday"),
    WEDNESDAY("Rab", "Rabu", "wednesday"),
    THURSDAY("Kam", "Kamis", "thursday"),
    FRIDAY("Jum", "Jumat", "friday"),
    SATURDAY("Sab", "Sabtu", "saturday"),
    SUNDAY("Min", "Minggu", "sunday"),
    ;

    companion object {
        /** Hari ini menurut jam perangkat (DayOfWeek.ordinal: Senin = 0 ... Minggu = 6). */
        fun today(): ScheduleDay = entries[LocalDate.now().dayOfWeek.ordinal]
    }
}

class ScheduleViewModel(
    private val repository: AnimeRepository,
    library: LibraryRepository,
) : ViewModel() {

    private val _selected = MutableStateFlow(ScheduleDay.today())
    val selected: StateFlow<ScheduleDay> = _selected.asStateFlow()

    private val _days = MutableStateFlow<Map<ScheduleDay, PagedState>>(emptyMap())
    val days: StateFlow<Map<ScheduleDay, PagedState>> = _days.asStateFlow()

    val watchlistIds: StateFlow<Set<Int>> = library.watchlistIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val historyIds: StateFlow<Set<Int>> = library.historyIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val jobs = mutableMapOf<ScheduleDay, Job>()

    init {
        ensure(_selected.value)
    }

    fun select(day: ScheduleDay) {
        _selected.value = day
        ensure(day)
    }

    /** Memuat halaman pertama hari tersebut jika belum pernah dimuat. */
    fun ensure(day: ScheduleDay) {
        if (_days.value[day] == null) load(day, append = false)
    }

    fun retry(day: ScheduleDay) = load(day, append = false)

    fun loadMore(day: ScheduleDay) = load(day, append = true)

    private fun load(day: ScheduleDay, append: Boolean) {
        val current = _days.value[day] ?: PagedState()
        if (current.loading || current.appending) return
        if (append && (!current.hasNext || current.items.isEmpty())) return

        jobs[day]?.cancel()
        jobs[day] = viewModelScope.launch {
            val page = if (append) current.page + 1 else 1
            val loadingState = if (append) {
                current.copy(appending = true, appendError = null)
            } else {
                PagedState(loading = true)
            }
            _days.update { it + (day to loadingState) }

            repository.schedule(day.api, page)
                .onSuccess { paged ->
                    _days.update { map ->
                        val base = if (append) (map[day] ?: current) else PagedState()
                        map + (
                            day to base.copy(
                                items = (base.items + paged.items).distinctBy { it.malId },
                                page = page,
                                hasNext = paged.hasNext,
                                loading = false,
                                appending = false,
                                error = null,
                                appendError = null,
                            )
                            )
                    }
                }
                .onFailure { e ->
                    _days.update { map ->
                        val base = map[day] ?: PagedState()
                        val failed = if (append) {
                            base.copy(appending = false, appendError = e.toUserMessage())
                        } else {
                            base.copy(loading = false, error = e.toUserMessage())
                        }
                        map + (day to failed)
                    }
                }
        }
    }
}
