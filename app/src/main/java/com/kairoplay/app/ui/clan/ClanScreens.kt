package com.kairoplay.app.ui.clan

import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.social.Clan
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.components.ProfileBadges
import com.kairoplay.app.ui.components.SectionError
import com.kairoplay.app.ui.components.StatusPill
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.components.UserNameLine
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatThousands

/** Daftar clan + clan milik sendiri + tombol membuat clan. */
@Composable
fun ClanHubScreen(
    onBack: () -> Unit,
    onOpenClan: (Long) -> Unit,
    onLogin: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ClanHubViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCreate by rememberSaveable { mutableStateOf(false) }
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(state.createdOk) {
        if (state.createdOk) {
            showCreate = false
            viewModel.consumeCreated()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassTopBar(title = "Clan", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = navInset + 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!state.configured) {
                item(key = "unconfigured") {
                    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Clan memakai server akun (Supabase). Isi alamat server di Pengaturan dulu.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KairoColors.TextSecondary,
                            )
                            FlatButton(text = "Buka Pengaturan", onClick = onOpenSettings, primary = false)
                        }
                    }
                }
                return@LazyColumn
            }

            item(key = "mine") {
                val mine = state.membership
                val mineClan = mine?.clans
                when {
                    !state.loggedIn -> FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Masuk untuk membuat atau bergabung ke clan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KairoColors.TextSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(10.dp))
                            FlatButton(text = "Masuk", onClick = onLogin)
                        }
                    }

                    mine != null && mineClan != null -> {
                        val clan: Clan = mineClan
                        FlatCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            onClick = { onOpenClan(clan.id) },
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "CLAN SAYA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KairoColors.TextTertiary,
                                )
                                Spacer(Modifier.height(6.dp))
                                ClanTitle(clan)
                                Text(
                                    text = (if (mine.isOwner) "Pemilik" else "Anggota") + " · ${clan.members} anggota",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KairoColors.TextSecondary,
                                )
                            }
                        }
                    }

                    else -> FlatButton(
                        text = "Buat Clan",
                        onClick = { showCreate = true },
                        icon = KairoIcons.Add,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "search") {
                FlatTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    placeholder = "Cari nama atau tag clan",
                    leadingIcon = KairoIcons.Search,
                    imeAction = ImeAction.Search,
                    onImeAction = viewModel::load,
                )
            }

            when {
                state.loading && state.clans.isEmpty() -> item(key = "loading") {
                    Text("Memuat clan…", style = MaterialTheme.typography.bodyMedium, color = KairoColors.TextSecondary)
                }

                state.error != null && state.clans.isEmpty() -> item(key = "error") {
                    SectionError(message = state.error.orEmpty(), onRetry = viewModel::load)
                }

                state.clans.isEmpty() -> item(key = "empty") {
                    Text(
                        text = "Belum ada clan. Jadilah yang pertama membuatnya!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                    )
                }

                else -> items(items = state.clans, key = { "clan-${it.id}" }) { clan ->
                    FlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onOpenClan(clan.id) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            ClanTitle(clan)
                            if (clan.description.isNotBlank()) {
                                Text(
                                    text = clan.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KairoColors.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            Text(
                                text = "${formatThousands(clan.members)} / 50 anggota",
                                style = MaterialTheme.typography.labelMedium,
                                color = KairoColors.TextTertiary,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateClanDialog(
            busy = state.creating,
            error = state.createError,
            onDismiss = {
                showCreate = false
                viewModel.consumeCreated()
            },
            onCreate = viewModel::create,
        )
    }
}

@Composable
private fun ClanTitle(clan: Clan) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StatusPill(text = clan.tag.uppercase(), background = KairoColors.Teal, contentColor = KairoColors.OnCyan)
        Spacer(Modifier.width(8.dp))
        Text(
            text = clan.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CreateClanDialog(
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onCreate: (name: String, tag: String, description: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = KairoColors.Surface,
        title = { Text("Buat Clan", color = KairoColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlatTextField(value = name, onValueChange = { name = it }, placeholder = "Nama clan (3–24 huruf)", maxLength = 24)
                FlatTextField(value = tag, onValueChange = { tag = it.uppercase() }, placeholder = "Tag (2–5 huruf)", maxLength = 5)
                FlatTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = "Deskripsi singkat (opsional)",
                    singleLine = false,
                    maxLines = 3,
                    maxLength = 200,
                    imeAction = ImeAction.Default,
                )
                if (error != null) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = KairoColors.Danger)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name, tag, description) }, enabled = !busy) {
                Text(if (busy) "Membuat…" else "Buat", color = KairoColors.IceCyanSoft)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text("Batal", color = KairoColors.TextSecondary)
            }
        },
    )
}

/** Detail clan: info, anggota, dan tombol Chat / Gabung / Keluar. */
@Composable
fun ClanDetailScreen(
    onBack: () -> Unit,
    onOpenChat: (clanId: Long) -> Unit,
    onLogin: () -> Unit,
    viewModel: ClanDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(state.left) {
        if (state.left) onBack()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassTopBar(title = state.clan?.name ?: "Clan", onBack = onBack)

        Box(modifier = Modifier.fillMaxSize()) {
            val clan = state.clan
            when {
                state.loading && clan == null -> Text(
                    text = "Memuat…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )

                clan == null -> Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = state.error ?: "Clan tidak ditemukan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.Danger,
                    )
                    FlatButton(text = "Coba lagi", onClick = viewModel::load, primary = false)
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = navInset + 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "info") {
                        FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClanTitle(clan)
                                if (clan.description.isNotBlank()) {
                                    Text(
                                        text = clan.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KairoColors.TextSecondary,
                                    )
                                }
                                Text(
                                    text = "${state.members.size.coerceAtLeast(clan.members)} / 50 anggota",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KairoColors.TextTertiary,
                                )
                            }
                        }
                    }

                    item(key = "actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            when {
                                state.isMember -> {
                                    FlatButton(
                                        text = "Buka Chat Clan",
                                        onClick = { onOpenChat(clan.id) },
                                        icon = KairoIcons.Chat,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    FlatButton(
                                        text = if (state.busy) "Memproses…" else "Keluar dari Clan",
                                        onClick = viewModel::leave,
                                        enabled = !state.busy,
                                        danger = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                !state.loggedIn -> FlatButton(
                                    text = "Masuk untuk bergabung",
                                    onClick = onLogin,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                state.inOtherClan -> Text(
                                    text = "Anda sudah tergabung di clan lain. Keluar dulu dari clan itu untuk pindah.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KairoColors.TextSecondary,
                                )

                                else -> FlatButton(
                                    text = if (state.busy) "Memproses…" else "Gabung Clan",
                                    onClick = viewModel::join,
                                    enabled = !state.busy,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            state.notice?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = KairoColors.IceCyanSoft)
                            }
                        }
                    }

                    item(key = "members-title") {
                        Text(
                            text = "Anggota",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = KairoColors.TextPrimary,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    items(items = state.members, key = { "member-${it.userId}" }) { member ->
                        val profile = member.profiles
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UserAvatar(name = profile?.username.orEmpty(), avatarUrl = profile?.avatarUrl, size = 44.dp, premium = profile?.premiumActive == true)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                UserNameLine(profile = profile)
                                ProfileBadges(profile = profile, modifier = Modifier.padding(top = 2.dp))
                            }
                            if (member.isOwner) {
                                StatusPill(text = "PEMILIK", background = OwnerBg, contentColor = OwnerFg)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val OwnerBg = androidx.compose.ui.graphics.Color(0xFFF59E0B)
private val OwnerFg = androidx.compose.ui.graphics.Color(0xFF1F1300)
