package com.kairoplay.app.ui.minigame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.MinigameStatsStore
import com.kairoplay.app.data.wallet.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GamePhase { READY, PLAYING, GAME_OVER }

/** Satu balok yang sudah menempel di tumpukan. [left]/[width] berupa fraksi 0f..1f lebar panggung. */
data class PlacedBlock(val left: Float, val width: Float)

data class SusunBalokState(
    val phase: GamePhase = GamePhase.READY,
    val blocks: List<PlacedBlock> = emptyList(),
    val currentWidth: Float = SusunBalokViewModel.BASE_WIDTH,
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewBest: Boolean = false,
    val chipsWon: Int = 0,
)

/**
 * Logika Susun Balok: balok melayang bergeser kiri-kanan di atas tumpukan, pemain mengetuk untuk
 * menjatuhkannya. Bagian yang tidak tumpang-tindih terpotong (lebar balok berikutnya mengecil);
 * meleset total (tanpa tumpang-tindih) = game over. Skor dikonversi jadi chip (bukan uang asli).
 */
class SusunBalokViewModel(
    private val stats: MinigameStatsStore,
    private val wallet: WalletRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SusunBalokState())
    val state: StateFlow<SusunBalokState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val best = stats.susunBalokBestScore
            best.collect { value -> _state.update { it.copy(bestScore = value) } }
        }
    }

    fun start() {
        _state.update {
            SusunBalokState(
                phase = GamePhase.PLAYING,
                blocks = listOf(PlacedBlock(left = (1f - BASE_WIDTH) / 2f, width = BASE_WIDTH)),
                currentWidth = BASE_WIDTH,
                bestScore = it.bestScore,
            )
        }
    }

    /** Balok melayang dijatuhkan dengan sisi kiri saat ini di [movingLeft] (fraksi 0f..1f). */
    fun drop(movingLeft: Float) {
        val s = _state.value
        if (s.phase != GamePhase.PLAYING) return
        val top = s.blocks.last()
        val movingRight = movingLeft + s.currentWidth
        val overlapLeft = maxOf(top.left, movingLeft)
        val overlapRight = minOf(top.left + top.width, movingRight)
        val overlapWidth = overlapRight - overlapLeft

        if (overlapWidth <= MIN_WIDTH) {
            endGame(s.score)
            return
        }

        val newBlock = PlacedBlock(left = overlapLeft, width = overlapWidth)
        _state.update {
            it.copy(
                blocks = (it.blocks + newBlock).takeLast(HISTORY_CAP),
                currentWidth = overlapWidth,
                score = it.score + 1,
            )
        }
    }

    fun backToReady() {
        _state.update { SusunBalokState(bestScore = it.bestScore) }
    }

    private fun endGame(finalScore: Int) {
        _state.update { it.copy(phase = GamePhase.GAME_OVER, score = finalScore) }
        viewModelScope.launch {
            val isNewBest = stats.reportSusunBalokScore(finalScore)
            val chips = (finalScore * CHIP_PER_BLOCK).coerceAtMost(MAX_CHIP_REWARD)
            if (chips > 0) wallet.addChips(chips)
            _state.update {
                it.copy(isNewBest = isNewBest, bestScore = maxOf(it.bestScore, finalScore), chipsWon = chips)
            }
        }
    }

    companion object {
        const val BASE_WIDTH = 0.62f
        const val MIN_WIDTH = 0.045f
        private const val HISTORY_CAP = 60
        private const val CHIP_PER_BLOCK = 15
        private const val MAX_CHIP_REWARD = 3_000
    }
}
