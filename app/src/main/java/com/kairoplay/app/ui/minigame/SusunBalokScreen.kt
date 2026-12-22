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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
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
import kotlinx.coroutines.isActive

/** Kecepatan geser balok melayang: fraksi lebar panggung per detik. */
private const val SWEEP_SPEED = 0.42f
private const val RENDER_WINDOW = 9

private val PlacedBrush = Brush.horizontalGradient(listOf(KairoColors.IceCyanSoft, KairoColors.IceCyan))
private val MovingBrush = Brush.horizontalGradient(listOf(KairoColors.IceCyan, KairoColors.IceCyanDeep))

/**
 * Susun Balok: ketuk panggung untuk menjatuhkan balok yang sedang melayang di atas tumpukan.
 * Bagian yang tidak sejajar dengan balok di bawahnya terpotong; meleset total = selesai.
 */
@Composable
fun SusunBalokScreen(
    onBack: () -> Unit,
    viewModel: SusunBalokViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var movingLeft by remember { mutableStateOf(0f) }

    LaunchedEffect(state.phase, state.score) {
        if (state.phase != GamePhase.PLAYING) return@LaunchedEffect
        var left = 0f
        var direction = 1f
        movingLeft = 0f
        var lastNanos = -1L
        while (isActive) {
            val nanos = withFrameNanos { it }
            if (lastNanos < 0L) {
                lastNanos = nanos
                continue
            }
            val deltaSeconds = (nanos - lastNanos) / 1_000_000_000f
            lastNanos = nanos
            val maxLeft = (1f - state.currentWidth).coerceAtLeast(0f)
            left += direction * SWEEP_SPEED * deltaSeconds
            if (left >= maxLeft) {
                left = maxLeft
                direction = -1f
            } else if (left <= 0f) {
                left = 0f
                direction = 1f
            }
            movingLeft = left
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Susun Balok", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
            ) {
                ScoreRow(score = state.score, best = state.bestScore)
                Spacer(Modifier.height(14.dp))
                GameStage(
                    state = state,
                    movingLeft = movingLeft,
                    onTap = { viewModel.drop(movingLeft) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                if (state.phase == GamePhase.READY) {
                    GlassButton(
                        text = "Mulai",
                        onClick = viewModel::start,
                        icon = KairoIcons.Play,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Ketuk panggung untuk menjatuhkan balok. Sejajarkan dengan balok di bawahnya.",
                        style = MaterialTheme.typography.labelMedium,
                        color = KairoColors.TextSecondary,
                    )
                } else if (state.phase == GamePhase.PLAYING) {
                    Text(
                        text = "Ketuk panggung untuk menjatuhkan balok",
                        style = MaterialTheme.typography.labelMedium,
                        color = KairoColors.TextSecondary,
                    )
                }
            }
        }

        if (state.phase == GamePhase.GAME_OVER) {
            GameOverOverlay(
                state = state,
                onRetry = viewModel::start,
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun ScoreRow(score: Int, best: Int) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        tintAlpha = 0.06f,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(text = "Skor", style = MaterialTheme.typography.labelMedium, color = KairoColors.TextSecondary)
                Text(
                    text = "$score",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = "Rekor", style = MaterialTheme.typography.labelMedium, color = KairoColors.TextSecondary)
                Text(
                    text = "$best",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.IceCyanSoft,
                )
            }
        }
    }
}

@Composable
private fun GameStage(
    state: SusunBalokState,
    movingLeft: Float,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier.height(300.dp),
        shape = RoundedCornerShape(24.dp),
        tintAlpha = 0.05f,
        borderAlpha = 0.35f,
        onClick = if (state.phase == GamePhase.PLAYING) onTap else null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, alignment = Alignment.Bottom),
        ) {
            if (state.phase == GamePhase.PLAYING) {
                BlockBar(left = movingLeft, width = state.currentWidth, brush = MovingBrush)
            }
            state.blocks.takeLast(RENDER_WINDOW).asReversed().forEach { block ->
                BlockBar(left = block.left, width = block.width, brush = PlacedBrush)
            }
        }
    }
}

/** Satu balok digambar sebagai Row berbobot: spacer-kiri, balok, spacer-kanan (fraksi 0f..1f, tanpa matematika piksel). */
@Composable
private fun BlockBar(left: Float, width: Float, brush: Brush) {
    val right = (1f - left - width).coerceAtLeast(0f)
    Row(modifier = Modifier.fillMaxWidth().height(26.dp)) {
        if (left > 0f) Spacer(modifier = Modifier.weight(left))
        Box(
            modifier = Modifier
                .weight(width.coerceAtLeast(0.01f))
                .fillMaxSize()
                .background(brush = brush, shape = RoundedCornerShape(7.dp)),
        )
        if (right > 0f) Spacer(modifier = Modifier.weight(right))
    }
}

@Composable
private fun GameOverOverlay(state: SusunBalokState, onRetry: () -> Unit, onBack: () -> Unit) {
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
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (state.isNewBest) "Rekor Baru!" else "Selesai",
                    style = MaterialTheme.typography.titleLarge,
                    color = KairoColors.TextPrimary,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Skor: ${state.score}",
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
                GlassButton(
                    text = "Main Lagi",
                    onClick = onRetry,
                    icon = KairoIcons.Retry,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = "Kembali",
                    onClick = onBack,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
