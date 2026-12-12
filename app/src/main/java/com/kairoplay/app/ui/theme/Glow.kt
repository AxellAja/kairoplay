package com.kairoplay.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Glow tipis di belakang elemen: beberapa lapis outline [color] yang melebar & memudar ke luar,
 * meniru blur lembut tanpa RenderEffect (murah digambar ulang, aman di semua versi Android).
 *
 * Dipakai sebagai default HALUS di GlassButton/GlassIconButton(active)/GlassChip(selected) supaya
 * tombol tidak terlihat kaku/datar (permintaan: glow tipis di setiap tombol). Bisa dipanggil manual
 * dengan [alpha]/[spread] lebih besar untuk elemen unggulan (banner, kartu premium, FAB).
 *
 * Gambar di BELAKANG konten (drawBehind) sehingga tidak mengubah ukuran tata letak/area sentuh.
 */
fun Modifier.kairoGlow(
    color: Color = KairoColors.IceCyan,
    shape: Shape = CircleShape,
    alpha: Float = 0.38f,
    spread: Dp = 8.dp,
    layers: Int = 4,
): Modifier = this.drawBehind {
    if (alpha <= 0f || spread <= 0.dp || layers <= 0) return@drawBehind
    val spreadPx = spread.toPx()
    val step = spreadPx / layers
    for (i in layers downTo 1) {
        val grow = step * i
        val layerAlpha = (alpha * (1f - i.toFloat() / (layers + 1))).coerceIn(0f, 1f)
        if (layerAlpha <= 0f) continue
        val outline = shape.createOutline(
            Size(size.width + grow * 2f, size.height + grow * 2f),
            layoutDirection,
            this,
        )
        translate(left = -grow, top = -grow) {
            drawOutline(outline = outline, color = color.copy(alpha = layerAlpha))
        }
    }
}
