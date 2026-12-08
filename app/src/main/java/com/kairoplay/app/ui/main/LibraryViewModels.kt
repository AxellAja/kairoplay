package com.kairoplay.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.repository.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tab Watchlist. Nilai null = belum selesai dibaca dari database (hindari kilatan "kosong"). */
class WatchlistViewModel(library: LibraryRepository) : ViewModel() {

    val items: StateFlow<List<Anime>?> = library.watchlist
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val historyIds: StateFlow<Set<Int>> = library.historyIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
}

/** Tab Riwayat. */
class HistoryViewModel(private val library: LibraryRepository) : ViewModel() {

    val items: StateFlow<List<HistoryItem>?> = library.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun remove(malId: Int) {
        viewModelScope.launch { library.removeHistory(malId) }
    }

    fun clearAll() {
        viewModelScope.launch { library.clearHistory() }
    }
}
