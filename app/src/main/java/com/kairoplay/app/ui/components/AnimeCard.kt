package com.kairoplay.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatCompact

/** Rasio poster pada kartu ringkas (grid 3 kolom). */
const val PosterAspect = 0.70f

/**
 * Kartu poster ringkas (grid 3 kolom): poster dengan sudut membulat dan tepi kaca, lencana
 * "New" (kiri atas), skor (kanan atas), "Eps N" (kiri bawah), penanda Watchlist/Riwayat (kanan bawah),
 * lalu judul 2 baris di bawah poster.
 */
@Composable
fun AnimeCard(
    anime: Anime,
    inWatchlist: Boolean,
    hasHistory: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cardScale",
    )
    val edge = remember {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.45f),
                Color.White.copy(alpha = 0.05f),
                KairoColors.IceCyan.copy(alpha = 0.22f),
            ),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PosterAspect)
                .shadow(
                    elevation = 6.dp,
                    shape = shape,
                    ambientColor = KairoColors.IceCyan.copy(alpha = 0.30f),
                    spotColor = Color.Black,
                )
                .clip(shape)
                .border(width = 1.dp, brush = edge, shape = shape),
        ) {
            PosterImage(
                url = anime.imageUrl,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
            )

            // Scrim bawah agar lencana "Eps" selalu terbaca.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.62f to Color.Transparent,
                            1f to Color(0xD9070A0F),
                        ),
                    ),
            )

            if (anime.isNew) {
                NewBadge(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
            }

            anime.scoreLabel?.let { score ->
                MiniScore(
                    score = score,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                )
            }

            anime.episodeBadge?.let { label ->
                GlassTag(
                    text = label,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                )
            }

            if (inWatchlist || hasHistory) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (inWatchlist) CardMarker(icon = KairoIcons.Watchlist)
                    if (hasHistory) CardMarker(icon = KairoIcons.Play)
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        anime.popularity?.let { count ->
            Row(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = KairoIcons.Eye,
                    contentDescription = null,
                    tint = KairoColors.TextTertiary,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = formatCompact(count),
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(2.dp))
        }
        Text(
            text = anime.title,
            style = MaterialTheme.typography.labelMedium,
            color = KairoColors.TextPrimary,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

/** Lencana "New" untuk episode yang baru tayang. */
@Composable
fun NewBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.horizontalGradient(listOf(KairoColors.Blue, Color(0xFF1D5FE0))))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = "New",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}

/** Skor kecil (bintang + angka) di atas poster. */
@Composable
fun MiniScore(score: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = KairoIcons.Star,
            contentDescription = null,
            tint = KairoColors.IceCyanSoft,
            modifier = Modifier.size(11.dp),
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = score,
            style = MaterialTheme.typography.labelSmall,
            color = KairoColors.TextPrimary,
        )
    }
}

/** Tag kaca kecil di atas poster (mis. "Eps 10"). */
@Composable
fun GlassTag(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = KairoColors.TextPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun CardMarker(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = KairoColors.IceCyan,
            modifier = Modifier.size(13.dp),
        )
    }
}
