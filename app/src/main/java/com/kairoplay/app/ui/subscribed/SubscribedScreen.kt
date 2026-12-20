package com.kairoplay.app.ui.subscribed

import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.ui.theme.kairoGlow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.ui.components.AnimeCard
import com.kairoplay.app.ui.components.FlatChip
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GroupLabel
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

private const val COLUMNS = 3

/** Tab Subscribed: judul + ringkasan, urutan, chip filter, lalu grid dikelompokkan Ongoing / Completed. */
@Composable
fun SubscribedContent(
    viewModel: SubscribedViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "header") {
            Header(state = state, onSort = viewModel::setSort)
        }
        item(key = "chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                items(SubscribedFilter.entries) { option ->
                    val count = when (option) {
                        SubscribedFilter.ALL -> state.total
                        SubscribedFilter.ONGOING -> state.ongoingCount
                        SubscribedFilter.COMPLETED -> state.completedCount
                    }
                    FlatChip(
                        label = "${option.label} $count",
                        selected = option == state.filter,
                        onClick = { viewModel.setFilter(option) },
                    )
                }
            }
        }

        when {
            state.loading -> items(count = 2, key = { "skeleton-$it" }) { SkeletonRow() }

            state.total == 0 -> item(key = "empty") {
                StateMessage(
                    icon = KairoIcons.Subscribed,
                    title = "Belum ada anime tersimpan",
                    message = "Buka halaman detail anime lalu ketuk ikon bookmark atau lonceng. " +
                        "Anime yang Anda simpan muncul di sini beserta episode barunya.",
                    modifier = Modifier.padding(top = 24.dp),
                )
            }

            else -> {
                group("ONGOING", "ongoing", state.ongoing, onOpenAnime)
                group("COMPLETED", "completed", state.completed, onOpenAnime)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.group(
    label: String,
    keyPrefix: String,
    list: List<Anime>,
    onOpenAnime: (Int) -> Unit,
) {
    if (list.isEmpty()) return
    item(key = "$keyPrefix-label") { GroupLabel(label) }
    itemsIndexed(items = list.chunked(COLUMNS), key = { index, _ -> "$keyPrefix-row-$index" }) { _, row ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            row.forEach { anime ->
                AnimeCard(
                    anime = anime,
                    inWatchlist = false,
                    hasHistory = false,
                    onClick = { onOpenAnime(anime.malId) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Header(state: SubscribedState, onSort: (SubscribedSort) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }

    // Kartu Liquid Glass tipis, senada dengan header Jadwal/Beranda (tetap simpel, cuma lebih "hidup").
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(24.dp), alpha = 0.16f, spread = 8.dp),
        shape = RoundedCornerShape(24.dp),
        tintAlpha = 0.06f,
        borderAlpha = 0.4f,
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Subscribed",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = KairoColors.TextPrimary,
                )
                if (!state.loading) {
                    Text(
                        text = "${state.total} anime · ${state.newCount} episode baru",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextTertiary,
                    )
                }
            }
            Box {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(KairoColors.SurfaceHigh.copy(alpha = 0.7f))
                        .kairoClickable { menuOpen = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = KairoIcons.Sort,
                        contentDescription = null,
                        tint = KairoColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Urutkan: ",
                        style = MaterialTheme.typography.labelLarge,
                        color = KairoColors.TextSecondary,
                    )
                    Text(
                        text = state.sort.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = KairoColors.TextPrimary,
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = KairoColors.SurfaceHigh,
                ) {
                    SubscribedSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    color = if (option == state.sort) KairoColors.IceCyanSoft else KairoColors.TextPrimary,
                                )
                            },
                            onClick = {
                                onSort(option)
                                menuOpen = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(COLUMNS) {
            ShimmerBox(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.56f),
                shape = RoundedCornerShape(16.dp),
            )
        }
    }
}
