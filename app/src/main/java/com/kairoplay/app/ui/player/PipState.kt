package com.kairoplay.app.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.util.Rational
import androidx.compose.runtime.mutableStateOf

/**
 * Jembatan antara MainActivity (yang menerima onUserLeaveHint / perubahan mode PiP) dan PlayerScreen.
 * Picture-in-Picture hanya dipakai saat layar pemutar terbuka dan video sedang berjalan.
 */
object PipState {

    /** True saat jendela aplikasi sedang berupa PiP; dibaca PlayerScreen untuk menyembunyikan kontrol. */
    val isInPip = mutableStateOf(false)

    /** Diisi PlayerScreen: true jika masuk PiP masuk akal (pemutar terbuka dan video berjalan tanpa error). */
    @Volatile
    var canEnter: Boolean = false

    /** Masuk ke mode PiP rasio 16:9. Mengembalikan false jika perangkat/Activity menolak. */
    fun enter(activity: Activity?): Boolean {
        if (activity == null) return false
        return try {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            activity.enterPictureInPictureMode(params)
        } catch (e: IllegalStateException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }
}
