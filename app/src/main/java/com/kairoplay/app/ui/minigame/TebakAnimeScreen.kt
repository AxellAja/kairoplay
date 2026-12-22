package com.kairoplay.app.ui.minigame

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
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
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow

/** Tebak Anime: tebak judul dari poster yang disamarkan (blur), pilihan ganda 4 opsi, 8 soal per sesi. */
@Composable
fun TebakAnimeScreen(
    onBack: () -> Unit,
    viewModel: TebakAnimeViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Tebak Anime", onBack = onBack)
            when (state.phase) {
                QuizPhase.LOADING -> LoadingState()
                QuizPhase.ERROR -> ErrorState(message = state.errorMessage, onRetry = viewModel::loadQuiz)
                QuizPhase.PLAYING -> {
                    val question = state.currentQuestion
                    if (question != null) {
                        QuizRound(
                            state = state,
                            question = question,
                            onSelect = viewModel::selectOption,
                            onNext = viewModel::nextRound,
                        )
                    }
                }
                QuizPhase.FINISHED -> Unit
            }
        }

        if (state.phase == QuizPhase.FINISHED) {
            QuizFinishedOverlay(state = state, onRetry = viewModel::loadQuiz, onBack = onBack)
        }
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = KairoColors.IceCyan)
    }
}

@Composable
private fun ErrorState(message: String?, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message ?: "Terjadi kesalahan.",
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            GlassButton(text = "Coba Lagi", onClick = onRetry, icon = KairoIcons.Retry)
        }
    }
}

@Composable
private fun QuizRound(
    state: TebakAnimeState,
    question: QuizQuestion,
    onSelect: (String) -> Unit,
    onNext: () -> Unit,
) {
    val answered = state.selectedOption != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "Soal ${state.roundIndex + 1} dari ${state.totalRounds}",
                style = MaterialTheme.typography.labelLarge,
                color = KairoColors.TextSecondary,
            )
            Text(
                text = "Skor: ${state.score}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.IceCyanSoft,
            )
        }
        Spacer(Modifier.height(14.dp))

        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f),
            shape = RoundedCornerShape(24.dp),
            tintAlpha = 0.04f,
            borderAlpha = 0.4f,
            shadowElevation = 10.dp,
        ) {
            PosterImage(
                url = question.posterUrl,
                contentDescription = if (answered) question.correctTitle else "Poster anime yang disamarkan",
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!answered) Modifier.blur(22.dp) else Modifier),
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(text = "Ini anime apa?", style = MaterialTheme.typography.titleMedium, color = KairoColors.TextPrimary)
        Spacer(Modifier.height(10.dp))

        question.options.forEach { option ->
            val optionState = when {
                !answered -> OptionVisualState.NEUTRAL
                option == question.correctTitle -> OptionVisualState.CORRECT
                option == state.selectedOption -> OptionVisualState.WRONG_SELECTED
                else -> OptionVisualState.NEUTRAL
            }
            QuizOptionButton(
                text = option,
                state = optionState,
                dimmed = answered && optionState == OptionVisualState.NEUTRAL,
                enabled = !answered,
                onClick = { onSelect(option) },
            )
            Spacer(Modifier.height(10.dp))
        }

        if (answered) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (state.selectedOption == question.correctTitle) "Benar!" else "Kurang tepat.",
                style = MaterialTheme.typography.titleMedium,
                color = if (state.selectedOption == question.correctTitle) KairoColors.Success else KairoColors.Danger,
            )
            Spacer(Modifier.height(12.dp))
            GlassButton(
                text = if (state.roundIndex + 1 >= state.totalRounds) "Lihat Hasil" else "Lanjut",
                onClick = onNext,
                icon = KairoIcons.ChevronRight,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private enum class OptionVisualState { NEUTRAL, CORRECT, WRONG_SELECTED }

@Composable
private fun QuizOptionButton(
    text: String,
    state: OptionVisualState,
    dimmed: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val accent = when (state) {
        OptionVisualState.CORRECT -> KairoColors.Success
        OptionVisualState.WRONG_SELECTED -> KairoColors.Danger
        OptionVisualState.NEUTRAL -> KairoColors.IceCyan
    }
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (dimmed) 0.55f else 1f),
        shape = RoundedCornerShape(18.dp),
        tintAlpha = if (state == OptionVisualState.NEUTRAL) 0.06f else 0.16f,
        accent = accent,
        borderAlpha = if (state == OptionVisualState.NEUTRAL) 0.3f else 0.7f,
        onClick = if (enabled) onClick else null,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = KairoColors.TextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}

@Composable
private fun QuizFinishedOverlay(state: TebakAnimeState, onRetry: () -> Unit, onBack: () -> Unit) {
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
                .kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(28.dp), alpha = 0.3f, spread = 10.dp),
            shape = RoundedCornerShape(28.dp),
            tintAlpha = 0.1f,
            borderAlpha = 0.6f,
            shadowElevation = 16.dp,
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Selesai!", style = MaterialTheme.typography.titleLarge, color = KairoColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Skor: ${state.score} / ${state.totalRounds}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = KairoColors.TextSecondary,
                )
                Text(
                    text = "Rekor: ${state.bestScore}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextTertiary,
                )
                if (state.chipsWon > 0) {
                    Spacer(Modifier.height(6.dp))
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
