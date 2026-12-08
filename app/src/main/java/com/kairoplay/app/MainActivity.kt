package com.kairoplay.app

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kairoplay.app.ui.navigation.KairoNavHost
import com.kairoplay.app.ui.theme.KairoPlayTheme

class MainActivity : ComponentActivity() {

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

        setContent {
            KairoPlayTheme {
                KairoNavHost()
            }
        }
    }
}
