package com.kairoplay.app.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors

/**
 * Batang progres tipis di atas jalur redup. Tanpa [color] memakai gradasi ice cyan;
 * dengan [color] (mis. merah progres tonton) memakai warna polos.
 */
@Composable
internal fun ProgressTrack(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color? = null,
    thickness: Dp = 4.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f)),
    ) {
        val fill = if (color != null) {
            Modifier.background(color)
        } else {
            Modifier.background(Brush.horizontalGradient(listOf(KairoColors.IceCyanSoft, KairoColors.IceCyan)))
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(CircleShape)
                .then(fill),
        )
    }
}
