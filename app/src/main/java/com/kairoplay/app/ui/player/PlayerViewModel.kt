package com.kairoplay.app.ui.player

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.ads.RewardedAdManager
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.repository.LibraryRepository
import com.kairoplay.app.data.stream.ResolvedStream
import com.kairoplay.app.data.stream.StreamProvider
import com.kairoplay.app.data.stream.StreamResult
import com.kairoplay.app.data.wallet.PremiumRepository
import com.kairoplay.app.data.wallet.UnlockResult
import com.kairoplay.app.data.wallet.WalletRepository
import com.kairoplay.app.data.wallet.WalletState
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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

    /** Episode belum dibuka: butuh 1 key (atau Premium). */
    data class Locked(val episode: Int) : PlayerUiState
}

class PlayerViewModel(
    handle: SavedStateHandle,
    private val streamProvider: StreamProvider,
    private val library: LibraryRepository,
    private val settings: SettingsStore,
    private val wallet: WalletRepository,
    private val premium: PremiumRepository,
    private val ads: RewardedAdManager,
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

    val isPremium: StateFlow<Boolean> = premium.isPremium
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /**
     * Batas tinggi video (piksel); 0 = otomatis. Akun gratis dibatasi [FREE_MAX_HEIGHT] (720p),
     * Premium boleh sampai 1080p atau lebih sesuai pilihannya.
     */
    val maxVideoHeight: StateFlow<Int> = combine(settings.maxVideoHeight, premium.isPremium) { chosen, isPrem ->
        when {
            isPrem -> chosen
            chosen == 0 || chosen > FREE_MAX_HEIGHT -> FREE_MAX_HEIGHT
            else -> chosen
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FREE_MAX_HEIGHT)

    /** Saldo untuk gerbang key. */
    val walletState: StateFlow<WalletState> = wallet.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, WalletState())

    val adReady: StateFlow<Boolean> = ads.ready

    private val _gateMessage = MutableStateFlow<String?>(null)
    val gateMessage: StateFlow<String?> = _gateMessage.asStateFlow()

    fun clearGateMessage() {
        _gateMessage.value = null
    }

    private var loadJob: Job? = null
    private var loadCounter = 0

    init {
        load()
    }

    /** Menyelesaikan stream (manual atau lewat StreamProvider) lalu mengumumkannya ke pemutar. */
    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val episodeNumber = _episode.value

            // Gerbang key: Premium atau episode yang sudah dibuka boleh langsung diputar.
            if (!premium.isPremiumNow() && !wallet.isUnlocked(malId, episodeNumber)) {
                _state.value = PlayerUiState.Locked(episodeNumber)
                ads.prepare()
                return@launch
            }

            _state.value = PlayerUiState.Loading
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

    /** Membuka episode ini dengan 1 key yang sudah dimiliki. */
    fun unlockWithKey() {
        viewModelScope.launch { unlockCurrent() }
    }

    /** Menukar 75 diamond menjadi 1 key lalu langsung membuka episode. */
    fun buyKeyAndUnlock() {
        viewModelScope.launch {
            if (!wallet.buyKeys(1)) {
                _gateMessage.value = "Diamond tidak cukup."
                return@launch
            }
            unlockCurrent()
        }
    }

    /** Menonton iklan reward: +1 key lalu episode langsung terbuka. */
    fun watchAdAndUnlock(activity: Activity) {
        ads.show(
            activity = activity,
            onRewarded = {
                viewModelScope.launch {
                    wallet.addKeys(1)
                    unlockCurrent()
                }
            },
            onFailure = { message -> _gateMessage.value = message },
        )
    }

    private suspend fun unlockCurrent() {
        when (wallet.unlockWithKey(malId, _episode.value)) {
            UnlockResult.UNLOCKED, UnlockResult.ALREADY_UNLOCKED -> load()
            UnlockResult.NOT_ENOUGH_KEYS -> _gateMessage.value = "Key tidak cukup."
        }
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
        /** Batas kualitas akun gratis. */
        const val FREE_MAX_HEIGHT = 720
        const val RESUME_THRESHOLD_MS = 5_000L
        const val RESUME_REWIND_MS = 2_000L
    }
}
