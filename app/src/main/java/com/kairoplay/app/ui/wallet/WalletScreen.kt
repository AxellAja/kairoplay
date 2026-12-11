package com.kairoplay.app.ui.wallet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.wallet.DailyBox
import com.kairoplay.app.data.wallet.DailyReward
import com.kairoplay.app.data.wallet.WalletRules
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.LocalAnimationsEnabled
import com.kairoplay.app.ui.theme.kairoClickable
import kotlinx.coroutines.launch

@Composable
fun WalletScreen(
    onBack: () -> Unit,
    onOpenPremium: () -> Unit,
    viewModel: WalletViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val activity = rememberActivity()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var reward by remember { mutableStateOf<DailyReward?>(null) }

    LaunchedEffect(Unit) { viewModel.prepareAds() }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Dompet", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = navInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // ---------- Saldo ----------
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BalanceCard(
                        label = "Diamond",
                        value = ui.wallet.diamonds,
                        icon = KairoIcons.Diamond,
                        tint = DiamondColor,
                        modifier = Modifier.weight(1f),
                    )
                    BalanceCard(
                        label = "Key",
                        value = ui.wallet.keys,
                        icon = KairoIcons.Key,
                        tint = KeyColor,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (ui.isPremium) {
                    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(KairoIcons.Premium, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Kamu Premium: semua episode terbuka tanpa key dan tanpa iklan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KairoColors.TextPrimary,
                            )
                        }
                    }
                }

                // ---------- Kotak harian ----------
                DailyBoxCard(
                    canClaim = ui.canClaim,
                    streak = ui.wallet.streak,
                    onOpened = { done -> viewModel.claimDaily { r -> reward = r; done() } },
                )

                // ---------- Tukar diamond ----------
                FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Tukar Diamond jadi Key",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = KairoColors.TextPrimary,
                        )
                        Text(
                            text = "Diskon: 1 key cukup ${WalletRules.KEY_PRICE} diamond (harga normal ${WalletRules.KEY_LIST_PRICE}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextSecondary,
                        )
                        BuyKeyRow(diamonds = ui.wallet.diamonds, count = 1, onBuy = { viewModel.buyKeys(1) })
                        BuyKeyRow(diamonds = ui.wallet.diamonds, count = 5, onBuy = { viewModel.buyKeys(5) })
                        BuyKeyRow(diamonds = ui.wallet.diamonds, count = 10, onBuy = { viewModel.buyKeys(10) })
                    }
                }

                // ---------- Iklan reward ----------
                FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Dapat Key Gratis",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = KairoColors.TextPrimary,
                        )
                        if (ui.isPremium) {
                            Text(
                                text = "Premium bebas iklan, jadi tidak perlu menonton iklan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KairoColors.TextSecondary,
                            )
                        } else {
                            Text(
                                text = "Tonton satu iklan sampai selesai untuk mendapat 1 key.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KairoColors.TextSecondary,
                            )
                            FlatButton(
                                text = if (ui.adReady) "Tonton iklan (+1 Key)" else "Memuat iklan…",
                                onClick = { activity?.let { viewModel.watchAd(it) } },
                                enabled = ui.adReady && activity != null,
                                icon = KairoIcons.PlayCircle,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // ---------- Premium ----------
                if (!ui.isPremium) {
                    FlatCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        onClick = onOpenPremium,
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(KairoIcons.Premium, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mau nonton tanpa key?",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = KairoColors.TextPrimary,
                                )
                                Text(
                                    text = "Premium membuka semua episode, tanpa iklan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KairoColors.TextSecondary,
                                )
                            }
                            Icon(KairoIcons.ChevronRight, contentDescription = null, tint = KairoColors.TextSecondary)
                        }
                    }
                }

                Text(
                    text = "1 key membuka 1 episode selamanya. Episode yang sudah dibuka tidak memakai key lagi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextTertiary,
                )

                message?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = KairoColors.IceCyanSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KairoColors.IceCyan.copy(alpha = 0.12f))
                            .kairoClickable(onClick = viewModel::clearMessage)
                            .padding(12.dp),
                    )
                }
            }
        }
    }

    reward?.let { r -> RewardDialog(reward = r, onDismiss = { reward = null }) }
}

@Composable
private fun BalanceCard(
    label: String,
    value: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    FlatCard(modifier = modifier, shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(text = label, style = MaterialTheme.typography.labelLarge, color = KairoColors.TextSecondary)
            }
            Text(
                text = formatCount(value),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = KairoColors.TextPrimary,
                maxLines = 1,
            )
        }
    }
}

/**
 * Kotak harian ala gacha: ketuk kotak [DailyBox.TAPS_TO_OPEN] kali, kotak bergoyang makin kuat,
 * lalu hadiah acak keluar (100–1000 diamond atau 1–4 key).
 */
@Composable
private fun DailyBoxCard(
    canClaim: Boolean,
    streak: Int,
    onOpened: (done: () -> Unit) -> Unit,
) {
    val animations = LocalAnimationsEnabled.current
    val scope = rememberCoroutineScope()
    var taps by rememberSaveable { mutableIntStateOf(0) }
    var opening by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }

    // Setelah klaim berhasil, tombol terkunci sampai hari berikutnya: reset hitungan ketukan.
    LaunchedEffect(canClaim) {
        if (!canClaim) {
            taps = 0
            opening = false
        }
    }

    val progress = taps.coerceAtMost(DailyBox.TAPS_TO_OPEN)
    val boxScale by animateFloatAsState(
        targetValue = if (animations) 1f + 0.05f * progress else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "boxScale",
    )

    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Kotak Harian",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
            )
            Text(
                text = if (canClaim) {
                    "Ketuk kotak ${DailyBox.TAPS_TO_OPEN}x untuk membukanya. Hadiah: 100–1.000 diamond atau 1–4 key."
                } else {
                    "Hadiah hari ini sudah diambil. Kembali besok ya!"
                },
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
                textAlign = TextAlign.Center,
            )

            Box(
                modifier = Modifier
                    .size(132.dp)
                    .scale(boxScale)
                    .rotate(shake.value)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.linearGradient(
                            if (canClaim) listOf(Color(0xFF2F7BFF), Color(0xFF38BDF8)) else listOf(Color(0xFF3A3D44), Color(0xFF2B2E34)),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(30.dp))
                    .kairoClickable(enabled = canClaim && !opening) {
                        val next = taps + 1
                        taps = next
                        if (animations) {
                            scope.launch {
                                shake.animateTo(10f, tween(50))
                                shake.animateTo(-10f, tween(80))
                                shake.animateTo(0f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
                            }
                        }
                        if (next >= DailyBox.TAPS_TO_OPEN) {
                            opening = true
                            onOpened {
                                opening = false
                                taps = 0
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KairoIcons.Gift,
                    contentDescription = "Buka kotak harian",
                    tint = if (canClaim) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(72.dp),
                )
            }

            if (canClaim) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(DailyBox.TAPS_TO_OPEN) { index ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (index < progress) KairoColors.IceCyan else Color.White.copy(alpha = 0.18f)),
                        )
                    }
                }
            }

            Text(
                text = if (streak > 0) {
                    "Hari beruntun: $streak · bonus +1 key setiap ${WalletRules.STREAK_BONUS_EVERY} hari beruntun"
                } else {
                    "Klaim tiap hari: setiap ${WalletRules.STREAK_BONUS_EVERY} hari beruntun dapat bonus +1 key"
                },
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextTertiary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RewardDialog(reward: DailyReward, onDismiss: () -> Unit) {
    val animations = LocalAnimationsEnabled.current
    val pop = remember { Animatable(if (animations) 0.4f else 1f) }
    LaunchedEffect(Unit) {
        if (animations) pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Dialog(onDismissRequest = onDismiss) {
        FlatCard(shape = RoundedCornerShape(24.dp), color = KairoColors.Surface) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Selamat!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = KairoColors.TextPrimary,
                )
                Box(modifier = Modifier.scale(pop.value)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (reward.diamonds > 0) RewardLine(KairoIcons.Diamond, DiamondColor, "+${formatCount(reward.diamonds)} Diamond")
                        if (reward.keys > 0) RewardLine(KairoIcons.Key, KeyColor, "+${reward.keys} Key")
                    }
                }
                if (reward.streakBonusKeys > 0) {
                    Text(
                        text = "Termasuk bonus ${reward.streak} hari beruntun!",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.IceCyanSoft,
                    )
                }
                Spacer(Modifier.height(4.dp))
                FlatButton(text = "Mantap", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun RewardLine(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = KairoColors.TextPrimary,
        )
    }
}
