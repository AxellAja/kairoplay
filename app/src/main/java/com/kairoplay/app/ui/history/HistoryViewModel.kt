package com.kairoplay.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.model.EpisodeLogItem
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.repository.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Tab Riwayat. Mode "Single" = satu baris per judul (episode terakhir), mode "Multi" = satu baris per episode.
 * Nilai null = belum selesai dibaca dari database (hindari kilatan "kosong").
 */
class HistoryViewModel(private val library: LibraryRepository) : ViewModel() {

    val single: StateFlow<List<HistoryItem>?> = library.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val multi: StateFlow<List<EpisodeLogItem>?> = library.episodeLog
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun removeTitles(malIds: Collection<Int>) {
        viewModelScope.launch { malIds.forEach { library.removeHistory(it) } }
    }

    fun removeEpisodes(keys: Collection<Pair<Int, Int>>) {
        viewModelScope.launch { keys.forEach { (malId, episode) -> library.removeEpisodeLog(malId, episode) } }
    }
}
