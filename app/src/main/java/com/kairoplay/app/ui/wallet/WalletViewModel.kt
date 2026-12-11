package com.kairoplay.app.ui.wallet

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.ads.RewardedAdManager
import com.kairoplay.app.data.wallet.DailyReward
import com.kairoplay.app.data.wallet.PremiumRepository
import com.kairoplay.app.data.wallet.WalletRepository
import com.kairoplay.app.data.wallet.WalletState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WalletUiState(
    val wallet: WalletState = WalletState(),
    val canClaim: Boolean = false,
    val isPremium: Boolean = false,
    val adReady: Boolean = false,
)

class WalletViewModel(
    private val wallet: WalletRepository,
    private val premium: PremiumRepository,
    private val ads: RewardedAdManager,
) : ViewModel() {

    /** Detak tiap 30 detik agar status "bisa klaim" ikut berubah saat tengah malam terlewati. */
    private val ticker = flow {
        while (true) {
            emit(Unit)
            delay(30_000L)
        }
    }

    val ui: StateFlow<WalletUiState> = combine(
        wallet.state,
        premium.isPremium,
        ads.ready,
        ticker,
    ) { state, isPremium, adReady, _ ->
        WalletUiState(
            wallet = state,
            canClaim = state.canClaim(),
            isPremium = isPremium,
            adReady = adReady,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WalletUiState())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    /** Menyiapkan iklan reward (dilewati untuk Premium). Dipanggil saat layar Dompet dibuka. */
    fun prepareAds() {
        viewModelScope.launch {
            if (!premium.isPremiumNow()) ads.prepare()
        }
    }

    /** Mengklaim kotak harian; hasilnya dikirim lewat [onResult] (null = sudah diklaim hari ini). */
    fun claimDaily(onResult: (DailyReward?) -> Unit) {
        viewModelScope.launch {
            val reward = wallet.claimDaily()
            if (reward == null) _message.value = "Kotak hari ini sudah diklaim. Kembali besok!"
            onResult(reward)
        }
    }

    fun buyKeys(count: Int) {
        viewModelScope.launch {
            _message.value = if (wallet.buyKeys(count)) "Berhasil menukar diamond jadi $count key." else "Diamond tidak cukup."
        }
    }

    fun watchAd(activity: Activity) {
        ads.show(
            activity = activity,
            onRewarded = {
                viewModelScope.launch {
                    wallet.addKeys(1)
                    _message.value = "Terima kasih! +1 key ditambahkan."
                }
            },
            onFailure = { _message.value = it },
        )
    }
}
