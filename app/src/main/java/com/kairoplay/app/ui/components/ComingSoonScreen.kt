package com.kairoplay.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

/**
 * Placeholder sederhana untuk fitur yang masih dalam pengerjaan. Dipakai sementara pada rute
 * baru sebelum layar aslinya selesai dibangun, supaya navigasi tetap bekerja (tidak crash) dan
 * jujur ke pengguna, bukan tombol yang diam saja saat ditekan.
 */
@Composable
fun ComingSoonScreen(
    title: String,
    onBack: () -> Unit,
    message: String = "Fitur ini sedang disiapkan dan akan segera hadir di update berikutnya.",
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = title, onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GlassSurface(
                        modifier = Modifier.size(84.dp),
                        shape = CircleShape,
                        tint = KairoColors.IceCyan,
                        tintAlpha = 0.16f,
                        borderAlpha = 0.7f,
                        shadowElevation = 10.dp,
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KairoIcons.Star,
                            contentDescription = null,
                            tint = KairoColors.IceCyanSoft,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 20.dp, start = 32.dp, end = 32.dp),
                    )
                }
            }
        }
    }
}
