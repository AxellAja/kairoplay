package com.kairoplay.app.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.main.AnimeGrid
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.ui.theme.KairoColors

/** Jadwal rilis mingguan (Jikan /schedules): pilih hari, lihat anime yang tayang di hari itu. */
@Composable
fun ScheduleScreen(
    onBack: () -> Unit,
    onOpenAnime: (Int) -> Unit,
    viewModel: ScheduleViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Ganti hari -> mulai dari atas daftar.
    LaunchedEffect(selected) { gridState.scrollToItem(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Jadwal Rilis", onBack = onBack)

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ScheduleDay.entries) { day ->
                    GlassChip(
                        label = day.short,
                        selected = day == selected,
                        onClick = { viewModel.select(day) },
                    )
                }
            }

            AnimeGrid(
                state = days[selected] ?: PagedState(loading = true),
                gridState = gridState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navInset + 32.dp),
                watchlistIds = watchlistIds,
                historyIds = historyIds,
                onAnimeClick = { onOpenAnime(it.malId) },
                onLoadMore = { viewModel.loadMore(selected) },
                onRetry = { viewModel.retry(selected) },
                emptyTitle = "Tidak ada jadwal",
                emptyMessage = "Belum ada anime yang tercatat tayang pada hari ${selected.label}.",
                header = {
                    Column {
                        Text(
                            text = "Tayang hari ${selected.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = KairoColors.TextPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Jadwal mengikuti waktu setempat (WIB/zona perangkat Anda).",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextTertiary,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                },
            )
        }
    }
}
