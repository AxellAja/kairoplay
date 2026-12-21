package com.kairoplay.app.ui.minigame

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.components.InfoPill
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow
import com.kairoplay.app.ui.wallet.ChipColor
import com.kairoplay.app.ui.wallet.CurrencyChip

/**
 * Hub Minigame: saldo chip (bukan uang asli) + bonus gratis berkala, lalu pilihan game
 * (Susun Balok, Catur, Ludo, Poker, serta Tebak Anime sebagai game tambahan orisinal).
 */
@Composable
fun MinigameScreen(
    onBack: () -> Unit,
    onOpenSusunBalok: () -> Unit,
    onOpenCatur: () -> Unit,
    onOpenLudo: () -> Unit,
    onOpenPoker: () -> Unit,
    onOpenTebakAnime: () -> Unit,
    viewModel: MinigameViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(state.bonusMessage) {
        val message = state.bonusMessage
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.consumeBonusMessage()
        }
    }

    val games = remember(onOpenSusunBalok, onOpenCatur, onOpenLudo, onOpenPoker, onOpenTebakAnime) {
        listOf(
            MiniGameEntry(
                title = "Susun Balok",
                subtitle = "Tumpuk balok setinggi mungkin tanpa jatuh",
                icon = KairoIcons.Puzzle,
                available = false,
                onClick = onOpenSusunBalok,
            ),
            MiniGameEntry(
                title = "Catur",
                subtitle = "Catur klasik, lawan bot",
                icon = KairoIcons.ChessBoard,
                available = false,
                onClick = onOpenCatur,
            ),
            MiniGameEntry(
                title = "Ludo",
                subtitle = "Lempar dadu, kejar pulang 4 bidak",
                icon = KairoIcons.Dice,
                available = false,
                onClick = onOpenLudo,
            ),
            MiniGameEntry(
                title = "Poker",
                subtitle = "Texas Hold'em pakai chip, bukan uang asli",
                icon = KairoIcons.Cards,
                available = false,
                onClick = onOpenPoker,
            ),
            MiniGameEntry(
                title = "Tebak Anime",
                subtitle = "Tebak judul dari poster yang disamarkan",
                icon = KairoIcons.Quiz,
                available = false,
                onClick = onOpenTebakAnime,
            ),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Minigame", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = navInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "chips") {
                    ChipBalanceCard(chips = state.chips, onClaimBonus = viewModel::claimBonus)
                }

                item(key = "section-label") {
                    Text(
                        text = "Pilih Game",
                        style = MaterialTheme.typography.titleMedium,
                        color = KairoColors.TextPrimary,
                    )
                }

                items(games.chunked(2), key = { it.joinToString { game -> game.title } }) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        pair.forEach { entry -> MiniGameCard(entry = entry, modifier = Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private data class MiniGameEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val available: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun ChipBalanceCard(chips: Int, onClaimBonus: () -> Unit) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .kairoGlow(color = ChipColor, shape = RoundedCornerShape(24.dp), alpha = 0.2f, spread = 6.dp),
        shape = RoundedCornerShape(24.dp),
        tintAlpha = 0.07f,
        accent = ChipColor,
        borderAlpha = 0.4f,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Saldo Chip",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.TextSecondary,
                )
                Spacer(Modifier.height(4.dp))
                CurrencyChip(icon = KairoIcons.Coin, tint = ChipColor, value = chips)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Chip hanya untuk main, bukan uang asli.",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                )
            }
            GlassButton(
                text = "Klaim Bonus",
                onClick = onClaimBonus,
                icon = KairoIcons.Gift,
                primary = false,
                height = 44.dp,
            )
        }
    }
}

@Composable
private fun MiniGameCard(entry: MiniGameEntry, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier
            .aspectRatio(0.92f)
            .kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(24.dp), alpha = 0.18f, spread = 6.dp),
        shape = RoundedCornerShape(24.dp),
        tintAlpha = 0.07f,
        borderAlpha = 0.4f,
        onClick = entry.onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = KairoColors.IceCyanSoft,
                modifier = Modifier.size(28.dp),
            )
            Column {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = KairoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!entry.available) {
                    Spacer(Modifier.height(8.dp))
                    InfoPill(text = "Segera hadir")
                }
            }
        }
    }
}
