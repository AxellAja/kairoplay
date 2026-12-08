package com.kairoplay.app.ui.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.stream.ResolvedStream
import com.kairoplay.app.data.stream.StreamProvider
import com.kairoplay.app.data.stream.StreamResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Keadaan pengambilan stream (bukan keadaan ExoPlayer). */
sealed interface PlayerUiState {
    data object Loading : PlayerUiState

    /** [loadId] berbeda di setiap pemuatan agar pemutar selalu menyiapkan ulang media. */
    data class Ready(
        val stream: ResolvedStream,
        val startPositionMs: Long,
        val loadId: Int,
    ) : PlayerUiState

    data class Error(val message: String) : PlayerUiState
}

class PlayerViewModel(
    handle: SavedStateHandle,
    private val streamProvider: StreamProvider,
    private val library: LibraryRepository,
    private val settings: SettingsStore,
) : ViewModel() {

    val malId: Int = handle.get<Int>("malId") ?: 0
    val title: String = handle.get<String>("title").orEmpty()
    val totalEpisodes: Int = handle.get<Int>("total") ?: 0

    /** URL manual dari halaman detail; null = pakai StreamProvider. */
    private var manualUrl: String? = handle.get<String>("url")?.takeIf { it.isNotBlank() }

    private val _episode = MutableStateFlow(handle.get<Int>("episode") ?: 1)
    val episode: StateFlow<Int> = _episode.asStateFlow()

    private val _state = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    val playbackSpeed: StateFlow<Float> = settings.playbackSpeed
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1f)

    /** Putar otomatis episode berikutnya setelah selesai. */
    val autoPlayNext: StateFlow<Boolean> = settings.autoPlayNext
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Batas tinggi video pilihan pengguna (piksel); 0 = otomatis. */
    val maxVideoHeight: StateFlow<Int> = settings.maxVideoHeight
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private var loadJob: Job? = null
    private var loadCounter = 0

    init {
        load()
    }

    /** Menyelesaikan stream (manual atau lewat StreamProvider) lalu mengumumkannya ke pemutar. */
    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = PlayerUiState.Loading
            val episodeNumber = _episode.value
            val manual = manualUrl

            val result = if (manual != null) {
                streamProvider.resolveManualUrl(manual)
            } else {
                streamProvider.resolveEpisodeStream(title, episodeNumber)
            }

            when (result) {
                is StreamResult.Failure -> _state.value = PlayerUiState.Error(result.message)
                is StreamResult.Success -> {
                    val start = if (manual != null) 0L else savedStartPosition(episodeNumber)
                    loadCounter++
                    _state.value = PlayerUiState.Ready(result.stream, start, loadCounter)
                }
            }
        }
    }

    private suspend fun savedStartPosition(episodeNumber: Int): Long {
        val saved = library.getEpisodeProgress(malId, episodeNumber) ?: return 0L
        return if (!saved.completed && saved.positionMs > RESUME_THRESHOLD_MS) {
            (saved.positionMs - RESUME_REWIND_MS).coerceAtLeast(0L)
        } else {
            0L
        }
    }

    fun retry() = load()

    /** Pindah ke stream cadangan berikutnya (mis. setelah stream sebelumnya gagal diputar). */
    fun useNextFallback() {
        loadJob?.cancel()
        val currentUrl = (_state.value as? PlayerUiState.Ready)?.stream?.url
        val next = streamProvider.nextFallbackStream(currentUrl)
        loadCounter++
        _state.value = PlayerUiState.Ready(next, 0L, loadCounter)
    }

    fun validateManualUrl(raw: String): String? = when (val result = streamProvider.resolveManualUrl(raw)) {
        is StreamResult.Success -> null
        is StreamResult.Failure -> result.message
    }

    fun playManualUrl(raw: String) {
        manualUrl = raw.trim()
        load()
    }

    fun hasPrevious(): Boolean = _episode.value > 1

    fun hasNext(): Boolean = totalEpisodes <= 0 || _episode.value < totalEpisodes

    fun goToEpisode(target: Int) {
        if (target < 1) return
        if (totalEpisodes > 0 && target > totalEpisodes) return
        manualUrl = null
        _episode.value = target
        viewModelScope.launch { library.markEpisodeSwitched(malId, target) }
        load()
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { settings.setPlaybackSpeed(speed) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { settings.setAutoPlayNext(enabled) }
    }

    fun setMaxVideoHeight(height: Int) {
        viewModelScope.launch { settings.setMaxVideoHeight(height) }
    }

    /** Simpan posisi putar (dipanggil berkala, saat berhenti, dan saat layar ditutup). */
    fun saveProgress(positionMs: Long, durationMs: Long) {
        if (malId <= 0) return
        val episodeNumber = _episode.value
        viewModelScope.launch {
            withContext(NonCancellable) {
                library.saveProgress(malId, episodeNumber, positionMs, durationMs)
            }
        }
    }

    private companion object {
        const val RESUME_THRESHOLD_MS = 5_000L
        const val RESUME_REWIND_MS = 2_000L
    }
}
