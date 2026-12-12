package com.kairoplay.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow

/** Kartu datar gelap bergaris tipis (gaya aplikasi referensi), tanpa blur. */
@Composable
fun FlatCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color = KairoColors.Surface,
    borderAlpha: Float = 0.10f,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = borderAlpha), shape)
            .then(if (onClick != null) Modifier.kairoClickable(onClick = onClick) else Modifier),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/** Tombol pilihan 2+ opsi dalam satu kapsul (mis. Semua | Subscribed, Single | Multi). */
@Composable
fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(KairoColors.Surface)
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            .padding(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) KairoColors.Blue else Color.Transparent,
                animationSpec = tween(200),
                label = "segBg",
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .kairoClickable { onSelect(index) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else KairoColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Chip filter datar: biru saat dipilih. */
@Composable
fun FlatChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) KairoColors.Blue else KairoColors.Surface,
        animationSpec = tween(200),
        label = "chipBg",
    )
    Box(
        modifier = modifier
            .kairoGlow(
                color = if (selected) KairoColors.IceCyan else Color.White,
                shape = CircleShape,
                alpha = if (selected) 0.3f else 0.08f,
                spread = if (selected) 6.dp else 3.dp,
            )
            .clip(CircleShape)
            .background(bg)
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else KairoColors.TextSecondary,
            maxLines = 1,
        )
    }
}

/** Penanda kelompok: garis merah tegak + teks kapital berjarak (mis. "14 NOV 2026", "COMPLETED"). */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(KairoColors.Progress),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 1.5.sp),
            color = KairoColors.TextPrimary,
        )
    }
}

/** Kapsul teks kecil berwarna (mis. "NEW", hitung mundur, "Lvl. 3"). */
@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = KairoColors.Blue,
    contentColor: Color = Color.White,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            maxLines = 1,
        )
    }
}

/** Kartu error kecil per bagian dengan tombol "Coba lagi" (bagian lain tetap tampil). */
@Composable
fun SectionError(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    FlatCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Gagal memuat bagian ini",
                style = MaterialTheme.typography.titleSmall,
                color = KairoColors.TextPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
            )
            Spacer(Modifier.height(12.dp))
            GlassButton(
                text = "Coba lagi",
                icon = KairoIcons.Retry,
                onClick = onRetry,
                height = 40.dp,
            )
        }
    }
}
