package com.kairoplay.app.ui.minigame

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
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

private val LudoRed = Color(0xFFEF4444)
private val LudoGreen = Color(0xFF34D399)
private val LudoYellow = Color(0xFFFBBF24)
private val LudoBlue = Color(0xFF60A5FA)

private fun colorOf(color: LudoColor): Color = when (color) {
    LudoColor.RED -> LudoRed
    LudoColor.GREEN -> LudoGreen
    LudoColor.YELLOW -> LudoYellow
    LudoColor.BLUE -> LudoBlue
}

private fun segmentColorFor(cellIndex: Int): LudoColor = when (cellIndex / 13) {
    0 -> LudoColor.RED
    1 -> LudoColor.GREEN
    2 -> LudoColor.YELLOW
    else -> LudoColor.BLUE
}

private fun tokenLabel(pos: Int): String = when (pos) {
    LUDO_YARD -> "•"
    LUDO_HOME_LAST -> "✓"
    else -> pos.toString()
}

/**
 * Ludo: kamu (Merah) melawan 3 bot. Lintasan bersama digambar sebagai strip 4x13 sel
 * (bukan papan silang literal) supaya aman dari kesalahan tata letak piksel.
 */
@Composable
fun LudoScreen(
    onBack: () -> Unit,
    viewModel: LudoViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            GlassTopBar(title = "Ludo", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PlayerGrid(state = state, onTapToken = viewModel::moveToken)
                LudoBoardStrip(state = state)
                DiceArea(state = state, onRoll = viewModel::rollDice)
            }
        }

        if (state.phase == LudoPhase.FINISHED) {
            LudoFinishedOverlay(state = state, onRetry = viewModel::start, onBack = onBack)
        }
    }
}

@Composable
private fun PlayerGrid(state: LudoState, onTapToken: (Int) -> Unit) {
    val players = state.players
    if (players.size < 4) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PlayerPanel(player = players[0], state = state, onTapToken = onTapToken, modifier = Modifier.weight(1f))
            PlayerPanel(player = players[1], state = state, onTapToken = onTapToken, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PlayerPanel(player = players[2], state = state, onTapToken = onTapToken, modifier = Modifier.weight(1f))
            PlayerPanel(player = players[3], state = state, onTapToken = onTapToken, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlayerPanel(
    player: LudoPlayer,
    state: LudoState,
    onTapToken: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTurn = state.currentPlayer?.color == player.color
    val accent = colorOf(player.color)
    GlassSurface(
        modifier = modifier.then(
            if (isTurn) {
                Modifier.kairoGlow(color = accent, shape = RoundedCornerShape(18.dp), alpha = 0.28f, spread = 8.dp)
            } else {
                Modifier
            },
        ),
        shape = RoundedCornerShape(18.dp),
        tintAlpha = if (isTurn) 0.14f else 0.06f,
        accent = accent,
        borderAlpha = if (isTurn) 0.6f else 0.3f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(accent, CircleShape),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = ludoColorLabel(player.color),
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.TextPrimary,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (player.isBot) "Bot" else "Kamu",
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextTertiary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Kandang: ${player.yardCount} • Sampai: ${player.finishedCount}/4",
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextSecondary,
            )
            if (!player.isBot && isTurn && state.movableTokens.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    player.tokens.forEachIndexed { index, token ->
                        val enabled = index in state.movableTokens
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .alpha(if (enabled) 1f else 0.35f)
                                .background(accent, CircleShape)
                                .clickable(enabled = enabled) { onTapToken(index) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tokenLabel(token.pos),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LudoBoardStrip(state: LudoState) {
    val cellTokens = remember(state.players) {
        val map = Array(LUDO_RING_LENGTH) { mutableListOf<LudoColor>() }
        state.players.forEach { p ->
            p.tokens.forEach { t ->
                if (t.pos in 0..LUDO_PATH_SHARED) {
                    val cell = (ludoStartOffset(p.color) + t.pos) % LUDO_RING_LENGTH
                    map[cell].add(p.color)
                }
            }
        }
        map
    }

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        tintAlpha = 0.05f,
        borderAlpha = 0.35f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (rowIndex in 0 until 4) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 0 until 13) {
                        val cellIndex = rowIndex * 13 + col
                        BoardCell(
                            segmentColor = colorOf(segmentColorFor(cellIndex)),
                            isSafe = cellIndex % 13 == 0,
                            tokens = cellTokens[cellIndex],
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardCell(segmentColor: Color, isSafe: Boolean, tokens: List<LudoColor>, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(segmentColor.copy(alpha = if (isSafe) 0.3f else 0.12f), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val top = tokens.firstOrNull()
        if (top != null) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(colorOf(top), CircleShape),
            )
        }
    }
}

@Composable
private fun DiceArea(state: LudoState, onRoll: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlassSurface(
                modifier = Modifier
                    .size(56.dp)
                    .kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(16.dp), alpha = 0.22f, spread = 6.dp),
                shape = RoundedCornerShape(16.dp),
                tintAlpha = 0.08f,
                borderAlpha = 0.4f,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = state.lastRoll?.toString() ?: "-",
                    style = MaterialTheme.typography.headlineSmall,
                    color = KairoColors.TextPrimary,
                )
            }
            Text(
                text = state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.TextSecondary,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        GlassButton(
            text = "Lempar Dadu",
            onClick = onRoll,
            enabled = state.canRoll,
            icon = KairoIcons.Dice,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LudoFinishedOverlay(state: LudoState, onRetry: () -> Unit, onBack: () -> Unit) {
    val winner = state.winner
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KairoColors.Scrim.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            modifier = Modifier
                .padding(32.dp)
                .width(280.dp)
                .kairoGlow(
                    color = if (winner == LudoColor.RED) KairoColors.IceCyan else KairoColors.Danger,
                    shape = RoundedCornerShape(28.dp),
                    alpha = 0.3f,
                    spread = 10.dp,
                ),
            shape = RoundedCornerShape(28.dp),
            tintAlpha = 0.1f,
            borderAlpha = 0.6f,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = when (winner) {
                        LudoColor.RED -> "Kamu Menang!"
                        null -> "Permainan Berakhir"
                        else -> "Bot ${ludoColorLabel(winner)} Menang"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = KairoColors.TextPrimary,
                    textAlign = TextAlign.Center,
                )
                if (state.chipsWon > 0) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "+${state.chipsWon} chip",
                        style = MaterialTheme.typography.titleMedium,
                        color = KairoColors.IceCyanSoft,
                    )
                }
                Spacer(Modifier.height(20.dp))
                GlassButton(text = "Main Lagi", onClick = onRetry, icon = KairoIcons.Retry, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                GlassButton(text = "Kembali", onClick = onBack, primary = false, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
