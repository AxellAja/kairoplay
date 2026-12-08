package com.kairoplay.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color

private val KairoDarkColors = darkColorScheme(
    primary = KairoColors.IceCyan,
    onPrimary = KairoColors.OnCyan,
    primaryContainer = Color(0xFF0B3A52),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = KairoColors.IceCyanSoft,
    onSecondary = KairoColors.OnCyan,
    background = KairoColors.BgTop,
    onBackground = KairoColors.TextPrimary,
    surface = KairoColors.BgBottom,
    onSurface = KairoColors.TextPrimary,
    surfaceVariant = Color(0xFF161B26),
    onSurfaceVariant = KairoColors.TextSecondary,
    outline = Color(0x33FFFFFF),
    error = KairoColors.Danger,
)

@Composable
fun KairoPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KairoDarkColors,
        typography = KairoTypography,
    ) {
        // Tanpa Surface di akar, warna konten bawaan Text adalah hitam; paksa terang.
        CompositionLocalProvider(LocalContentColor provides KairoColors.TextPrimary) {
            content()
        }
    }
}
