package com.kairoplay.app.ui.settings

import android.widget.Toast
import coil.Coil
import com.kairoplay.app.BuildConfig
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatChip
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.profile.AccountViewModel
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues

private val QualityChoices = listOf(0 to "Otomatis", 480 to "480p", 720 to "720p", 1080 to "1080p")

/** Pengaturan: mode aplikasi, pengaturan aplikasi, akun, tentang aplikasi, serta konfigurasi lanjutan. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenWallet: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
    accountViewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val context = LocalContext.current
    val template by viewModel.streamTemplate.collectAsStateWithLifecycle()
    val autoNext by viewModel.autoPlayNext.collectAsStateWithLifecycle()
    val animations by viewModel.animationsEnabled.collectAsStateWithLifecycle()
    val maxHeight by viewModel.maxVideoHeight.collectAsStateWithLifecycle()
    val sbUrl by viewModel.supabaseUrl.collectAsStateWithLifecycle()
    val sbKey by viewModel.supabaseKey.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showLegal by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableStateOf(-1L) }

    LaunchedEffect(Unit) {
        val loader = Coil.imageLoader(context)
        cacheBytes = loader.diskCache?.size ?: 0L
    }

    if (showLegal) LegalDialog(onDismiss = { showLegal = false })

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
                TextButton(onClick = { showLogout = false; accountViewModel.signOut() }) {
                    Text("Keluar", color = KairoColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) { Text("Batal", color = KairoColors.TextSecondary) }
            },
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { if (!account.deleting) { showDelete = false; accountViewModel.clearDeleteError() } },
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
                    account.deleteError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = KairoColors.Danger)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { accountViewModel.deleteAccount { showDelete = false } },
                    enabled = !account.deleting,
                ) { Text(if (account.deleting) "Menghapus…" else "Hapus permanen", color = KairoColors.Danger) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDelete = false; accountViewModel.clearDeleteError() },
                    enabled = !account.deleting,
                ) { Text("Batal", color = KairoColors.TextSecondary) }
            },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Pengaturan", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = navInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SettingsCard(title = "Mode Aplikasi") {
                    ToggleRow(
                        title = "Animasi gerak",
                        description = "Efek membal saat menekan tombol dan transisi antar layar. " +
                            "Matikan jika HP terasa berat atau kamu tidak suka gerakan.",
                        checked = animations,
                        onCheckedChange = viewModel::setAnimationsEnabled,
                    )
                }

                SettingsCard(title = "Pengaturan Player") {
                    ToggleRow(
                        title = "Putar episode berikutnya otomatis",
                        description = "Setelah episode selesai, lanjut ke episode berikutnya.",
                        checked = autoNext,
                        onCheckedChange = viewModel::setAutoPlayNext,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Kualitas video maksimum",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoColors.TextPrimary,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        items(QualityChoices) { (height, label) ->
                            FlatChip(
                                label = label,
                                selected = maxHeight == height,
                                onClick = { viewModel.setMaxVideoHeight(height) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Hanya berlaku bila sumber video menyediakan beberapa kualitas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextTertiary,
                    )
                }

                SettingsCard(title = "Pengaturan Aplikasi") {
                    Text(
                        text = "Konten & Privasi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KairoColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pengguna yang kamu blokir tidak bisa mengirim komentar atau chat yang kamu lihat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (blockedUsers.isEmpty()) {
                        Text(
                            text = "Belum ada pengguna yang diblokir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextTertiary,
                        )
                    } else {
                        blockedUsers.forEach { user ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = user.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KairoColors.TextPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { viewModel.unblock(user.id) }) {
                                    Text("Buka blokir", color = KairoColors.IceCyanSoft)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ActionRow(
                        icon = KairoIcons.ClearAll,
                        title = "Bersihkan Cache",
                        subtitle = if (cacheBytes < 0) "Menghitung ukuran cache…" else "Cache gambar saat ini: ${formatCacheSize(cacheBytes)}",
                        onClick = {
                            val loader = Coil.imageLoader(context)
                            loader.memoryCache?.clear()
                            loader.diskCache?.clear()
                            cacheBytes = 0L
                            Toast.makeText(context, "Cache gambar dibersihkan.", Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                SettingsCard(title = "Akun") {
                    ActionRow(
                        icon = KairoIcons.Logout,
                        title = "Keluar",
                        subtitle = "Keluar dari akun yang sedang masuk.",
                        danger = true,
                        onClick = { showLogout = true },
                    )
                    Spacer(Modifier.height(4.dp))
                    ActionRow(
                        icon = KairoIcons.Delete,
                        title = "Hapus Akun",
                        subtitle = "Hapus akun dan semua datanya secara permanen.",
                        danger = true,
                        onClick = { showDelete = true },
                    )
                }

                SettingsCard(title = "Komunitas") {
                    ActionRow(
                        icon = KairoIcons.Diamond,
                        title = "Dompet",
                        subtitle = "Diamond, Key, Kotak Harian",
                        onClick = onOpenWallet,
                    )
                    Spacer(Modifier.height(4.dp))
                    ActionRow(icon = KairoIcons.Premium, title = "Premium", onClick = onOpenPremium)
                    Spacer(Modifier.height(4.dp))
                    ActionRow(icon = KairoIcons.Donate, title = "Donasi", onClick = onOpenDonate)
                    Spacer(Modifier.height(4.dp))
                    ActionRow(icon = KairoIcons.Clan, title = "Clan", onClick = onOpenClan)
                }

                SettingsCard(title = "Tentang Aplikasi") {
                    Text(
                        text = "Data anime (judul, poster, skor, jadwal tayang) berasal dari AniList dan MyAnimeList (Jikan). " +
                            "KairoPlay tidak menyediakan atau menyimpan video anime. Pemutar hanya memutar sumber " +
                            "yang Anda atur sendiri di bawah, sedangkan tombol Trailer dan \"Tonton di platform resmi\" " +
                            "membuka trailer dan layanan streaming berlisensi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    ActionRow(icon = KairoIcons.Lock, title = "Kebijakan Privasi", onClick = { showLegal = true })
                    Spacer(Modifier.height(4.dp))
                    ActionRow(icon = KairoIcons.Checklist, title = "Syarat & Ketentuan", onClick = { showLegal = true })
                    Spacer(Modifier.height(4.dp))
                    ActionRow(
                        icon = KairoIcons.Settings,
                        title = "Versi Aplikasi",
                        subtitle = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    )
                }

                Text(
                    text = "Konfigurasi Lanjutan",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = KairoColors.TextSecondary,
                )

                SourceCard(template = template, onSave = viewModel::saveTemplate)

                ServerCard(url = sbUrl, key = sbKey, onSave = viewModel::saveSupabase)
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    FlatCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = KairoColors.TextPrimary)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = KairoColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = KairoColors.Blue,
                checkedThumbColor = Color.White,
            ),
        )
    }
}

/** Baris aksi/navigasi dengan ikon dalam kotak bulat, judul, subjudul opsional, dan chevron bila bisa ditekan. */
@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    danger: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val tint = if (danger) KairoColors.Danger else KairoColors.IceCyan
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .let { if (onClick != null) it.kairoClickable(onClick = onClick) else it }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (danger) KairoColors.Danger else KairoColors.TextPrimary,
            )
            subtitle?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = KairoColors.TextTertiary)
            }
        }
        if (onClick != null) {
            Icon(
                imageVector = KairoIcons.ChevronRight,
                contentDescription = null,
                tint = KairoColors.TextSecondary,
            )
        }
    }
}

private fun formatCacheSize(bytes: Long): String {
    val mb = bytes / 1024.0 / 1024.0
    return if (mb < 0.1) "< 0.1 MB" else "%.1f MB".format(mb)
}

@Composable
private fun SourceCard(template: String?, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    // Isi kolom dari penyimpanan sekali saja, saat nilai tersimpan pertama kali terbaca.
    LaunchedEffect(template) {
        if (template != null && text.isEmpty()) text = template
    }

    SettingsCard(title = "Sumber video") {
        Text(
            text = "Isi template URL milik server atau layanan berlisensi Anda. Placeholder yang tersedia: " +
                "{title}, {slug}, {episode}, {episode2} (2 digit).\n" +
                "Contoh: https://server-saya.example/{slug}/ep{episode2}/index.m3u8",
            style = MaterialTheme.typography.bodySmall,
            color = KairoColors.TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        GlassTextField(
            value = text,
            onValueChange = {
                text = it
                saved = false
            },
            placeholder = "https://…/{slug}/ep{episode2}/index.m3u8",
        )
        Spacer(Modifier.height(12.dp))
        GlassButton(
            text = if (saved) "Tersimpan ✓" else "Simpan template",
            onClick = {
                onSave(text)
                saved = true
            },
            height = 46.dp,
        )
    }
}

@Composable
private fun ServerCard(url: String?, key: String?, onSave: (String, String) -> Unit) {
    var urlText by remember { mutableStateOf("") }
    var keyText by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    // Isi kolom dari penyimpanan sekali saja, saat nilai tersimpan pertama kali terbaca.
    LaunchedEffect(url) {
        if (url != null && urlText.isEmpty()) urlText = url
    }
    LaunchedEffect(key) {
        if (key != null && keyText.isEmpty()) keyText = key
    }

    SettingsCard(title = "Server akun (Supabase)") {
        Text(
            text = "Akun, komentar, chat, dan clan memakai proyek Supabase milik Anda. Buka Supabase → Project Settings → API, " +
                "salin Project URL dan kunci anon/public. Jangan pernah memasukkan kunci service_role di sini.",
            style = MaterialTheme.typography.bodySmall,
            color = KairoColors.TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        FlatTextField(
            value = urlText,
            onValueChange = {
                urlText = it
                saved = false
            },
            placeholder = "https://xxxx.supabase.co",
            keyboardType = KeyboardType.Uri,
        )
        Spacer(Modifier.height(8.dp))
        FlatTextField(
            value = keyText,
            onValueChange = {
                keyText = it
                saved = false
            },
            placeholder = "Kunci anon / public",
            imeAction = ImeAction.Done,
        )
        Spacer(Modifier.height(12.dp))
        FlatButton(
            text = if (saved) "Tersimpan ✓" else "Simpan server",
            onClick = {
                onSave(urlText, keyText)
                saved = true
            },
            enabled = urlText.isNotBlank() && keyText.isNotBlank(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Mengganti server akan mengeluarkan akun yang sedang masuk.",
            style = MaterialTheme.typography.bodySmall,
            color = KairoColors.TextTertiary,
        )
    }
}
