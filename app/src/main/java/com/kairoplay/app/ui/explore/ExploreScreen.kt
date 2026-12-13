package com.kairoplay.app.ui.explore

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.Genres
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.ui.components.AnimeCard
import com.kairoplay.app.ui.components.AnimeGrid
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.list.ListKind
import com.kairoplay.app.ui.main.CatalogViewModel
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.ui.theme.kairoGlow

private const val TAB_FOR_YOU = 0
private const val TAB_GENRES = 1
private const val TAB_AZ = 2
private val CardWidth = 128.dp

/**
 * Jelajahi: hero trending, kartu "Kejutkan aku" (judul acak + cari), chip kategori, dan baris-baris
 * (Ongoing Terpopuler, Segera Tayang, Top Leveling, Baru Update, Siap Maraton, Film Terpopuler,
 * Rating Tertinggi, Jelajah per Tahun), ditambah tab Genres dan A-Z.
 */
@Composable
fun ExploreContent(
    viewModel: ExploreViewModel,
    catalog: CatalogViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
    onOpenList: (ListKind, String) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(TAB_FOR_YOU) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = contentPadding.calculateTopPadding()),
        ) {
            Text(
                text = "Jelajahi",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = KairoColors.TextPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassChip(label = "For You", selected = tab == TAB_FOR_YOU, onClick = { tab = TAB_FOR_YOU })
                GlassChip(label = "Genres", selected = tab == TAB_GENRES, onClick = { tab = TAB_GENRES })
                GlassChip(label = "A-Z", selected = tab == TAB_AZ, onClick = { tab = TAB_AZ })
            }
            Spacer(Modifier.height(4.dp))
        }

        val innerPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())
        when (tab) {
            TAB_FOR_YOU -> ForYouTab(
                viewModel = viewModel,
                catalog = catalog,
                listState = listState,
                contentPadding = innerPadding,
                onOpenAnime = onOpenAnime,
                onOpenList = onOpenList,
            )
            TAB_GENRES -> GenresTab(contentPadding = innerPadding, onOpenList = onOpenList)
            else -> AlphabetTab(
                viewModel = viewModel,
                contentPadding = innerPadding,
                onOpenAnime = onOpenAnime,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab "For You"
// ---------------------------------------------------------------------------------------------

@Composable
private fun ForYouTab(
    viewModel: ExploreViewModel,
    catalog: CatalogViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
    onOpenList: (ListKind, String) -> Unit,
) {
    val query by catalog.query.collectAsStateWithLifecycle()
    val search by catalog.search.collectAsStateWithLifecycle()
    val searching = query.trim().length >= 2
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()

    val trending by viewModel.trending.collectAsStateWithLifecycle()
    val ongoing by viewModel.ongoing.collectAsStateWithLifecycle()
    val upcoming by viewModel.upcoming.collectAsStateWithLifecycle()
    val topLeveling by viewModel.topLeveling.collectAsStateWithLifecycle()
    val newUpdates by viewModel.newUpdates.collectAsStateWithLifecycle()
    val marathon by viewModel.marathon.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()
    val topRated by viewModel.topRated.collectAsStateWithLifecycle()

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (!searching) {
            item(key = "hero") { TrendingHero(state = trending, onOpenAnime = onOpenAnime) }
        }

        item(key = "surprise") {
            SurpriseCard(
                query = query,
                onQueryChange = catalog::onQueryChange,
                onSurprise = { viewModel.surpriseMe()?.let { onOpenAnime(it.malId) } },
            )
        }

        if (searching) {
            item(key = "search-caption") {
                Text(
                    text = "Hasil untuk “${query.trim()}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            animeGridRows(
                state = search,
                watchlistIds = watchlistIds,
                historyIds = historyIds,
                onOpenAnime = onOpenAnime,
                onLoadMore = catalog::loadMoreSearch,
                onRetry = catalog::retrySearch,
                emptyTitle = "Tidak ketemu",
                emptyMessage = "Coba judul, genre, atau nama donghua lain.",
            )
        } else {
            item(key = "categories") { CategoryChips(onOpenList = onOpenList) }

            item(key = "row-ongoing") {
                AnimeRow(
                    title = ListKind.HOT.title,
                    icon = KairoIcons.Fire,
                    state = ongoing,
                    showRank = true,
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = { onOpenList(ListKind.HOT, "") },
                )
            }
            item(key = "row-upcoming") {
                UpcomingRow(
                    state = upcoming,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = { onOpenList(ListKind.UPCOMING, "") },
                )
            }
            item(key = "row-top-leveling") { TopLevelingRow(state = topLeveling) }
            item(key = "row-new") {
                AnimeRow(
                    title = ListKind.RECENT.title,
                    icon = KairoIcons.NewBadge,
                    state = newUpdates,
                    showRank = false,
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = { onOpenList(ListKind.RECENT, "") },
                )
            }
            item(key = "row-marathon") {
                AnimeRow(
                    title = ListKind.COMPLETED.title,
                    icon = KairoIcons.Marathon,
                    state = marathon,
                    showRank = false,
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = { onOpenList(ListKind.COMPLETED, "") },
                )
            }
            item(key = "row-movies") {
                AnimeRow(
                    title = ListKind.MOVIES.title,
                    icon = KairoIcons.Movie,
                    state = movies,
                    showRank = false,
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = { onOpenList(ListKind.MOVIES, "") },
                )
            }
            item(key = "row-top-rated") {
                AnimeRow(
                    title = ListKind.TOP_RATED.title,
                    icon = KairoIcons.Star,
                    state = topRated,
                    showRank = false,
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                    onSeeAll = { onOpenList(ListKind.TOP_RATED, "") },
                )
            }
            item(key = "row-year") { YearRow(onOpenList = onOpenList) }
        }
    }
}

@Composable
private fun TrendingHero(state: PagedState, onOpenAnime: (Int) -> Unit) {
    if (state.items.isEmpty()) {
        if (state.loading) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(230.dp),
                shape = RoundedCornerShape(22.dp),
            )
        }
        return
    }
    val anime = state.items.first()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(230.dp)
            .clip(RoundedCornerShape(22.dp))
            .kairoClickable(onClick = { onOpenAnime(anime.malId) }),
    ) {
        PosterImage(url = anime.imageUrl, contentDescription = anime.title, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.25f to Color.Transparent, 1f to Color(0xF2000000))),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
        ) {
            FlatCard(
                shape = RoundedCornerShape(8.dp),
                color = KairoColors.IceCyan.copy(alpha = 0.85f),
            ) {
                Text(
                    text = "Trending Minggu Ini",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = anime.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.scoreLabel?.let { score ->
                    Icon(KairoIcons.Star, contentDescription = null, tint = KairoColors.Blue, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(score, style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                }
                if (anime.genres.isNotEmpty()) {
                    Text(
                        text = anime.genres.first(),
                        style = MaterialTheme.typography.labelMedium,
                        color = KairoColors.TextSecondary,
                    )
                }
            }
            anime.synopsis?.let { synopsis ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SurpriseCard(
    query: String,
    onQueryChange: (String) -> Unit,
    onSurprise: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .kairoGlow(color = KairoColors.IceCyan, shape = shape, alpha = 0.3f, spread = 10.dp, layers = 3),
        shape = shape,
        fillBrush = Brush.linearGradient(
            listOf(KairoColors.IceCyanDeep.copy(alpha = 0.6f), KairoColors.Blue.copy(alpha = 0.5f)),
        ),
        borderAlpha = 0.5f,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KairoIcons.Dice, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bingung mau nonton apa?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "Biar kami pilihkan judul acak",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Spacer(Modifier.width(8.dp))
                FlatCard(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    onClick = onSurprise,
                ) {
                    Text(
                        text = "Kejutkan aku",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            GlassTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "Cari judul, genre, atau donghua...",
                leadingIcon = KairoIcons.Search,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CategoryChips(onOpenList: (ListKind, String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CategoryTile(
            label = "Donghua",
            accent = Color(0xFFEF5350),
            modifier = Modifier.weight(1f),
            onClick = { onOpenList(ListKind.COUNTRY, "CN") },
        )
        CategoryTile(
            label = "Anime",
            accent = KairoColors.IceCyan,
            modifier = Modifier.weight(1f),
            onClick = { onOpenList(ListKind.COUNTRY, "JP") },
        )
        CategoryTile(
            label = "Movie",
            accent = Color(0xFFFFB74D),
            modifier = Modifier.weight(1f),
            onClick = { onOpenList(ListKind.MOVIES, "") },
        )
    }
}

@Composable
private fun CategoryTile(label: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FlatCard(
        modifier = modifier
            .height(64.dp)
            .kairoGlow(color = accent, shape = RoundedCornerShape(16.dp), alpha = 0.22f, spread = 6.dp, layers = 2),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .height(3.dp)
                    .width(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
        }
    }
}

@Composable
private fun RowHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onSeeAll: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = KairoColors.IceCyan, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onSeeAll != null) {
            Text(
                text = "Lihat semua",
                style = MaterialTheme.typography.labelMedium,
                color = KairoColors.IceCyanSoft,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .kairoClickable(onClick = onSeeAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun AnimeRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    state: PagedState,
    showRank: Boolean,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onOpenAnime: (Int) -> Unit,
    onSeeAll: () -> Unit,
) {
    if (state.items.isEmpty() && !state.loading && state.error == null) return

    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        RowHeader(title = title, icon = icon, onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.items.isEmpty() && state.loading) {
                items(count = 4, key = { "sk-$title-$it" }) {
                    ShimmerBox(
                        modifier = Modifier
                            .width(CardWidth)
                            .aspectRatio(0.56f),
                        shape = RoundedCornerShape(16.dp),
                    )
                }
            } else {
                itemsIndexed(state.items) { index, anime ->
                    Box {
                        AnimeCard(
                            anime = anime,
                            inWatchlist = anime.malId in watchlistIds,
                            hasHistory = anime.malId in historyIds,
                            onClick = { onOpenAnime(anime.malId) },
                            modifier = Modifier.width(CardWidth),
                        )
                        if (showRank && index < 3) {
                            RankBadge(number = index + 1, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingRow(state: PagedState, onOpenAnime: (Int) -> Unit, onSeeAll: () -> Unit) {
    if (state.items.isEmpty() && !state.loading && state.error == null) return

    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        RowHeader(title = ListKind.UPCOMING.title, icon = KairoIcons.Clock, onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.items.isEmpty() && state.loading) {
                items(count = 4, key = { "sk-upcoming-$it" }) {
                    ShimmerBox(modifier = Modifier.width(CardWidth).aspectRatio(0.56f), shape = RoundedCornerShape(16.dp))
                }
            } else {
                items(items = state.items, key = { it.malId }) { anime ->
                    Column(modifier = Modifier.width(CardWidth)) {
                        Box {
                            AnimeCard(
                                anime = anime,
                                inWatchlist = false,
                                hasHistory = false,
                                onClick = { onOpenAnime(anime.malId) },
                            )
                            val days = anime.daysUntilPremiere
                            if (days != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(KairoColors.IceCyan),
                                ) {
                                    Text(
                                        text = if (days <= 0) "Hari ini" else "H-$days",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopLevelingRow(state: TopLevelingState) {
    if (state.top.isEmpty() && !state.loading) return

    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        RowHeader(title = "Top Leveling", icon = KairoIcons.Bolt, onSeeAll = null)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.loading && state.top.isEmpty()) {
                repeat(3) {
                    ShimmerBox(modifier = Modifier.weight(1f).height(84.dp), shape = RoundedCornerShape(16.dp))
                }
            } else {
                state.top.take(3).forEachIndexed { index, profile ->
                    TopLevelingCard(profile = profile, rank = index + 1, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TopLevelingCard(profile: Profile, rank: Int, modifier: Modifier = Modifier) {
    FlatCard(modifier = modifier.height(84.dp), shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box {
                UserAvatar(name = profile.username, avatarUrl = profile.avatarUrl, size = 36.dp)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(KairoColors.IceCyan),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = Color.Black,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = profile.username.ifBlank { "Pengguna" },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${profile.xp} EXP",
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RankBadge(number: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(KairoColors.IceCyan),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$number",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.Black,
        )
    }
}

@Composable
private fun YearRow(onOpenList: (ListKind, String) -> Unit) {
    val currentYear = remember { java.time.Year.now().value }
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        RowHeader(title = ListKind.YEAR.title, icon = KairoIcons.Calendar, onSeeAll = null)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = (currentYear downTo currentYear - 5).toList(), key = { it }) { year ->
                val hue = (year % 6)
                val gradient = YearGradients[hue.mod(YearGradients.size)]
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(gradient))
                        .kairoClickable(onClick = { onOpenList(ListKind.YEAR, year.toString()) })
                        .padding(12.dp),
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                        Text(
                            text = "Rilis",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Text(
                            text = "$year",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

private val YearGradients = listOf(
    listOf(Color(0xFF1C8FE0), Color(0xFF0F3D63)),
    listOf(Color(0xFF2E7D6B), Color(0xFF0F3D34)),
    listOf(Color(0xFF6A4FB8), Color(0xFF2A1B57)),
    listOf(Color(0xFFB8604F), Color(0xFF5A2318)),
    listOf(Color(0xFF4F6FB8), Color(0xFF1B2A57)),
    listOf(Color(0xFF4FA6B8), Color(0xFF123A41)),
)

/** Menambahkan state [PagedState] ke LazyColumn sebagai baris-baris berisi 3 kartu (dipakai untuk hasil pencarian). */
private fun LazyListScope.animeGridRows(
    state: PagedState,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onOpenAnime: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    emptyTitle: String,
    emptyMessage: String,
) {
    when {
        state.items.isEmpty() && state.loading -> {
            items(count = 2, key = { "search-sk-$it" }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(3) {
                        ShimmerBox(modifier = Modifier.weight(1f).aspectRatio(0.56f), shape = RoundedCornerShape(16.dp))
                    }
                }
            }
        }

        state.items.isEmpty() && state.error != null -> {
            item(key = "search-error") {
                com.kairoplay.app.ui.components.StateMessage(
                    icon = KairoIcons.Offline,
                    title = "Gagal memuat",
                    message = state.error,
                    actionLabel = "Coba lagi",
                    onAction = onRetry,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }

        state.items.isEmpty() -> {
            item(key = "search-empty") {
                com.kairoplay.app.ui.components.StateMessage(
                    icon = KairoIcons.Search,
                    title = emptyTitle,
                    message = emptyMessage,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }

        else -> {
            val rows = state.items.chunked(3)
            items(count = rows.size, key = { "search-row-$it" }) { rowIndex ->
                val row = rows[rowIndex]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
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
                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
                if (rowIndex == rows.lastIndex && (state.hasNext || state.appending || state.appendError != null)) {
                    LaunchedEffect(state.items.size) { onLoadMore() }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab "Genres"
// ---------------------------------------------------------------------------------------------

@Composable
private fun GenresTab(contentPadding: PaddingValues, onOpenList: (ListKind, String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 108.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        gridItems(items = Genres.all, key = { it.label }) { spec ->
            FlatCard(
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(14.dp),
                onClick = { onOpenList(ListKind.GENRE, spec.label) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = spec.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab "A-Z"
// ---------------------------------------------------------------------------------------------

@Composable
private fun AlphabetTab(
    viewModel: ExploreViewModel,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
) {
    LaunchedEffect(Unit) { viewModel.ensureAlphabetical() }
    val state by viewModel.alphabetical.collectAsStateWithLifecycle()
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()

    AnimeGrid(
        state = state,
        gridState = gridState,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        watchlistIds = watchlistIds,
        historyIds = historyIds,
        onAnimeClick = { onOpenAnime(it.malId) },
        onLoadMore = { viewModel.loadAlphabetical(append = true) },
        onRetry = { viewModel.loadAlphabetical(append = false) },
        emptyTitle = "Belum ada data",
        emptyMessage = "Coba lagi beberapa saat lagi.",
    )
}
