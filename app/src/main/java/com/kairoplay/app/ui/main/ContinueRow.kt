package com.kairoplay.app.ui.main

import androidx.compose.foundation.background
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.ui.components.GlassTag
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.theme.KairoColors

/** Jumlah maksimum kartu pada baris Terakhir Ditonton. */
private const val MAX_CONTINUE_ITEMS = 12

/**
 * Baris horizontal "Terakhir Ditonton" ala aplikasi referensi: thumbnail lebar, label "Eps N",
 * garis progres merah di tepi bawah, dan judul di bawahnya. Ketuk = lanjutkan episode terakhir.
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
                modifier = Modifier.padding(horizontal = horizontalPadding),
            )
            Spacer(Modifier.height(10.dp))
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = items.take(MAX_CONTINUE_ITEMS), key = { it.anime.malId }) { item ->
                ContinueThumb(item = item, onClick = { onResume(item) })
            }
        }
    }
}

@Composable
private fun ContinueThumb(item: HistoryItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .width(164.dp)
            .kairoClickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.62f)
                .clip(shape),
        ) {
            PosterImage(
                url = item.anime.imageUrl,
                contentDescription = item.anime.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to Color(0xCC000000),
                        ),
                    ),
            )
            GlassTag(
                text = "Eps ${item.lastEpisode}",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = 8.dp),
            )
            // Garis progres tonton (merah) di tepi bawah thumbnail.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.25f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(item.progress.coerceIn(0.03f, 1f))
                        .background(KairoColors.Progress),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.anime.title,
            style = MaterialTheme.typography.labelLarge,
            color = KairoColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
