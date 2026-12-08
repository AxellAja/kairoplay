package com.kairoplay.app.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

/** Empat tab utama aplikasi. */
enum class MainTab(val label: String, val icon: ImageVector) {
    NOW("Sedang Tayang", KairoIcons.Now),
    TOP("Terpopuler", KairoIcons.Top),
    WATCHLIST("Watchlist", KairoIcons.Watchlist),
    HISTORY("Riwayat", KairoIcons.History),
}

/** Tinggi kapsul bottom bar (tanpa margin & inset sistem). */
val BottomBarHeight = 64.dp

/**
 * Bottom navigation kaca melayang: kapsul dengan backdrop blur. Tab terpilih "melebar" menampilkan
 * ikon + label dalam lensa ice cyan; tab lain hanya ikon.
 */
@Composable
fun GlassBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier,
        shape = CircleShape,
        blur = true,
        tintAlpha = 0.09f,
        borderAlpha = 0.55f,
        shadowElevation = 18.dp,
    ) {
        Row(
            modifier = Modifier
                .height(BottomBarHeight)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { tab ->
                BottomBarItem(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val lens by animateColorAsState(
        targetValue = if (selected) KairoColors.IceCyan.copy(alpha = 0.20f) else Color.Transparent,
        animationSpec = tween(300),
        label = "navLens",
    )
    val lensBorder by animateColorAsState(
        targetValue = if (selected) KairoColors.IceCyan.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(300),
        label = "navLensBorder",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) KairoColors.IceCyanSoft else KairoColors.TextSecondary,
        animationSpec = tween(300),
        label = "navTint",
    )

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(lens)
            .border(1.dp, lensBorder, CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(250)) + expandHorizontally(tween(300)),
            exit = fadeOut(tween(150)) + shrinkHorizontally(tween(250)),
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge,
                color = tint,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
