package com.kairoplay.app.ui.chat

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.social.ChatMessage
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.components.PollWhileStarted
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatRelativeTime

/** Layar chat (global atau clan). Pesan baru diambil tiap ±4 detik selama layar terlihat. */
@Composable
fun ChatScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ChatViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    PollWhileStarted(intervalMs = 4_000L) { viewModel.refresh() }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassTopBar(title = state.title, onBack = onBack)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                !state.configured -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Chat memakai server akun (Supabase). Isi dulu alamat server di Pengaturan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.size(12.dp))
                    FlatButton(text = "Buka Pengaturan", onClick = onOpenSettings, primary = false)
                }

                state.loading && state.messages.isEmpty() -> Text(
                    text = "Memuat obrolan…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )

                state.error != null && state.messages.isEmpty() -> Text(
                    text = state.error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.Danger,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )

                state.messages.isEmpty() -> Text(
                    text = "Belum ada pesan. Sapa yang lain!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    items(items = state.messages, key = { it.id }) { message ->
                        MessageBubble(
                            message = message,
                            mine = message.userId == state.me?.id,
                            canDelete = message.userId == state.me?.id || state.me?.isAdmin == true,
                            canModerate = state.loggedIn && message.userId != state.me?.id,
                            onDelete = { viewModel.delete(message) },
                            onReport = { viewModel.report(message) { text -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() } },
                            onBlock = { viewModel.blockSender(message) { text -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() } },
                        )
                    }
                }
            }
        }

        // Kolom tulis pesan
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(KairoColors.BgTop)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            state.sendError?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.Danger,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            if (!state.loggedIn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Masuk untuk ikut mengobrol.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    FlatButton(text = "Masuk", onClick = onLogin, enabled = state.configured)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        FlatTextField(
                            value = state.draft,
                            onValueChange = viewModel::setDraft,
                            placeholder = "Tulis pesan…",
                            maxLength = 300,
                            imeAction = ImeAction.Send,
                            onImeAction = viewModel::send,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (state.draft.isBlank() || state.sending) KairoColors.SurfaceHigh else KairoColors.Blue)
                            .kairoClickable(enabled = state.draft.isNotBlank() && !state.sending, onClick = viewModel::send),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KairoIcons.Send,
                            contentDescription = "Kirim",
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    mine: Boolean,
    canDelete: Boolean,
    canModerate: Boolean,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val author = message.profiles
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (mine) 18.dp else 4.dp,
        bottomEnd = if (mine) 4.dp else 18.dp,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            UserAvatar(name = author?.username.orEmpty(), avatarUrl = author?.avatarUrl, size = 34.dp, premium = author?.premiumActive == true)
            Spacer(Modifier.width(8.dp))
        }
        Box {
            Column(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(shape)
                    .background(if (mine) KairoColors.Blue else KairoColors.Surface)
                    .then(if (canDelete || canModerate) Modifier.kairoClickable { menuOpen = true } else Modifier)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                if (!mine) {
                    Text(
                        text = (author?.username ?: "Pengguna") + if (author?.premiumActive == true) "  ★" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (author?.isAdmin == true) KairoColors.Danger else KairoColors.IceCyanSoft,
                        maxLines = 1,
                    )
                }
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = androidx.compose.ui.graphics.Color.White,
                )
                Text(
                    text = formatRelativeTime(message.createdMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (canDelete) {
                    DropdownMenuItem(
                        text = { Text("Hapus pesan") },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
                if (canModerate) {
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
