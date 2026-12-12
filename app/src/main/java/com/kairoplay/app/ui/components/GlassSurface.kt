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
import androidx.compose.ui.geometry.Offset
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
    tint = HazeTint(KairoColors.IceCyanDeep.copy(alpha = 0.16f)),
    blurRadius = 28.dp,
    noiseFactor = 0.04f,
    fallbackTint = HazeTint(KairoColors.BgBottom.copy(alpha = 0.84f)), // Android < 12 (tanpa RenderEffect)
)

/**
 * Permukaan kaca (Liquid Glass v2) berlapis — versi "premium" dengan lebih banyak lapisan kedalaman
 * daripada kaca datar biasa:
 *  1. ambient glow/shadow di luar tepi (opsional, [shadowElevation]),
 *  2. backdrop blur dari konten di bawahnya (opsional, [blur] + [LocalHazeState]), tint light blue tipis,
 *  3. isian translusen bergradasi (diagonal, bukan sekadar atas-bawah, agar terasa seperti kaca melengkung),
 *  4. highlight specular: blob cahaya lembut di pojok kiri-atas (seolah kaca menangkap cahaya dari satu arah),
 *  5. sheen horizontal tipis di tepi atas,
 *  6. inner shadow tipis di tepi bawah (penahan, memberi kedalaman supaya tidak terlihat "menempel datar"),
 *  7. specular border 4-stop: terang tajam di kiri-atas, memudar, lalu semburat [accent] di kanan-bawah.
 *
 * Gunakan blur = true HANYA untuk elemen yang melayang di atas konten (header, bottom bar, tombol overlay);
 * jangan untuk elemen yang berada di dalam area sumber blur itu sendiri.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    blur: Boolean = false,
    tint: Color = KairoColors.GlassTint,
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
                tint.copy(alpha = (tintAlpha * 1.8f).coerceAtMost(1f)),
                tint.copy(alpha = (tintAlpha * 0.9f).coerceAtMost(1f)),
                tint.copy(alpha = (tintAlpha * 0.45f).coerceAtMost(1f)),
            ),
        )
    }
    val edge = remember(accent, borderAlpha) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (borderAlpha * 1.15f).coerceAtMost(1f)),
                Color.White.copy(alpha = borderAlpha * 0.35f),
                Color.White.copy(alpha = 0.04f),
                accent.copy(alpha = borderAlpha * 0.55f),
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
                // Highlight specular: blob cahaya lembut di pojok kiri-atas, seolah kaca menangkap cahaya.
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f,
                    ),
                )
                // Sheen: cahaya lembut yang memudar dari tepi atas.
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.5f,
                    ),
                )
                // Inner shadow tipis di tepi bawah: penahan agar kaca terasa punya kedalaman, bukan datar.
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, KairoColors.Scrim.copy(alpha = 0.16f)),
                        startY = size.height * 0.72f,
                        endY = size.height,
                    ),
                )
            }
            .border(width = 1.dp, brush = edge, shape = shape)
            .then(if (onClick != null) Modifier.kairoClickable(onClick = onClick) else Modifier),
        contentAlignment = contentAlignment,
        content = content,
    )
}
