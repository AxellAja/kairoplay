package com.kairoplay.app.ui.minigame

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow

private const val POKER_BUY_IN = 500

private fun rankSymbol(rank: Int): String = when (rank) {
    11 -> "J"
    12 -> "Q"
    13 -> "K"
    14 -> "A"
    else -> rank.toString()
}

private fun suitSymbol(suit: Suit): String = when (suit) {
    Suit.SPADES -> "\u2660"
    Suit.HEARTS -> "\u2665"
    Suit.DIAMONDS -> "\u2666"
    Suit.CLUBS -> "\u2663"
}

private fun suitColor(suit: Suit): Color = when (suit) {
    Suit.HEARTS, Suit.DIAMONDS -> Color(0xFFDC2626)
    Suit.SPADES, Suit.CLUBS -> Color(0xFF111827)
}

/**
 * Texas Hold'em vs 3 bot. Buy-in 500 chip dari dompet, stack akhir dikembalikan saat keluar meja.
 */
@Composable
fun PokerScreen(
    onBack: () -> Unit,
    viewModel: PokerViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val walletChips by viewModel.walletChips.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Poker", onBack = onBack)
            when (state.phase) {
                PokerPhase.BUY_IN -> BuyInContent(walletChips = walletChips, message = state.message, onSitDown = viewModel::sitDown)
                PokerPhase.IN_HAND, PokerPhase.HAND_OVER -> TableContent(state = state, viewModel = viewModel)
                PokerPhase.LEFT_TABLE -> TableContent(state = state, viewModel = viewModel)
            }
        }

        if (state.phase == PokerPhase.HAND_OVER) {
            HandOverOverlay(state = state, onNext = viewModel::nextHand, onLeave = viewModel::leaveNow)
        }
        if (state.phase == PokerPhase.LEFT_TABLE) {
            LeftTableOverlay(state = state, onPlayAgain = viewModel::resetToBuyIn, onBack = onBack)
        }
    }
}

@Composable
private fun BuyInContent(walletChips: Int, message: String, onSitDown: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Texas Hold'em",
            style = MaterialTheme.typography.titleLarge,
            color = KairoColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Kamu vs 3 bot, pakai chip (bukan uang asli).",
            style = MaterialTheme.typography.bodyMedium,
            color = KairoColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Text(text = "Chip kamu: $walletChips", style = MaterialTheme.typography.titleMedium, color = KairoColors.IceCyanSoft)
        Text(text = "Buy-in: $POKER_BUY_IN chip", style = MaterialTheme.typography.bodyMedium, color = KairoColors.TextSecondary)
        if (message.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = KairoColors.Danger, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(20.dp))
        GlassButton(
            text = "Duduk di Meja",
            onClick = onSitDown,
            enabled = walletChips >= POKER_BUY_IN,
            icon = KairoIcons.Cards,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TableContent(state: PokerState, viewModel: PokerViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "${streetLabel(state.street)} \u2022 Tangan #${state.handNumber}",
            style = MaterialTheme.typography.labelMedium,
            color = KairoColors.TextSecondary,
        )
        OpponentRow(state = state)
        CommunityCardsRow(state = state)
        PotRow(state = state)
        HumanPanel(state = state)
        if (state.phase == PokerPhase.IN_HAND) {
            ActionBar(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun OpponentRow(state: PokerState) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 1..3) {
            val seat = state.seats.getOrNull(i) ?: continue
            SeatPanel(
                seat = seat,
                isTurn = state.currentSeatIndex == i && state.phase == PokerPhase.IN_HAND,
                isButton = state.buttonIndex == i,
                reveal = state.phase == PokerPhase.HAND_OVER && seat.status != SeatStatus.FOLDED,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SeatPanel(seat: PokerSeat, isTurn: Boolean, isButton: Boolean, reveal: Boolean, modifier: Modifier = Modifier) {
    val folded = seat.status == SeatStatus.FOLDED
    val out = seat.status == SeatStatus.OUT
    GlassSurface(
        modifier = modifier
            .alpha(if (folded || out) 0.45f else 1f)
            .then(
                if (isTurn) {
                    Modifier.kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(16.dp), alpha = 0.3f, spread = 8.dp)
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(16.dp),
        tintAlpha = if (isTurn) 0.14f else 0.06f,
        borderAlpha = if (isTurn) 0.6f else 0.3f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = seat.name, style = MaterialTheme.typography.labelSmall, color = KairoColors.TextPrimary, maxLines = 1)
                if (isButton) {
                    Spacer(Modifier.width(4.dp))
                    Text(text = "(D)", style = MaterialTheme.typography.labelSmall, color = KairoColors.IceCyanSoft)
                }
            }
            Text(text = "${seat.stack} chip", style = MaterialTheme.typography.labelSmall, color = KairoColors.TextSecondary)
            if (out) {
                Text(text = "Keluar", style = MaterialTheme.typography.labelSmall, color = KairoColors.TextTertiary)
            } else {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    seat.holeCards.forEach { card -> MiniCard(card = if (reveal) card else null) }
                }
                if (seat.committed > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(text = "Taruhan: ${seat.committed}", style = MaterialTheme.typography.labelSmall, color = KairoColors.TextTertiary)
                }
                seat.lastAction?.let { label ->
                    Text(text = label, style = MaterialTheme.typography.labelSmall, color = KairoColors.IceCyanSoft)
                }
            }
        }
    }
}

@Composable
private fun MiniCard(card: Card?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(22.dp)
            .height(30.dp)
            .background(
                if (card == null) KairoColors.IceCyanDeep.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.92f),
                RoundedCornerShape(4.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (card != null) {
            Text(
                text = rankSymbol(card.rank) + suitSymbol(card.suit),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = suitColor(card.suit),
            )
        }
    }
}

@Composable
private fun BigCard(card: Card?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(34.dp)
            .height(46.dp)
            .background(
                if (card == null) KairoColors.IceCyanDeep.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.95f),
                RoundedCornerShape(6.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (card != null) {
            Text(
                text = rankSymbol(card.rank) + suitSymbol(card.suit),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = suitColor(card.suit),
            )
        }
    }
}

@Composable
private fun CommunityCardsRow(state: PokerState) {
    GlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), tintAlpha = 0.05f, borderAlpha = 0.3f) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.community.isEmpty()) {
                Text(text = "Kartu komunitas belum dibuka", style = MaterialTheme.typography.labelSmall, color = KairoColors.TextTertiary)
            } else {
                state.community.forEach { card -> BigCard(card = card) }
            }
        }
    }
}

@Composable
private fun PotRow(state: PokerState) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = "Pot: ${state.pot} chip", style = MaterialTheme.typography.titleSmall, color = KairoColors.TextPrimary)
        if (state.currentBet > 0) {
            Text(text = "Taruhan: ${state.currentBet}", style = MaterialTheme.typography.labelMedium, color = KairoColors.TextSecondary)
        }
    }
}

@Composable
private fun HumanPanel(state: PokerState) {
    val seat = state.seats.getOrNull(0) ?: return
    val isTurn = state.currentSeatIndex == 0 && state.phase == PokerPhase.IN_HAND
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isTurn) {
                    Modifier.kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(18.dp), alpha = 0.3f, spread = 8.dp)
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(18.dp),
        tintAlpha = if (isTurn) 0.14f else 0.07f,
        borderAlpha = if (isTurn) 0.6f else 0.35f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "Kamu", style = MaterialTheme.typography.labelMedium, color = KairoColors.TextPrimary)
                Text(text = "${seat.stack} chip", style = MaterialTheme.typography.labelMedium, color = KairoColors.TextSecondary)
            }
            Spacer(Modifier.height(6.dp))
            if (seat.holeCards.isEmpty()) {
                Text(text = "Menunggu kartu...", style = MaterialTheme.typography.labelSmall, color = KairoColors.TextTertiary)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    seat.holeCards.forEach { card -> BigCard(card = card) }
                }
            }
            if (seat.committed > 0) {
                Spacer(Modifier.height(6.dp))
                Text(text = "Taruhan kamu: ${seat.committed}", style = MaterialTheme.typography.labelSmall, color = KairoColors.TextTertiary)
            }
            seat.lastAction?.let { label ->
                Spacer(Modifier.height(4.dp))
                Text(text = "Aksi terakhir: $label", style = MaterialTheme.typography.labelSmall, color = KairoColors.IceCyanSoft)
            }
        }
    }
}

@Composable
private fun ActionBar(state: PokerState, viewModel: PokerViewModel) {
    val canAct = state.canAct && state.currentSeatIndex == 0
    val toCall = currentToCall(state)
    val raiseAdditional = currentRaiseAdditional(state)
    val seat = state.seats.getOrNull(0)
    val canRaiseSeparately = seat != null && raiseAdditional > 0 && raiseAdditional < seat.stack

    Column(modifier = Modifier.fillMaxWidth()) {
        if (state.message.isNotBlank()) {
            Text(text = state.message, style = MaterialTheme.typography.labelMedium, color = KairoColors.TextSecondary)
            Spacer(Modifier.height(8.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(
                text = "Lipat",
                onClick = viewModel::fold,
                enabled = canAct,
                primary = false,
                modifier = Modifier.weight(1f),
            )
            GlassButton(
                text = if (toCall == 0) "Check" else "Call $toCall",
                onClick = viewModel::checkOrCall,
                enabled = canAct,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canRaiseSeparately) {
                GlassButton(
                    text = "Naikkan +$raiseAdditional",
                    onClick = viewModel::raise,
                    enabled = canAct,
                    modifier = Modifier.weight(1f),
                )
            }
            GlassButton(
                text = "All-in",
                onClick = viewModel::allIn,
                enabled = canAct && (seat?.stack ?: 0) > 0,
                primary = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HandOverOverlay(state: PokerState, onNext: () -> Unit, onLeave: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KairoColors.Scrim.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            modifier = Modifier
                .padding(32.dp)
                .width(300.dp),
            shape = RoundedCornerShape(24.dp),
            tintAlpha = 0.1f,
            borderAlpha = 0.6f,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = "Tangan Selesai", style = MaterialTheme.typography.titleMedium, color = KairoColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                if (state.showdownResults.isEmpty()) {
                    Text(
                        text = "Tidak ada yang menang.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KairoColors.TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    state.showdownResults.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KairoColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                GlassButton(
                    text = "Tangan Berikutnya",
                    onClick = onNext,
                    icon = KairoIcons.ChevronRight,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                GlassButton(text = "Keluar Meja", onClick = onLeave, primary = false, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun LeftTableOverlay(state: PokerState, onPlayAgain: () -> Unit, onBack: () -> Unit) {
    val finalStack = state.humanStackFinal ?: 0
    val net = finalStack - POKER_BUY_IN
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KairoColors.Scrim.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            modifier = Modifier
                .padding(32.dp)
                .width(300.dp)
                .kairoGlow(
                    color = if (net >= 0) KairoColors.IceCyan else KairoColors.Danger,
                    shape = RoundedCornerShape(24.dp),
                    alpha = 0.3f,
                    spread = 10.dp,
                ),
            shape = RoundedCornerShape(24.dp),
            tintAlpha = 0.1f,
            borderAlpha = 0.6f,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = "Keluar Meja", style = MaterialTheme.typography.titleLarge, color = KairoColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                Text(text = "Bawa pulang: $finalStack chip", style = MaterialTheme.typography.titleMedium, color = KairoColors.IceCyanSoft)
                Text(
                    text = if (net >= 0) "Untung $net chip" else "Rugi ${-net} chip",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (net >= 0) KairoColors.Success else KairoColors.Danger,
                )
                Spacer(Modifier.height(20.dp))
                GlassButton(
                    text = "Main Lagi",
                    onClick = onPlayAgain,
                    icon = KairoIcons.Retry,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                GlassButton(text = "Kembali", onClick = onBack, primary = false, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
