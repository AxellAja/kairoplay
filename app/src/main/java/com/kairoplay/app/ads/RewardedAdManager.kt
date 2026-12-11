package com.kairoplay.app.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.kairoplay.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Iklan reward AdMob: dimuat lebih dulu, ditampilkan atas permintaan pengguna, dan hadiah (+1 key)
 * hanya diberikan bila pengguna menonton sampai selesai. Dipakai secara malas (baru dimulai saat
 * layar yang membutuhkannya dibuka) dan tidak pernah membuat aplikasi crash bila SDK iklan gagal.
 */
class RewardedAdManager(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext

    private var rewardedAd: RewardedAd? = null
    private var loading = false
    private var initialized = false

    private val _ready = MutableStateFlow(false)

    /** True bila satu iklan sudah dimuat dan siap ditampilkan. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    /** Menyiapkan SDK dan memuat iklan pertama. Aman dipanggil berulang kali. */
    fun prepare() {
        if (initialized) {
            scope.launch(Dispatchers.Main) { load() }
            return
        }
        initialized = true
        scope.launch(Dispatchers.Default) {
            try {
                MobileAds.initialize(appContext) { }
            } catch (t: Throwable) {
                Log.w(TAG, "Inisialisasi iklan gagal", t)
                initialized = false
                return@launch
            }
            withContext(Dispatchers.Main) { load() }
        }
    }

    private fun load() {
        if (loading || rewardedAd != null) return
        loading = true
        try {
            RewardedAd.load(
                appContext,
                BuildConfig.ADMOB_REWARDED_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        loading = false
                        _ready.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(TAG, "Iklan gagal dimuat: ${error.message}")
                        rewardedAd = null
                        loading = false
                        _ready.value = false
                    }
                },
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Memuat iklan gagal", t)
            loading = false
            _ready.value = false
        }
    }

    /**
     * Menampilkan iklan. [onRewarded] dipanggil sekali bila pengguna berhak atas hadiah;
     * [onFailure] membawa pesan untuk pengguna bila iklan tidak bisa ditampilkan.
     */
    fun show(activity: Activity, onRewarded: () -> Unit, onFailure: (String) -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            prepare()
            onFailure("Iklan belum siap. Coba lagi beberapa detik lagi.")
            return
        }
        var rewarded = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _ready.value = false
                load()
                if (!rewarded) onFailure("Tonton iklan sampai selesai untuk mendapat hadiah.")
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "Iklan gagal tampil: ${error.message}")
                rewardedAd = null
                _ready.value = false
                load()
                onFailure("Iklan gagal ditampilkan. Coba lagi.")
            }
        }
        try {
            ad.show(activity) {
                if (!rewarded) {
                    rewarded = true
                    onRewarded()
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Menampilkan iklan gagal", t)
            rewardedAd = null
            _ready.value = false
            onFailure("Iklan gagal ditampilkan. Coba lagi.")
        }
    }

    private companion object {
        const val TAG = "RewardedAdManager"
    }
}
