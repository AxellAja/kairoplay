package com.kairoplay.app.ui.shop

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.social.Cosmetic
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow
import com.kairoplay.app.ui.wallet.CurrencyChip
import com.kairoplay.app.ui.wallet.DiamondColor
import java.util.Locale

@Composable
fun BannerGachaScreen(
    onBack: () -> Unit,
    viewModel: BannerGachaViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Gacha Banner",
                onBack = onBack,
                actions = {
                    CurrencyChip(icon = KairoIcons.Diamond, tint = DiamondColor, value = state.diamonds)
                },
            )

            when {
                state.loading && state.pool.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KairoColors.IceCyan)
                    }
                }

                state.error != null && state.pool.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(text = state.error.orEmpty(), color = KairoColors.TextSecondary, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        GlassButton(text = "Coba Lagi", onClick = viewModel::retry)
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item(key = "reveal") {
                            GachaRevealArea(
                                result = state.result,
                                pulling = state.pulling,
                                equipped = state.result != null && state.result?.id == state.equippedBannerId,
                                onEquip = viewModel::equipResult,
                                onDismiss = viewModel::consumeResult,
                            )
                        }

                        item(key = "pull-button") {
                            GlassButton(
                                text = "Tarik 1x · ${state.price} Diamond",
                                onClick = viewModel::pull,
                                icon = KairoIcons.Dice,
                                enabled = state.canPull,
                                height = 56.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .kairoGlow(color = DiamondColor, alpha = 0.3f, spread = 12.dp),
                            )
                        }

                        state.message?.let { msg ->
                            item(key = "message") {
                                GlassSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.consumeMessage() },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text(
                                        text = msg,
                                        color = KairoColors.TextPrimary,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }

                        if (state.pool.isNotEmpty()) {
                            item(key = "pool-header") {
                                Text(
                                    text = "Isi Gacha",
                                    color = KairoColors.TextPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            item(key = "pool-row") {
                                val totalWeight = state.pool.sumOf { it.gachaWeight.coerceAtLeast(1) }.coerceAtLeast(1)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(state.pool, key = { it.id }) { cosmetic ->
                                        PoolSwatch(
                                            cosmetic = cosmetic,
                                            chancePercent = cosmetic.gachaWeight.coerceAtLeast(1) * 100f / totalWeight,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GachaRevealArea(
    result: Cosmetic?,
    pulling: Boolean,
    equipped: Boolean,
    onEquip: () -> Unit,
    onDismiss: () -> Unit,
) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(28.dp), alpha = 0.2f, spread = 14.dp),
        shape = RoundedCornerShape(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            pulling -> CircularProgressIndicator(color = KairoColors.IceCyan)

            result != null -> {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.85f),
                ) {
                    val from = hexColor(result.accentFrom, KairoColors.IceCyan)
                    val to = hexColor(result.accentTo, KairoColors.IceCyanDeep)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(from, to)))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = result.rarity.uppercase(),
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = result.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            if (result.subtitle.isNotBlank()) {
                                Text(
                                    text = result.subtitle,
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton(
                                text = "Tutup",
                                onClick = onDismiss,
                                primary = false,
                                height = 44.dp,
                            )
                            GlassButton(
                                text = if (equipped) "Terpasang" else "Pasang di Profil",
                                onClick = onEquip,
                                enabled = !equipped,
                                height = 44.dp,
                            )
                        }
                    }
                }
            }

            else -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = KairoIcons.Gift,
                        contentDescription = null,
                        tint = KairoColors.IceCyanSoft,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tarik gacha untuk banner acak",
                        color = KairoColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun PoolSwatch(cosmetic: Cosmetic, chancePercent: Float) {
    val from = hexColor(cosmetic.accentFrom, KairoColors.IceCyan)
    val to = hexColor(cosmetic.accentTo, KairoColors.IceCyanDeep)
    Column(
        modifier = Modifier.width(84.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(from, to))),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = cosmetic.title,
            color = KairoColors.TextSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "${String.format(Locale.US, "%.1f", chancePercent)}%",
            color = KairoColors.TextTertiary,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

private fun hexColor(hex: String, fallback: Color): Color = try {
    Color(AndroidColor.parseColor(hex))
} catch (e: IllegalArgumentException) {
    fallback
}
