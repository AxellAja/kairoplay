package com.kairoplay.app

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.kairoplay.app.notify.EpisodeNotifier
import com.kairoplay.app.ui.navigation.KairoNavHost
import com.kairoplay.app.ui.player.PipState
import com.kairoplay.app.ui.theme.KairoPlayTheme
import com.kairoplay.app.ui.theme.LocalAnimationsEnabled

class MainActivity : ComponentActivity() {

    /** Id anime yang harus dibuka (dari notifikasi episode baru); null = tidak ada. */
    private val pendingMalId = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Tema aplikasi gelap penuh: ikon bar sistem harus terang, bar transparan (edge-to-edge).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Hilangkan scrim kontras otomatis agar bottom bar kaca terlihat menyatu dengan latar.
            window.isNavigationBarContrastEnforced = false
        }

        // Hanya pada peluncuran baru (bukan saat Activity dibuat ulang) agar detail tidak terbuka dua kali.
        if (savedInstanceState == null) pendingMalId.value = openMalIdFrom(intent)

        val settings = (application as KairoPlayApp).container.settings
        setContent {
            val animations by settings.animationsEnabled.collectAsState(initial = true)
            KairoPlayTheme {
                CompositionLocalProvider(LocalAnimationsEnabled provides animations) {
                    KairoNavHost(
                        openMalId = pendingMalId.value,
                        onOpenHandled = { pendingMalId.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingMalId.value = openMalIdFrom(intent)
    }

    /** Tombol Home saat video berjalan -> masuk Picture-in-Picture alih-alih menghentikan video. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (PipState.canEnter && !isInPictureInPictureMode) {
            PipState.enter(this)
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        PipState.isInPip.value = isInPictureInPictureMode
    }

    private fun openMalIdFrom(intent: Intent?): Int? =
        intent?.getIntExtra(EpisodeNotifier.EXTRA_OPEN_MAL_ID, 0)?.takeIf { it > 0 }
}
