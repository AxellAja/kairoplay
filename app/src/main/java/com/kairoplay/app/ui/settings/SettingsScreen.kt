package com.kairoplay.app.ui.settings

import com.kairoplay.app.ui.theme.kairoClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatChip
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues

private val QualityChoices = listOf(0 to "Otomatis", 480 to "480p", 720 to "720p", 1080 to "1080p")

/** Pengaturan: sumber video milik pengguna, pemutaran otomatis, kualitas, dan keterangan aplikasi. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenWallet: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val template by viewModel.streamTemplate.collectAsStateWithLifecycle()
    val autoNext by viewModel.autoPlayNext.collectAsStateWithLifecycle()
    val animations by viewModel.animationsEnabled.collectAsStateWithLifecycle()
    val maxHeight by viewModel.maxVideoHeight.collectAsStateWithLifecycle()
    val sbUrl by viewModel.supabaseUrl.collectAsStateWithLifecycle()
    val sbKey by viewModel.supabaseKey.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
                SourceCard(template = template, onSave = viewModel::saveTemplate)

                SettingsCard(title = "Komunitas") {
                    LinkRow("Dompet: Diamond, Key, Kotak Harian", onOpenWallet)
                    LinkRow("Premium", onOpenPremium)
                    LinkRow("Donasi", onOpenDonate)
                    LinkRow("Clan", onOpenClan)
                }

                if (blockedUsers.isNotEmpty()) {
                    SettingsCard(title = "Pengguna diblokir") {
                        blockedUsers.forEach { user ->
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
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
                }

                ServerCard(url = sbUrl, key = sbKey, onSave = viewModel::saveSupabase)

                SettingsCard(title = "Tampilan") {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Animasi gerak",
                                style = MaterialTheme.typography.titleSmall,
                                color = KairoColors.TextPrimary,
                            )
                            Text(
                                text = "Efek membal saat menekan tombol dan transisi antar layar. " +
                                    "Matikan jika HP terasa berat atau kamu tidak suka gerakan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KairoColors.TextSecondary,
                            )
                        }
                        Switch(
                            checked = animations,
                            onCheckedChange = viewModel::setAnimationsEnabled,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = KairoColors.Blue,
                                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                            ),
                        )
                    }
                }

                SettingsCard(title = "Pemutar") {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Putar episode berikutnya otomatis",
                                style = MaterialTheme.typography.titleSmall,
                                color = KairoColors.TextPrimary,
                            )
                            Text(
                                text = "Setelah episode selesai, lanjut ke episode berikutnya.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KairoColors.TextSecondary,
                            )
                        }
                        Switch(
                            checked = autoNext,
                            onCheckedChange = viewModel::setAutoPlayNext,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = KairoColors.Blue,
                                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                            ),
                        )
                    }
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

                var showLegal by remember { mutableStateOf(false) }
                if (showLegal) LegalDialog(onDismiss = { showLegal = false })

                SettingsCard(title = "Tentang KairoPlay") {
                    Text(
                        text = "Data anime (judul, poster, skor, jadwal tayang) berasal dari AniList dan MyAnimeList (Jikan). " +
                            "KairoPlay tidak menyediakan atau menyimpan video anime. Pemutar hanya memutar sumber " +
                            "yang Anda atur sendiri di atas, sedangkan tombol Trailer dan \"Tonton di platform resmi\" " +
                            "membuka trailer dan layanan streaming berlisensi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    LinkRow("Privasi & aturan komunitas") { showLegal = true }
                }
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
private fun LinkRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .kairoClickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = KairoColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = KairoIcons.ChevronRight,
            contentDescription = null,
            tint = KairoColors.TextSecondary,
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
