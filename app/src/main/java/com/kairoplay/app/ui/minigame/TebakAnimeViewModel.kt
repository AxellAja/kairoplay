package com.kairoplay.app.ui.minigame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.MinigameStatsStore
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.repository.AnimeRepository
import com.kairoplay.app.data.wallet.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuizPhase { LOADING, PLAYING, ERROR, FINISHED }

data class QuizQuestion(
    val correctTitle: String,
    val posterUrl: String,
    val options: List<String>,
)

data class TebakAnimeState(
    val phase: QuizPhase = QuizPhase.LOADING,
    val questions: List<QuizQuestion> = emptyList(),
    val roundIndex: Int = 0,
    val score: Int = 0,
    val bestScore: Int = 0,
    val selectedOption: String? = null,
    val chipsWon: Int = 0,
    val errorMessage: String? = null,
) {
    val currentQuestion: QuizQuestion? get() = questions.getOrNull(roundIndex)
    val totalRounds: Int get() = questions.size
}

/**
 * Tebak Anime: tebak judul dari poster yang disamarkan (blur), pilihan ganda 4 opsi.
 * Game tambahan orisinal di luar permintaan brief, memakai data AniList yang sudah ada di aplikasi.
 */
class TebakAnimeViewModel(
    private val animeRepository: AnimeRepository,
    private val stats: MinigameStatsStore,
    private val wallet: WalletRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TebakAnimeState())
    val state: StateFlow<TebakAnimeState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            stats.tebakAnimeBestScore.collect { value -> _state.update { it.copy(bestScore = value) } }
        }
        loadQuiz()
    }

    fun loadQuiz() {
        _state.update {
            TebakAnimeState(phase = QuizPhase.LOADING, bestScore = it.bestScore)
        }
        viewModelScope.launch {
            val pool = buildPool()
            if (pool.size < MIN_POOL_SIZE) {
                _state.update {
                    it.copy(phase = QuizPhase.ERROR, errorMessage = "Gagal memuat data anime. Periksa koneksi lalu coba lagi.")
                }
                return@launch
            }
            val questions = buildQuestions(pool)
            _state.update {
                it.copy(phase = QuizPhase.PLAYING, questions = questions, roundIndex = 0, score = 0, selectedOption = null, chipsWon = 0)
            }
        }
    }

    private suspend fun buildPool(): List<Anime> {
        val trending = animeRepository.trending(page = 1).getOrNull()?.items.orEmpty()
        val top = animeRepository.top(page = 1, type = null).getOrNull()?.items.orEmpty()
        return (trending + top)
            .filter { !it.imageUrl.isNullOrBlank() && it.title.isNotBlank() }
            .distinctBy { it.malId }
    }

    private fun buildQuestions(pool: List<Anime>): List<QuizQuestion> {
        val chosen = pool.shuffled().take(ROUND_COUNT)
        return chosen.map { correct ->
            val distractors = pool.filter { it.malId != correct.malId }.shuffled().take(3).map { it.title }
            QuizQuestion(
                correctTitle = correct.title,
                posterUrl = correct.imageUrl.orEmpty(),
                options = (distractors + correct.title).shuffled(),
            )
        }
    }

    fun selectOption(option: String) {
        val s = _state.value
        if (s.phase != QuizPhase.PLAYING || s.selectedOption != null) return
        val question = s.currentQuestion ?: return
        val correct = option == question.correctTitle
        _state.update { it.copy(selectedOption = option, score = it.score + if (correct) 1 else 0) }
    }

    fun nextRound() {
        val s = _state.value
        if (s.phase != QuizPhase.PLAYING || s.selectedOption == null) return
        val nextIndex = s.roundIndex + 1
        if (nextIndex >= s.totalRounds) {
            finishQuiz(s.score)
        } else {
            _state.update { it.copy(roundIndex = nextIndex, selectedOption = null) }
        }
    }

    private fun finishQuiz(finalScore: Int) {
        _state.update { it.copy(phase = QuizPhase.FINISHED, score = finalScore) }
        viewModelScope.launch {
            stats.reportTebakAnimeScore(finalScore)
            val chips = finalScore * CHIP_PER_CORRECT
            if (chips > 0) wallet.addChips(chips)
            _state.update { it.copy(chipsWon = chips, bestScore = maxOf(it.bestScore, finalScore)) }
        }
    }

    companion object {
        private const val ROUND_COUNT = 8
        private const val MIN_POOL_SIZE = 8
        private const val CHIP_PER_CORRECT = 40
    }
}
