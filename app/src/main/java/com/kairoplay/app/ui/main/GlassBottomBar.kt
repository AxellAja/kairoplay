package com.kairoplay.app.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.ui.theme.kairoGlow

/** Tab utama aplikasi: Home, Jadwal, Jelajahi, Subscribed, Profil (urutan sama dengan aplikasi referensi). */
enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", KairoIcons.Home),
    SCHEDULE("Jadwal", KairoIcons.Calendar),
    EXPLORE("Jelajahi", KairoIcons.Explore),
    SUBSCRIBED("Subscribed", KairoIcons.Subscribed),
    TIMELINE("Profil", KairoIcons.Person),
}

/** Tinggi total area bar navigasi bawah (badan pil + jarak mengambang ke inset sistem). */
val BottomBarHeight = 76.dp
private val BarBodyHeight = 64.dp
private val BarFloatGap = BottomBarHeight - BarBodyHeight
private val PillShape = RoundedCornerShape(32.dp)

/**
 * Bottom navigation ala "Liquid Glass" premium: pil kaca melayang (margin di semua sisi, bukan
 * menempel rata ke tepi layar), isi HANYA ikon tanpa label, tab terpilih ditandai lingkaran
 * highlight lembut + glow tipis di belakang ikonnya.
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
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp)
            .navigationBarsPadding()
            .padding(bottom = BarFloatGap)
            .kairoGlow(color = KairoColors.IceCyan, shape = PillShape, alpha = 0.22f, spread = 9.dp, layers = 3),
        shape = PillShape,
        blur = true,
        tintAlpha = 0.09f,
        borderAlpha = 0.4f,
        shadowElevation = 18.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarBodyHeight)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { tab ->
                BottomBarItem(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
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
    avatarName: String? = null,
    avatarUrl: String? = null,
) {
    val pill by animateColorAsState(
        targetValue = if (selected) KairoColors.IceCyan.copy(alpha = 0.26f) else Color.Transparent,
        animationSpec = tween(250),
        label = "navPill",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) Color.White else KairoColors.TextSecondary,
        animationSpec = tween(250),
        label = "navTint",
    )

    Box(
        modifier = Modifier
            .size(46.dp)
            .kairoClickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .then(
                    if (selected) {
                        Modifier.kairoGlow(color = KairoColors.IceCyan, shape = CircleShape, alpha = 0.5f, spread = 7.dp, layers = 3)
                    } else {
                        Modifier
                    },
                )
                .clip(CircleShape)
                .background(pill),
            contentAlignment = Alignment.Center,
        ) {
            if (tab == MainTab.TIMELINE) {
                // Tab profil memakai avatar akun (logo K jika belum masuk), seperti aplikasi referensi.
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
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
