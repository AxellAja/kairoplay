package com.kairoplay.app.ui.premium

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AppInfo
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.ChatMessage
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.SocialRepository
import com.kairoplay.app.data.social.UserCosmetic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SocialInfoState(
    val configured: Boolean = false,
    val loggedIn: Boolean = false,
    val me: Profile? = null,
    val ownedCosmetics: List<UserCosmetic> = emptyList(),
    val info: AppInfo = AppInfo(),
    val infoLoaded: Boolean = false,
    val infoError: String? = null,
    val latestMessage: ChatMessage? = null,
)

/**
 * Informasi sosial ringan yang dipakai Beranda (strip Premium & chat Global), layar Premium, dan layar Donasi:
 * status akun, teks/tautan dari tabel app_config, dan pesan global terbaru.
 */
class SocialInfoViewModel(
    private val auth: AuthRepository,
    private val social: SocialRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SocialInfoState())
    val state: StateFlow<SocialInfoState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.configFlow.collect { cfg ->
                _state.update { it.copy(configured = cfg.isConfigured) }
                if (cfg.isConfigured) loadInfo()
            }
        }
        viewModelScope.launch {
            auth.session.collect { s -> _state.update { it.copy(loggedIn = s != null) } }
        }
        viewModelScope.launch {
            auth.profile.collect { p -> _state.update { it.copy(me = p) } }
        }
        // Dipakai Beranda untuk menampilkan banner yang dipasang (hasil gacha) di kartu profil atas.
        viewModelScope.launch {
            auth.session.map { it?.userId }.distinctUntilChanged().collect { userId ->
                val cosmetics = if (userId != null) social.myCosmetics(userId).getOrNull().orEmpty() else emptyList()
                _state.update { it.copy(ownedCosmetics = cosmetics) }
            }
        }
    }

    fun loadInfo() {
        viewModelScope.launch {
            social.appInfo().fold(
                onSuccess = { info -> _state.update { it.copy(info = info, infoLoaded = true, infoError = null) } },
                onFailure = { e -> _state.update { it.copy(infoError = e.message) } },
            )
        }
    }

    /** Dipanggil berkala oleh Beranda untuk strip "Global". */
    suspend fun refreshLatest() {
        if (!auth.isConfigured()) return
        val latest = social.latestMessage("global")
        _state.update { it.copy(latestMessage = latest ?: it.latestMessage) }
    }

    /** Muat ulang profil (mis. setelah admin mengaktifkan Premium). */
    fun refreshProfile() {
        viewModelScope.launch { auth.refreshProfile() }
    }
}
