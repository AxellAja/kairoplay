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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@Composable
fun ChessScreen(
    onBack: () -> Unit,
    viewModel: ChessViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            GlassTopBar(title = "Catur", onBack = onBack)
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatusRow(state = state)
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    tintAlpha = 0.05f,
                    borderAlpha = 0.35f,
                ) {
                    ChessBoardView(
                        state = state,
                        onTapSquare = viewModel::selectSquare,
                        modifier = Modifier.fillMaxWidth().padding(6.dp),
                    )
                }
                Text(
                    text = "Kamu memegang bidak putih. Ketuk bidak, lalu ketuk kotak tujuan.",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                )
            }
        }
        if (state.phase != ChessGamePhase.PLAYING) {
            ChessResultOverlay(state = state, onRetry = viewModel::restart, onBack = onBack)
        }
    }
}

@Composable
private fun StatusRow(state: ChessUiState) {
    val text = when {
        state.isBotThinking -> "Bot sedang berpikir..."
        state.board.turn == PieceColor.WHITE && state.inCheck -> "Giliranmu — Skak!"
        state.board.turn == PieceColor.WHITE -> "Giliranmu"
        state.inCheck -> "Giliran bot — Skak!"
        else -> "Giliran bot"
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = KairoColors.TextPrimary,
    )
}

@Composable
private fun ChessBoardView(state: ChessUiState, onTapSquare: (Square) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        for (displayRow in 7 downTo 0) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..7) {
                    val square = Square(displayRow, col)
                    val piece = state.board.pieces[square]
                    val isLight = (displayRow + col) % 2 == 0
                    val isSelected = state.selected == square
                    val isLegalDest = square in state.legalDestinations
                    val isLastMove = state.lastMove?.let { it.from == square || it.to == square } == true
                    ChessSquare(
                        piece = piece,
                        isLight = isLight,
                        isSelected = isSelected,
                        isLegalDest = isLegalDest,
                        isLastMove = isLastMove,
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        onClick = { onTapSquare(square) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChessSquare(
    piece: ChessPiece?,
    isLight: Boolean,
    isSelected: Boolean,
    isLegalDest: Boolean,
    isLastMove: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val base = if (isLight) Color(0xFFE8EDF2) else Color(0xFF5B7A99)
    val overlay = when {
        isSelected -> KairoColors.IceCyan.copy(alpha = 0.55f)
        isLegalDest -> KairoColors.IceCyan.copy(alpha = 0.32f)
        isLastMove -> KairoColors.IceCyan.copy(alpha = 0.18f)
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .background(base)
            .background(overlay)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (piece != null) {
            Text(
                text = pieceSymbol(piece),
                fontSize = 22.sp,
                color = Color(0xFF1E293B),
            )
        } else if (isLegalDest) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(KairoColors.IceCyan.copy(alpha = 0.7f), CircleShape),
            )
        }
    }
}

private fun pieceSymbol(piece: ChessPiece): String = when (piece.color) {
    PieceColor.WHITE -> when (piece.type) {
        PieceType.KING -> "\u2654"
        PieceType.QUEEN -> "\u2655"
        PieceType.ROOK -> "\u2656"
        PieceType.BISHOP -> "\u2657"
        PieceType.KNIGHT -> "\u2658"
        PieceType.PAWN -> "\u2659"
    }
    PieceColor.BLACK -> when (piece.type) {
        PieceType.KING -> "\u265A"
        PieceType.QUEEN -> "\u265B"
        PieceType.ROOK -> "\u265C"
        PieceType.BISHOP -> "\u265D"
        PieceType.KNIGHT -> "\u265E"
        PieceType.PAWN -> "\u265F"
    }
}

@Composable
private fun ChessResultOverlay(state: ChessUiState, onRetry: () -> Unit, onBack: () -> Unit) {
    val title = when (state.phase) {
        ChessGamePhase.CHECKMATE_WIN -> "Skakmat! Kamu Menang"
        ChessGamePhase.CHECKMATE_LOSS -> "Skakmat, Bot Menang"
        ChessGamePhase.STALEMATE -> "Seri (Buntu)"
        ChessGamePhase.MOVE_LIMIT_DRAW -> "Seri (Batas Langkah)"
        ChessGamePhase.PLAYING -> ""
    }
    val accent = when (state.phase) {
        ChessGamePhase.CHECKMATE_WIN -> KairoColors.IceCyan
        ChessGamePhase.CHECKMATE_LOSS -> KairoColors.Danger
        else -> KairoColors.TextSecondary
    }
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
                .kairoGlow(color = accent, shape = RoundedCornerShape(24.dp), alpha = 0.3f, spread = 10.dp),
            shape = RoundedCornerShape(24.dp),
            tintAlpha = 0.1f,
            borderAlpha = 0.6f,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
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
