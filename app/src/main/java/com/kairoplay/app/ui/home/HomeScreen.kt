package com.kairoplay.app.ui.home

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.Genres
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.ui.components.AnimeCard
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTag
import com.kairoplay.app.ui.components.MiniScore
import com.kairoplay.app.ui.components.NewBadge
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.SectionHeader
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.list.ListKind
import com.kairoplay.app.ui.main.ContinueWatchingRow
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

private const val COLUMNS = 3
private const val RECENT_STEP = 12
private const val COMPLETED_COUNT = 12
private const val GENRE_COUNT = 6

/**
 * Beranda panjang ala aplikasi referensi: Terakhir Ditonton, New Update Anime (grid 3 kolom + Show More),
 * Genres, Hot Anime (peringkat #1–#3), Completed Anime, lalu bagian per genre.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeContent(
    viewModel: HomeViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
    onResume: (HistoryItem) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenList: (kind: ListKind, genre: String) -> Unit,
) {
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val hot by viewModel.hot.collectAsStateWithLifecycle()
    val completed by viewModel.completed.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()

    var recentVisible by rememberSaveable { mutableIntStateOf(RECENT_STEP) }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        // ---------- Terakhir Ditonton ----------
        if (history.isNotEmpty()) {
            item(key = "continue-header") {
                SectionHeader(
                    title = "Terakhir Ditonton",
                    actionLabel = "Lihat Lainnya",
                    onAction = onOpenHistory,
                    topPadding = 4.dp,
                )
            }
            item(key = "continue-row") {
                ContinueWatchingRow(
                    items = history,
                    title = null,
                    horizontalPadding = 16.dp,
                    onOpen = { onOpenAnime(it.anime.malId) },
                    onResume = onResume,
                )
            }
        }

        // ---------- New Update Anime ----------
        item(key = "recent-header") {
            SectionHeader(
                title = "New Update Anime",
                actionLabel = "Lihat Lainnya",
                onAction = { onOpenList(ListKind.RECENT, "") },
                topPadding = if (history.isNotEmpty()) 24.dp else 4.dp,
            )
        }
        posterSection(
            keyPrefix = "recent",
            state = recent,
            maxItems = recentVisible,
            skeletonRows = 3,
            watchlistIds = watchlistIds,
            historyIds = historyIds,
            onOpenAnime = onOpenAnime,
            onRetry = { viewModel.loadRecent(append = false) },
        )
        val canShowMore = recent.items.size > recentVisible || (recent.hasNext && recent.items.isNotEmpty())
        if (canShowMore || recent.appending || recent.appendError != null) {
            item(key = "recent-more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (recent.appending) {
                        CircularProgressIndicator(
                            color = KairoColors.IceCyan,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    } else {
                        GlassButton(
                            text = if (recent.appendError != null) "Gagal memuat — coba lagi" else "Show More",
                            icon = if (recent.appendError != null) KairoIcons.Retry else KairoIcons.ExpandMore,
                            primary = false,
                            height = 44.dp,
                            onClick = {
                                recentVisible += RECENT_STEP
                                if (recentVisible >= recent.items.size) viewModel.loadRecent(append = true)
                            },
                        )
                    }
                }
            }
        }

        // ---------- Genres ----------
        item(key = "genres-header") { SectionHeader(title = "Genres") }
        item(key = "genres-chips") {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Genres.all.forEach { spec ->
                    GenreChip(label = spec.label, onClick = { onOpenList(ListKind.GENRE, spec.label) })
                }
            }
        }

        // ---------- Hot Anime ----------
        item(key = "hot-header") {
            SectionHeader(
                title = "Hot Anime",
                actionLabel = "Lihat Peringkat",
                onAction = { onOpenList(ListKind.HOT, "") },
            )
        }
        item(key = "hot-body") {
            val error = hot.error
            when {
                hot.items.isEmpty() && error != null -> SectionError(message = error, onRetry = viewModel::loadHot)
                hot.items.isEmpty() -> HotSkeleton()
                else -> HotRanking(items = hot.items.take(3), onOpenAnime = onOpenAnime)
            }
        }

        // ---------- Completed Anime ----------
        item(key = "completed-header") {
            SectionHeader(
                title = "Completed Anime",
                actionLabel = "Lihat Lainnya",
                onAction = { onOpenList(ListKind.COMPLETED, "") },
            )
        }
        posterSection(
            keyPrefix = "completed",
            state = completed,
            maxItems = COMPLETED_COUNT,
            skeletonRows = 2,
            watchlistIds = watchlistIds,
            historyIds = historyIds,
            onOpenAnime = onOpenAnime,
            onRetry = viewModel::loadCompleted,
        )

        // ---------- Bagian per genre (dimuat saat digulir ke sini) ----------
        Genres.homeSections.forEach { spec ->
            item(key = "genre-header-${spec.label}") {
                LaunchedEffect(spec.label) { viewModel.ensureGenre(spec) }
                SectionHeader(
                    title = spec.label,
                    actionLabel = "Lihat Lainnya",
                    onAction = { onOpenList(ListKind.GENRE, spec.label) },
                )
            }
            posterSection(
                keyPrefix = "genre-${spec.label}",
                state = genres[spec.label] ?: PagedState(),
                maxItems = GENRE_COUNT,
                skeletonRows = 2,
                watchlistIds = watchlistIds,
                historyIds = historyIds,
                onOpenAnime = onOpenAnime,
                onRetry = { viewModel.loadGenre(spec) },
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Bagian grid poster
// ---------------------------------------------------------------------------------------------

/** Satu bagian grid 3 kolom di dalam LazyColumn: skeleton, error + coba lagi, atau baris-baris poster. */
private fun LazyListScope.posterSection(
    keyPrefix: String,
    state: PagedState,
    maxItems: Int,
    skeletonRows: Int,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onOpenAnime: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    val error = state.error
    when {
        state.items.isEmpty() && error != null -> {
            item(key = "$keyPrefix-error") { SectionError(message = error, onRetry = onRetry) }
        }

        state.items.isEmpty() && (state.loading || state.page == 0) -> {
            items(count = skeletonRows, key = { "$keyPrefix-skeleton-$it" }) { PosterSkeletonRow() }
        }

        state.items.isEmpty() -> {
            item(key = "$keyPrefix-empty") {
                Text(
                    text = "Belum ada anime di bagian ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextTertiary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        else -> {
            val rows = state.items.take(maxItems).chunked(COLUMNS)
            itemsIndexed(items = rows, key = { index, _ -> "$keyPrefix-row-$index" }) { _, row ->
                PosterRow(
                    row = row,
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                )
            }
        }
    }
}

@Composable
private fun PosterRow(
    row: List<Anime>,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onOpenAnime: (Int) -> Unit,
) {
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
                inWatchlist = anime.malId in watchlistIds,
                hasHistory = anime.malId in historyIds,
                onClick = { onOpenAnime(anime.malId) },
                modifier = Modifier.weight(1f),
            )
        }
        repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun PosterSkeletonRow() {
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

/** Kartu error kecil per bagian dengan tombol "Coba lagi" (bagian lain tetap tampil). */
@Composable
private fun SectionError(message: String, onRetry: () -> Unit) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        tintAlpha = 0.07f,
        borderAlpha = 0.35f,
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

// ---------------------------------------------------------------------------------------------
// Chip genre
// ---------------------------------------------------------------------------------------------

@Composable
private fun GenreChip(label: String, onClick: () -> Unit) {
    GlassSurface(
        shape = CircleShape,
        tintAlpha = 0.07f,
        borderAlpha = 0.3f,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = KairoColors.TextSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Hot Anime — peringkat #1 besar, #2 dan #3 bertumpuk di kanan
// ---------------------------------------------------------------------------------------------

private val HotHeight = 300.dp

@Composable
private fun HotRanking(items: List<Anime>, onOpenAnime: (Int) -> Unit) {
    val first = items.getOrNull(0) ?: return
    val second = items.getOrNull(1)
    val third = items.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(HotHeight),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HotCard(
            rank = 1,
            anime = first,
            onClick = { onOpenAnime(first.malId) },
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight(),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (second != null) {
                HotCard(
                    rank = 2,
                    anime = second,
                    onClick = { onOpenAnime(second.malId) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
            if (third != null) {
                HotCard(
                    rank = 3,
                    anime = third,
                    onClick = { onOpenAnime(third.malId) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun HotSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(HotHeight),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ShimmerBox(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(20.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ShimmerBox(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
            )
            ShimmerBox(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}

@Composable
private fun HotCard(
    rank: Int,
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val big = rank == 1
    Box(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.05f),
                        KairoColors.IceCyan.copy(alpha = 0.25f),
                    ),
                ),
                shape = shape,
            ),
    ) {
        PosterImage(
            url = anime.imageUrl,
            contentDescription = anime.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color(0xEE070A0F),
                    ),
                ),
        )

        // Lencana peringkat
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.horizontalGradient(listOf(KairoColors.IceCyanSoft, KairoColors.IceCyan)),
                )
                .padding(horizontal = 9.dp, vertical = 3.dp),
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.labelLarge,
                color = KairoColors.OnCyan,
            )
        }

        anime.scoreLabel?.let { score ->
            MiniScore(
                score = score,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )
        }
        if (anime.isNew) {
            NewBadge(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 34.dp, end = 8.dp),
            )
        }

        // Panel kaca di bawah: judul + episode
        GlassSurface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(14.dp),
            tintAlpha = 0.07f,
            borderAlpha = 0.35f,
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text(
                    text = anime.title,
                    style = if (big) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                    color = KairoColors.TextPrimary,
                    maxLines = if (big) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                anime.episodeBadge?.let { label ->
                    Spacer(Modifier.height(4.dp))
                    GlassTag(text = label)
                }
            }
        }
    }
}
