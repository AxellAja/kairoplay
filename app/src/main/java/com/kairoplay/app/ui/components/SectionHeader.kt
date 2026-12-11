package com.kairoplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

/** Judul bagian di Beranda: judul tebal di kiri dan tombol kapsul bergaris ("Lihat Lainnya >") di kanan. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    topPadding: Dp = 24.dp,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(KairoColors.Surface)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .kairoClickable(onClick = onAction)
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextSecondary,
                    maxLines = 1,
                )
                Icon(
                    imageVector = KairoIcons.ChevronRight,
                    contentDescription = null,
                    tint = KairoColors.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
