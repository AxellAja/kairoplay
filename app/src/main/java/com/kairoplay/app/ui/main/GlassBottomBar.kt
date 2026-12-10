package com.kairoplay.app.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kairoplay.app.R
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

/** Tab utama aplikasi (urutan sama dengan aplikasi referensi). */
enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", KairoIcons.Home),
    SCHEDULE("Jadwal", KairoIcons.Calendar),
    HISTORY("History", KairoIcons.History),
    SUBSCRIBED("Subscribed", KairoIcons.Subscribed),
    TIMELINE("Timeline", KairoIcons.Person),
}

/** Tinggi bar navigasi bawah (tanpa inset sistem). */
val BottomBarHeight = 72.dp

/**
 * Bottom navigation selebar layar: latar kaca gelap dengan backdrop blur. Tab terpilih ditandai
 * pil abu-abu terang berisi ikon, label tampil di bawah ikon; tab lain hanya ikon.
 */
@Composable
fun GlassBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    avatarName: String? = null,
    avatarUrl: String? = null,
) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        blur = true,
        tint = Color.White,
        tintAlpha = 0.05f,
        borderAlpha = 0.35f,
        shadowElevation = 16.dp,
    ) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .fillMaxWidth()
                .height(BottomBarHeight)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { tab ->
                BottomBarItem(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                    // Tab terpilih diberi ruang lebih supaya label panjang ("Subscribed") tidak terpotong.
                    modifier = Modifier.weight(if (tab == selected) 1.45f else 1f),
                    avatarName = avatarName,
                    avatarUrl = avatarUrl,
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
    modifier: Modifier = Modifier,
    avatarName: String? = null,
    avatarUrl: String? = null,
) {
    val pill by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(250),
        label = "navPill",
    )
    val pillBorder by animateColorAsState(
        targetValue = if (selected) KairoColors.IceCyan.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(250),
        label = "navPillBorder",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) Color.White else KairoColors.TextSecondary,
        animationSpec = tween(250),
        label = "navTint",
    )

    Box(
        modifier = modifier
            .height(60.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(pill)
                .border(1.dp, pillBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = if (selected) 12.dp else 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (tab == MainTab.TIMELINE) {
                // Tab Timeline memakai avatar akun (logo K jika belum masuk), seperti aplikasi referensi.
                if (avatarName != null) {
                    UserAvatar(name = avatarName, avatarUrl = avatarUrl, size = 28.dp)
                } else {
                    Image(
                        painter = painterResource(R.drawable.kairo_logo),
                        contentDescription = tab.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape),
                    )
                }
            } else {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = tint,
                    modifier = Modifier.size(26.dp),
                )
            }
            if (selected) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}
