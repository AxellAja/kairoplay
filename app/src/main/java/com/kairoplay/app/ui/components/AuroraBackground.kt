package com.kairoplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.withFrameNanos
import com.kairoplay.app.ui.theme.KairoColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Latar gelap bergradasi (#090B10 -> #0E1118) dengan "cahaya aurora" lembut yang bergerak pelan.
 * Cahaya inilah yang dibiaskan/di-blur oleh permukaan kaca sehingga tampak berdimensi.
 * Animasi dibatasi ±15 fps agar hemat baterai (gerakannya sangat lambat sehingga tetap halus).
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (now - last > FRAME_INTERVAL_NANOS) {
                    phase = now / 1_000_000_000f
                    last = now
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KairoColors.BgTop, KairoColors.BgBottom)))
            .drawBehind {
                val w = size.width
                val h = size.height
                val t = phase

                // Cahaya ice cyan di kanan atas
                val c1 = Offset(w * (0.82f + 0.10f * sin(t * 0.11f)), h * (0.10f + 0.05f * cos(t * 0.09f)))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(KairoColors.IceCyan.copy(alpha = 0.26f), Color.Transparent),
                        center = c1,
                        radius = w * 0.80f,
                    ),
                )
                // Cahaya indigo di kiri tengah
                val c2 = Offset(w * (0.05f + 0.10f * cos(t * 0.07f)), h * (0.48f + 0.06f * sin(t * 0.08f)))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(KairoColors.Indigo.copy(alpha = 0.20f), Color.Transparent),
                        center = c2,
                        radius = w * 0.85f,
                    ),
                )
                // Cahaya teal di kanan bawah
                val c3 = Offset(w * (0.90f + 0.06f * sin(t * 0.06f)), h * (0.92f + 0.04f * cos(t * 0.10f)))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(KairoColors.Teal.copy(alpha = 0.14f), Color.Transparent),
                        center = c3,
                        radius = w * 0.75f,
                    ),
                )
            },
    )
}

private const val FRAME_INTERVAL_NANOS = 66_000_000L
