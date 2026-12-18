package com.kairoplay.app.ui.profile

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.social.AchievementDef
import com.kairoplay.app.data.social.Achievements
import com.kairoplay.app.data.social.Clan
import com.kairoplay.app.data.social.Comment
import com.kairoplay.app.data.social.Cosmetic
import com.kairoplay.app.data.social.MyRank
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.UserCosmetic
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.leaderboard.LeaderboardKind
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatRelativeTime

private enum class PublicProfileTab(val label: String) {
    Peringkat("Peringkat"),
    Kolektor("Kolektor"),
    Achievement("Achievement"),
    Aktivitas("Aktivitas"),
}

private enum class ActivityFilter(val label: String) {
    Semua("Semua"),
    Tontonan("Tontonan"),
    Komentar("Komentar"),
    Favorit("Favorit"),
}

@Composable
fun PublicProfileScreen(
    onBack: () -> Unit,
    viewModel: PublicProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(PublicProfileTab.Peringkat) }
    var activityFilter by remember { mutableStateOf(ActivityFilter.Semua) }
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Profil Publik", onBack = onBack)

            if (!state.loggedIn) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Masuk dulu untuk melihat profil publik kamu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    UserAvatar(
                        name = me?.username.orEmpty(),
                        avatarUrl = me?.avatarUrl,
                        size = 72.dp,
                        premium = me?.premiumActive == true,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = me?.username?.takeIf { it.isNotBlank() } ?: "Pengguna",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = KairoColors.TextPrimary,
                    )
                    me?.bio?.takeIf { it.isNotBlank() }?.let { bio ->
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp, start = 32.dp, end = 32.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Level ${me?.level ?: 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = KairoColors.IceCyan,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PublicProfileTab.values().forEach { t ->
                        GlassChip(label = t.label, selected = tab == t, onClick = { tab = t })
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = navInset + 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (tab) {
                        PublicProfileTab.Peringkat -> PeringkatTab(ranks = state.ranks)
                        PublicProfileTab.Kolektor -> KolektorTab(
                            owned = state.ownedCosmetics,
                            total = state.catalogTotal,
                        )
                        PublicProfileTab.Achievement -> AchievementTab(
                            me = me,
                            stats = stats,
                            commentsCount = state.commentsCount,
                            ownedCount = state.ownedCosmetics.size,
                            clan = state.clan,
                            claiming = state.claiming,
                            claimError = state.claimError,
                            onClaim = viewModel::claimAchievement,
                            onDismissError = viewModel::clearClaimError,
                        )
                        PublicProfileTab.Aktivitas -> AktivitasTab(
                            filter = activityFilter,
                            onFilterChange = { activityFilter = it },
                            history = history,
                            comments = state.comments,
                            watchlist = watchlist,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun PeringkatTab(ranks: Map<LeaderboardKind, MyRank?>) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Peringkat Saya",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KairoColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Posisi kamu di semua papan peringkat KairoPlay, sepanjang waktu.",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextTertiary,
            )
        }
    }
    LeaderboardKind.values().forEach { kind ->
        RankRow(kind = kind, rank = ranks[kind])
    }
}

@Composable
private fun RankRow(kind: LeaderboardKind, rank: MyRank?) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = KairoIcons.Medal,
                contentDescription = null,
                tint = if (rank != null) KairoColors.IceCyan else KairoColors.TextTertiary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = kind.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KairoColors.TextPrimary,
                )
                Text(
                    text = if (rank != null) "Peringkat #${rank.rank} dari ${rank.total}" else "Belum masuk peringkat",
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextTertiary,
                )
            }
            if (rank != null) {
                Text(
                    text = formatCompactNumber(rank.value),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = KairoColors.IceCyan,
                )
            }
        }
    }
}

@Composable
private fun KolektorTab(owned: List<UserCosmetic>, total: Int) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Kolektor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KairoColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${owned.size} / $total kosmetik dikoleksi",
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.IceCyan,
            )
        }
    }

    if (owned.isEmpty()) {
        EmptyHint(text = "Belum ada kosmetik yang dikoleksi. Kunjungi Style Shop atau coba Gacha Banner untuk mulai mengoleksi.")
    } else {
        owned.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { uc -> CosmeticTile(cosmetic = uc.cosmetics, modifier = Modifier.weight(1f)) }
                repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CosmeticTile(cosmetic: Cosmetic?, modifier: Modifier = Modifier) {
    FlatCard(modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        brush = Brush.linearGradient(
                            listOf(
                                hexColor(cosmetic?.accentFrom, KairoColors.IceCyan),
                                hexColor(cosmetic?.accentTo, KairoColors.Blue),
                            ),
                        ),
                        shape = CircleShape,
                    ),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = cosmetic?.title ?: "-",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = KairoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            cosmetic?.subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AchievementTab(
    me: Profile?,
    stats: ProfileStats,
    commentsCount: Int,
    ownedCount: Int,
    clan: Clan?,
    claiming: Set<String>,
    claimError: String?,
    onClaim: (String) -> Unit,
    onDismissError: () -> Unit,
) {
    val claimedIds = me?.claimedAchievements.orEmpty().toSet()

    claimError?.let { message ->
        FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.Danger,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tutup",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.TextSecondary,
                    modifier = Modifier.clickable(onClick = onDismissError).padding(4.dp),
                )
            }
        }
    }

    Achievements.all.forEach { def ->
        AchievementRow(
            def = def,
            claimed = def.id in claimedIds,
            eligible = isAchievementEligible(def.id, me, stats, commentsCount, ownedCount, clan),
            claiming = def.id in claiming,
            onClaim = { onClaim(def.id) },
        )
    }
}

private fun isAchievementEligible(
    id: String,
    me: Profile?,
    stats: ProfileStats,
    commentsCount: Int,
    ownedCount: Int,
    clan: Clan?,
): Boolean = when (id) {
    "nonton_10_episode" -> stats.completedEpisodes >= 10
    "streak_7_hari" -> (me?.checkinStreak ?: 0) >= 7
    "komentator_pertama" -> commentsCount >= 1
    "kolektor_pemula" -> ownedCount >= 1
    "leveling_5" -> (me?.level ?: 1) >= 5
    "anggota_clan" -> clan != null
    else -> false
}

@Composable
private fun AchievementRow(
    def: AchievementDef,
    claimed: Boolean,
    eligible: Boolean,
    claiming: Boolean,
    onClaim: () -> Unit,
) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = KairoIcons.Medal,
                contentDescription = null,
                tint = when {
                    claimed -> KairoColors.IceCyan
                    eligible -> KairoColors.TextPrimary
                    else -> KairoColors.TextTertiary
                },
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = def.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (claimed || eligible) KairoColors.TextPrimary else KairoColors.TextTertiary,
                )
                Text(
                    text = def.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextTertiary,
                )
                Text(
                    text = "+${def.koin} koin",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.IceCyanSoft,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            when {
                claimed -> Icon(
                    imageVector = KairoIcons.CheckCircle,
                    contentDescription = "Sudah diklaim",
                    tint = KairoColors.IceCyan,
                    modifier = Modifier.size(22.dp),
                )
                eligible -> FlatButton(
                    text = if (claiming) "..." else "Klaim",
                    onClick = onClaim,
                    enabled = !claiming,
                    primary = true,
                )
                else -> Icon(
                    imageVector = KairoIcons.Lock,
                    contentDescription = "Belum terbuka",
                    tint = KairoColors.TextTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AktivitasTab(
    filter: ActivityFilter,
    onFilterChange: (ActivityFilter) -> Unit,
    history: List<HistoryItem>,
    comments: List<Comment>,
    watchlist: List<Anime>,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ActivityFilter.values().forEach { f ->
            GlassChip(label = f.label, selected = filter == f, onClick = { onFilterChange(f) })
        }
    }

    val isEmpty = history.isEmpty() && comments.isEmpty() && watchlist.isEmpty()

    when (filter) {
        ActivityFilter.Semua -> {
            if (isEmpty) {
                EmptyHint(text = "Belum ada aktivitas. Mulai nonton, berkomentar, atau tambah anime favorit.")
            } else {
                if (history.isNotEmpty()) {
                    ActivityGroupHeader(text = "Tontonan Terbaru")
                    history.take(5).forEach { HistoryRow(it) }
                }
                if (comments.isNotEmpty()) {
                    ActivityGroupHeader(text = "Komentar Terbaru")
                    comments.take(5).forEach { CommentRow(it) }
                }
                if (watchlist.isNotEmpty()) {
                    ActivityGroupHeader(text = "Favorit")
                    watchlist.take(5).forEach { WatchlistRow(it) }
                }
            }
        }
        ActivityFilter.Tontonan -> {
            if (history.isEmpty()) EmptyHint(text = "Belum ada riwayat tontonan.")
            else history.forEach { HistoryRow(it) }
        }
        ActivityFilter.Komentar -> {
            if (comments.isEmpty()) EmptyHint(text = "Belum ada komentar.")
            else comments.forEach { CommentRow(it) }
        }
        ActivityFilter.Favorit -> {
            if (watchlist.isEmpty()) EmptyHint(text = "Belum ada anime favorit.")
            else watchlist.forEach { WatchlistRow(it) }
        }
    }
}

@Composable
private fun ActivityGroupHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = KairoColors.TextSecondary,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
    )
}

@Composable
private fun HistoryRow(item: HistoryItem) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = KairoIcons.Play,
                contentDescription = null,
                tint = KairoColors.IceCyan,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.anime.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KairoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Episode ${item.lastEpisode} • ${(item.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextTertiary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatRelativeTime(item.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextTertiary,
            )
        }
    }
}

@Composable
private fun CommentRow(comment: Comment) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KairoIcons.Chat,
                    contentDescription = null,
                    tint = KairoColors.IceCyan,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = comment.animeTitle.ifBlank { "Anime" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KairoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatRelativeTime(comment.createdMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                )
            }
            if (comment.episode > 0) {
                Text(
                    text = "Episode ${comment.episode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun WatchlistRow(anime: Anime) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = KairoIcons.Watchlist,
                contentDescription = null,
                tint = KairoColors.IceCyan,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KairoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = listOfNotNull(anime.type, anime.year?.toString()).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = KairoColors.TextTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        )
    }
}

private fun hexColor(hex: String?, fallback: Color): Color = try {
    if (hex.isNullOrBlank()) fallback else Color(AndroidColor.parseColor(hex))
} catch (e: Exception) {
    fallback
}

private fun formatCompactNumber(value: Long): String = when {
    value >= 1_000_000 -> {
        val v = value / 1_000_000.0
        if (v % 1.0 == 0.0) "${v.toInt()}M" else "%.1fM".format(v)
    }
    value >= 1_000 -> {
        val v = value / 1_000.0
        if (v % 1.0 == 0.0) "${v.toInt()}K" else "%.1fK".format(v)
    }
    else -> value.toString()
}
