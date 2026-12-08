package com.kairoplay.app.ui.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.main.AnimeGrid

/** Daftar penuh (grid 3 kolom + infinite scroll) untuk "Lihat Lainnya": New Update, Hot, Completed, atau satu genre. */
@Composable
fun ListScreen(
    onBack: () -> Unit,
    onOpenAnime: (Int) -> Unit,
    viewModel: ListViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = viewModel.title, onBack = onBack)

            AnimeGrid(
                state = state,
                gridState = gridState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navInset + 32.dp),
                watchlistIds = watchlistIds,
                historyIds = historyIds,
                onAnimeClick = { onOpenAnime(it.malId) },
                onLoadMore = viewModel::loadMore,
                onRetry = viewModel::retry,
                emptyTitle = "Belum ada anime",
                emptyMessage = "Tidak ada anime yang cocok di daftar ini.",
            )
        }
    }
}
