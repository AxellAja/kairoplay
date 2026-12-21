package com.kairoplay.app.ui.profile

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.ProfileStats
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.data.social.UserCosmetic
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.components.ProfileBadges
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.components.UserNameLine
import com.kairoplay.app.ui.main.ProgressTrack
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.ui.theme.kairoGlow
import com.kairoplay.app.ui.wallet.CurrencyChip
import com.kairoplay.app.ui.wallet.DiamondColor
import com.kairoplay.app.ui.wallet.KoinColor

/**
 * Profile Hub: header banner (gacha, bisa dipasang), level & XP, cek-in harian, saldo diamond
 * & koin, statistik nonton, pintasan ke Leaderboard/Style Shop/Gacha/Profil Publik/Edit Profil,
 * daftar tautan (Pengaturan/Dompet/Clan/Premium/Donasi), dan zona akun (keluar/hapus akun).
 */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenGacha: () -> Unit,
    onOpenPublicProfile: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenMinigame: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
    accountViewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val clipboardManager = LocalClipboardManager.current

    var showLogout by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Profil", onBack = onBack)

            if (!account.loggedIn) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LoggedOutCard(
                        configured = account.configured,
                        onOpenAuth = onOpenAuth,
                        onOpenSettings = onOpenSettings,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = navInset + 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "banner") {
                        ProfileBannerHeader(
                            me = account.me,
                            ownedCosmetics = account.ownedCosmetics,
                            onCopyUid = { id -> clipboardManager.setText(AnnotatedString(id)) },
                        )
                    }

                    item(key = "actions") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton(
                                text = "Edit Profil",
                                onClick = onOpenEditProfile,
                                primary = false,
                                icon = KairoIcons.Edit,
                                modifier = Modifier.weight(1f),
                            )
                            GlassButton(
                                text = "Lihat Profil",
                                onClick = onOpenPublicProfile,
                                primary = false,
                                icon = KairoIcons.Person,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "promo") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PromoStrip(
                                modifier = Modifier.weight(1f),
                                icon = KairoIcons.Shop,
                                iconTint = KairoColors.IceCyanSoft,
                                title = "Style Shop",
                                subtitle = "Avatar, bingkai & efek",
                                onClick = onOpenShop,
                            )
                            PromoStrip(
                                modifier = Modifier.weight(1f),
                                icon = KairoIcons.Gift,
                                iconTint = DiamondColor,
                                title = "Gacha Banner",
                                subtitle = "Pakai diamond",
                                onClick = onOpenGacha,
                            )
                        }
                    }

                    if (account.me?.premiumActive != true) {
                        item(key = "premium-strip") { PremiumUpsellStrip(onClick = onOpenPremium) }
                    }

                    item(key = "level") { LevelCard(stats = stats, onOpenLeaderboard = onOpenLeaderboard) }

                    item(key = "checkin") {
                        CheckinStrip(
                            streak = account.me?.checkinStreak ?: 0,
                            checkedInToday = account.me?.checkedInToday == true,
                            claiming = account.checkinClaiming,
                            onClaim = { accountViewModel.claimCheckin() },
                        )
                    }

                    item(key = "currencies") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CurrencyChip(icon = KairoIcons.Diamond, tint = DiamondColor, value = account.diamonds, onClick = onOpenWallet)
                            CurrencyChip(
                                icon = KairoIcons.Coin,
                                tint = KoinColor,
                                value = (account.me?.koin ?: 0L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                                onClick = onOpenShop,
                            )
                        }
                    }

                    item(key = "stats") { StatsGrid(stats) }

                    item(key = "links") {
                        LinkList(
                            clanTag = account.clan?.tag,
                            onOpenSettings = onOpenSettings,
                            onOpenWallet = onOpenWallet,
                            onOpenClan = onOpenClan,
                            onOpenPremium = onOpenPremium,
                            onOpenDonate = onOpenDonate,
                            onOpenMinigame = onOpenMinigame,
                        )
                    }

                    item(key = "danger") {
                        DangerZone(onLogout = { showLogout = true }, onDelete = { showDelete = true })
                    }
                }
            }
        }
    }

    val checkinResult = account.checkinResult
    if (checkinResult != null) {
        AlertDialog(
            onDismissRequest = { accountViewModel.consumeCheckinResult() },
            containerColor = KairoColors.Surface,
            title = {
                Text(
                    if (checkinResult.alreadyClaimed) "Sudah cek-in" else "Cek-in berhasil!",
                    color = KairoColors.TextPrimary,
                )
            },
            text = {
                Text(
                    text = if (checkinResult.alreadyClaimed) {
                        "Kamu sudah cek-in hari ini. Kembali lagi besok ya."
                    } else {
                        "Streak ${checkinResult.streak} hari • +${checkinResult.xpGained} XP" +
                            if (checkinResult.koinGained > 0) " • +${checkinResult.koinGained} koin" else ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { accountViewModel.consumeCheckinResult() }) {
                    Text("Oke", color = KairoColors.IceCyanSoft)
                }
            },
        )
    }

    val checkinError = account.checkinError
    if (checkinError != null) {
        AlertDialog(
            onDismissRequest = { accountViewModel.clearCheckinError() },
            containerColor = KairoColors.Surface,
            title = { Text("Gagal cek-in", color = KairoColors.TextPrimary) },
            text = { Text(checkinError, style = MaterialTheme.typography.bodyMedium, color = KairoColors.Danger) },
            confirmButton = {
                TextButton(onClick = { accountViewModel.clearCheckinError() }) {
                    Text("Oke", color = KairoColors.IceCyanSoft)
                }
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
}

private fun hexColor(hex: String, fallback: Color): Color = try {
    Color(AndroidColor.parseColor(hex))
} catch (e: IllegalArgumentException) {
    fallback
}

@Composable
private fun ProfileBannerHeader(
    me: Profile?,
    ownedCosmetics: List<UserCosmetic>,
    onCopyUid: (String) -> Unit,
) {
    val equippedBanner = remember(me?.equippedBannerId, ownedCosmetics) {
        ownedCosmetics.find { it.cosmeticId == me?.equippedBannerId }?.cosmetics
    }
    val bannerBrush = if (equippedBanner != null) {
        Brush.linearGradient(
            listOf(hexColor(equippedBanner.accentFrom, KairoColors.IceCyan), hexColor(equippedBanner.accentTo, KairoColors.IceCyanDeep)),
        )
    } else {
        Brush.linearGradient(listOf(KairoColors.IceCyan.copy(alpha = 0.55f), KairoColors.IceCyanDeep.copy(alpha = 0.8f)))
    }

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.05f,
        borderAlpha = 0.5f,
        shadowElevation = 12.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(bannerBrush, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
                contentAlignment = Alignment.TopEnd,
            ) {
                Text(
                    text = equippedBanner?.title ?: "Belum ada banner",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(12.dp),
                )
            }
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    name = me?.username.orEmpty(),
                    avatarUrl = me?.avatarUrl,
                    size = 64.dp,
                    premium = me?.premiumActive == true,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    UserNameLine(profile = me)
                    Spacer(Modifier.height(6.dp))
                    ProfileBadges(profile = me)
                    Spacer(Modifier.height(8.dp))
                    GlassSurface(
                        modifier = Modifier,
                        shape = RoundedCornerShape(50),
                        tintAlpha = 0.08f,
                        borderAlpha = 0.3f,
                        onClick = { me?.idNum?.let { onCopyUid(it.toString()) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "UID ${me?.idNum ?: "-"} · Salin",
                            style = MaterialTheme.typography.labelSmall,
                            color = KairoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PromoStrip(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier.kairoGlow(color = iconTint, shape = RoundedCornerShape(22.dp), alpha = 0.18f, spread = 6.dp),
        shape = RoundedCornerShape(22.dp),
        tintAlpha = 0.07f,
        borderAlpha = 0.4f,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = KairoColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = KairoColors.TextSecondary)
        }
    }
}

@Composable
private fun PremiumUpsellStrip(onClick: () -> Unit) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .kairoGlow(color = Color(0xFFF59E0B), shape = RoundedCornerShape(22.dp), alpha = 0.16f, spread = 6.dp),
        shape = RoundedCornerShape(22.dp),
        tintAlpha = 0.07f,
        borderAlpha = 0.4f,
        onClick = onClick,
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(KairoIcons.Premium, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("KairoPlay Premium", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = KairoColors.TextPrimary)
                Text("Nonton semua episode tanpa key", style = MaterialTheme.typography.labelSmall, color = KairoColors.TextSecondary)
            }
            Icon(KairoIcons.ChevronRight, contentDescription = null, tint = KairoColors.TextSecondary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun LevelCard(stats: ProfileStats, onOpenLeaderboard: () -> Unit) {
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
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    tint = KairoColors.IceCyan,
                    tintAlpha = 0.2f,
                    borderAlpha = 0.8f,
                    shadowElevation = 10.dp,
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KairoIcons.Person, contentDescription = null, tint = KairoColors.IceCyanSoft, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stats.rank.uppercase(), style = MaterialTheme.typography.labelMedium, color = KairoColors.IceCyan)
                    Text("Level ${stats.level}", style = MaterialTheme.typography.headlineSmall, color = KairoColors.TextPrimary)
                }
                GlassSurface(
                    modifier = Modifier,
                    shape = RoundedCornerShape(50),
                    tintAlpha = 0.08f,
                    borderAlpha = 0.35f,
                    onClick = onOpenLeaderboard,
                    contentAlignment = Alignment.Center,
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(KairoIcons.Medal, contentDescription = null, tint = KairoColors.IceCyanSoft, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Peringkat", style = MaterialTheme.typography.labelMedium, color = KairoColors.TextPrimary)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            ProgressTrack(progress = stats.levelProgress)
            Spacer(Modifier.height(8.dp))
            Text(
                "${stats.xpIntoLevel} / ${stats.xpForNextLevel} XP menuju Level ${stats.level + 1}",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun CheckinStrip(streak: Int, checkedInToday: Boolean, claiming: Boolean, onClaim: () -> Unit) {
    GlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), tintAlpha = 0.06f, borderAlpha = 0.4f) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cek-in Harian", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = KairoColors.TextPrimary)
                    Text(
                        text = if (checkedInToday) "Sudah cek-in hari ini" else "+200 XP, bonus koin tiap 7 hari",
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoColors.TextSecondary,
                    )
                }
                GlassButton(
                    text = if (claiming) "Memuat…" else if (checkedInToday) "Diklaim" else "Klaim",
                    onClick = onClaim,
                    enabled = !checkedInToday && !claiming,
                    height = 40.dp,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val days = listOf("S", "S", "R", "K", "J", "S", "M")
                val filledCount = if (streak <= 0) 0 else ((streak - 1) % 7) + 1
                for (i in 0..6) {
                    DayPip(label = days[i], filled = i < filledCount)
                }
            }
        }
    }
}

@Composable
private fun DayPip(label: String, filled: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassSurface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            tint = if (filled) KairoColors.IceCyan else Color.White,
            tintAlpha = if (filled) 0.3f else 0.06f,
            borderAlpha = if (filled) 0.7f else 0.25f,
            contentAlignment = Alignment.Center,
        ) {
            if (filled) {
                Icon(KairoIcons.CheckCircle, contentDescription = null, tint = KairoColors.IceCyanSoft, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = KairoColors.TextTertiary)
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
    GlassSurface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(22.dp), tintAlpha = 0.07f, shadowElevation = 6.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = KairoColors.IceCyanSoft, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(10.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = KairoColors.TextPrimary)
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = KairoColors.TextSecondary)
        }
    }
}

@Composable
private fun LinkList(
    clanTag: String?,
    onOpenSettings: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenMinigame: () -> Unit,
) {
    GlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), tintAlpha = 0.05f) {
        Column {
            LinkRow(icon = KairoIcons.Settings, title = "Pengaturan", onClick = onOpenSettings)
            LinkDivider()
            LinkRow(icon = KairoIcons.Diamond, title = "Dompet", onClick = onOpenWallet)
            LinkDivider()
            LinkRow(icon = KairoIcons.GameController, title = "Minigame", onClick = onOpenMinigame)
            LinkDivider()
            LinkRow(icon = KairoIcons.Clan, title = "Clan", subtitle = clanTag, onClick = onOpenClan)
            LinkDivider()
            LinkRow(icon = KairoIcons.Premium, title = "Premium", onClick = onOpenPremium)
            LinkDivider()
            LinkRow(icon = KairoIcons.Donate, title = "Donasi", onClick = onOpenDonate)
        }
    }
}

@Composable
private fun DangerZone(onLogout: () -> Unit, onDelete: () -> Unit) {
    GlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), tintAlpha = 0.05f) {
        Column {
            LinkRow(icon = KairoIcons.Logout, title = "Keluar", onClick = onLogout, danger = true)
            LinkDivider()
            LinkRow(icon = KairoIcons.Delete, title = "Hapus Akun", onClick = onDelete, danger = true)
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, onClick: () -> Unit, subtitle: String? = null, danger: Boolean = false) {
    val contentColor = if (danger) KairoColors.Danger else KairoColors.TextPrimary
    val iconColor = if (danger) KairoColors.Danger else KairoColors.IceCyanSoft
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = contentColor)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = KairoColors.TextTertiary)
            }
        }
        if (!danger) {
            Icon(KairoIcons.ChevronRight, contentDescription = null, tint = KairoColors.TextTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LinkDivider() {
    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
}

@Composable
private fun LoggedOutCard(configured: Boolean, onOpenAuth: () -> Unit, onOpenSettings: () -> Unit) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.06f,
        borderAlpha = 0.5f,
        shadowElevation = 10.dp,
    ) {
        Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(KairoIcons.Person, contentDescription = null, tint = KairoColors.IceCyanSoft, modifier = Modifier.size(42.dp))
            Spacer(Modifier.height(14.dp))
            Text("Akun KairoPlay", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = KairoColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (configured) {
                    "Masuk untuk menyimpan level, koin, banner gacha, dan tampil di leaderboard."
                } else {
                    "Server akun belum diatur. Isi di Pengaturan untuk mengaktifkan akun."
                },
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            if (configured) {
                GlassButton(text = "Masuk / Daftar", onClick = onOpenAuth, modifier = Modifier.fillMaxWidth())
            } else {
                GlassButton(text = "Buka Pengaturan", onClick = onOpenSettings, primary = false, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
