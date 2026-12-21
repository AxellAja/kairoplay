package com.kairoplay.app.ui.minigame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.wallet.WalletRepository
import com.kairoplay.app.data.wallet.WalletRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MinigameUiState(
    val chips: Int = WalletRules.STARTER_CHIPS,
    val bonusMessage: String? = null,
)

/**
 * Hub Minigame: saldo chip lokal (bukan uang asli, tidak terhubung pembelian apa pun) dan
 * klaim bonus gratis berkala, agar pengguna tidak pernah benar-benar kehabisan chip untuk main.
 */
class MinigameViewModel(
    private val wallet: WalletRepository,
) : ViewModel() {

    private val bonusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MinigameUiState> = combine(wallet.state, bonusMessage) { state, message ->
        MinigameUiState(chips = state.chips, bonusMessage = message)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MinigameUiState())

    /** Coba klaim bonus chip gratis; hasil (berhasil atau masih dalam jeda) ditampilkan sebagai pesan singkat. */
    fun claimBonus() {
        viewModelScope.launch {
            val granted = wallet.claimChipBonus()
            bonusMessage.value = if (granted != null) {
                "+$granted chip gratis!"
            } else {
                val remaining = wallet.current().chipBonusCooldownMs()
                "Tunggu ${formatCooldown(remaining)} lagi untuk klaim bonus."
            }
        }
    }

    fun consumeBonusMessage() {
        bonusMessage.value = null
    }

    private fun formatCooldown(ms: Long): String {
        val totalMinutes = (ms / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}j ${minutes}m"
            hours > 0 -> "${hours}j"
            else -> "${minutes}m"
        }
    }
}
