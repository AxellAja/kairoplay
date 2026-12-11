package com.kairoplay.app.ui.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.billing.PremiumPlan
import com.kairoplay.app.billing.PremiumPlans
import com.kairoplay.app.billing.isInstalledFromPlay
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.StatusPill
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.ui.wallet.DiamondColor
import com.kairoplay.app.ui.wallet.formatCount
import com.kairoplay.app.ui.wallet.rememberActivity
import com.kairoplay.app.util.dayMonthLabel
import com.kairoplay.app.util.epochMsToDate

private val Gold = Color(0xFFF59E0B)
private val GoldSoft = Color(0xFFFFC857)

/** Fitur Premium. [exclusive] = fitur khas KairoPlay (tidak ada di aplikasi referensi). */
private data class Perk(val label: String, val exclusive: Boolean = false)

private val Perks = listOf(
    Perk("Badge Premium"),
    Perk("Nonton Tanpa Key", exclusive = true),
    Perk("Bebas Iklan"),
    Perk("Komentar Tanpa Batas"),
    Perk("Kualitas 1080P"),
    Perk("Mini Videoplayer"),
    Perk("Bonus EXP 50%"),
    Perk("Bingkai Avatar Emas", exclusive = true),
)

@Composable
fun PremiumScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    viewModel: PremiumViewModel = viewModel(factory = AppViewModelProvider.Factory),
    social: SocialInfoViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val socialState by social.state.collectAsStateWithLifecycle()
    val until by viewModel.premiumUntilMs.collectAsStateWithLifecycle()
    val billing by viewModel.billingState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = rememberActivity()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val me = socialState.me
    val fromPlay = remember { isInstalledFromPlay(context) }
    var selectedId by rememberSaveable { mutableStateOf("premium_6m") }
    val selected = PremiumPlans.byId(selectedId) ?: PremiumPlans.all.first()
    val active = until > System.currentTimeMillis()

    LaunchedEffect(Unit) { viewModel.connect() }
    LaunchedEffect(socialState.loggedIn) {
        if (socialState.loggedIn) social.refreshProfile()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navInset + 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---------- Judul ----------
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                    .kairoClickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(KairoIcons.Back, contentDescription = "Kembali", tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Column {
                Text(
                    text = "Kairo Premium",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = KairoColors.TextPrimary,
                )
                Text(
                    text = "Pilih paket premium kamu, tenang ini bukan berlangganan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                )
            }

            // ---------- Kartu akun ----------
            FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        name = me?.username.orEmpty().ifBlank { "Kairo" },
                        avatarUrl = me?.avatarUrl,
                        size = 56.dp,
                        premium = active,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                me != null -> me.username.ifBlank { "Pengguna" } + if (me.idNum > 0L) " #${me.idNum}" else ""
                                else -> "Pengguna KairoPlay"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (active) GoldSoft else KairoColors.TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = if (active) "Premium ${untilLabel(until)}" else "Belum Premium",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (active) GoldSoft else KairoColors.TextSecondary,
                        )
                    }
                    if (active) StatusPill(text = "PREMIUM", background = Gold, contentColor = Color(0xFF1F1300))
                }
            }

            // ---------- Pilih paket ----------
            FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pilih Paket",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = KairoColors.TextPrimary,
                    )
                    PremiumPlans.all.forEach { plan ->
                        PlanRow(
                            plan = plan,
                            price = billing.prices[plan.id] ?: plan.fallbackPrice,
                            selected = plan.id == selectedId,
                            onClick = { selectedId = plan.id },
                        )
                    }
                }
            }

            // ---------- Fitur ----------
            FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Fitur Premium",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = KairoColors.TextPrimary,
                    )
                    Perks.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { perk -> PerkChip(perk, Modifier.weight(1f)) }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(KairoColors.IceCyan),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Garis biru = fitur eksklusif KairoPlay",
                            style = MaterialTheme.typography.labelSmall,
                            color = KairoColors.TextTertiary,
                        )
                    }
                }
            }

            // ---------- Beli ----------
            val price = billing.prices[selected.id] ?: selected.fallbackPrice
            when {
                billing.available -> FlatButton(
                    text = (if (active) "Perpanjang " else "Beli ") + "${selected.label} · $price",
                    onClick = { activity?.let { viewModel.buy(it, selected) } },
                    enabled = !billing.busy && activity != null,
                    icon = KairoIcons.Premium,
                    modifier = Modifier.fillMaxWidth(),
                )

                fromPlay -> FlatButton(
                    text = if (billing.connecting) "Menghubungkan ke Google Play…" else "Coba hubungkan lagi",
                    onClick = viewModel::connect,
                    enabled = !billing.connecting,
                    primary = false,
                    icon = KairoIcons.Retry,
                    modifier = Modifier.fillMaxWidth(),
                )

                else -> NoteBox(
                    text = "Pembelian Premium tersedia di versi Google Play. APK yang dipasang manual belum bisa membeli paket.",
                    color = KairoColors.IceCyan,
                )
            }

            billing.message?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = KairoColors.IceCyanSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KairoColors.IceCyan.copy(alpha = 0.12f))
                        .kairoClickable(onClick = viewModel::clearMessage)
                        .padding(12.dp),
                )
            }

            NoteBox(
                text = "1x pembayaran, bukan perpanjangan otomatis. Pengembalian dana mengikuti kebijakan Google Play.",
                color = Gold,
            )

            // ---------- Cara manual (hanya APK di luar Google Play) ----------
            if (!fromPlay) {
                ManualPremiumCard(
                    social = socialState,
                    onLogin = onLogin,
                    onContact = { openExternalUrl(context, socialState.info.premiumContactUrl) },
                )
            }
        }
    }
}

private fun untilLabel(untilMs: Long): String {
    if (untilMs == Long.MAX_VALUE) return "· tanpa batas waktu"
    val date = epochMsToDate(untilMs)
    return "sampai ${date.dayMonthLabel()} ${date.year}"
}

@Composable
private fun PlanRow(plan: PremiumPlan, price: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) KairoColors.IceCyan.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.22f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) KairoColors.IceCyan else Color.White.copy(alpha = 0.08f),
                shape = shape,
            )
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = plan.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = KairoColors.TextPrimary,
                )
                if (plan.best) {
                    Spacer(Modifier.width(8.dp))
                    StatusPill(text = "Best", background = KairoColors.IceCyan, contentColor = KairoColors.OnCyan)
                }
            }
            Text(
                text = "${plan.days} hari premium",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(KairoIcons.Diamond, contentDescription = null, tint = DiamondColor, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "+${formatCount(plan.bonusDiamonds)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = price,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = KairoColors.TextPrimary,
            )
            if (plan.savePercent > 0) {
                Text(
                    text = "Hemat ${plan.savePercent}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.Success,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(KairoColors.Success.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun PerkChip(perk: Perk, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.22f))
            .border(
                width = 1.dp,
                color = if (perk.exclusive) KairoColors.IceCyan.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.12f),
                shape = shape,
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(
            text = perk.label,
            style = MaterialTheme.typography.bodyMedium,
            color = KairoColors.TextPrimary,
        )
    }
}

@Composable
private fun NoteBox(text: String, color: Color) {
    val shape = RoundedCornerShape(16.dp)
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = KairoColors.TextPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.55f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

/** Cara lama: bayar manual ke admin lalu admin mengaktifkan Premium pada akun. Hanya untuk APK di luar Google Play. */
@Composable
private fun ManualPremiumCard(social: SocialInfoState, onLogin: () -> Unit, onContact: () -> Unit) {
    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Cara lain: lewat admin",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
            )
            Text(
                text = "Bayar sesuai petunjuk admin, lalu admin mengaktifkan Premium pada akunmu. " +
                    "Premium dari admin berlaku di semua perangkat yang masuk ke akun yang sama.",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
            )
            if (social.info.premiumText.isNotBlank()) {
                Text(
                    text = social.info.premiumText,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextSecondary,
                )
            }
            val me = social.me
            if (me != null) {
                Text(
                    text = "Sebutkan nomor akunmu ke admin: #${me.idNum}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = KairoColors.IceCyanSoft,
                )
            }
            when {
                !social.loggedIn -> FlatButton(text = "Masuk dulu", onClick = onLogin, modifier = Modifier.fillMaxWidth())

                social.info.premiumContactUrl.isBlank() -> Text(
                    text = "Admin belum mengatur kontak pembayaran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.Danger,
                )

                else -> FlatButton(
                    text = "Hubungi Admin",
                    onClick = onContact,
                    icon = KairoIcons.Chat,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
