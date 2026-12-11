package com.kairoplay.app.ui.premium

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.billing.BillingUiState
import com.kairoplay.app.billing.PlayBilling
import com.kairoplay.app.billing.PremiumPlan
import com.kairoplay.app.data.wallet.PremiumRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Layar Premium: status masa berlaku dan pembelian paket lewat Google Play. */
class PremiumViewModel(
    private val billing: PlayBilling,
    premium: PremiumRepository,
) : ViewModel() {

    /** Waktu berakhir Premium (ms); 0 = belum Premium; Long.MAX_VALUE = tanpa batas waktu. */
    val premiumUntilMs: StateFlow<Long> = premium.premiumUntilMs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val billingState: StateFlow<BillingUiState> = billing.state

    fun connect() = billing.connect()

    fun buy(activity: Activity, plan: PremiumPlan) = billing.launch(activity, plan.id)

    fun clearMessage() = billing.clearMessage()
}
