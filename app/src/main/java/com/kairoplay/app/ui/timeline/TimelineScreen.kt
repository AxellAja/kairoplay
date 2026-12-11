package com.kairoplay.app.ui.timeline

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.R
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.social.Comment
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.ProfileBadges
import com.kairoplay.app.ui.components.SectionError
import com.kairoplay.app.ui.components.StatBox
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.components.UserNameLine
import com.kairoplay.app.ui.main.ProgressTrack
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatRelativeTime
import com.kairoplay.app.util.formatThousands

/**
 * Tab Timeline: header akun (avatar, level, EXP, jumlah komentar, clan) lalu aliran komentar terbaru
 * dari semua anime. Mengetuk anime atau "Balasan" membuka halaman detail anime tempat komentar itu ditulis.
 */
@Composable
fun TimelineContent(
    viewModel: TimelineViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
    onLogin: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "header") {
            AccountHeader(
                state = state,
                stats = stats,
                onLogin = onLogin,
                onOpenProfile = onOpenProfile,
                onOpenClan = onOpenClan,
                onOpenSettings = onOpenSettings,
            )
        }

        state.notice?.let { message ->
            item(key = "notice") {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.IceCyanSoft,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .kairoClickable(onClick = viewModel::dismissNotice),
                )
            }
        }

        if (!state.configured) {
            item(key = "unconfigured") {
                Text(
                    text = "Timeline menampilkan komentar dari semua pengguna. Hubungkan server akun untuk mengaktifkannya.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            when {
                state.loading && state.items.isEmpty() -> item(key = "loading") {
                    Text(
                        text = "Memuat Timeline…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }

                state.error != null && state.items.isEmpty() -> item(key = "error") {
                    SectionError(message = state.error.orEmpty(), onRetry = viewModel::load)
                }

                state.items.isEmpty() -> item(key = "empty") {
                    Text(
                        text = "Belum ada komentar. Buka halaman anime lalu tulis komentar pertama; komentar dari semua anime muncul di sini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }

                else -> {
                    items(items = state.items, key = { "tl-${it.id}" }) { comment ->
                        TimelineCard(
                            comment = comment,
                            replyCount = state.replyCounts[comment.id] ?: 0,
                            canDelete = state.me?.id == comment.userId || state.me?.isAdmin == true,
                            canReport = state.loggedIn && state.me?.id != comment.userId,
                            onOpenAnime = { onOpenAnime(comment.animeId) },
                            onDelete = { viewModel.delete(comment) },
                            onReport = { viewModel.report(comment) },
                            onBlock = { viewModel.blockAuthor(comment) },
                        )
                    }
                    if (state.canLoadMore) {
                        item(key = "more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                FlatButton(
                                    text = if (state.loadingMore) "Memuat…" else "Muat lebih banyak",
                                    onClick = viewModel::loadMore,
                                    primary = false,
                                    enabled = !state.loadingMore,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountHeader(
    state: TimelineUiState,
    stats: ProfileStats,
    onLogin: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val me = state.me
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (!state.loggedIn) {
            FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.kairo_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gabung komunitas",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = KairoColors.TextPrimary,
                        )
                        Text(
                            text = if (state.configured) {
                                "Masuk untuk berkomentar, chat, dan bikin clan."
                            } else {
                                "Server akun belum diatur."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextSecondary,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    if (state.configured) {
                        FlatButton(text = "Masuk", onClick = onLogin)
                    } else {
                        FlatButton(text = "Atur", onClick = onOpenSettings, primary = false)
                    }
                }
            }
            return@Column
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.kairoClickable(onClick = onOpenProfile)) {
            UserAvatar(name = me?.username.orEmpty(), avatarUrl = me?.avatarUrl, size = 64.dp, premium = me?.premiumActive == true)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                UserNameLine(profile = me)
                Spacer(Modifier.height(6.dp))
                ProfileBadges(profile = me)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .kairoClickable(onClick = onOpenProfile),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KairoIcons.Settings,
                    contentDescription = "Profil dan akun",
                    tint = KairoColors.TextPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Exp",
                style = MaterialTheme.typography.labelLarge,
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
                text = "${formatThousands(stats.xpIntoLevel)}/${formatThousands(stats.xpForNextLevel)}",
                style = MaterialTheme.typography.labelLarge,
                color = KairoColors.TextSecondary,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBox(
                value = formatThousands(state.myComments),
                label = "Komentar",
                modifier = Modifier.weight(1f),
            )
            StatBox(
                value = state.myClan?.let { "[${it.tag}] ${it.name}" } ?: "Belum ada",
                label = "Clan",
                modifier = Modifier.weight(1f),
                onClick = onOpenClan,
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun TimelineCard(
    comment: Comment,
    replyCount: Int,
    canDelete: Boolean,
    canReport: Boolean,
    onOpenAnime: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val author = comment.profiles

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            UserAvatar(name = author?.username.orEmpty(), avatarUrl = author?.avatarUrl, size = 46.dp, premium = author?.premiumActive == true)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserNameLine(profile = author, modifier = Modifier.weight(1f))
                    Text(
                        text = formatRelativeTime(comment.createdMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoColors.TextTertiary,
                    )
                    if (canDelete || canReport) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .kairoClickable { menuOpen = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    KairoIcons.MoreVert,
                                    contentDescription = "Menu",
                                    tint = KairoColors.TextSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (canDelete) {
                                    DropdownMenuItem(
                                        text = { Text("Hapus") },
                                        onClick = {
                                            menuOpen = false
                                            onDelete()
                                        },
                                    )
                                }
                                if (canReport) {
                                    DropdownMenuItem(
                                        text = { Text("Laporkan") },
                                        onClick = {
                                            menuOpen = false
                                            onReport()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Blokir pengguna") },
                                        onClick = {
                                            menuOpen = false
                                            onBlock()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                ProfileBadges(profile = author, modifier = Modifier.padding(top = 2.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .kairoClickable(onClick = onOpenAnime),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterImage(
                url = comment.animeImage,
                contentDescription = comment.animeTitle,
                modifier = Modifier
                    .size(width = 44.dp, height = 60.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = comment.animeTitle.ifBlank { "Anime" },
                    style = MaterialTheme.typography.titleSmall,
                    color = KairoColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (comment.episode > 0) {
                    Text(
                        text = "Episode ${comment.episode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = comment.body,
            style = MaterialTheme.typography.bodyLarge,
            color = KairoColors.TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (replyCount > 0) "$replyCount Balasan" else "Balas",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = KairoColors.Blue,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .kairoClickable(onClick = onOpenAnime)
                .padding(vertical = 4.dp, horizontal = 2.dp),
        )
    }
}
