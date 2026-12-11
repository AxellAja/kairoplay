package com.kairoplay.app.billing

import android.app.Activity
import android.content.Context
import android.os.Build
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.kairoplay.app.data.wallet.WalletRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Satu paket Premium (pembelian satu kali, bukan langganan). [id] = ID produk di Google Play Console. */
data class PremiumPlan(
    val id: String,
    val label: String,
    val days: Int,
    val fallbackPrice: String,
    val savePercent: Int,
    val bonusDiamonds: Int,
    val best: Boolean = false,
)

object PremiumPlans {
    /**
     * Harga acuan (dipakai bila Google Play belum menyediakan harga). Harga sebenarnya diatur di Play Console;
     * aplikasi menampilkan harga dari Google Play bila tersedia.
     * Buat 4 produk "Produk dalam aplikasi" (sekali beli, dapat dibeli berulang) dengan ID di bawah.
     */
    val all = listOf(
        PremiumPlan("premium_1m", "1 Bulan", 30, "Rp12.000", 0, 750),
        PremiumPlan("premium_3m", "3 Bulan", 90, "Rp30.000", 17, 2250),
        PremiumPlan("premium_6m", "6 Bulan", 180, "Rp55.000", 24, 4500, best = true),
        PremiumPlan("premium_12m", "12 Bulan", 360, "Rp99.000", 31, 9000),
    )

    fun byId(id: String): PremiumPlan? = all.firstOrNull { it.id == id }
}

data class BillingUiState(
    /** Layanan Google Play Billing terhubung dan siap dipakai. */
    val available: Boolean = false,
    val connecting: Boolean = false,
    /** ID produk -> harga terformat dari Google Play (mis. "Rp55.000"). */
    val prices: Map<String, String> = emptyMap(),
    val busy: Boolean = false,
    val message: String? = null,
)

/** True bila aplikasi dipasang dari Google Play (bukan APK yang dipasang manual). */
fun isInstalledFromPlay(context: Context): Boolean = try {
    val pm = context.packageManager
    val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        pm.getInstallSourceInfo(context.packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION")
        pm.getInstallerPackageName(context.packageName)
    }
    installer == "com.android.vending"
} catch (e: Exception) {
    false
}

/**
 * Pembelian Premium lewat Google Play Billing. Produk dibeli sekali, hasilnya langsung diberikan
 * (tepat satu kali per pesanan) lalu dikonsumsi agar bisa dibeli lagi saat masa Premium habis.
 *
 * Catatan: Premium hasil pembelian tersimpan di perangkat ini. Untuk memindahkannya antar-perangkat atau
 * mencegah kecurangan, verifikasi pembelian di server (lihat README, bagian Google Play).
 */
class PlayBilling(
    context: Context,
    private val wallet: WalletRepository,
    private val scope: CoroutineScope,
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val details = mutableMapOf<String, ProductDetails>()

    private val client: BillingClient by lazy {
        BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    /** Menghubungkan ke Google Play (aman dipanggil berulang). */
    fun connect() {
        try {
            if (client.isReady) {
                _state.update { it.copy(available = true) }
                queryDetails()
                restore()
                return
            }
            if (_state.value.connecting) return
            _state.update { it.copy(connecting = true) }
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    val ok = result.responseCode == BillingClient.BillingResponseCode.OK
                    _state.update { it.copy(connecting = false, available = ok) }
                    if (ok) {
                        queryDetails()
                        restore()
                    } else {
                        Log.w(TAG, "Billing tidak tersedia: ${result.debugMessage}")
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.update { it.copy(connecting = false, available = false) }
                }
            })
        } catch (t: Throwable) {
            Log.w(TAG, "Menghubungkan Billing gagal", t)
            _state.update { it.copy(connecting = false, available = false) }
        }
    }

    private fun queryDetails() {
        val products = PremiumPlans.all.map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it.id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        client.queryProductDetailsAsync(params) { result, list ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            val prices = mutableMapOf<String, String>()
            list.forEach { d ->
                details[d.productId] = d
                d.oneTimePurchaseOfferDetails?.formattedPrice?.let { prices[d.productId] = it }
            }
            _state.update { it.copy(prices = prices) }
        }
    }

    /** Memproses pembelian yang belum selesai (mis. aplikasi tertutup sebelum hadiah diberikan). */
    private fun restore() {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handle(it) }
            }
        }
    }

    fun launch(activity: Activity, productId: String) {
        val product = details[productId]
        if (!client.isReady || product == null) {
            _state.update { it.copy(message = "Produk belum tersedia di Google Play. Coba lagi sebentar.") }
            connect()
            return
        }
        val flow = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).build()),
            )
            .build()
        _state.update { it.copy(busy = true, message = null) }
        val result = client.launchBillingFlow(activity, flow)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update { it.copy(busy = false, message = "Tidak bisa membuka pembayaran Google Play.") }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        _state.update { it.copy(busy = false) }
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases?.forEach { handle(it) }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> restore()
            else -> _state.update { it.copy(message = "Pembelian gagal (${result.responseCode}). Coba lagi.") }
        }
    }

    private fun handle(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                val plan = purchase.products.firstNotNullOfOrNull { PremiumPlans.byId(it) } ?: return
                val orderKey = purchase.orderId ?: purchase.purchaseToken
                scope.launch {
                    val granted = wallet.grantPurchase(orderKey, plan.days, plan.bonusDiamonds)
                    consume(purchase.purchaseToken)
                    if (granted) {
                        _state.update {
                            it.copy(message = "Premium ${plan.label} aktif! Bonus ${plan.bonusDiamonds} diamond ditambahkan.")
                        }
                    }
                }
            }

            Purchase.PurchaseState.PENDING ->
                _state.update { it.copy(message = "Pembayaran menunggu konfirmasi. Premium aktif otomatis setelah berhasil.") }

            else -> Unit
        }
    }

    private fun consume(token: String) {
        val params = ConsumeParams.newBuilder().setPurchaseToken(token).build()
        client.consumeAsync(params) { result, _ ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "Konsumsi pembelian gagal: ${result.debugMessage}")
            }
        }
    }

    private companion object {
        const val TAG = "PlayBilling"
    }
}
