package com.kairoplay.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.Clan
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.SocialRepository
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
    val renaming: Boolean = false,
    val renameError: String? = null,
    val renamed: Boolean = false,
    val deleting: Boolean = false,
    val deleteError: String? = null,
)

/** Bagian akun pada layar Profil: data akun server, ganti nama, dan keluar. */
class AccountViewModel(
    private val auth: AuthRepository,
    private val social: SocialRepository,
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
            auth.session.map { it?.userId to it?.email }.distinctUntilChanged().collect { (userId, email) ->
                _state.update { it.copy(loggedIn = userId != null, email = email.orEmpty()) }
                if (userId != null) {
                    auth.refreshProfile()
                    val count = social.commentCount(userId)
                    val clan = social.myMembership(userId).getOrNull()?.clans
                    _state.update { it.copy(comments = count, clan = clan) }
                } else {
                    _state.update { it.copy(comments = 0, clan = null) }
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
