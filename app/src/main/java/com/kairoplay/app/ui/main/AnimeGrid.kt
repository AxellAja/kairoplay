package com.kairoplay.app.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.ui.components.AnimeCard
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

private const val SKELETON_COUNT = 8
private const val PREFETCH_DISTANCE = 6

/**
 * Grid poster responsif (kolom menyesuaikan lebar layar) yang menangani semua keadaan dalam satu
 * LazyVerticalGrid: skeleton saat memuat, error + coba lagi, kosong, daftar, dan pemuatan halaman lanjutan.
 * [header] (opsional) tampil sebagai baris pertama sehingga ikut ter-scroll.
 */
@Composable
fun AnimeGrid(
    state: PagedState,
    gridState: LazyGridState,
    contentPadding: PaddingValues,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onAnimeClick: (Anime) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    emptyTitle: String,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
) {
    val loadMore by rememberUpdatedState(onLoadMore)

    // Dekat ujung daftar -> minta halaman berikutnya (infinite scroll).
    val nearEnd by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - PREFETCH_DISTANCE
        }
    }
    LaunchedEffect(nearEnd, state.items.size, state.hasNext, state.appending, state.loading, state.appendError) {
        if (nearEnd && state.hasNext && !state.loading && !state.appending && state.appendError == null) {
            loadMore()
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        state = gridState,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (header != null) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) { header() }
        }

        when {
            state.items.isEmpty() && state.loading -> {
                items(count = SKELETON_COUNT, key = { "skeleton-$it" }) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.66f),
                        shape = RoundedCornerShape(22.dp),
                    )
                }
            }

            state.items.isEmpty() && state.error != null -> {
                item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
                    StateMessage(
                        icon = KairoIcons.Offline,
                        title = "Gagal memuat data",
                        message = state.error,
                        actionLabel = "Coba lagi",
                        onAction = onRetry,
                    )
                }
            }

            state.items.isEmpty() -> {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    StateMessage(
                        icon = KairoIcons.Search,
                        title = emptyTitle,
                        message = emptyMessage,
                    )
                }
            }

            else -> {
                items(items = state.items, key = { it.malId }) { anime ->
                    AnimeCard(
                        anime = anime,
                        inWatchlist = anime.malId in watchlistIds,
                        hasHistory = anime.malId in historyIds,
                        onClick = { onAnimeClick(anime) },
                    )
                }
                if (state.appending) {
                    item(key = "appending", span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = KairoColors.IceCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                } else if (state.appendError != null) {
                    item(key = "append-error", span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassButton(
                                text = "Gagal memuat — coba lagi",
                                onClick = onLoadMore,
                                icon = KairoIcons.Retry,
                                primary = false,
                                height = 44.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}
