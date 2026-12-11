package com.kairoplay.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.social.BlockedUser
import com.kairoplay.app.data.social.BlockedUsersStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pengaturan pemutar dan sumber video (disimpan di DataStore). */
class SettingsViewModel(
    private val settings: SettingsStore,
    private val blocked: BlockedUsersStore,
) : ViewModel() {

    val blockedUsers: StateFlow<List<BlockedUser>> = blocked.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun unblock(userId: String) {
        viewModelScope.launch { blocked.unblock(userId) }
    }

    val streamTemplate: StateFlow<String?> = settings.streamTemplate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val autoPlayNext: StateFlow<Boolean> = settings.autoPlayNext
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val animationsEnabled: StateFlow<Boolean> = settings.animationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val maxVideoHeight: StateFlow<Int> = settings.maxVideoHeight
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val supabaseUrl: StateFlow<String?> = settings.supabaseUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val supabaseKey: StateFlow<String?> = settings.supabaseKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Menyimpan alamat server akun. Jika berubah, sesi masuk lama dihapus (sesi milik server lain tidak berlaku). */
    fun saveSupabase(url: String, key: String) {
        viewModelScope.launch {
            val cleanUrl = url.trim().trimEnd('/')
            val cleanKey = key.trim()
            val changed = settings.supabaseUrl.first() != cleanUrl || settings.supabaseKey.first() != cleanKey
            settings.setSupabase(cleanUrl, cleanKey)
            if (changed) settings.setSession(null)
        }
    }

    fun saveTemplate(value: String) {
        viewModelScope.launch { settings.setStreamTemplate(value) }
    }

    fun setAutoPlayNext(value: Boolean) {
        viewModelScope.launch { settings.setAutoPlayNext(value) }
    }

    fun setAnimationsEnabled(value: Boolean) {
        viewModelScope.launch { settings.setAnimationsEnabled(value) }
    }

    fun setMaxVideoHeight(value: Int) {
        viewModelScope.launch { settings.setMaxVideoHeight(value) }
    }
}
