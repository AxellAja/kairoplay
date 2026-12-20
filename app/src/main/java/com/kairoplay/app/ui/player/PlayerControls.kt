package com.kairoplay.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassIconButton
import com.kairoplay.app.ui.components.GlassSlider
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow
import com.kairoplay.app.util.formatTime
import kotlin.math.abs

/** Data yang ditampilkan overlay kontrol. */
data class PlayerOverlayState(
    val title: String,
    val subtitle: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val bufferedMs: Long,
    val fullscreen: Boolean,
    val speed: Float,
    val volume: Float,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
    val settingsOpen: Boolean,
    /** Tinggi video (piksel) yang tersedia pada stream, mis. [1080, 720, 480]; kosong/1 item = tanpa pilihan. */
    val qualityOptions: List<Int> = emptyList(),
    /** Batas tinggi video pilihan pengguna; 0 = otomatis. */
    val maxHeight: Int = 0,
    val autoPlayNext: Boolean = true,
)

/** Aksi pengguna dari overlay kontrol. */
class PlayerOverlayActions(
    val onBack: () -> Unit,
    val onTogglePlay: () -> Unit,
    val onSeekBack: () -> Unit,
    val onSeekForward: () -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onToggleFullscreen: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onSpeedChange: (Float) -> Unit,
    val onVolumeChange: (Float) -> Unit,
    val onToggleSettings: () -> Unit,
    val onInteraction: () -> Unit,
    val onQualityChange: (Int) -> Unit,
    val onToggleAutoNext: () -> Unit,
    val onSkipIntro: () -> Unit,
    val onEnterPip: () -> Unit,
)

/** Lompatan tombol "Lewati opening": 85 detik (durasi opening anime yang paling umum). */
const val SKIP_INTRO_MS = 85_000L

val PlaybackSpeeds: List<Float> = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

fun formatSpeed(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"

private val OverlayPanelFill = Brush.linearGradient(
    listOf(Color(0xCC0B0F16), Color(0x990B0F16)),
)

/**
 * Overlay kontrol kaca di atas video: bar atas (kembali, judul, pengaturan, fullscreen),
 * kontrol tengah (play/pause, ±10 dtk, episode sebelum/berikut), dan bar bawah (waktu + seek bar).
 */
@Composable
fun PlayerControlsOverlay(
    visible: Boolean,
    state: PlayerOverlayState,
    actions: PlayerOverlayActions,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(220)),
        modifier = modifier.fillMaxSize(),
    ) {
        val cutout = if (state.fullscreen) {
            Modifier.windowInsetsPadding(WindowInsets.displayCutout)
        } else {
            Modifier
        }
        val large = state.fullscreen

        Box(modifier = Modifier.fillMaxSize()) {
            // Scrim atas & bawah agar kontrol terbaca di atas video terang.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f)))),
            )

            // ---------- Bar atas ----------
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(cutout)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassIconButton(
                    icon = KairoIcons.Back,
                    contentDescription = "Kembali",
                    onClick = actions.onBack,
                    size = 40.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = KairoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = KairoColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                GlassIconButton(
                    icon = KairoIcons.Pip,
                    contentDescription = "Picture-in-Picture",
                    onClick = actions.onEnterPip,
                    size = 40.dp,
                )
                if (state.fullscreen) {
                    GlassIconButton(
                        icon = KairoIcons.Tune,
                        contentDescription = "Kecepatan & volume",
                        onClick = actions.onToggleSettings,
                        size = 40.dp,
                        active = state.settingsOpen,
                    )
                }
                GlassIconButton(
                    icon = if (state.fullscreen) KairoIcons.FullscreenExit else KairoIcons.Fullscreen,
                    contentDescription = if (state.fullscreen) "Keluar layar penuh" else "Layar penuh",
                    onClick = actions.onToggleFullscreen,
                    size = 40.dp,
                )
            }

            // ---------- Kontrol tengah ----------
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(if (large) 26.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.hasPrevious) {
                    GlassIconButton(
                        icon = KairoIcons.SkipPrevious,
                        contentDescription = "Episode sebelumnya",
                        onClick = actions.onPrevious,
                        size = if (large) 48.dp else 38.dp,
                    )
                }
                GlassIconButton(
                    icon = KairoIcons.Replay10,
                    contentDescription = "Mundur 10 detik",
                    onClick = actions.onSeekBack,
                    size = if (large) 54.dp else 44.dp,
                )
                PlayPauseButton(
                    isPlaying = state.isPlaying,
                    onClick = actions.onTogglePlay,
                    size = if (large) 76.dp else 62.dp,
                )
                GlassIconButton(
                    icon = KairoIcons.Forward10,
                    contentDescription = "Maju 10 detik",
                    onClick = actions.onSeekForward,
                    size = if (large) 54.dp else 44.dp,
                )
                if (state.hasNext) {
                    GlassIconButton(
                        icon = KairoIcons.SkipNext,
                        contentDescription = "Episode berikutnya",
                        onClick = actions.onNext,
                        size = if (large) 48.dp else 38.dp,
                    )
                }
            }

            // ---------- Lewati opening ----------
            GlassButton(
                text = "Lewati 85 dtk",
                onClick = actions.onSkipIntro,
                icon = KairoIcons.SkipAhead,
                primary = false,
                height = 38.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(cutout)
                    .padding(start = 12.dp, bottom = 74.dp),
            )

            // ---------- Bar bawah: waktu + seek bar ----------
            SeekBar(
                state = state,
                actions = actions,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(cutout)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )

            // ---------- Panel pengaturan (hanya fullscreen) ----------
            if (state.settingsOpen && state.fullscreen) {
                GlassSurface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .then(cutout)
                        .padding(end = 12.dp, bottom = 84.dp)
                        .width(300.dp),
                    shape = RoundedCornerShape(24.dp),
                    fillBrush = OverlayPanelFill,
                    borderAlpha = 0.45f,
                    shadowElevation = 12.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 230.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Kecepatan putar",
                            style = MaterialTheme.typography.labelLarge,
                            color = KairoColors.TextPrimary,
                        )
                        SpeedChips(
                            selected = state.speed,
                            onSelect = {
                                actions.onSpeedChange(it)
                                actions.onInteraction()
                            },
                        )
                        Text(
                            text = "Volume",
                            style = MaterialTheme.typography.labelLarge,
                            color = KairoColors.TextPrimary,
                        )
                        VolumeControl(
                            volume = state.volume,
                            onChange = {
                                actions.onVolumeChange(it)
                                actions.onInteraction()
                            },
                        )
                        if (state.qualityOptions.size > 1) {
                            Text(
                                text = "Kualitas video",
                                style = MaterialTheme.typography.labelLarge,
                                color = KairoColors.TextPrimary,
                            )
                            QualityChips(
                                options = state.qualityOptions,
                                selected = state.maxHeight,
                                onSelect = {
                                    actions.onQualityChange(it)
                                    actions.onInteraction()
                                },
                            )
                        }
                        AutoNextToggle(
                            enabled = state.autoPlayNext,
                            onToggle = {
                                actions.onToggleAutoNext()
                                actions.onInteraction()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit, size: Dp) {
    GlassSurface(
        modifier = Modifier
            .size(size)
            .kairoGlow(
                color = KairoColors.IceCyan,
                shape = CircleShape,
                alpha = 0.42f,
                spread = 10.dp,
            ),
        shape = CircleShape,
        fillBrush = Brush.linearGradient(
            listOf(
                KairoColors.IceCyanSoft.copy(alpha = 0.96f),
                KairoColors.IceCyanDeep.copy(alpha = 0.84f),
            ),
        ),
        borderAlpha = 0.85f,
        shadowElevation = 16.dp,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = isPlaying, animationSpec = tween(180), label = "playPause") { playing ->
            Icon(
                imageVector = if (playing) KairoIcons.Pause else KairoIcons.Play,
                contentDescription = if (playing) "Jeda" else "Putar",
                tint = KairoColors.OnCyan,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

@Composable
private fun SeekBar(
    state: PlayerOverlayState,
    actions: PlayerOverlayActions,
    modifier: Modifier = Modifier,
) {
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs
    val liveFraction = if (duration > 0L) (state.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val shownFraction = scrubFraction ?: liveFraction
    val shownPosition = if (scrubFraction != null) (duration * shownFraction).toLong() else state.positionMs
    val bufferedFraction = if (duration > 0L) (state.bufferedMs.toFloat() / duration).coerceIn(0f, 1f) else 0f

    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        fillBrush = OverlayPanelFill,
        borderAlpha = 0.4f,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatTime(shownPosition),
                style = MaterialTheme.typography.labelMedium,
                color = KairoColors.TextPrimary,
                modifier = Modifier.width(48.dp),
            )
            GlassSlider(
                value = shownFraction,
                onValueChange = { fraction ->
                    if (duration > 0L) {
                        scrubFraction = fraction
                        actions.onInteraction()
                    }
                },
                onValueChangeFinished = {
                    scrubFraction?.let { fraction -> actions.onSeekTo((duration * fraction).toLong()) }
                    scrubFraction = null
                },
                secondaryValue = bufferedFraction,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (duration > 0L) formatTime(duration) else "--:--",
                style = MaterialTheme.typography.labelMedium,
                color = KairoColors.TextSecondary,
                modifier = Modifier.width(48.dp),
            )
        }
    }
}

/** Deretan chip kecepatan putar (0.5x … 2x). */
@Composable
fun SpeedChips(
    selected: Float,
    onSelect: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(PlaybackSpeeds) { speed ->
            GlassChip(
                label = formatSpeed(speed),
                selected = abs(speed - selected) < 0.01f,
                onClick = { onSelect(speed) },
            )
        }
    }
}

/** Chip pilihan kualitas: "Otomatis" (0) lalu tiap tinggi video yang tersedia, mis. 1080p. */
@Composable
fun QualityChips(
    options: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "auto") {
            GlassChip(
                label = "Otomatis",
                selected = selected == 0,
                onClick = { onSelect(0) },
            )
        }
        items(items = options, key = { it }) { height ->
            GlassChip(
                label = "${height}p",
                selected = selected == height,
                onClick = { onSelect(height) },
            )
        }
    }
}

/** Baris pengaturan "putar episode berikutnya otomatis". */
@Composable
fun AutoNextToggle(
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Putar otomatis episode berikutnya",
            style = MaterialTheme.typography.labelLarge,
            color = KairoColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        GlassChip(
            label = if (enabled) "Aktif" else "Mati",
            selected = enabled,
            onClick = onToggle,
        )
    }
}

/** Ikon bisu + slider volume (0..1) milik pemutar. */
@Composable
fun VolumeControl(
    volume: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .kairoClickable { onChange(if (volume <= 0.001f) 1f else 0f) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (volume <= 0.001f) KairoIcons.VolumeOff else KairoIcons.VolumeUp,
                contentDescription = if (volume <= 0.001f) "Bunyikan" else "Bisukan",
                tint = KairoColors.TextPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
        GlassSlider(
            value = volume,
            onValueChange = onChange,
            onValueChangeFinished = {},
            modifier = Modifier.weight(1f),
        )
    }
}
