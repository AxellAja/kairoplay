package com.kairoplay.app.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.ui.components.GlassIconButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatRelativeTime
import com.kairoplay.app.util.formatTime

/** Tab Watchlist: grid kartu anime favorit yang tersimpan lokal. */
@Composable
fun WatchlistContent(
    viewModel: WatchlistViewModel,
    gridState: LazyGridState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()
    val list = items

    AnimeGrid(
        state = PagedState(items = list.orEmpty(), hasNext = false, loading = list == null),
        gridState = gridState,
        contentPadding = contentPadding,
        watchlistIds = list.orEmpty().map { it.malId }.toSet(),
        historyIds = historyIds,
        onAnimeClick = { onOpenAnime(it.malId) },
        onLoadMore = {},
        onRetry = {},
        emptyTitle = "Watchlist masih kosong",
        emptyMessage = "Buka halaman detail anime lalu ketuk ikon bookmark untuk menyimpannya di sini.",
    )
}

/** Tab Riwayat: judul yang pernah ditonton + episode terakhir, posisi, dan tombol lanjutkan. */
@Composable
fun HistoryContent(
    viewModel: HistoryViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
    onResume: (HistoryItem) -> Unit,
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val list = items

    when {
        list == null -> Box(modifier = Modifier.fillMaxSize())

        list.isEmpty() -> Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            StateMessage(
                icon = KairoIcons.History,
                title = "Belum ada riwayat",
                message = "Episode yang Anda tonton akan muncul di sini lengkap dengan tombol Lanjutkan.",
            )
        }

        else -> LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(items = list, key = { it.anime.malId }) { item ->
                HistoryRow(
                    item = item,
                    onOpen = { onOpenAnime(item.anime.malId) },
                    onResume = { onResume(item) },
                    onRemove = { viewModel.remove(item.anime.malId) },
                )
            }
        }
    }
}

@Composable
private fun HistoryRow(
    item: HistoryItem,
    onOpen: () -> Unit,
    onResume: () -> Unit,
    onRemove: () -> Unit,
) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        tintAlpha = 0.07f,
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
                    .width(64.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.anime.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = KairoColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                val position = if (item.durationMs > 0L) {
                    "Episode ${item.lastEpisode} • ${formatTime(item.positionMs)} / ${formatTime(item.durationMs)}"
                } else {
                    "Episode ${item.lastEpisode} • belum diputar"
                }
                Text(
                    text = position,
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.IceCyanSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                ProgressTrack(progress = item.progress)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatRelativeTime(item.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassIconButton(
                    icon = KairoIcons.Play,
                    contentDescription = "Lanjutkan Episode ${item.lastEpisode}",
                    onClick = onResume,
                    size = 42.dp,
                    active = true,
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KairoIcons.Close,
                        contentDescription = "Hapus dari riwayat",
                        tint = KairoColors.TextTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** Batang progres tipis (ice cyan) di atas jalur kaca. */
@Composable
internal fun ProgressTrack(progress: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(KairoColors.IceCyanSoft, KairoColors.IceCyan))),
        )
    }
}
