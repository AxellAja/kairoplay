package com.kairoplay.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow

/** Tombol ikon bulat bergaya kaca. [active] = menyala dengan aksen ice cyan + glow tipis. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    blur: Boolean = false,
    active: Boolean = false,
    iconTint: Color? = null,
) {
    GlassSurface(
        modifier = modifier
            .size(size)
            .kairoGlow(
                color = KairoColors.IceCyan,
                shape = CircleShape,
                alpha = if (active) 0.4f else 0.16f,
                spread = if (active) 9.dp else 5.dp,
            ),
        shape = CircleShape,
        blur = blur,
        tint = if (active) KairoColors.IceCyan else Color.White,
        tintAlpha = if (active) 0.26f else 0.09f,
        borderAlpha = if (active) 0.7f else 0.5f,
        shadowElevation = 6.dp,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint ?: if (active) KairoColors.IceCyanSoft else KairoColors.TextPrimary,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/** Tombol utama (ice cyan) atau sekunder (kaca bening). */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    enabled: Boolean = true,
    height: Dp = 52.dp,
) {
    val contentColor = if (primary) KairoColors.OnCyan else KairoColors.TextPrimary
    GlassSurface(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .kairoGlow(
                color = KairoColors.IceCyan,
                shape = CircleShape,
                alpha = if (primary) 0.4f else 0.14f,
                spread = if (primary) 10.dp else 6.dp,
            ),
        shape = CircleShape,
        tint = Color.White,
        tintAlpha = 0.09f,
        fillBrush = if (primary) {
            Brush.linearGradient(
                listOf(
                    KairoColors.IceCyanSoft.copy(alpha = 0.96f),
                    KairoColors.IceCyanDeep.copy(alpha = 0.82f),
                ),
            )
        } else {
            null
        },
        borderAlpha = if (primary) 0.85f else 0.4f,
        shadowElevation = if (primary) 14.dp else 0.dp,
        onClick = if (enabled) onClick else null,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Chip filter cepat (Semua / TV / Movie ...). */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textColor by animateColorAsState(
        targetValue = if (selected) KairoColors.IceCyanSoft else KairoColors.TextSecondary,
        animationSpec = tween(250),
        label = "chipText",
    )
    GlassSurface(
        modifier = modifier
            .height(36.dp)
            .kairoGlow(
                color = KairoColors.IceCyan,
                shape = CircleShape,
                alpha = if (selected) 0.35f else 0.1f,
                spread = if (selected) 7.dp else 4.dp,
            ),
        shape = CircleShape,
        tint = if (selected) KairoColors.IceCyan else Color.White,
        tintAlpha = if (selected) 0.28f else 0.07f,
        borderAlpha = if (selected) 0.7f else 0.3f,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/** Lencana skor ice cyan dengan ikon bintang. */
@Composable
fun ScoreBadge(score: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(listOf(KairoColors.IceCyanSoft, KairoColors.IceCyan)),
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = KairoIcons.Star,
            contentDescription = null,
            tint = KairoColors.OnCyan,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = score,
            style = MaterialTheme.typography.labelMedium,
            color = KairoColors.OnCyan,
        )
    }
}

/** Pil informasi kecil bergaya kaca (tipe, jumlah episode, status). */
@Composable
fun InfoPill(text: String, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier,
        shape = CircleShape,
        tintAlpha = 0.08f,
        borderAlpha = 0.3f,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = KairoColors.TextSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

/** Kolom input bergaya kaca: dipakai untuk pencarian, URL stream manual, dan template sumber. */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    imeAction: ImeAction = ImeAction.Done,
    keyboardType: KeyboardType = KeyboardType.Text,
    onImeAction: () -> Unit = {},
    height: Dp = 52.dp,
) {
    val focusManager = LocalFocusManager.current
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(height / 2),
        tintAlpha = 0.07f,
        borderAlpha = 0.35f,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 8.dp),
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
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = KairoColors.TextPrimary),
                    cursorBrush = SolidColor(KairoColors.IceCyan),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onImeAction()
                        },
                        onSearch = {
                            focusManager.clearFocus()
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
            AnimatedVisibility(visible = value.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .kairoClickable { onValueChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KairoIcons.Close,
                        contentDescription = "Hapus teks",
                        tint = KairoColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Slider kaca kustom (0f..1f) untuk seek bar dan volume. Mendukung ketuk & seret.
 * [secondaryValue] menampilkan area ter-buffer di belakang progres.
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryValue: Float = 0f,
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    Canvas(
        modifier = modifier
            .height(32.dp)
            .padding(horizontal = 10.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnChange((offset.x / size.width).coerceIn(0f, 1f))
                    currentOnFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        currentOnChange((offset.x / size.width).coerceIn(0f, 1f))
                    },
                    onDragEnd = { currentOnFinished() },
                    onDragCancel = { currentOnFinished() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentOnChange((change.position.x / size.width).coerceIn(0f, 1f))
                    },
                )
            },
    ) {
        val trackHeight = 4.dp.toPx()
        val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        val top = (size.height - trackHeight) / 2f
        val centerY = size.height / 2f
        val progressX = size.width * value.coerceIn(0f, 1f)

        // Jalur dasar
        drawRoundRect(
            color = Color.White.copy(alpha = 0.18f),
            topLeft = Offset(0f, top),
            size = Size(size.width, trackHeight),
            cornerRadius = radius,
        )
        // Buffer
        if (secondaryValue > 0f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.30f),
                topLeft = Offset(0f, top),
                size = Size(size.width * secondaryValue.coerceIn(0f, 1f), trackHeight),
                cornerRadius = radius,
            )
        }
        // Progres
        if (progressX > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(KairoColors.IceCyanSoft, KairoColors.IceCyan),
                    startX = 0f,
                    endX = progressX.coerceAtLeast(1f),
                ),
                topLeft = Offset(0f, top),
                size = Size(progressX, trackHeight),
                cornerRadius = radius,
            )
        }
        // Thumb: halo + cincin putih + inti cyan
        val center = Offset(progressX, centerY)
        drawCircle(color = KairoColors.IceCyan.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = center)
        drawCircle(color = Color.White, radius = 6.dp.toPx(), center = center)
        drawCircle(color = KairoColors.IceCyan, radius = 3.5.dp.toPx(), center = center)
    }
}
