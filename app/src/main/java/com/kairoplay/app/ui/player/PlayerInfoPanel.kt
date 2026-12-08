package com.kairoplay.app.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.stream.ResolvedStream
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.InfoPill
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

/** Panel di bawah video pada mode portrait: info episode, sumber stream, navigasi episode, kecepatan, volume, URL manual. */
@Composable
internal fun PlayerInfoPanel(
    title: String,
    episode: Int,
    totalEpisodes: Int,
    stream: ResolvedStream?,
    hasPrevious: Boolean,
    hasNext: Boolean,
    speed: Float,
    volume: Float,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    validateUrl: (String) -> String?,
    onPlayUrl: (String) -> Unit,
    qualityOptions: List<Int>,
    maxHeight: Int,
    onQualityChange: (Int) -> Unit,
    autoPlayNext: Boolean,
    onAutoPlayChange: (Boolean) -> Unit,
    onSkipIntro: () -> Unit,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var url by rememberSaveable { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val submit: () -> Unit = {
        val error = validateUrl(url)
        if (error != null) {
            urlError = error
        } else {
            urlError = null
            onPlayUrl(url.trim())
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = navInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---------- Info episode & sumber ----------
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintAlpha = 0.07f,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = title.ifBlank { "Pemutar" },
                    style = MaterialTheme.typography.titleLarge,
                    color = KairoColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (totalEpisodes > 0) "Episode $episode dari $totalEpisodes" else "Episode $episode",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.IceCyanSoft,
                )
                if (stream != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoPill(text = stream.sourceName)
                        InfoPill(text = stream.kind.name)
                    }
                    if (stream.isFallback) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Memakai stream cadangan (demo), bukan episode asli. Atur template sumber di " +
                                "halaman Detail, atau daftarkan StreamSource Anda sendiri.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextTertiary,
                        )
                    }
                }
            }
        }

        // ---------- Navigasi episode ----------
        if (hasPrevious || hasNext) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (hasPrevious) {
                    GlassButton(
                        text = "Sebelumnya",
                        onClick = onPrevious,
                        icon = KairoIcons.SkipPrevious,
                        primary = false,
                        modifier = Modifier.weight(1f),
                        height = 48.dp,
                    )
                }
                if (hasNext) {
                    GlassButton(
                        text = "Berikutnya",
                        onClick = onNext,
                        icon = KairoIcons.SkipNext,
                        modifier = Modifier.weight(1f),
                        height = 48.dp,
                    )
                }
            }
        }

        // ---------- Lewati opening + PiP ----------
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassButton(
                text = "Lewati 85 dtk",
                onClick = onSkipIntro,
                icon = KairoIcons.SkipAhead,
                primary = false,
                modifier = Modifier.weight(1f),
                height = 48.dp,
            )
            GlassButton(
                text = "Mode PiP",
                onClick = onEnterPip,
                icon = KairoIcons.Pip,
                primary = false,
                modifier = Modifier.weight(1f),
                height = 48.dp,
            )
        }

        // ---------- Kecepatan & volume ----------
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintAlpha = 0.07f,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Kecepatan putar",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextPrimary,
                )
                SpeedChips(selected = speed, onSelect = onSpeedChange)
                Text(
                    text = "Volume",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextPrimary,
                )
                VolumeControl(volume = volume, onChange = onVolumeChange)
                if (qualityOptions.size > 1) {
                    Text(
                        text = "Kualitas video",
                        style = MaterialTheme.typography.labelLarge,
                        color = KairoColors.TextPrimary,
                    )
                    QualityChips(
                        options = qualityOptions,
                        selected = maxHeight,
                        onSelect = onQualityChange,
                    )
                }
                AutoNextToggle(
                    enabled = autoPlayNext,
                    onToggle = { onAutoPlayChange(!autoPlayNext) },
                )
            }
        }

        // ---------- URL manual ----------
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintAlpha = 0.07f,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Uji URL stream (.m3u8 / .mp4)",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextPrimary,
                )
                GlassTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        urlError = null
                    },
                    placeholder = "https://contoh.com/video.m3u8",
                    leadingIcon = KairoIcons.Link,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                    onImeAction = submit,
                )
                if (urlError != null) {
                    Text(
                        text = urlError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.Danger,
                    )
                }
                GlassButton(
                    text = "Putar URL",
                    onClick = submit,
                    icon = KairoIcons.Play,
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp,
                )
            }
        }
    }
}
