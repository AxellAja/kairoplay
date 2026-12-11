package com.kairoplay.app.ui.comments

import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.social.Comment
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.ProfileBadges
import com.kairoplay.app.ui.components.SectionError
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.components.UserNameLine
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatRelativeTime

/**
 * Bagian komentar yang disisipkan ke LazyColumn halaman detail anime: judul, kolom tulis,
 * daftar komentar dengan balasan, hapus (milik sendiri / admin), dan laporkan.
 */
fun LazyListScope.commentsSection(
    state: CommentsUiState,
    viewModel: CommentsViewModel,
    onLogin: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    item(key = "comments-header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Komentar",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            if (state.configured) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .kairoClickable(onClick = viewModel::load),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KairoIcons.Retry,
                        contentDescription = "Muat ulang komentar",
                        tint = KairoColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }

    if (!state.configured) {
        item(key = "comments-unconfigured") {
            FlatCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Komentar belum aktif. Hubungkan server akun (Supabase) di Pengaturan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                    )
                    FlatButton(text = "Buka Pengaturan", onClick = onOpenSettings, primary = false)
                }
            }
        }
        return
    }

    item(key = "comments-composer") {
        Composer(state = state, viewModel = viewModel, onLogin = onLogin)
    }

    when {
        state.loading && state.comments.isEmpty() -> item(key = "comments-loading") {
            Text(
                text = "Memuat komentar…",
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        state.error != null && state.comments.isEmpty() -> item(key = "comments-error") {
            SectionError(message = state.error.orEmpty(), onRetry = viewModel::load)
        }

        state.comments.isEmpty() -> item(key = "comments-empty") {
            Text(
                text = "Belum ada komentar. Jadilah yang pertama!",
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        else -> items(items = state.comments, key = { "comment-${it.id}" }) { comment ->
            val replies = state.replies[comment.id].orEmpty()
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                CommentRow(
                    comment = comment,
                    state = state,
                    viewModel = viewModel,
                    isReply = false,
                )
                val count = state.replyCounts[comment.id] ?: 0
                val open = comment.id in state.expanded
                if (count > 0 || open) {
                    Text(
                        text = if (open) "Sembunyikan balasan" else "Lihat $count balasan",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = KairoColors.IceCyanSoft,
                        modifier = Modifier
                            .padding(start = 54.dp, top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .kairoClickable { viewModel.toggleReplies(comment.id) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                if (open) {
                    if (comment.id in state.loadingReplies) {
                        Text(
                            text = "Memuat balasan…",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextSecondary,
                            modifier = Modifier.padding(start = 54.dp, top = 4.dp),
                        )
                    }
                    replies.forEach { reply ->
                        Box(modifier = Modifier.padding(start = 40.dp, top = 6.dp)) {
                            CommentRow(
                                comment = reply,
                                state = state,
                                viewModel = viewModel,
                                isReply = true,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Composer(state: CommentsUiState, viewModel: CommentsViewModel, onLogin: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!state.loggedIn) {
            FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Masuk untuk menulis komentar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    FlatButton(text = "Masuk", onClick = onLogin)
                }
            }
            return@Column
        }

        val target = state.replyTarget
        if (target != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Membalas ${target.profiles?.username ?: "komentar"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.IceCyanSoft,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .kairoClickable(onClick = viewModel::cancelReply),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KairoIcons.Close, contentDescription = "Batal membalas", tint = KairoColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        FlatTextField(
            value = state.draft,
            onValueChange = viewModel::setDraft,
            placeholder = if (target == null) "Tulis komentar…" else "Tulis balasan…",
            singleLine = false,
            maxLines = 5,
            maxLength = 500,
            imeAction = ImeAction.Default,
            minHeight = 56.dp,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (target == null) {
                Box(modifier = Modifier.width(120.dp)) {
                    FlatTextField(
                        value = state.episodeText,
                        onValueChange = viewModel::setEpisode,
                        placeholder = "Eps (opsional)",
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                        minHeight = 44.dp,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${state.draft.length}/500",
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextTertiary,
            )
            Spacer(Modifier.width(10.dp))
            FlatButton(
                text = if (state.posting) "Mengirim…" else "Kirim",
                onClick = viewModel::post,
                enabled = !state.posting && state.draft.isNotBlank(),
                icon = KairoIcons.Send,
            )
        }

        state.notice?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.noticeIsError) KairoColors.Danger else KairoColors.Success,
            )
        }
    }
}

@Composable
private fun CommentRow(
    comment: Comment,
    state: CommentsUiState,
    viewModel: CommentsViewModel,
    isReply: Boolean,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val author = comment.profiles
    val mine = state.me?.id == comment.userId
    val canDelete = mine || state.me?.isAdmin == true

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        UserAvatar(
            name = author?.username.orEmpty(),
            avatarUrl = author?.avatarUrl,
            size = if (isReply) 30.dp else 40.dp,
            premium = author?.premiumActive == true,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserNameLine(profile = author, modifier = Modifier.weight(1f))
                Text(
                    text = formatRelativeTime(comment.createdMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                )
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
                            contentDescription = "Menu komentar",
                            tint = KairoColors.TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (state.loggedIn) {
                            DropdownMenuItem(
                                text = { Text("Balas") },
                                onClick = {
                                    menuOpen = false
                                    viewModel.replyTo(comment)
                                },
                            )
                        }
                        if (canDelete) {
                            DropdownMenuItem(
                                text = { Text("Hapus") },
                                onClick = {
                                    menuOpen = false
                                    viewModel.delete(comment)
                                },
                            )
                        }
                        if (state.loggedIn && !mine) {
                            DropdownMenuItem(
                                text = { Text("Laporkan") },
                                onClick = {
                                    menuOpen = false
                                    viewModel.report(comment)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Blokir pengguna") },
                                onClick = {
                                    menuOpen = false
                                    viewModel.blockAuthor(comment)
                                },
                            )
                        }
                    }
                }
            }
            if (!isReply) {
                ProfileBadges(profile = author, modifier = Modifier.padding(top = 2.dp))
            }
            if (comment.episode > 0 && !isReply) {
                Text(
                    text = "Episode ${comment.episode}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.IceCyanSoft,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.TextPrimary,
            )
            if (state.loggedIn) {
                Text(
                    text = "Balas",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = KairoColors.Blue,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .kairoClickable { viewModel.replyTo(comment) }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                )
            }
        }
    }
}
