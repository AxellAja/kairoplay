package com.kairoplay.app.ui.minigame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.MinigameStatsStore
import com.kairoplay.app.data.wallet.WalletRepository
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Mesin Catur lokal: representasi papan, generator langkah legal (termasuk rokade,
 * en passant, promosi otomatis ke menteri), deteksi skak/skakmat/buntu, dan bot lawan
 * sederhana (minimax 2-ply berbasis nilai materi). Pemain selalu memegang bidak PUTIH,
 * bot selalu HITAM. Semua tipe & fungsi di sini private kecuali yang dibutuhkan layar
 * (ChessScreen) untuk merender ChessUiState.
 */

enum class PieceType { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING }

enum class PieceColor { WHITE, BLACK }

enum class CastleRight { WHITE_KINGSIDE, WHITE_QUEENSIDE, BLACK_KINGSIDE, BLACK_QUEENSIDE }

enum class ChessGamePhase { PLAYING, CHECKMATE_WIN, CHECKMATE_LOSS, STALEMATE, MOVE_LIMIT_DRAW }

data class Square(val row: Int, val col: Int)

data class ChessPiece(val type: PieceType, val color: PieceColor)

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastle: Boolean = false,
    val isEnPassant: Boolean = false,
)

data class ChessBoardState(
    val pieces: Map<Square, ChessPiece>,
    val turn: PieceColor,
    val castlingRights: Set<CastleRight>,
    val enPassantTarget: Square?,
)

data class ChessUiState(
    val board: ChessBoardState = initialBoard(),
    val selected: Square? = null,
    val legalDestinations: List<Square> = emptyList(),
    val phase: ChessGamePhase = ChessGamePhase.PLAYING,
    val isBotThinking: Boolean = false,
    val inCheck: Boolean = false,
    val moveCount: Int = 0,
    val chipsWon: Int = 0,
    val lastMove: ChessMove? = null,
)

private val KNIGHT_OFFSETS = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
private val KING_OFFSETS = listOf(-1 to -1, -1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to -1, 1 to 0, 1 to 1)
private val DIAGONAL_DIRS = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
private val ORTHOGONAL_DIRS = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)

private fun opposite(color: PieceColor): PieceColor =
    if (color == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

private fun findKing(pieces: Map<Square, ChessPiece>, color: PieceColor): Square? =
    pieces.entries.firstOrNull { it.value.color == color && it.value.type == PieceType.KING }?.key

/** Apakah `target` bisa diserang langsung oleh salah satu bidak warna [byColor] (dipakai untuk deteksi skak & rokade). */
private fun isAttacked(pieces: Map<Square, ChessPiece>, target: Square, byColor: PieceColor): Boolean {
    val pawnFromRow = if (byColor == PieceColor.WHITE) target.row - 1 else target.row + 1
    for (dc in intArrayOf(-1, 1)) {
        val p = pieces[Square(pawnFromRow, target.col + dc)]
        if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
    }
    for ((dr, dc) in KNIGHT_OFFSETS) {
        val p = pieces[Square(target.row + dr, target.col + dc)]
        if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
    }
    for ((dr, dc) in KING_OFFSETS) {
        val p = pieces[Square(target.row + dr, target.col + dc)]
        if (p != null && p.color == byColor && p.type == PieceType.KING) return true
    }
    for ((dr, dc) in DIAGONAL_DIRS) {
        var r = target.row + dr
        var c = target.col + dc
        while (r in 0..7 && c in 0..7) {
            val p = pieces[Square(r, c)]
            if (p != null) {
                if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                break
            }
            r += dr
            c += dc
        }
    }
    for ((dr, dc) in ORTHOGONAL_DIRS) {
        var r = target.row + dr
        var c = target.col + dc
        while (r in 0..7 && c in 0..7) {
            val p = pieces[Square(r, c)]
            if (p != null) {
                if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                break
            }
            r += dr
            c += dc
        }
    }
    return false
}

private fun isInCheck(state: ChessBoardState, color: PieceColor): Boolean {
    val kingSquare = findKing(state.pieces, color) ?: return false
    return isAttacked(state.pieces, kingSquare, opposite(color))
}

private fun initialBoard(): ChessBoardState {
    val pieces = mutableMapOf<Square, ChessPiece>()
    val backRank = listOf(
        PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
        PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK,
    )
    for (col in 0..7) {
        pieces[Square(0, col)] = ChessPiece(backRank[col], PieceColor.WHITE)
        pieces[Square(1, col)] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
        pieces[Square(6, col)] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
        pieces[Square(7, col)] = ChessPiece(backRank[col], PieceColor.BLACK)
    }
    return ChessBoardState(
        pieces = pieces,
        turn = PieceColor.WHITE,
        castlingRights = CastleRight.values().toSet(),
        enPassantTarget = null,
    )
}

private fun addOffsetMoves(
    state: ChessBoardState,
    square: Square,
    piece: ChessPiece,
    offsets: List<Pair<Int, Int>>,
    moves: MutableList<ChessMove>,
) {
    for ((dr, dc) in offsets) {
        val to = Square(square.row + dr, square.col + dc)
        if (to.row !in 0..7 || to.col !in 0..7) continue
        val target = state.pieces[to]
        if (target == null || target.color != piece.color) {
            moves.add(ChessMove(square, to))
        }
    }
}

private fun addSlidingMoves(
    state: ChessBoardState,
    square: Square,
    piece: ChessPiece,
    dirs: List<Pair<Int, Int>>,
    moves: MutableList<ChessMove>,
) {
    for ((dr, dc) in dirs) {
        var r = square.row + dr
        var c = square.col + dc
        while (r in 0..7 && c in 0..7) {
            val to = Square(r, c)
            val target = state.pieces[to]
            if (target == null) {
                moves.add(ChessMove(square, to))
            } else {
                if (target.color != piece.color) moves.add(ChessMove(square, to))
                break
            }
            r += dr
            c += dc
        }
    }
}

private fun addPawnMoves(state: ChessBoardState, square: Square, piece: ChessPiece, moves: MutableList<ChessMove>) {
    val dir = if (piece.color == PieceColor.WHITE) 1 else -1
    val startRow = if (piece.color == PieceColor.WHITE) 1 else 6
    val promoteRow = if (piece.color == PieceColor.WHITE) 7 else 0

    val oneForward = Square(square.row + dir, square.col)
    if (oneForward.row in 0..7 && state.pieces[oneForward] == null) {
        moves.add(ChessMove(square, oneForward, promotion = if (oneForward.row == promoteRow) PieceType.QUEEN else null))
        if (square.row == startRow) {
            val twoForward = Square(square.row + 2 * dir, square.col)
            if (state.pieces[twoForward] == null) {
                moves.add(ChessMove(square, twoForward))
            }
        }
    }
    for (dc in intArrayOf(-1, 1)) {
        val to = Square(square.row + dir, square.col + dc)
        if (to.row !in 0..7 || to.col !in 0..7) continue
        val target = state.pieces[to]
        if (target != null && target.color != piece.color) {
            moves.add(ChessMove(square, to, promotion = if (to.row == promoteRow) PieceType.QUEEN else null))
        } else if (target == null && to == state.enPassantTarget) {
            moves.add(ChessMove(square, to, isEnPassant = true))
        }
    }
}

private fun addCastleMoves(state: ChessBoardState, square: Square, piece: ChessPiece, moves: MutableList<ChessMove>) {
    val color = piece.color
    val row = if (color == PieceColor.WHITE) 0 else 7
    if (square != Square(row, 4)) return
    if (isInCheck(state, color)) return

    val enemy = opposite(color)
    val kingside = if (color == PieceColor.WHITE) CastleRight.WHITE_KINGSIDE else CastleRight.BLACK_KINGSIDE
    val queenside = if (color == PieceColor.WHITE) CastleRight.WHITE_QUEENSIDE else CastleRight.BLACK_QUEENSIDE

    if (kingside in state.castlingRights) {
        val f = Square(row, 5)
        val g = Square(row, 6)
        if (state.pieces[f] == null && state.pieces[g] == null &&
            !isAttacked(state.pieces, f, enemy) && !isAttacked(state.pieces, g, enemy)
        ) {
            moves.add(ChessMove(square, g, isCastle = true))
        }
    }
    if (queenside in state.castlingRights) {
        val d = Square(row, 3)
        val c = Square(row, 2)
        val b = Square(row, 1)
        if (state.pieces[d] == null && state.pieces[c] == null && state.pieces[b] == null &&
            !isAttacked(state.pieces, d, enemy) && !isAttacked(state.pieces, c, enemy)
        ) {
            moves.add(ChessMove(square, c, isCastle = true))
        }
    }
}

private fun pseudoMovesForPiece(state: ChessBoardState, square: Square): List<ChessMove> {
    val piece = state.pieces[square] ?: return emptyList()
    val moves = mutableListOf<ChessMove>()
    when (piece.type) {
        PieceType.PAWN -> addPawnMoves(state, square, piece, moves)
        PieceType.KNIGHT -> addOffsetMoves(state, square, piece, KNIGHT_OFFSETS, moves)
        PieceType.KING -> {
            addOffsetMoves(state, square, piece, KING_OFFSETS, moves)
            addCastleMoves(state, square, piece, moves)
        }
        PieceType.BISHOP -> addSlidingMoves(state, square, piece, DIAGONAL_DIRS, moves)
        PieceType.ROOK -> addSlidingMoves(state, square, piece, ORTHOGONAL_DIRS, moves)
        PieceType.QUEEN -> {
            addSlidingMoves(state, square, piece, DIAGONAL_DIRS, moves)
            addSlidingMoves(state, square, piece, ORTHOGONAL_DIRS, moves)
        }
    }
    return moves
}

private fun applyMove(state: ChessBoardState, move: ChessMove): ChessBoardState {
    val piece = state.pieces[move.from] ?: return state
    val pieces = state.pieces.toMutableMap()
    pieces.remove(move.from)

    if (move.isEnPassant) {
        pieces.remove(Square(move.from.row, move.to.col))
    }

    pieces[move.to] = if (move.promotion != null) piece.copy(type = move.promotion) else piece

    if (move.isCastle) {
        val row = move.from.row
        if (move.to.col == 6) {
            val rook = pieces.remove(Square(row, 7))
            if (rook != null) pieces[Square(row, 5)] = rook
        } else if (move.to.col == 2) {
            val rook = pieces.remove(Square(row, 0))
            if (rook != null) pieces[Square(row, 3)] = rook
        }
    }

    var rights = state.castlingRights
    if (piece.type == PieceType.KING) {
        rights = rights - setOf(
            if (piece.color == PieceColor.WHITE) CastleRight.WHITE_KINGSIDE else CastleRight.BLACK_KINGSIDE,
            if (piece.color == PieceColor.WHITE) CastleRight.WHITE_QUEENSIDE else CastleRight.BLACK_QUEENSIDE,
        )
    }
    fun clearRookRight(square: Square) {
        rights = when (square) {
            Square(0, 0) -> rights - CastleRight.WHITE_QUEENSIDE
            Square(0, 7) -> rights - CastleRight.WHITE_KINGSIDE
            Square(7, 0) -> rights - CastleRight.BLACK_QUEENSIDE
            Square(7, 7) -> rights - CastleRight.BLACK_KINGSIDE
            else -> rights
        }
    }
    clearRookRight(move.from)
    clearRookRight(move.to)

    val enPassant = if (piece.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
        Square((move.from.row + move.to.row) / 2, move.from.col)
    } else {
        null
    }

    return state.copy(
        pieces = pieces,
        turn = opposite(state.turn),
        castlingRights = rights,
        enPassantTarget = enPassant,
    )
}

private fun legalMoves(state: ChessBoardState, square: Square): List<ChessMove> {
    val piece = state.pieces[square] ?: return emptyList()
    if (piece.color != state.turn) return emptyList()
    return pseudoMovesForPiece(state, square).filter { move ->
        val after = applyMove(state, move)
        !isInCheck(after, piece.color)
    }
}

private fun allLegalMoves(state: ChessBoardState): List<ChessMove> =
    state.pieces.keys.filter { state.pieces[it]?.color == state.turn }.flatMap { legalMoves(state, it) }

private fun isCheckmate(state: ChessBoardState): Boolean =
    isInCheck(state, state.turn) && allLegalMoves(state).isEmpty()

private fun isStalemate(state: ChessBoardState): Boolean =
    !isInCheck(state, state.turn) && allLegalMoves(state).isEmpty()

private fun materialValue(type: PieceType): Int = when (type) {
    PieceType.PAWN -> 1
    PieceType.KNIGHT -> 3
    PieceType.BISHOP -> 3
    PieceType.ROOK -> 5
    PieceType.QUEEN -> 9
    PieceType.KING -> 0
}

private fun materialBalance(state: ChessBoardState, forColor: PieceColor): Int {
    var balance = 0
    for (p in state.pieces.values) {
        val value = materialValue(p.type)
        balance += if (p.color == forColor) value else -value
    }
    return balance
}

/** Bot sederhana: minimax 2-ply (langkah bot, lalu balasan terbaik lawan) berbasis selisih materi. */
private fun pickBotMove(state: ChessBoardState, botColor: PieceColor): ChessMove? {
    val myMoves = allLegalMoves(state)
    if (myMoves.isEmpty()) return null
    var bestMove: ChessMove? = null
    var bestScore = Int.MIN_VALUE
    for (move in myMoves.shuffled()) {
        val afterMy = applyMove(state, move)
        val score = if (isCheckmate(afterMy)) {
            100_000
        } else {
            val oppMoves = allLegalMoves(afterMy)
            if (oppMoves.isEmpty()) {
                materialBalance(afterMy, botColor)
            } else {
                var worst = Int.MAX_VALUE
                for (oppMove in oppMoves) {
                    val afterOpp = applyMove(afterMy, oppMove)
                    val oppScore = materialBalance(afterOpp, botColor)
                    if (oppScore < worst) worst = oppScore
                }
                worst
            }
        }
        if (score > bestScore) {
            bestScore = score
            bestMove = move
        }
    }
    return bestMove
}

class ChessViewModel(
    private val stats: MinigameStatsStore,
    private val wallet: WalletRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ChessUiState())
    val state: StateFlow<ChessUiState> = _state.asStateFlow()

    fun selectSquare(square: Square) {
        val s = _state.value
        if (s.phase != ChessGamePhase.PLAYING || s.board.turn != PieceColor.WHITE || s.isBotThinking) return
        val piece = s.board.pieces[square]
        when {
            s.selected == square -> {
                _state.update { it.copy(selected = null, legalDestinations = emptyList()) }
            }
            piece != null && piece.color == PieceColor.WHITE -> {
                val moves = legalMoves(s.board, square)
                _state.update { it.copy(selected = square, legalDestinations = moves.map { m -> m.to }) }
            }
            s.selected != null && square in s.legalDestinations -> {
                performMove(s.selected, square)
            }
            else -> {
                _state.update { it.copy(selected = null, legalDestinations = emptyList()) }
            }
        }
    }

    private fun performMove(from: Square, to: Square) {
        val s = _state.value
        val move = legalMoves(s.board, from).firstOrNull { it.to == to } ?: return
        val newBoard = applyMove(s.board, move)
        _state.update {
            it.copy(
                board = newBoard,
                selected = null,
                legalDestinations = emptyList(),
                lastMove = move,
                moveCount = it.moveCount + 1,
                inCheck = isInCheck(newBoard, newBoard.turn),
            )
        }
        resolveAfterMove(newBoard)
    }

    private fun resolveAfterMove(board: ChessBoardState) {
        when {
            isCheckmate(board) -> {
                val winner = opposite(board.turn)
                finish(if (winner == PieceColor.WHITE) ChessGamePhase.CHECKMATE_WIN else ChessGamePhase.CHECKMATE_LOSS)
            }
            isStalemate(board) -> finish(ChessGamePhase.STALEMATE)
            _state.value.moveCount >= MOVE_LIMIT -> finish(ChessGamePhase.MOVE_LIMIT_DRAW)
            board.turn == PieceColor.BLACK -> {
                _state.update { it.copy(isBotThinking = true) }
                viewModelScope.launch {
                    delay(700)
                    val botMove = pickBotMove(board, PieceColor.BLACK)
                    if (botMove != null) {
                        val afterBot = applyMove(board, botMove)
                        _state.update {
                            it.copy(
                                board = afterBot,
                                isBotThinking = false,
                                lastMove = botMove,
                                moveCount = it.moveCount + 1,
                                inCheck = isInCheck(afterBot, afterBot.turn),
                            )
                        }
                        resolveAfterMove(afterBot)
                    } else {
                        _state.update { it.copy(isBotThinking = false) }
                    }
                }
            }
            else -> Unit
        }
    }

    private fun finish(phase: ChessGamePhase) {
        _state.update {
            it.copy(phase = phase, isBotThinking = false, selected = null, legalDestinations = emptyList())
        }
        if (phase == ChessGamePhase.CHECKMATE_WIN) {
            viewModelScope.launch {
                stats.recordChessWin()
                wallet.addChips(WIN_CHIPS)
                _state.update { it.copy(chipsWon = WIN_CHIPS) }
            }
        }
    }

    fun restart() {
        _state.value = ChessUiState()
    }

    private companion object {
        const val MOVE_LIMIT = 200
        const val WIN_CHIPS = 400
    }
}
