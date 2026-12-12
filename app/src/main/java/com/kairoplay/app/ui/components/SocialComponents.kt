package com.kairoplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.kairoGlow
import kotlinx.coroutines.delay

/** Kolom input datar (satu atau banyak baris), dipakai untuk form akun, komentar, dan chat. */
@Composable
fun FlatTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    maxLength: Int = Int.MAX_VALUE,
    leadingIcon: ImageVector? = null,
    minHeight: Dp = 52.dp,
    trailing: @Composable (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(if (singleLine) 26.dp else 20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(shape)
            .background(KairoColors.Surface)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = KairoColors.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = { next -> if (next.length <= maxLength) onValueChange(next) },
                singleLine = singleLine,
                maxLines = maxLines,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = KairoColors.TextPrimary),
                cursorBrush = SolidColor(KairoColors.IceCyan),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) },
                    onDone = {
                        focusManager.clearFocus()
                        onImeAction()
                    },
                    onSend = {
                        onImeAction()
                    },
                    onGo = {
                        focusManager.clearFocus()
                        onImeAction()
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** Tombol utama datar (biru) atau sekunder (abu-abu) untuk form dan aksi sosial. */
@Composable
fun FlatButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    danger: Boolean = false,
) {
    val bg = when {
        danger -> KairoColors.Danger.copy(alpha = 0.18f)
        primary -> KairoColors.Blue
        else -> KairoColors.SurfaceHigh
    }
    val fg = when {
        danger -> KairoColors.Danger
        else -> Color.White
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .kairoGlow(
                color = if (danger) KairoColors.Danger else if (primary) KairoColors.IceCyan else Color.White,
                shape = CircleShape,
                alpha = if (primary && !danger) 0.32f else 0.14f,
                spread = if (primary && !danger) 9.dp else 5.dp,
            )
            .clip(CircleShape)
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .then(if (enabled) Modifier.kairoClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (enabled) fg else fg.copy(alpha = 0.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val PremiumRing = listOf(Color(0xFFFFE08A), Color(0xFFF59E0B), Color(0xFFFFF3C4), Color(0xFFD97706), Color(0xFFFFE08A))

private val AvatarColors = listOf(
    Color(0xFF2F7BFF), Color(0xFF14B8A6), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF22C55E), Color(0xFF0EA5E9),
)

/** Avatar bulat: foto jika ada, jika tidak huruf pertama nama di atas warna yang konsisten per pengguna. */
@Composable
fun UserAvatar(
    name: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    premium: Boolean = false,
) {
    val seed = if (name.isEmpty()) 0 else name.hashCode().let { if (it < 0) -(it + 1) else it }
    val color = AvatarColors[seed % AvatarColors.size]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .then(
                // Premium: bingkai emas (terlihat oleh pengguna lain di komentar, chat, dan clan).
                if (premium) {
                    Modifier.border(2.dp, Brush.sweepGradient(PremiumRing), CircleShape)
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            PosterImage(url = avatarUrl, contentDescription = name, modifier = Modifier.size(size))
        } else {
            Text(
                text = name.trim().take(1).uppercase().ifEmpty { "?" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp,
            )
        }
    }
}

/** Deretan lencana penulis: Admin, Premium, dan level. */
@Composable
fun ProfileBadges(profile: Profile?, modifier: Modifier = Modifier) {
    if (profile == null) return
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (profile.isAdmin) {
            StatusPill(text = "ADMIN", background = KairoColors.Danger, contentColor = Color.White)
        }
        if (profile.premiumActive) {
            StatusPill(text = "PREMIUM", background = Color(0xFFF59E0B), contentColor = Color(0xFF1F1300))
        }
        StatusPill(text = "Lvl. ${profile.level}", background = Color(0xFF4B5563))
    }
}

/** Nama pengguna + nomor akun kecil di sebelahnya (mis. "Budi #1000123"). */
@Composable
fun UserNameLine(profile: Profile?, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = profile?.username?.ifBlank { "Pengguna" } ?: "Pengguna",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (profile?.premiumActive == true) Color(0xFFFFC857) else KairoColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (profile != null && profile.idNum > 0L) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = "#${profile.idNum}",
                style = MaterialTheme.typography.labelMedium,
                color = KairoColors.TextTertiary,
                maxLines = 1,
            )
        }
    }
}

/** Kartu kecil berisi angka besar + keterangan (dipakai di header Timeline dan Profil). */
@Composable
fun StatBox(value: String, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    FlatCard(modifier = modifier, shape = RoundedCornerShape(18.dp), onClick = onClick) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
                maxLines = 1,
            )
        }
    }
}

/** Tombol bulat putih melayang (gaya tombol roda gigi di aplikasi referensi). */
@Composable
fun RoundFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Boolean = false,
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(Color.White)
                .kairoClickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color(0xFF111214),
                modifier = Modifier.size(28.dp),
            )
        }
        if (badge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(KairoColors.Progress),
            )
        }
    }
}

/**
 * Menjalankan [action] berulang tiap [intervalMs] selama layar terlihat (STARTED); berhenti otomatis
 * saat aplikasi ke latar belakang atau layar ditinggalkan. Dipakai untuk "real-time" sederhana (polling).
 */
@Composable
fun PollWhileStarted(intervalMs: Long, key: Any? = Unit, action: suspend () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentAction by rememberUpdatedState(action)
    LaunchedEffect(lifecycleOwner, key, intervalMs) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                currentAction()
                delay(intervalMs)
            }
        }
    }
}

/** Ikon kecil + teks (mis. jumlah balasan). */
@Composable
fun IconLabel(icon: ImageVector, text: String, modifier: Modifier = Modifier, tint: Color = KairoColors.TextSecondary) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
    }
}
