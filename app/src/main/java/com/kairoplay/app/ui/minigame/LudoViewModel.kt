package com.kairoplay.app.ui.minigame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.MinigameStatsStore
import com.kairoplay.app.data.wallet.WalletRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class LudoColor { RED, GREEN, YELLOW, BLUE }

internal const val LUDO_YARD = -1
internal const val LUDO_PATH_SHARED = 50
internal const val LUDO_HOME_LAST = 56
internal const val LUDO_RING_LENGTH = 52
internal val LUDO_SAFE_CELLS = setOf(0, 13, 26, 39)

internal fun ludoStartOffset(color: LudoColor): Int = when (color) {
    LudoColor.RED -> 0
    LudoColor.GREEN -> 13
    LudoColor.YELLOW -> 26
    LudoColor.BLUE -> 39
}

internal fun ludoColorLabel(color: LudoColor): String = when (color) {
    LudoColor.RED -> "Merah"
    LudoColor.GREEN -> "Hijau"
    LudoColor.YELLOW -> "Kuning"
    LudoColor.BLUE -> "Biru"
}

data class LudoToken(val pos: Int = LUDO_YARD)

data class LudoPlayer(
    val color: LudoColor,
    val isBot: Boolean,
    val tokens: List<LudoToken> = List(4) { LudoToken() },
) {
    val finishedCount: Int get() = tokens.count { it.pos == LUDO_HOME_LAST }
    val yardCount: Int get() = tokens.count { it.pos == LUDO_YARD }
}

enum class LudoPhase { READY, YOUR_TURN, BOT_TURN, FINISHED }

data class LudoState(
    val phase: LudoPhase = LudoPhase.READY,
    val players: List<LudoPlayer> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val lastRoll: Int? = null,
    val movableTokens: List<Int> = emptyList(),
    val message: String = "",
    val winner: LudoColor? = null,
    val chipsWon: Int = 0,
    val canRoll: Boolean = false,
) {
    val currentPlayer: LudoPlayer? get() = players.getOrNull(currentPlayerIndex)
}

/**
 * Ludo sederhana: kamu (Merah) melawan 3 bot (Hijau, Kuning, Biru). Dadu 1-6, 4 bidak tiap
 * warna, lintasan bersama 52 sel (digambar sebagai strip 4x13, bukan papan silang literal),
 * jalur pulang 6 sel tiap warna bersifat privat (tanpa tabrakan antar warna). Keluar kandang
 * butuh dadu 6, menabrak bidak lawan di sel tak aman mengirimnya pulang ke kandang, dadu 6
 * memberi giliran tambahan (maks 3 kali berturut-turut).
 */
class LudoViewModel(
    private val stats: MinigameStatsStore,
    private val wallet: WalletRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LudoState())
    val state: StateFlow<LudoState> = _state.asStateFlow()

    private var sixStreak = 0
    private var turnCounter = 0

    init {
        start()
    }

    fun start() {
        sixStreak = 0
        turnCounter = 0
        _state.value = LudoState(
            phase = LudoPhase.YOUR_TURN,
            players = listOf(
                LudoPlayer(LudoColor.RED, isBot = false),
                LudoPlayer(LudoColor.GREEN, isBot = true),
                LudoPlayer(LudoColor.YELLOW, isBot = true),
                LudoPlayer(LudoColor.BLUE, isBot = true),
            ),
            currentPlayerIndex = 0,
            message = "Giliran kamu. Lempar dadu!",
            canRoll = true,
        )
    }

    fun rollDice() {
        val s = _state.value
        if (!s.canRoll || s.phase != LudoPhase.YOUR_TURN) return
        performRoll()
    }

    private fun performRoll() {
        val s = _state.value
        val player = s.currentPlayer ?: return
        val roll = Random.nextInt(1, 7)
        sixStreak = if (roll == 6) sixStreak + 1 else 0

        if (sixStreak >= 3) {
            sixStreak = 0
            _state.update {
                it.copy(
                    lastRoll = roll,
                    movableTokens = emptyList(),
                    canRoll = false,
                    message = "Dadu 6 tiga kali berturut, giliran lewat.",
                )
            }
            viewModelScope.launch {
                delay(700)
                advanceTurn()
            }
            return
        }

        val movable = legalMoves(player, roll)
        if (movable.isEmpty()) {
            _state.update {
                it.copy(lastRoll = roll, movableTokens = emptyList(), canRoll = false, message = "Tidak ada langkah yang bisa jalan.")
            }
            viewModelScope.launch {
                delay(700)
                if (roll == 6) {
                    _state.update { it.copy(canRoll = !player.isBot, message = "Dadu 6, lempar lagi!") }
                    if (player.isBot) botTakeTurn()
                } else {
                    advanceTurn()
                }
            }
            return
        }

        _state.update {
            it.copy(lastRoll = roll, movableTokens = movable, canRoll = false, message = "Pilih bidak untuk dijalankan.")
        }

        if (player.isBot) {
            viewModelScope.launch {
                delay(650)
                moveToken(pickBotMove(player, movable, roll))
            }
        }
    }

    /** Dipanggil saat pemain menekan salah satu bidak, atau otomatis untuk giliran bot. */
    fun moveToken(tokenIndex: Int) {
        val s = _state.value
        if (tokenIndex !in s.movableTokens) return
        val roll = s.lastRoll ?: return
        val playerIdx = s.currentPlayerIndex
        val players = s.players.toMutableList()
        val player = players[playerIdx]
        val token = player.tokens[tokenIndex]

        val newPos = (if (token.pos == LUDO_YARD) 0 else token.pos + roll).coerceAtMost(LUDO_HOME_LAST)
        val newTokens = player.tokens.toMutableList()
        newTokens[tokenIndex] = LudoToken(newPos)
        players[playerIdx] = player.copy(tokens = newTokens)

        var captured = false
        if (newPos in 0..LUDO_PATH_SHARED) {
            val globalCell = (ludoStartOffset(player.color) + newPos) % LUDO_RING_LENGTH
            if (globalCell !in LUDO_SAFE_CELLS) {
                for (i in players.indices) {
                    if (i == playerIdx) continue
                    val opp = players[i]
                    val oppTokens = opp.tokens.toMutableList()
                    var changed = false
                    for (t in oppTokens.indices) {
                        val oppPos = oppTokens[t].pos
                        if (oppPos in 0..LUDO_PATH_SHARED &&
                            (ludoStartOffset(opp.color) + oppPos) % LUDO_RING_LENGTH == globalCell
                        ) {
                            oppTokens[t] = LudoToken(LUDO_YARD)
                            changed = true
                            captured = true
                        }
                    }
                    if (changed) players[i] = opp.copy(tokens = oppTokens)
                }
            }
        }

        val won = players[playerIdx].finishedCount >= 4
        _state.update {
            it.copy(
                players = players,
                movableTokens = emptyList(),
                message = when {
                    won -> ""
                    captured -> "Kena! Bidak lawan kembali ke kandang."
                    newPos == LUDO_HOME_LAST -> "Satu bidak sampai rumah!"
                    else -> ""
                },
            )
        }

        if (won) {
            finishGame(winner = player.color)
            return
        }

        val roll6 = roll == 6
        viewModelScope.launch {
            delay(if (player.isBot) 500 else 300)
            if (roll6) {
                _state.update { it.copy(canRoll = !player.isBot, message = "Dadu 6, lempar lagi!") }
                if (player.isBot) botTakeTurn()
            } else {
                advanceTurn()
            }
        }
    }

    private fun legalMoves(player: LudoPlayer, roll: Int): List<Int> =
        player.tokens.indices.filter { i ->
            val pos = player.tokens[i].pos
            when {
                pos == LUDO_HOME_LAST -> false
                pos == LUDO_YARD -> roll == 6
                else -> pos + roll <= LUDO_HOME_LAST
            }
        }

    /** Bot sederhana: utamakan menyelesaikan bidak, lalu menangkap lawan, lalu keluar kandang, lalu bidak terjauh. */
    private fun pickBotMove(player: LudoPlayer, movable: List<Int>, roll: Int): Int {
        val finishing = movable.firstOrNull { idx ->
            val pos = player.tokens[idx].pos
            pos != LUDO_YARD && pos + roll == LUDO_HOME_LAST
        }
        if (finishing != null) return finishing

        val currentPlayers = _state.value.players
        val capturing = movable.firstOrNull { idx ->
            val pos = player.tokens[idx].pos
            val newPos = if (pos == LUDO_YARD) 0 else pos + roll
            if (newPos !in 0..LUDO_PATH_SHARED) return@firstOrNull false
            val globalCell = (ludoStartOffset(player.color) + newPos) % LUDO_RING_LENGTH
            if (globalCell in LUDO_SAFE_CELLS) return@firstOrNull false
            currentPlayers.any { opp ->
                opp.color != player.color && opp.tokens.any { t ->
                    t.pos in 0..LUDO_PATH_SHARED && (ludoStartOffset(opp.color) + t.pos) % LUDO_RING_LENGTH == globalCell
                }
            }
        }
        if (capturing != null) return capturing

        val exiting = movable.firstOrNull { player.tokens[it].pos == LUDO_YARD }
        if (exiting != null) return exiting

        return movable.maxByOrNull { player.tokens[it].pos } ?: movable.first()
    }

    private fun advanceTurn() {
        turnCounter++
        if (turnCounter > SAFETY_TURN_LIMIT) {
            finishGame(winner = null)
            return
        }
        val s = _state.value
        val nextIndex = (s.currentPlayerIndex + 1) % s.players.size
        val nextPlayer = s.players[nextIndex]
        _state.update {
            it.copy(
                currentPlayerIndex = nextIndex,
                lastRoll = null,
                movableTokens = emptyList(),
                phase = if (nextPlayer.isBot) LudoPhase.BOT_TURN else LudoPhase.YOUR_TURN,
                canRoll = !nextPlayer.isBot,
                message = if (nextPlayer.isBot) "Giliran Bot ${ludoColorLabel(nextPlayer.color)}..." else "Giliran kamu. Lempar dadu!",
            )
        }
        if (nextPlayer.isBot) botTakeTurn()
    }

    private fun botTakeTurn() {
        viewModelScope.launch {
            delay(550)
            performRoll()
        }
    }

    private fun finishGame(winner: LudoColor?) {
        _state.update {
            it.copy(
                phase = LudoPhase.FINISHED,
                winner = winner,
                canRoll = false,
                movableTokens = emptyList(),
                message = "",
            )
        }
        if (winner == LudoColor.RED) {
            viewModelScope.launch {
                stats.recordLudoWin()
                wallet.addChips(WIN_CHIPS)
                _state.update { it.copy(chipsWon = WIN_CHIPS) }
            }
        }
    }

    companion object {
        private const val SAFETY_TURN_LIMIT = 400
        private const val WIN_CHIPS = 300
    }
}
