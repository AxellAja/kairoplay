package com.kairoplay.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.CheckinResult
import com.kairoplay.app.data.social.Clan
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.SocialRepository
import com.kairoplay.app.data.social.UserCosmetic
import com.kairoplay.app.data.wallet.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val configured: Boolean = true,
    val loggedIn: Boolean = false,
    val email: String = "",
    val me: Profile? = null,
    val comments: Int = 0,
    val clan: Clan? = null,
    val diamonds: Int = 0,
    val ownedCosmetics: List<UserCosmetic> = emptyList(),
    val renaming: Boolean = false,
    val renameError: String? = null,
    val renamed: Boolean = false,
    val bioSaving: Boolean = false,
    val bioError: String? = null,
    val bioSaved: Boolean = false,
    val deleting: Boolean = false,
    val deleteError: String? = null,
    val checkinClaiming: Boolean = false,
    val checkinResult: CheckinResult? = null,
    val checkinError: String? = null,
)

/** Bagian akun pada layar Profil: data akun server, ganti nama, dan keluar. */
class AccountViewModel(
    private val auth: AuthRepository,
    private val social: SocialRepository,
    private val wallet: WalletRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.configFlow.collect { cfg -> _state.update { it.copy(configured = cfg.isConfigured) } }
        }
        viewModelScope.launch {
            auth.profile.collect { p -> _state.update { it.copy(me = p) } }
        }
        viewModelScope.launch {
            wallet.state.collect { w -> _state.update { it.copy(diamonds = w.diamonds) } }
        }
        viewModelScope.launch {
            auth.session.map { it?.userId to it?.email }.distinctUntilChanged().collect { (userId, email) ->
                _state.update { it.copy(loggedIn = userId != null, email = email.orEmpty()) }
                if (userId != null) {
                    auth.refreshProfile()
                    val count = social.commentCount(userId)
                    val clan = social.myMembership(userId).getOrNull()?.clans
                    val cosmetics = social.myCosmetics(userId).getOrNull().orEmpty()
                    _state.update { it.copy(comments = count, clan = clan, ownedCosmetics = cosmetics) }
                } else {
                    _state.update { it.copy(comments = 0, clan = null, ownedCosmetics = emptyList()) }
                }
            }
        }
    }

    fun rename(name: String) {
        val clean = name.trim()
        if (clean.length !in 2..24) {
            _state.update { it.copy(renameError = "Nama pengguna 2–24 karakter.") }
            return
        }
        _state.update { it.copy(renaming = true, renameError = null) }
        viewModelScope.launch {
            auth.updateUsername(clean).fold(
                onSuccess = { _state.update { it.copy(renaming = false, renamed = true) } },
                onFailure = { e -> _state.update { it.copy(renaming = false, renameError = e.message ?: "Gagal menyimpan nama.") } },
            )
        }
    }

    fun consumeRenamed() = _state.update { it.copy(renamed = false, renameError = null) }

    /** Simpan bio profil (dipakai dari layar Edit Profil); server memotong ke 160 karakter. */
    fun updateBio(bio: String) {
        _state.update { it.copy(bioSaving = true, bioError = null) }
        viewModelScope.launch {
            auth.updateBio(bio.trim()).fold(
                onSuccess = { _state.update { it.copy(bioSaving = false, bioSaved = true) } },
                onFailure = { e -> _state.update { it.copy(bioSaving = false, bioError = e.message ?: "Gagal menyimpan bio.") } },
            )
        }
    }

    fun consumeBioSaved() = _state.update { it.copy(bioSaved = false, bioError = null) }

    /** Klaim cek-in harian: +200 XP selalu, plus bonus koin tiap hari ke-7 beruntun (lihat backend). */
    fun claimCheckin() {
        if (_state.value.checkinClaiming) return
        _state.update { it.copy(checkinClaiming = true, checkinError = null) }
        viewModelScope.launch {
            social.claimCheckin().fold(
                onSuccess = { result ->
                    _state.update { it.copy(checkinClaiming = false, checkinResult = result) }
                    auth.refreshProfile()
                },
                onFailure = { e ->
                    _state.update { it.copy(checkinClaiming = false, checkinError = e.message ?: "Gagal cek-in.") }
                },
            )
        }
    }

    fun consumeCheckinResult() = _state.update { it.copy(checkinResult = null) }

    fun clearCheckinError() = _state.update { it.copy(checkinError = null) }

    /** Menghapus akun di server (wajib tersedia di aplikasi untuk Google Play). */
    fun deleteAccount(onDone: () -> Unit) {
        if (_state.value.deleting) return
        _state.update { it.copy(deleting = true, deleteError = null) }
        viewModelScope.launch {
            auth.deleteAccount().fold(
                onSuccess = {
                    _state.update { it.copy(deleting = false) }
                    onDone()
                },
                onFailure = { e -> _state.update { it.copy(deleting = false, deleteError = e.message ?: "Gagal menghapus akun.") } },
            )
        }
    }

    fun clearDeleteError() {
        _state.update { it.copy(deleteError = null) }
    }

    fun signOut() {
        viewModelScope.launch { auth.signOut() }
    }
}
