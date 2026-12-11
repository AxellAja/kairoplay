package com.kairoplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * HazeState dari layar yang sedang tampil. Jika tersedia, GlassSurface(blur = true) akan mengaburkan
 * (backdrop blur) konten yang berada DI BAWAHNYA — inilah efek "frosted glass" yang sesungguhnya.
 */
val LocalHazeState = compositionLocalOf<HazeState?> { null }

/** Gaya blur kaca: gelap kebiruan, blur lembut, sedikit noise agar terasa seperti kaca bertekstur. */
val KairoHazeStyle = HazeStyle(
    backgroundColor = KairoColors.BgBottom,
    tint = HazeTint(KairoColors.BgBottom.copy(alpha = 0.32f)),
    blurRadius = 28.dp,
    noiseFactor = 0.04f,
    fallbackTint = HazeTint(KairoColors.BgBottom.copy(alpha = 0.82f)), // Android < 12 (tanpa RenderEffect)
)

/**
 * Permukaan kaca (Liquid Glass) berlapis:
 *  1. ambient glow/shadow di luar tepi (opsional, [shadowElevation]),
 *  2. backdrop blur dari konten di bawahnya (opsional, [blur] + [LocalHazeState]),
 *  3. isian translusen bergradasi,
 *  4. sheen cahaya lembut di bagian atas,
 *  5. specular border tipis: terang di sudut kiri-atas, memudar, lalu semburat [accent] di kanan-bawah.
 *
 * Gunakan blur = true HANYA untuk elemen yang melayang di atas konten (header, bottom bar, tombol overlay);
 * jangan untuk elemen yang berada di dalam area sumber blur itu sendiri.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    blur: Boolean = false,
    tint: Color = Color.White,
    tintAlpha: Float = 0.08f,
    fillBrush: Brush? = null,
    accent: Color = KairoColors.IceCyan,
    borderAlpha: Float = 0.45f,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val hazeState = LocalHazeState.current

    val fill = fillBrush ?: remember(tint, tintAlpha) {
        Brush.linearGradient(
            listOf(
                tint.copy(alpha = (tintAlpha * 1.7f).coerceAtMost(1f)),
                tint.copy(alpha = (tintAlpha * 0.55f).coerceAtMost(1f)),
            ),
        )
    }
    val edge = remember(accent, borderAlpha) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = borderAlpha),
                Color.White.copy(alpha = 0.05f),
                accent.copy(alpha = borderAlpha * 0.5f),
            ),
        )
    }

    Box(
        modifier = modifier
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        ambientColor = accent.copy(alpha = 0.55f),
                        spotColor = Color.Black,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .then(
                if (blur && hazeState != null) {
                    Modifier.hazeChild(state = hazeState, style = KairoHazeStyle)
                } else {
                    Modifier
                },
            )
            .background(fill)
            .drawBehind {
                // Sheen: cahaya lembut yang memudar dari tepi atas.
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.13f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.55f,
                    ),
                )
            }
            .border(width = 1.dp, brush = edge, shape = shape)
            .then(if (onClick != null) Modifier.kairoClickable(onClick = onClick) else Modifier),
        contentAlignment = contentAlignment,
        content = content,
    )
}
