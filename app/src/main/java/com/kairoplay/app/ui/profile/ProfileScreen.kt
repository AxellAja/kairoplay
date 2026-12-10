package com.kairoplay.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.model.Subscription
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassIconButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.main.ProgressTrack
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatRelativeTime

/**
 * Profil lokal bergaya kaca: level & XP (dari jam menonton), statistik, anime yang di-subscribe
 * untuk notifikasi episode baru, dan riwayat terbaru. Semua data tersimpan di perangkat.
 */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenAnime: (Int) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
    accountViewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Profil", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = navInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "account") {
                    AccountSection(
                        state = account,
                        viewModel = accountViewModel,
                        onOpenAuth = onOpenAuth,
                        onOpenClan = onOpenClan,
                        onOpenPremium = onOpenPremium,
                        onOpenDonate = onOpenDonate,
                        onOpenSettings = onOpenSettings,
                    )
                }

                item(key = "level") { LevelCard(stats) }

                item(key = "stats") { StatsGrid(stats) }

                item(key = "subs-title") {
                    SectionTitle(
                        title = "Notifikasi episode baru",
                        subtitle = "Anime yang Anda subscribe dicek otomatis tiap beberapa jam.",
                    )
                }
                if (subscriptions.isEmpty()) {
                    item(key = "subs-empty") {
                        EmptyNote("Belum ada. Tekan ikon lonceng di halaman detail anime untuk subscribe.")
                    }
                } else {
                    items(items = subscriptions, key = { "sub-${it.malId}" }) { subscription ->
                        SubscriptionRow(
                            subscription = subscription,
                            onOpen = { onOpenAnime(subscription.malId) },
                            onUnsubscribe = { viewModel.unsubscribe(subscription.malId) },
                        )
                    }
                }

                if (recent.isNotEmpty()) {
                    item(key = "recent-title") { SectionTitle(title = "Terakhir ditonton") }
                    items(items = recent, key = { "recent-${it.anime.malId}" }) { item ->
                        RecentRow(item = item, onOpen = { onOpenAnime(item.anime.malId) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelCard(stats: ProfileStats) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tint = KairoColors.IceCyan,
        tintAlpha = 0.07f,
        borderAlpha = 0.6f,
        shadowElevation = 12.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassSurface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    tint = KairoColors.IceCyan,
                    tintAlpha = 0.2f,
                    borderAlpha = 0.8f,
                    shadowElevation = 10.dp,
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KairoIcons.Person,
                        contentDescription = null,
                        tint = KairoColors.IceCyanSoft,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stats.rank.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = KairoColors.IceCyan,
                    )
                    Text(
                        text = "Level ${stats.level}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = KairoColors.TextPrimary,
                    )
                }
                Icon(
                    imageVector = KairoIcons.Bolt,
                    contentDescription = null,
                    tint = KairoColors.IceCyanSoft,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${stats.xp} XP",
                    style = MaterialTheme.typography.titleSmall,
                    color = KairoColors.IceCyanSoft,
                )
            }
            Spacer(Modifier.height(18.dp))
            ProgressTrack(progress = stats.levelProgress)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${stats.xpIntoLevel} / ${stats.xpForNextLevel} XP menuju Level ${stats.level + 1}",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Naik level dengan menonton anime: 1 XP per menit + 20 XP tiap episode selesai.",
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextTertiary,
            )
        }
    }
}

@Composable
private fun StatsGrid(stats: ProfileStats) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(KairoIcons.CheckCircle, "${stats.completedEpisodes}", "Episode selesai")
            StatTile(KairoIcons.Speed, stats.watchedHoursLabel, "Jam menonton")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(KairoIcons.Movie, "${stats.watchedTitles}", "Judul ditonton")
            StatTile(KairoIcons.Watchlist, "${stats.watchlistCount}", "Di watchlist")
        }
    }
}

@Composable
private fun RowScope.StatTile(icon: ImageVector, value: String, label: String) {
    GlassSurface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(22.dp),
        tintAlpha = 0.07f,
        shadowElevation = 6.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KairoColors.IceCyanSoft,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = KairoColors.TextPrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = KairoColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = KairoColors.TextPrimary,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextTertiary,
            )
        }
    }
}

@Composable
private fun EmptyNote(text: String) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        tintAlpha = 0.05f,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = KairoColors.TextSecondary,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun SubscriptionRow(
    subscription: Subscription,
    onOpen: () -> Unit,
    onUnsubscribe: () -> Unit,
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        tintAlpha = 0.07f,
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterImage(
                url = subscription.imageUrl,
                contentDescription = subscription.title,
                modifier = Modifier
                    .width(46.dp)
                    .height(66.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subscription.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = KairoColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (subscription.knownEpisodes > 0) {
                        "Dipantau • episode terakhir ${subscription.knownEpisodes}"
                    } else {
                        "Dipantau • menyiapkan acuan episode"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.IceCyanSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = KairoIcons.BellActive,
                contentDescription = "Berhenti subscribe ${subscription.title}",
                onClick = onUnsubscribe,
                size = 40.dp,
                active = true,
            )
        }
    }
}

@Composable
private fun RecentRow(item: HistoryItem, onOpen: () -> Unit) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        tintAlpha = 0.06f,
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
                    .width(46.dp)
                    .height(66.dp)
                    .clip(RoundedCornerShape(12.dp)),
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
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Episode ${item.lastEpisode} • ${formatRelativeTime(item.updatedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
