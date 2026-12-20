package com.kairoplay.app.ui.home

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.ui.theme.kairoGlow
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.R
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.Genres
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.social.ChatMessage
import com.kairoplay.app.data.social.Cosmetic
import com.kairoplay.app.data.social.UserCosmetic
import com.kairoplay.app.ui.components.AnimeCard
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTag
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.MiniScore
import com.kairoplay.app.ui.components.NewBadge
import com.kairoplay.app.ui.components.PollWhileStarted
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.SectionError
import com.kairoplay.app.ui.components.SectionHeader
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.StatusPill
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.list.ListKind
import com.kairoplay.app.ui.main.CatalogViewModel
import com.kairoplay.app.ui.main.ContinueWatchingRow
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.ui.main.ProgressTrack
import com.kairoplay.app.ui.main.TypeFilter
import com.kairoplay.app.ui.premium.SocialInfoViewModel
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.wallet.CurrencyChip
import com.kairoplay.app.ui.wallet.DiamondColor
import com.kairoplay.app.ui.wallet.KeyColor
import com.kairoplay.app.ui.wallet.WalletUiState
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatThousands
import kotlinx.coroutines.delay

private const val COLUMNS = 3
private const val RECENT_STEP = 12
private const val COMPLETED_COUNT = 12
private const val GENRE_ROW_COUNT = 10
private const val BANNER_COUNT = 5
private const val BANNER_AUTOPLAY_MS = 5_000L
private val GenreCardWidth = 150.dp

/**
 * Beranda panjang ala aplikasi referensi: kartu profil, kolom cari (menempel di atas saat digulir),
 * banner carousel, Terakhir Ditonton, New Update Anime, Genres, Hot Anime, Completed Anime, lalu
 * bagian per genre. Saat kolom cari berisi ≥ 2 huruf, isi Beranda diganti hasil pencarian.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun HomeContent(
    viewModel: HomeViewModel,
    catalog: CatalogViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    displayName: String,
    onOpenAnime: (Int) -> Unit,
    onResume: (HistoryItem) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenSubscribed: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenList: (kind: ListKind, genre: String) -> Unit,
    social: SocialInfoViewModel,
    onOpenPremium: () -> Unit,
    wallet: WalletUiState,
    onOpenWallet: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenClan: () -> Unit,
) {
    val socialState by social.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val hot by viewModel.hot.collectAsStateWithLifecycle()
    val completed by viewModel.completed.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()
    // Banner hasil gacha yang dipasang pengguna (lihat Style Shop): ditampilkan di kartu profil atas,
    // sama seperti yang tampil di layar Profil — "dipasang di profil dan di menu awal bagian atas".
    val equippedBanner = remember(socialState.me?.equippedBannerId, socialState.ownedCosmetics) {
        socialState.ownedCosmetics.find { it.cosmeticId == socialState.me?.equippedBannerId }?.cosmetics
    }

    val query by catalog.query.collectAsStateWithLifecycle()
    val filter by catalog.filter.collectAsStateWithLifecycle()
    val search by catalog.search.collectAsStateWithLifecycle()
    val trimmed = query.trim()
    val searching = trimmed.length >= 2

    var recentVisible by rememberSaveable { mutableIntStateOf(RECENT_STEP) }

    // Strip chat Global: ambil pesan terbaru tiap 30 detik selama Beranda terlihat.
    PollWhileStarted(intervalMs = 30_000L, key = socialState.configured) { social.refreshLatest() }

    // Mulai/berhenti mencari -> kembali ke atas supaya hasil (atau Beranda) terlihat dari awal.
    LaunchedEffect(searching) { listState.scrollToItem(0) }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (!searching) {
            item(key = "profile") {
                ProfileCard(
                    displayName = socialState.me?.username?.takeIf { it.isNotBlank() } ?: displayName,
                    avatarUrl = socialState.me?.avatarUrl,
                    premium = socialState.me?.premiumActive == true,
                    equippedBanner = equippedBanner,
                    stats = stats,
                    onOpenProfile = onOpenProfile,
                    onOpenNotifications = onOpenSubscribed,
                )
            }
        }

        // Kolom cari menempel di atas saat daftar digulir.
        stickyHeader(key = "search") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KairoColors.BgTop)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassTextField(
                        value = query,
                        onValueChange = catalog::onQueryChange,
                        placeholder = "Cari Anime Di Sini",
                        leadingIcon = KairoIcons.Search,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                        height = 52.dp,
                        modifier = Modifier.weight(1f),
                    )
                    if (query.isEmpty()) {
                        Spacer(Modifier.width(10.dp))
                        FlatCard(
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(26.dp),
                            onClick = onOpenClan,
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = KairoIcons.Clan,
                                    contentDescription = null,
                                    tint = KairoColors.Success,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Clan",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = KairoColors.TextPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (searching) {
            item(key = "search-filters") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    items(TypeFilter.entries) { option ->
                        GlassChip(
                            label = option.label,
                            selected = option == filter,
                            onClick = { catalog.onFilterChange(option) },
                        )
                    }
                }
            }
            item(key = "search-caption") {
                Text(
                    text = "Hasil untuk “$trimmed”",
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            posterSection(
                keyPrefix = "search",
                state = search,
                maxItems = Int.MAX_VALUE,
                skeletonRows = 3,
                watchlistIds = watchlistIds,
                historyIds = historyIds,
                onOpenAnime = onOpenAnime,
                onRetry = catalog::retrySearch,
                emptyText = "Tidak ada anime untuk “$trimmed”. Coba kata kunci atau filter lain.",
            )
            if (search.items.isNotEmpty() && (search.hasNext || search.appending || search.appendError != null)) {
                item(key = "search-more") {
                    LaunchedEffect(search.items.size) { catalog.loadMoreSearch() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (search.appendError != null && !search.appending) {
                            GlassButton(
                                text = "Gagal memuat — coba lagi",
                                icon = KairoIcons.Retry,
                                primary = false,
                                height = 44.dp,
                                onClick = catalog::loadMoreSearch,
                            )
                        } else {
                            CircularProgressIndicator(
                                color = KairoColors.IceCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // ---------- Banner ----------
        item(key = "banner") {
            BannerCarousel(
                state = banner,
                onOpenAnime = onOpenAnime,
                onRetry = viewModel::loadBanner,
            )
        }

        // ---------- Strip Premium ----------
        item(key = "premium-strip") {
            PremiumStrip(
                active = wallet.isPremium || socialState.me?.premiumActive == true,
                price = "",
                onClick = onOpenPremium,
            )
        }

        // ---------- Dompet: diamond, key, kotak harian ----------
        item(key = "wallet-strip") {
            WalletStrip(wallet = wallet, onClick = onOpenWallet)
        }

        // ---------- Terakhir Ditonton ----------
        if (history.isNotEmpty()) {
            item(key = "continue-header") {
                SectionHeader(
                    title = "Terakhir Ditonton",
                    actionLabel = "Lihat Lainnya",
                    onAction = onOpenHistory,
                    topPadding = 22.dp,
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

        // ---------- Strip chat Global ----------
        if (socialState.configured) {
            item(key = "global-strip") {
                GlobalChatStrip(message = socialState.latestMessage, onClick = onOpenChat)
            }
        }

        // ---------- New Update Anime ----------
        item(key = "recent-header") {
            SectionHeader(
                title = "New Update Anime",
                actionLabel = "Lihat Jadwal",
                onAction = onOpenSchedule,
                topPadding = 24.dp,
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
                    title = "${spec.label} Anime",
                    actionLabel = "Lihat Genre",
                    onAction = { onOpenList(ListKind.GENRE, spec.label) },
                    topPadding = 28.dp,
                )
            }
            item(key = "genre-row-${spec.label}") {
                GenreRow(
                    state = genres[spec.label] ?: PagedState(),
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                    onRetry = { viewModel.loadGenre(spec) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Kartu profil
// ---------------------------------------------------------------------------------------------

@Composable
private fun ProfileCard(
    displayName: String,
    avatarUrl: String?,
    premium: Boolean,
    equippedBanner: Cosmetic?,
    stats: ProfileStats,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    // Glow lebih kuat memakai warna banner yang dipasang (kalau ada) — biar kartu profil atas Beranda
    // terasa personal, senada dengan banner yang sama di layar Profil.
    val glowColor = equippedBanner?.let { hexColor(it.accentFrom, KairoColors.IceCyan) } ?: KairoColors.IceCyan
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 4.dp)
            .kairoGlow(color = glowColor, shape = RoundedCornerShape(24.dp), alpha = 0.2f, spread = 10.dp),
        shape = RoundedCornerShape(24.dp),
        tintAlpha = 0.06f,
        borderAlpha = 0.45f,
        shadowElevation = 10.dp,
        onClick = onOpenProfile,
    ) {
        Column {
            if (equippedBanner != null) {
                val bannerBrush = Brush.linearGradient(
                    listOf(
                        hexColor(equippedBanner.accentFrom, KairoColors.IceCyan),
                        hexColor(equippedBanner.accentTo, KairoColors.IceCyanDeep),
                    ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(bannerBrush, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Text(
                        text = equippedBanner.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        name = displayName,
                        avatarUrl = avatarUrl,
                        size = 62.dp,
                        premium = premium,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = KairoColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(text = stats.rank.uppercase(), background = KairoColors.Teal, contentColor = KairoColors.OnCyan)
                            StatusPill(text = "Lvl. ${stats.level}", background = Color(0xFF4B5563))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(KairoColors.SurfaceHigh)
                            .kairoClickable(onClick = onOpenNotifications),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KairoIcons.Bell,
                            contentDescription = "Subscribed dan notifikasi",
                            tint = KairoColors.TextPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "EXP",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = KairoColors.TextTertiary,
                    )
                    Spacer(Modifier.width(10.dp))
                    ProgressTrack(
                        progress = stats.levelProgress,
                        modifier = Modifier.weight(1f),
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "${formatThousands(stats.xpIntoLevel)} / ${formatThousands(stats.xpForNextLevel)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = KairoColors.TextPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun hexColor(hex: String, fallback: Color): Color = try {
    Color(AndroidColor.parseColor(hex))
} catch (e: IllegalArgumentException) {
    fallback
}

// ---------------------------------------------------------------------------------------------
// Strip Premium & chat Global
// ---------------------------------------------------------------------------------------------

@Composable
private fun WalletStrip(wallet: WalletUiState, onClick: () -> Unit) {
    FlatCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CurrencyChip(icon = KairoIcons.Diamond, tint = DiamondColor, value = wallet.wallet.diamonds)
            CurrencyChip(icon = KairoIcons.Key, tint = KeyColor, value = wallet.wallet.keys)
            Spacer(Modifier.weight(1f))
            Box(contentAlignment = Alignment.TopEnd) {
                StatusPill(
                    text = if (wallet.canClaim) "Klaim Kotak Harian" else "Dompet",
                    background = if (wallet.canClaim) KairoColors.Blue else KairoColors.SurfaceHigh,
                )
                if (wallet.canClaim) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(KairoColors.Danger),
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumStrip(active: Boolean, price: String, onClick: () -> Unit) {
    FlatCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF15233F),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(KairoColors.Blue)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = KairoIcons.Premium,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Premium",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = when {
                    active -> "Premium aktif. Terima kasih!"
                    else -> "Nonton tanpa key, bebas iklan, bingkai avatar emas"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = KairoIcons.ChevronRight,
                contentDescription = null,
                tint = KairoColors.Blue,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun GlobalChatStrip(message: ChatMessage?, onClick: () -> Unit) {
    FlatCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 18.dp),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1B2B45))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = KairoIcons.Chat,
                    contentDescription = null,
                    tint = KairoColors.IceCyanSoft,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Global",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.IceCyanSoft,
                )
            }
            Spacer(Modifier.width(12.dp))
            if (message != null) {
                UserAvatar(
                    name = message.profiles?.username.orEmpty(),
                    avatarUrl = message.profiles?.avatarUrl,
                    size = 30.dp,
                    premium = message.profiles?.premiumActive == true,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = (message.profiles?.username ?: "Pengguna") + ": " + message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text = "Mulai obrolan di chat Global",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Icon(
                imageVector = KairoIcons.ChevronRight,
                contentDescription = null,
                tint = KairoColors.TextSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Banner carousel
// ---------------------------------------------------------------------------------------------

@Composable
private fun BannerCarousel(
    state: PagedState,
    onOpenAnime: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    val ranked = state.items.mapIndexed { index, anime -> (index + 1) to anime }
    val withBanner = ranked.filter { it.second.bannerUrl != null }
    val slides = (if (withBanner.size >= 3) withBanner else ranked).take(BANNER_COUNT)

    when {
        slides.isEmpty() && state.error != null -> {
            Box(modifier = Modifier.padding(top = 8.dp)) {
                SectionError(message = state.error, onRetry = onRetry)
            }
        }

        slides.isEmpty() -> {
            ShimmerBox(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .aspectRatio(BannerAspect),
                shape = RoundedCornerShape(22.dp),
            )
        }

        else -> {
            val pager = rememberPagerState(pageCount = { slides.size })
            LaunchedEffect(slides.size) {
                if (slides.size > 1) {
                    while (true) {
                        delay(BANNER_AUTOPLAY_MS)
                        pager.animateScrollToPage((pager.currentPage + 1) % slides.size)
                    }
                }
            }
            Column(modifier = Modifier.padding(top = 8.dp)) {
                HorizontalPager(
                    state = pager,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp,
                ) { page ->
                    val (rank, anime) = slides[page]
                    BannerSlide(rank = rank, anime = anime, onClick = { onOpenAnime(anime.malId) })
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    repeat(slides.size) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 5.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == pager.currentPage) KairoColors.Blue else Color.White.copy(alpha = 0.25f),
                                ),
                        )
                    }
                }
            }
        }
    }
}

private const val BannerAspect = 2.1f

@Composable
private fun BannerSlide(rank: Int, anime: Anime, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(BannerAspect)
            .clip(shape)
            .kairoClickable(onClick = onClick),
    ) {
        PosterImage(
            url = anime.bannerUrl ?: anime.imageUrl,
            contentDescription = anime.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color(0xE6000000),
                    ),
                ),
        )
        Text(
            text = "#$rank",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 12.dp),
        )
        anime.popularity?.let { count ->
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = KairoIcons.Eye,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatThousands(count),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
        Text(
            text = anime.title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Baris horizontal per genre
// ---------------------------------------------------------------------------------------------

@Composable
private fun GenreRow(
    state: PagedState,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onOpenAnime: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    val error = state.error
    when {
        state.items.isEmpty() && error != null -> SectionError(message = error, onRetry = onRetry)

        state.items.isEmpty() -> LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            userScrollEnabled = false,
        ) {
            items(count = 3) {
                ShimmerBox(
                    modifier = Modifier
                        .width(GenreCardWidth)
                        .aspectRatio(0.56f),
                    shape = RoundedCornerShape(16.dp),
                )
            }
        }

        else -> LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = state.items.take(GENRE_ROW_COUNT), key = { it.malId }) { anime ->
                AnimeCard(
                    anime = anime,
                    inWatchlist = anime.malId in watchlistIds,
                    hasHistory = anime.malId in historyIds,
                    onClick = { onOpenAnime(anime.malId) },
                    modifier = Modifier.width(GenreCardWidth),
                )
            }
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
    emptyText: String = "Belum ada anime di bagian ini.",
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
                    text = emptyText,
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

// ---------------------------------------------------------------------------------------------
// Chip genre
// ---------------------------------------------------------------------------------------------

@Composable
private fun GenreChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(KairoColors.Surface)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = KairoColors.TextPrimary,
            maxLines = 1,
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
            .kairoClickable(onClick = onClick)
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
                .background(Color(0xFFFFB300))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF1B1300),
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
