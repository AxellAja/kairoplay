package com.kairoplay.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.SettingsStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pengaturan pemutar dan sumber video (disimpan di DataStore). */
class SettingsViewModel(private val settings: SettingsStore) : ViewModel() {

    val streamTemplate: StateFlow<String?> = settings.streamTemplate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val autoPlayNext: StateFlow<Boolean> = settings.autoPlayNext
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val maxVideoHeight: StateFlow<Int> = settings.maxVideoHeight
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun saveTemplate(value: String) {
        viewModelScope.launch { settings.setStreamTemplate(value) }
    }

    fun setAutoPlayNext(value: Boolean) {
        viewModelScope.launch { settings.setAutoPlayNext(value) }
    }

    fun setMaxVideoHeight(value: Int) {
        viewModelScope.launch { settings.setMaxVideoHeight(value) }
    }
}
