package com.kairoplay.app.ui.shop

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.social.Cosmetic
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow
import com.kairoplay.app.ui.wallet.CurrencyChip
import com.kairoplay.app.ui.wallet.KoinColor
import com.kairoplay.app.util.formatThousands

@Composable
fun StyleShopScreen(
    onBack: () -> Unit,
    viewModel: StyleShopViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Style Shop",
                onBack = onBack,
                actions = {
                    CurrencyChip(icon = KairoIcons.Coin, tint = KoinColor, value = state.koin.toInt())
                },
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CosmeticType.values().toList()) { type ->
                    GlassChip(
                        label = type.label,
                        selected = state.type == type,
                        onClick = { viewModel.selectType(type) },
                    )
                }
            }

            state.message?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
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

            Spacer(modifier = Modifier.height(8.dp))

            when {
                state.loading && state.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KairoColors.IceCyan)
                    }
                }

                state.error != null && state.items.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(text = state.error.orEmpty(), color = KairoColors.TextSecondary, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        GlassButton(text = "Coba Lagi", onClick = viewModel::retry)
                    }
                }

                state.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Belum ada item untuk kategori ini.",
                            color = KairoColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp),
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        gridItems(state.items, key = { it.id }) { cosmetic ->
                            val equipped = when (state.type) {
                                CosmeticType.Avatar -> state.equipped.avatarId == cosmetic.id
                                CosmeticType.Frame -> state.equipped.frameId == cosmetic.id
                                CosmeticType.Effect -> state.equipped.effectId == cosmetic.id
                            }
                            CosmeticCard(
                                cosmetic = cosmetic,
                                owned = cosmetic.id in state.ownedIds,
                                equipped = equipped,
                                busy = state.busyId == cosmetic.id,
                                canAfford = cosmetic.priceKoin?.let { state.koin >= it } ?: true,
                                onBuy = { viewModel.buy(cosmetic) },
                                onToggleEquip = { viewModel.toggleEquip(state.type, cosmetic) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CosmeticCard(
    cosmetic: Cosmetic,
    owned: Boolean,
    equipped: Boolean,
    busy: Boolean,
    canAfford: Boolean,
    onBuy: () -> Unit,
    onToggleEquip: () -> Unit,
) {
    val from = hexColor(cosmetic.accentFrom, KairoColors.IceCyan)
    val to = hexColor(cosmetic.accentTo, KairoColors.IceCyanDeep)

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .kairoGlow(
                color = from,
                shape = RoundedCornerShape(20.dp),
                alpha = if (equipped) 0.4f else 0.16f,
                spread = 10.dp,
            ),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(from, to))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = typeIcon(cosmetic.type),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(34.dp),
                )
                if (cosmetic.limited) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = "Terbatas",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (equipped) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(KairoColors.Success),
                    ) {
                        Icon(
                            imageVector = KairoIcons.Check,
                            contentDescription = null,
                            tint = KairoColors.OnCyan,
                            modifier = Modifier.padding(3.dp).size(14.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = cosmetic.subtitle,
                color = KairoColors.TextTertiary,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
            Text(
                text = cosmetic.title,
                color = KairoColors.TextPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
            )
            Spacer(modifier = Modifier.height(10.dp))
            when {
                owned -> {
                    GlassButton(
                        text = if (equipped) "Dipakai" else "Pakai",
                        onClick = onToggleEquip,
                        primary = !equipped,
                        enabled = !busy,
                        height = 40.dp,
                    )
                }
                cosmetic.gachaOnly -> {
                    Text(
                        text = "Hanya dari Gacha",
                        color = KairoColors.TextTertiary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                cosmetic.priceKoin != null -> {
                    GlassButton(
                        text = "${formatThousands(cosmetic.priceKoin)} koin",
                        onClick = onBuy,
                        enabled = !busy && canAfford,
                        height = 40.dp,
                    )
                }
                else -> {
                    Text(text = "Gratis", color = KairoColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private fun typeIcon(type: String): ImageVector = when (type) {
    "avatar" -> KairoIcons.Person
    "frame" -> KairoIcons.Frame
    "effect" -> KairoIcons.Bolt
    "banner" -> KairoIcons.Gift
    else -> KairoIcons.Star
}

private fun hexColor(hex: String, fallback: Color): Color = try {
    Color(AndroidColor.parseColor(hex))
} catch (e: IllegalArgumentException) {
    fallback
}
