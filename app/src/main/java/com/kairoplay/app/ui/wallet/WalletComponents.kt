package com.kairoplay.app.ui.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kairoplay.app.data.wallet.WalletRules
import com.kairoplay.app.data.wallet.WalletState
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.player.findActivity
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoClickable
import java.text.NumberFormat
import java.util.Locale

/** Warna tetap mata uang: diamond biru muda, key emas. */
val DiamondColor = Color(0xFF5CC8FF)
val KeyColor = Color(0xFFFFB84D)
val KoinColor = Color(0xFFF2C94C)

/** Warna chip Minigame (Poker/Ludo dkk) — bukan uang asli, jadi sengaja dibedakan dari diamond/koin. */
val ChipColor = Color(0xFFFF6B6B)

/** 1250 -> "1.250" */
fun formatCount(value: Int): String = NumberFormat.getIntegerInstance(Locale("id", "ID")).format(value)

/** Kapsul kecil berisi ikon mata uang dan jumlahnya (mis. di header Beranda). */
@Composable
fun CurrencyChip(
    icon: ImageVector,
    tint: Color,
    value: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .then(if (onClick != null) Modifier.kairoClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = formatCount(value),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
            maxLines = 1,
        )
    }
}

/**
 * Jendela "episode terkunci": membuka episode dengan key, iklan reward, atau menukar diamond.
 * Premium membuka semua episode tanpa key.
 */
@Composable
fun KeyGateDialog(
    episode: Int,
    animeTitle: String,
    wallet: WalletState,
    adReady: Boolean,
    message: String?,
    onUseKey: () -> Unit,
    onBuyKey: () -> Unit,
    onWatchAd: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenPremium: () -> Unit,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        FlatCard(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .heightIn(max = 560.dp),
            shape = RoundedCornerShape(24.dp),
            color = KairoColors.Surface,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(KairoIcons.Lock, contentDescription = null, tint = KeyColor, modifier = Modifier.size(34.dp))
                Text(
                    text = "Episode $episode terkunci",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                    textAlign = TextAlign.Center,
                )
                if (animeTitle.isNotBlank()) {
                    Text(
                        text = animeTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyChip(KairoIcons.Key, KeyColor, wallet.keys)
                    CurrencyChip(KairoIcons.Diamond, DiamondColor, wallet.diamonds)
                }

                if (wallet.keys > 0) {
                    FlatButton(
                        text = "Buka dengan 1 Key",
                        onClick = onUseKey,
                        icon = KairoIcons.Key,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                FlatButton(
                    text = if (adReady) "Tonton iklan (+1 Key, langsung buka)" else "Memuat iklan…",
                    onClick = onWatchAd,
                    enabled = adReady,
                    primary = wallet.keys <= 0,
                    icon = KairoIcons.PlayCircle,
                    modifier = Modifier.fillMaxWidth(),
                )

                BuyKeyRow(diamonds = wallet.diamonds, onBuy = onBuyKey)

                FlatButton(
                    text = "Klaim Kotak Harian",
                    onClick = onOpenWallet,
                    primary = false,
                    icon = KairoIcons.Gift,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.14f))
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .kairoClickable(onClick = onOpenPremium)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(KairoIcons.Premium, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Premium: nonton semua episode tanpa key",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = KairoColors.TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(KairoIcons.ChevronRight, contentDescription = null, tint = KairoColors.TextSecondary, modifier = Modifier.size(20.dp))
                }

                if (message != null) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.Danger,
                        textAlign = TextAlign.Center,
                    )
                }

                Text(
                    text = "Kembali",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .kairoClickable(onClick = onClose)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** Baris "Beli 1 Key": harga normal dicoret, harga diskon 75 diamond. */
@Composable
fun BuyKeyRow(
    diamonds: Int,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 1,
) {
    val price = count * WalletRules.KEY_PRICE
    val listPrice = count * WalletRules.KEY_LIST_PRICE
    val enabled = diamonds >= price
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KairoColors.SurfaceHigh)
            .then(if (enabled) Modifier.kairoClickable(onClick = onBuy) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(KairoIcons.Key, contentDescription = null, tint = KeyColor.copy(alpha = if (enabled) 1f else 0.5f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Tukar $count Key",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) KairoColors.TextPrimary else KairoColors.TextTertiary,
            )
            if (!enabled) {
                Text(
                    text = "Butuh ${formatCount(price - diamonds)} diamond lagi",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                )
            }
        }
        Text(
            text = formatCount(listPrice),
            style = MaterialTheme.typography.labelMedium.copy(textDecoration = TextDecoration.LineThrough),
            color = KairoColors.TextTertiary,
        )
        Spacer(Modifier.width(6.dp))
        Icon(KairoIcons.Diamond, contentDescription = null, tint = DiamondColor.copy(alpha = if (enabled) 1f else 0.5f), modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            text = formatCount(price),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = if (enabled) DiamondColor else KairoColors.TextTertiary,
        )
    }
}

/** Mengambil Activity dari konteks Compose (dibutuhkan untuk menampilkan iklan). */
@Composable
fun rememberActivity() = LocalContext.current.findActivity()
