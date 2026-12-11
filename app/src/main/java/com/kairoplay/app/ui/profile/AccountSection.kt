package com.kairoplay.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.social.parseIsoMillis
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.ProfileBadges
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.components.UserNameLine
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatThousands

/**
 * Kartu akun di layar Profil: belum masuk -> ajakan masuk; sudah masuk -> avatar, nama, lencana,
 * exp / komentar / bulan / clan (seperti profil di aplikasi referensi), serta aksi akun.
 */
@Composable
fun AccountSection(
    state: AccountUiState,
    viewModel: AccountViewModel,
    onOpenAuth: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var showRename by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.renamed) {
        if (state.renamed) {
            showRename = false
            viewModel.consumeRenamed()
        }
    }

    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!state.loggedIn) {
                Text(
                    text = "Akun KairoPlay",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                )
                Text(
                    text = if (state.configured) {
                        "Masuk untuk berkomentar, chat, bergabung dengan clan, dan tampil di Timeline."
                    } else {
                        "Server akun belum diatur. Isi di Pengaturan untuk mengaktifkan akun."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.configured) {
                        FlatButton(text = "Masuk / Daftar", onClick = onOpenAuth)
                    } else {
                        FlatButton(text = "Buka Pengaturan", onClick = onOpenSettings, primary = false)
                    }
                }
            } else {
                val me = state.me
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = me?.username.orEmpty(), avatarUrl = me?.avatarUrl, size = 64.dp, premium = me?.premiumActive == true)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        UserNameLine(profile = me)
                        Spacer(Modifier.height(6.dp))
                        ProfileBadges(profile = me)
                        if (state.email.isNotBlank()) {
                            Text(
                                text = state.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = KairoColors.TextTertiary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }

                val months = me?.createdAt?.let { iso ->
                    val created = parseIsoMillis(iso)
                    if (created > 0L) ((System.currentTimeMillis() - created) / MONTH_MS).toInt().coerceAtLeast(0) else 0
                } ?: 0
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    NumberColumn(formatThousands(me?.xp ?: 0L), "exp")
                    NumberColumn(formatThousands(state.comments), "komentar")
                    NumberColumn(formatThousands(months), "bulan")
                    NumberColumn(state.clan?.tag ?: "-", "clan")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FlatButton(text = "Ubah Nama", onClick = { showRename = true }, primary = false, icon = KairoIcons.Edit)
                    FlatButton(text = "Clan", onClick = onOpenClan, primary = false, icon = KairoIcons.Clan)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FlatButton(text = "Premium", onClick = onOpenPremium, primary = false, icon = KairoIcons.Premium)
                    FlatButton(text = "Donasi", onClick = onOpenDonate, primary = false, icon = KairoIcons.Donate)
                }
                FlatButton(
                    text = "Keluar",
                    onClick = { showLogout = true },
                    danger = true,
                    icon = KairoIcons.Logout,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlatButton(
                    text = "Hapus Akun",
                    onClick = { showDelete = true },
                    primary = false,
                    icon = KairoIcons.Delete,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showRename) {
        var name by remember { mutableStateOf(state.me?.username.orEmpty()) }
        AlertDialog(
            onDismissRequest = { if (!state.renaming) showRename = false },
            containerColor = KairoColors.Surface,
            title = { Text("Ubah Nama", color = KairoColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlatTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "Nama pengguna (2–24 karakter)",
                        maxLength = 24,
                        imeAction = ImeAction.Done,
                        onImeAction = { viewModel.rename(name) },
                    )
                    state.renameError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = KairoColors.Danger)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.rename(name) }, enabled = !state.renaming) {
                    Text(if (state.renaming) "Menyimpan…" else "Simpan", color = KairoColors.IceCyanSoft)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }, enabled = !state.renaming) {
                    Text("Batal", color = KairoColors.TextSecondary)
                }
            },
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { if (!state.deleting) { showDelete = false; viewModel.clearDeleteError() } },
            containerColor = KairoColors.Surface,
            title = { Text("Hapus akun?", color = KairoColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Akun, komentar, pesan, dan keanggotaan clan kamu akan dihapus permanen dari server dan tidak " +
                            "bisa dikembalikan. Riwayat tontonan, watchlist, dan saldo di perangkat ini tidak ikut terhapus.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                    )
                    state.deleteError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = KairoColors.Danger)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteAccount { showDelete = false } },
                    enabled = !state.deleting,
                ) { Text(if (state.deleting) "Menghapus…" else "Hapus permanen", color = KairoColors.Danger) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDelete = false; viewModel.clearDeleteError() },
                    enabled = !state.deleting,
                ) { Text("Batal", color = KairoColors.TextSecondary) }
            },
        )
    }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            containerColor = KairoColors.Surface,
            title = { Text("Keluar dari akun?", color = KairoColors.TextPrimary) },
            text = {
                Text(
                    "Riwayat tontonan di perangkat ini tetap tersimpan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogout = false
                        viewModel.signOut()
                    },
                ) { Text("Keluar", color = KairoColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) { Text("Batal", color = KairoColors.TextSecondary) }
            },
        )
    }
}

@Composable
private fun NumberColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = KairoColors.TextSecondary,
        )
    }
}

private const val MONTH_MS = 30L * 24L * 60L * 60L * 1000L
