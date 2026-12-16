package com.kairoplay.app.ui.leaderboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.social.LeaderboardRow
import com.kairoplay.app.data.social.MyRank
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow
import java.util.Locale

private val GoldColor = Color(0xFFFFD54A)
private val SilverColor = Color(0xFFC7D1DB)
private val BronzeColor = Color(0xFFD08A52)

@Composable
fun LeaderboardScreen(
    onBack: () -> Unit,
    viewModel: LeaderboardViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Leaderboard", onBack = onBack)

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LeaderboardKind.values().toList()) { kind ->
                    GlassChip(
                        label = kind.label,
                        selected = state.kind == kind,
                        onClick = { viewModel.selectKind(kind) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LeaderboardWindow.values().toList()) { window ->
                    GlassChip(
                        label = window.label,
                        selected = state.window == window,
                        onClick = { viewModel.selectWindow(window) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            when {
                state.loading && state.rows.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KairoColors.IceCyan)
                    }
                }

                state.error != null && state.rows.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = state.error.orEmpty(),
                            color = KairoColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        GlassButton(text = "Coba Lagi", onClick = viewModel::retry)
                    }
                }

                state.rows.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Belum ada data peringkat untuk kategori ini.",
                            color = KairoColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "podium") {
                            Top3Podium(rows = state.rows.take(3), formatValue = ::formatLeaderboardValue)
                        }
                        item(key = "header") {
                            Text(
                                text = "Peringkat",
                                color = KairoColors.TextPrimary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        itemsIndexed(state.rows, key = { _, row -> row.userId }) { index, row ->
                            LeaderboardRowItem(rank = index + 1, row = row, formatValue = ::formatLeaderboardValue)
                        }
                        state.myRank?.let { rank ->
                            item(key = "my-rank") {
                                MyRankStrip(rank = rank, formatValue = ::formatLeaderboardValue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Top3Podium(rows: List<LeaderboardRow>, formatValue: (Long) -> String) {
    if (rows.isEmpty()) return
    val first = rows.getOrNull(0)
    val second = rows.getOrNull(1)
    val third = rows.getOrNull(2)

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .kairoGlow(color = GoldColor, shape = RoundedCornerShape(28.dp), alpha = 0.22f, spread = 14.dp),
        shape = RoundedCornerShape(28.dp),
        accent = GoldColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            PodiumSlot(row = second, place = 2, tint = SilverColor, avatarSize = 52.dp, formatValue = formatValue)
            PodiumSlot(row = first, place = 1, tint = GoldColor, avatarSize = 72.dp, formatValue = formatValue)
            PodiumSlot(row = third, place = 3, tint = BronzeColor, avatarSize = 52.dp, formatValue = formatValue)
        }
    }
}

@Composable
private fun RowScope.PodiumSlot(
    row: LeaderboardRow?,
    place: Int,
    tint: Color,
    avatarSize: Dp,
    formatValue: (Long) -> String,
) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (row == null) {
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(KairoColors.SurfaceHigh),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "—", color = KairoColors.TextTertiary, style = MaterialTheme.typography.labelMedium)
            return
        }
        Box(contentAlignment = Alignment.BottomCenter) {
            UserAvatar(
                name = row.username,
                avatarUrl = row.avatarUrl,
                size = avatarSize,
                premium = row.premiumActive,
                modifier = Modifier.kairoGlow(color = tint, shape = CircleShape, alpha = 0.5f, spread = 10.dp),
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(tint),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$place",
                    color = KairoColors.OnCyan,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = row.username,
            color = KairoColors.TextPrimary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Text(
            text = formatValue(row.value),
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LeaderboardRowItem(
    rank: Int,
    row: LeaderboardRow,
    formatValue: (Long) -> String,
) {
    val medalColor = when (rank) {
        1 -> GoldColor
        2 -> SilverColor
        3 -> BronzeColor
        else -> null
    }
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (medalColor != null) {
                    Icon(
                        imageVector = KairoIcons.Medal,
                        contentDescription = null,
                        tint = medalColor,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text(
                        text = "$rank",
                        color = KairoColors.TextSecondary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            UserAvatar(
                name = row.username,
                avatarUrl = row.avatarUrl,
                size = 40.dp,
                premium = row.premiumActive,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.username,
                    color = KairoColors.TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                if (row.premiumActive) {
                    Text(
                        text = "Premium",
                        color = KairoColors.IceCyanSoft,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Text(
                text = formatValue(row.value),
                color = KairoColors.IceCyanSoft,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun MyRankStrip(rank: MyRank, formatValue: (Long) -> String) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(18.dp), alpha = 0.25f, spread = 10.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Peringkatmu",
                    color = KairoColors.TextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = "#${rank.rank} dari ${rank.total}",
                    color = KairoColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = formatValue(rank.value),
                color = KairoColors.IceCyan,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** 12_800 -> "12.8K", 4_300_000 -> "4.3M"; konsisten dengan gaya singkat util/Formatters.kt tapi aman untuk Long. */
private fun formatLeaderboardValue(value: Long): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
    else -> value.toString()
}
