package com.kairoplay.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.SignUpResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { LOGIN, REGISTER, FORGOT }

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val username: String = "",
    val busy: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val finished: Boolean = false,
)

/** Form masuk / daftar / lupa kata sandi. */
class AuthViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    /** False jika alamat server Supabase belum diisi (di Pengaturan atau saat build). */
    val configured: StateFlow<Boolean> = auth.configFlow
        .map { it.isConfigured }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setMode(mode: AuthMode) = _state.update { it.copy(mode = mode, error = null, info = null) }

    fun setEmail(value: String) = _state.update { it.copy(email = value, error = null) }

    fun setPassword(value: String) = _state.update { it.copy(password = value, error = null) }

    fun setUsername(value: String) = _state.update { it.copy(username = value, error = null) }

    fun submit() {
        val current = _state.value
        if (current.busy) return

        val email = current.email.trim()
        if (!email.contains('@') || email.length < 5) return fail("Masukkan email yang valid.")

        when (current.mode) {
            AuthMode.FORGOT -> launchBusy {
                auth.recover(email).fold(
                    onSuccess = {
                        _state.update {
                            it.copy(
                                busy = false,
                                mode = AuthMode.LOGIN,
                                info = "Tautan reset kata sandi dikirim ke $email (jika email terdaftar).",
                            )
                        }
                    },
                    onFailure = { e -> fail(e.message ?: "Gagal mengirim email.") },
                )
            }

            AuthMode.LOGIN -> {
                if (current.password.length < 6) return fail("Kata sandi minimal 6 karakter.")
                launchBusy {
                    auth.signIn(email, current.password).fold(
                        onSuccess = { _state.update { it.copy(busy = false, finished = true) } },
                        onFailure = { e -> fail(e.message ?: "Gagal masuk.") },
                    )
                }
            }

            AuthMode.REGISTER -> {
                val name = current.username.trim()
                if (name.length < 2) return fail("Nama pengguna minimal 2 karakter.")
                if (name.length > 24) return fail("Nama pengguna maksimal 24 karakter.")
                if (current.password.length < 6) return fail("Kata sandi minimal 6 karakter.")
                launchBusy {
                    auth.signUp(email, current.password, name).fold(
                        onSuccess = { result ->
                            when (result) {
                                SignUpResult.SIGNED_IN -> _state.update { it.copy(busy = false, finished = true) }
                                SignUpResult.CONFIRM_EMAIL -> _state.update {
                                    it.copy(
                                        busy = false,
                                        mode = AuthMode.LOGIN,
                                        password = "",
                                        info = "Akun dibuat. Cek email Anda untuk konfirmasi, lalu masuk.",
                                    )
                                }
                            }
                        },
                        onFailure = { e -> fail(e.message ?: "Gagal mendaftar.") },
                    )
                }
            }
        }
    }

    private fun fail(message: String) {
        _state.update { it.copy(busy = false, error = message) }
    }

    private fun launchBusy(block: suspend () -> Unit) {
        _state.update { it.copy(busy = true, error = null, info = null) }
        viewModelScope.launch { block() }
    }
}
