package com.kairoplay.app.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role

/**
 * Saklar global animasi gerak (Pengaturan > Animasi). Bila mati: tidak ada efek tekan,
 * perpindahan layar langsung tanpa transisi, dan elemen muncul tanpa animasi.
 */
val LocalAnimationsEnabled = compositionLocalOf { true }

/** Skala saat ditekan. Hanya menggambar ulang (tidak mengubah area sentuh sehingga ketukan di tepi tetap sah). */
private const val PressedScale = 0.95f

/**
 * Pengganti `Modifier.clickable` dengan efek "membal" lembut saat ditekan (hilang jika animasi dimatikan).
 * Skala hanya memengaruhi gambar, bukan area sentuh.
 */
fun Modifier.kairoClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = composed {
    if (LocalAnimationsEnabled.current) {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        val scaleState = animateFloatAsState(
            targetValue = if (pressed && enabled) PressedScale else 1f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
            label = "press",
        )
        this
            .drawWithContent {
                val s = scaleState.value
                if (s == 1f) {
                    drawContent()
                } else {
                    scale(s, s, pivot = center) { this@drawWithContent.drawContent() }
                }
            }
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = enabled,
                onClickLabel = onClickLabel,
                role = role,
                onClick = onClick,
            )
    } else {
        this.clickable(enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)
    }
}

/** Transisi masuk yang dipakai bila animasi aktif; `None` bila dimatikan. */
@Composable
fun rememberMotionEnabled(): Boolean = LocalAnimationsEnabled.current

fun EnterTransition.orNone(enabled: Boolean): EnterTransition = if (enabled) this else EnterTransition.None

fun ExitTransition.orNone(enabled: Boolean): ExitTransition = if (enabled) this else ExitTransition.None
