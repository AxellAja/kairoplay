package com.kairoplay.app.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassIconButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.LocalHazeState
import com.kairoplay.app.ui.home.HomeContent
import com.kairoplay.app.ui.home.HomeViewModel
import com.kairoplay.app.ui.list.ListKind
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch

/**
 * Layar utama dengan 4 tab: Beranda, Terpopuler, Watchlist, Riwayat.
 * Seluruh konten + latar aurora adalah SUMBER blur (Modifier.haze); header dan bottom bar kaca
 * melayang di atasnya dan mengaburkan apa pun yang ter-scroll di bawahnya.
 */
@Composable
fun MainScreen(
    onOpenAnime: (Int) -> Unit,
    onPlayEpisode: (malId: Int, title: String, episode: Int, total: Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenList: (kind: ListKind, genre: String) -> Unit,
) {
    val catalogVm: CatalogViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val homeVm: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val watchlistVm: WatchlistViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val historyVm: HistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showClearDialog by remember { mutableStateOf(false) }

    val hazeState = remember { HazeState() }
    var headerHeight by remember { mutableStateOf(130.dp) }
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomSpace = BottomBarHeight + 12.dp + navInset + 24.dp

    // Setiap tab punya state grid sendiri (tidak boleh dibagi saat transisi antar-tab).
    val homeList = rememberLazyListState()
    val nowGrid = rememberLazyGridState()
    val topGrid = rememberLazyGridState()
    val nowSearchGrid = rememberLazyGridState()
    val topSearchGrid = rememberLazyGridState()
    val watchGrid = rememberLazyGridState()
    val historyList = rememberLazyListState()

    val query by catalogVm.query.collectAsStateWithLifecycle()
    val watchItems by watchlistVm.items.collectAsStateWithLifecycle()
    val historyItems by historyVm.items.collectAsStateWithLifecycle()
    val stats by homeVm.stats.collectAsStateWithLifecycle()
    val homeSearching = query.trim().length >= 2

    val resumeEpisode: (HistoryItem) -> Unit = { item ->
        onPlayEpisode(
            item.anime.malId,
            item.anime.title,
            item.lastEpisode,
            item.anime.episodes ?: 0,
        )
    }

    val gridPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = headerHeight + 12.dp,
        bottom = bottomSpace,
    )
    val listPadding = PaddingValues(top = headerHeight + 12.dp, bottom = bottomSpace)

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Box(modifier = Modifier.fillMaxSize()) {

            // ---------- Sumber blur: latar aurora + konten tab ----------
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = hazeState),
            ) {
                AuroraBackground()

                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (fadeIn(tween(320)) + slideInHorizontally(tween(340)) { width -> direction * width / 10 }) togetherWith
                            (fadeOut(tween(200)) + slideOutHorizontally(tween(260)) { width -> -direction * width / 10 })
                    },
                    label = "tabContent",
                ) { current ->
                    when (current) {
                        MainTab.HOME -> if (homeSearching) {
                            // Mengetik di kolom cari -> tampilkan hasil pencarian menggantikan Beranda.
                            CatalogContent(
                                feed = Feed.NOW,
                                viewModel = catalogVm,
                                feedGrid = nowGrid,
                                searchGrid = nowSearchGrid,
                                contentPadding = gridPadding,
                                onOpenAnime = onOpenAnime,
                                onResetScroll = { scope.launch { nowSearchGrid.scrollToItem(0) } },
                            )
                        } else {
                            HomeContent(
                                viewModel = homeVm,
                                listState = homeList,
                                contentPadding = listPadding,
                                onOpenAnime = onOpenAnime,
                                onResume = resumeEpisode,
                                onOpenHistory = { tab = MainTab.HISTORY },
                                onOpenList = onOpenList,
                            )
                        }

                        MainTab.TOP -> CatalogContent(
                            feed = Feed.TOP,
                            viewModel = catalogVm,
                            feedGrid = topGrid,
                            searchGrid = topSearchGrid,
                            contentPadding = gridPadding,
                            onOpenAnime = onOpenAnime,
                            onResetScroll = {
                                scope.launch {
                                    topGrid.scrollToItem(0)
                                    topSearchGrid.scrollToItem(0)
                                }
                            },
                        )

                        MainTab.WATCHLIST -> WatchlistContent(
                            viewModel = watchlistVm,
                            gridState = watchGrid,
                            contentPadding = gridPadding,
                            onOpenAnime = onOpenAnime,
                        )

                        MainTab.HISTORY -> HistoryContent(
                            viewModel = historyVm,
                            listState = historyList,
                            contentPadding = listPadding,
                            onOpenAnime = onOpenAnime,
                            onResume = resumeEpisode,
                        )
                    }
                }
            }

            // ---------- Header kaca (judul + pencarian) ----------
            MainHeader(
                tab = tab,
                query = query,
                onQueryChange = { text ->
                    catalogVm.onQueryChange(text)
                    scope.launch {
                        nowSearchGrid.scrollToItem(0)
                        topSearchGrid.scrollToItem(0)
                    }
                },
                stats = stats,
                watchlistCount = watchItems?.size ?: 0,
                historyCount = historyItems?.size ?: 0,
                onClearHistory = { showClearDialog = true },
                onOpenSchedule = onOpenSchedule,
                onOpenProfile = onOpenProfile,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { size -> headerHeight = with(density) { size.height.toDp() } },
            )

            // ---------- Bottom bar kaca ----------
            GlassBottomBar(
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
            )
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = Color(0xFF121722),
            titleContentColor = KairoColors.TextPrimary,
            textContentColor = KairoColors.TextSecondary,
            title = { Text("Hapus semua riwayat?") },
            text = {
                Text("Riwayat tontonan dan penanda episode akan dihapus dari perangkat ini. Watchlist tidak terpengaruh.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        historyVm.clearAll()
                        showClearDialog = false
                    },
                ) { Text("Hapus", color = KairoColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Batal", color = KairoColors.TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun MainHeader(
    tab: MainTab,
    query: String,
    onQueryChange: (String) -> Unit,
    stats: ProfileStats,
    watchlistCount: Int,
    historyCount: Int,
    onClearHistory: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        blur = true,
        tintAlpha = 0.07f,
        borderAlpha = 0.5f,
        shadowElevation = 14.dp,
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 14.dp)
                .animateContentSize(),
        ) {
            if (tab == MainTab.HOME) {
                ProfileStrip(stats = stats, onOpenProfile = onOpenProfile, onOpenSchedule = onOpenSchedule)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassSurface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        tint = KairoColors.IceCyan,
                        tintAlpha = 0.18f,
                        borderAlpha = 0.7f,
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KairoIcons.Play,
                            contentDescription = null,
                            tint = KairoColors.IceCyanSoft,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KAIROPLAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = KairoColors.IceCyan,
                        )
                        AnimatedContent(
                            targetState = tab.label,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                            label = "headerTitle",
                        ) { title ->
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = KairoColors.TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (tab == MainTab.HISTORY && historyCount > 0) {
                        GlassIconButton(
                            icon = KairoIcons.ClearAll,
                            contentDescription = "Hapus semua riwayat",
                            onClick = onClearHistory,
                            size = 40.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    GlassIconButton(
                        icon = KairoIcons.Calendar,
                        contentDescription = "Jadwal rilis",
                        onClick = onOpenSchedule,
                        size = 40.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    GlassIconButton(
                        icon = KairoIcons.Person,
                        contentDescription = "Profil",
                        onClick = onOpenProfile,
                        size = 40.dp,
                        active = true,
                    )
                }
            }

            when (tab) {
                MainTab.HOME, MainTab.TOP -> {
                    Spacer(Modifier.height(12.dp))
                    GlassTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = "Cari Anime Di Sini",
                        leadingIcon = KairoIcons.Search,
                        imeAction = ImeAction.Search,
                        height = 48.dp,
                    )
                }

                MainTab.WATCHLIST -> {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$watchlistCount anime tersimpan di perangkat ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                }

                MainTab.HISTORY -> {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$historyCount judul pernah ditonton",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                }
            }
        }
    }
}

/** Isi tab Terpopuler, dan hasil pencarian (≥ 2 huruf) untuk Beranda maupun Terpopuler. */
@Composable
private fun CatalogContent(
    feed: Feed,
    viewModel: CatalogViewModel,
    feedGrid: LazyGridState,
    searchGrid: LazyGridState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
    onResetScroll: () -> Unit,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val feeds by viewModel.feeds.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()
    val trimmed = query.trim()
    val searching = trimmed.length >= 2

    LaunchedEffect(feed, filter, searching) { if (!searching) viewModel.ensureFeed(feed) }

    val state = if (searching) {
        search
    } else {
        feeds[FeedKey(feed, filter)] ?: PagedState(loading = true)
    }
    val gridState = if (searching) searchGrid else feedGrid

    AnimeGrid(
        state = state,
        gridState = gridState,
        contentPadding = contentPadding,
        watchlistIds = watchlistIds,
        historyIds = historyIds,
        onAnimeClick = { onOpenAnime(it.malId) },
        onLoadMore = { if (searching) viewModel.loadMoreSearch() else viewModel.loadMoreFeed(feed) },
        onRetry = { if (searching) viewModel.retrySearch() else viewModel.retryFeed(feed) },
        emptyTitle = if (searching) "Tidak ada hasil" else "Belum ada anime",
        emptyMessage = if (searching) {
            "Tidak ada anime untuk “$trimmed”. Coba kata kunci atau filter lain."
        } else {
            "Daftar ini kosong untuk filter yang dipilih. Coba filter lain."
        },
        header = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TypeFilter.entries) { option ->
                        GlassChip(
                            label = option.label,
                            selected = option == filter,
                            onClick = {
                                viewModel.onFilterChange(option)
                                onResetScroll()
                            },
                        )
                    }
                }
                if (trimmed.length == 1) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Ketik minimal 2 huruf untuk mencari.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextTertiary,
                    )
                } else if (searching) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Hasil untuk “$trimmed”",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                }
            }
        },
    )
}

/** Header Beranda: avatar + level, nama peringkat, batang XP (ketuk membuka Profil), dan tombol jadwal rilis. */
@Composable
private fun ProfileStrip(
    stats: ProfileStats,
    onOpenProfile: () -> Unit,
    onOpenSchedule: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clickable(onClick = onOpenProfile),
        ) {
            GlassSurface(
                modifier = Modifier.size(46.dp),
                shape = CircleShape,
                tint = KairoColors.IceCyan,
                tintAlpha = 0.18f,
                borderAlpha = 0.7f,
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KairoIcons.Person,
                    contentDescription = "Profil",
                    tint = KairoColors.IceCyanSoft,
                    modifier = Modifier.size(26.dp),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(KairoColors.IceCyan),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stats.level.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.OnCyan,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${stats.rank} • Lv ${stats.level}",
                style = MaterialTheme.typography.titleSmall,
                color = KairoColors.TextPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(5.dp))
            ProgressTrack(progress = stats.levelProgress)
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${stats.xpIntoLevel} / ${stats.xpForNextLevel} XP",
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextSecondary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(12.dp))
        GlassIconButton(
            icon = KairoIcons.Calendar,
            contentDescription = "Jadwal rilis",
            onClick = onOpenSchedule,
            size = 40.dp,
        )
    }
}
