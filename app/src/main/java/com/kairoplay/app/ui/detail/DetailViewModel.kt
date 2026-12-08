package com.kairoplay.app.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.EpisodeProgress
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.repository.SubscriptionRepository
import com.kairoplay.app.data.stream.StreamProvider
import com.kairoplay.app.data.stream.StreamResult
import com.kairoplay.app.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailUiState(
    val loading: Boolean = true,
    val anime: Anime? = null,
    val episodeCount: Int = 0,
    val episodesLoading: Boolean = false,
    val error: String? = null,
)

class DetailViewModel(
    handle: SavedStateHandle,
    private val animeRepository: AnimeRepository,
    private val library: LibraryRepository,
    private val settings: SettingsStore,
    private val streamProvider: StreamProvider,
    private val subscriptions: SubscriptionRepository,
) : ViewModel() {

    val malId: Int = handle.get<Int>("malId") ?: 0

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    val inWatchlist: StateFlow<Boolean> = library.isInWatchlist(malId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Apakah anime ini di-subscribe untuk notifikasi episode baru. */
    val isSubscribed: StateFlow<Boolean> = subscriptions.isSubscribed(malId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val history: StateFlow<HistoryItem?> = library.historyFor(malId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val progress: StateFlow<Map<Int, EpisodeProgress>> = library.episodeProgress(malId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val streamTemplate: StateFlow<String> = settings.streamTemplate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val lastManualUrl: StateFlow<String> = settings.lastManualUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = DetailUiState(loading = true)
            val anime = animeRepository.detail(malId).getOrElse { e ->
                _state.value = DetailUiState(loading = false, error = e.toUserMessage())
                return@launch
            }
            _state.value = DetailUiState(
                loading = false,
                anime = anime,
                episodeCount = baseEpisodeCount(anime),
                episodesLoading = needsEpisodeLookup(anime),
            )
            refineEpisodeCount(anime)
        }
    }

    private fun baseEpisodeCount(anime: Anime): Int =
        if (anime.isMovie) anime.episodes ?: 1 else anime.episodes ?: 0

    private fun needsEpisodeLookup(anime: Anime): Boolean =
        !anime.isMovie && (anime.episodes == null || anime.isAiring)

    /** Untuk anime yang masih tayang / jumlah episode belum diketahui: tanya Jikan episode yang sudah tayang. */
    private suspend fun refineEpisodeCount(anime: Anime) {
        if (!needsEpisodeLookup(anime)) return
        val aired = animeRepository.airedEpisodeCount(anime.malId).getOrDefault(0)
        val count = when {
            aired <= 0 -> baseEpisodeCount(anime)
            anime.isAiring -> aired
            else -> maxOf(aired, anime.episodes ?: 0)
        }
        _state.update { it.copy(episodeCount = count, episodesLoading = false) }
    }

    fun toggleWatchlist() {
        val anime = _state.value.anime ?: return
        viewModelScope.launch { library.toggleWatchlist(anime) }
    }

    /**
     * Subscribe / berhenti subscribe notifikasi episode baru.
     * Acuan episode = jumlah episode tayang saat ini (-1 bila masih dihitung; worker mencatatnya nanti).
     * [onSubscribed] dipanggil hanya jika sekarang dalam keadaan subscribe.
     */
    fun toggleSubscribe(onSubscribed: () -> Unit) {
        val current = _state.value
        val anime = current.anime ?: return
        val known = if (current.episodesLoading) -1 else current.episodeCount
        viewModelScope.launch {
            if (subscriptions.toggle(anime, known)) onSubscribed()
        }
    }

    /** Menandai episode sebagai "dibuka" dan memperbarui riwayat sebelum pemutar dibuka. */
    fun onEpisodeOpened(episode: Int) {
        val anime = _state.value.anime ?: return
        viewModelScope.launch { library.markEpisodeOpened(anime, episode) }
    }

    /** Mengembalikan pesan error jika URL tidak valid, atau null jika boleh diputar. */
    fun validateManualUrl(raw: String): String? = when (val result = streamProvider.resolveManualUrl(raw)) {
        is StreamResult.Success -> null
        is StreamResult.Failure -> result.message
    }

    fun rememberManualUrl(raw: String) {
        viewModelScope.launch { settings.setLastManualUrl(raw) }
    }

    fun saveStreamTemplate(raw: String) {
        viewModelScope.launch { settings.setStreamTemplate(raw) }
    }
}
