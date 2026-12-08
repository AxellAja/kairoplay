package com.kairoplay.app.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.ui.components.GlassIconButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

/** Jumlah maksimum kartu pada baris Lanjutkan Menonton. */
private const val MAX_CONTINUE_ITEMS = 10

/**
 * Baris horizontal "Lanjutkan Menonton" di atas beranda: poster kecil, judul, episode terakhir,
 * batang progres, dan tombol putar yang langsung membuka episode terakhir pada posisi tersimpan.
 */
@Composable
fun ContinueWatchingRow(
    items: List<HistoryItem>,
    onOpen: (HistoryItem) -> Unit,
    onResume: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = "Lanjutkan Menonton",
    horizontalPadding: Dp = 0.dp,
) {
    if (items.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = KairoColors.TextPrimary,
            )
            Spacer(Modifier.height(10.dp))
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = items.take(MAX_CONTINUE_ITEMS), key = { it.anime.malId }) { item ->
                ContinueCard(
                    item = item,
                    onOpen = { onOpen(item) },
                    onResume = { onResume(item) },
                )
            }
        }
    }
}

@Composable
private fun ContinueCard(
    item: HistoryItem,
    onOpen: () -> Unit,
    onResume: () -> Unit,
) {
    GlassSurface(
        modifier = Modifier.width(272.dp),
        shape = RoundedCornerShape(22.dp),
        tintAlpha = 0.08f,
        shadowElevation = 8.dp,
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterImage(
                url = item.anime.imageUrl,
                contentDescription = item.anime.title,
                modifier = Modifier
                    .width(58.dp)
                    .height(82.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.anime.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = KairoColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Episode ${item.lastEpisode}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.IceCyanSoft,
                    maxLines = 1,
                )
                Spacer(Modifier.height(8.dp))
                ProgressTrack(progress = item.progress)
            }
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = KairoIcons.Play,
                contentDescription = "Lanjutkan Episode ${item.lastEpisode}",
                onClick = onResume,
                size = 42.dp,
                active = true,
            )
        }
    }
}
