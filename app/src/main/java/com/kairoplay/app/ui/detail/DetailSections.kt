package com.kairoplay.app.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.CastMember
import com.kairoplay.app.data.model.EpisodeProgress
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

@Composable
internal fun SynopsisCard(anime: Anime) {
    var expanded by rememberSaveable(anime.malId) { mutableStateOf(false) }
    val text = anime.synopsis?.takeIf { it.isNotBlank() } ?: "Sinopsis belum tersedia."

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 20.dp),
        shape = RoundedCornerShape(24.dp),
        tintAlpha = 0.07f,
        onClick = { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .animateContentSize(),
        ) {
            Text(
                text = "Sinopsis",
                style = MaterialTheme.typography.titleMedium,
                color = KairoColors.TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.TextSecondary,
                maxLines = if (expanded) Int.MAX_VALUE else 5,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (expanded) "Ciutkan" else "Selengkapnya",
                style = MaterialTheme.typography.labelLarge,
                color = KairoColors.IceCyan,
            )
        }
    }
}

/** Baris "Karakter & Pengisi Suara" (opsional - cuma tampil kalau datanya ada dari AniList). */
@Composable
internal fun CastRow(cast: List<CastMember>) {
    if (cast.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 22.dp),
    ) {
        Text(
            text = "Karakter & Pengisi Suara",
            style = MaterialTheme.typography.titleMedium,
            color = KairoColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            cast.forEach { member -> CastCard(member) }
        }
    }
}

@Composable
private fun CastCard(member: CastMember) {
    GlassSurface(
        modifier = Modifier.width(92.dp),
        shape = RoundedCornerShape(18.dp),
        tintAlpha = 0.06f,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PosterImage(
                url = member.characterImageUrl,
                contentDescription = member.characterName,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = member.characterName,
                style = MaterialTheme.typography.labelMedium,
                color = KairoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            member.voiceActorName?.let { voiceActor ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = voiceActor,
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun EpisodesHeader(episodeCount: Int, loading: Boolean, movie: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 26.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (movie) "Tonton" else "Episode",
                style = MaterialTheme.typography.titleLarge,
                color = KairoColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            if (!loading && !movie && episodeCount > 0) {
                Text(
                    text = "$episodeCount episode",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.TextSecondary,
                )
            }
        }
        if (!movie) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "✓ = selesai ditonton  •  garis cyan = sudah dibuka  •  sorot = episode berikutnya",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextTertiary,
            )
        }
    }
}

/** Tombol nomor episode. Menandai: selesai (centang), sudah dibuka (garis cyan), dan episode berikutnya (sorot). */
@Composable
internal fun EpisodeButton(
    number: Int,
    progress: EpisodeProgress?,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val opened = progress != null
    val done = progress?.completed == true

    GlassSurface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(16.dp),
        tint = if (isCurrent || done) KairoColors.IceCyan else Color.White,
        tintAlpha = when {
            isCurrent -> 0.30f
            done -> 0.14f
            else -> 0.07f
        },
        borderAlpha = if (isCurrent) 0.85f else 0.32f,
        shadowElevation = if (isCurrent) 8.dp else 0.dp,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.titleSmall,
            color = when {
                isCurrent -> KairoColors.IceCyanSoft
                opened -> KairoColors.TextPrimary
                else -> KairoColors.TextSecondary
            },
        )
        if (done) {
            Icon(
                imageVector = KairoIcons.Check,
                contentDescription = "Selesai ditonton",
                tint = KairoColors.IceCyan,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(12.dp),
            )
        } else if (opened) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .width(14.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(KairoColors.IceCyan),
            )
        }
    }
}

/** Kartu alat stream: uji URL manual + template sumber stream milik pengguna. */
@Composable
internal fun StreamToolsCard(
    continueEpisode: Int,
    lastManualUrl: String,
    template: String,
    validateUrl: (String) -> String?,
    onPlayManual: (url: String, episode: Int) -> Unit,
    onSaveTemplate: (String) -> Unit,
) {
    var url by rememberSaveable(lastManualUrl) { mutableStateOf(lastManualUrl) }
    var urlError by remember { mutableStateOf<String?>(null) }
    var templateText by rememberSaveable(template) { mutableStateOf(template) }
    var templateSaved by remember { mutableStateOf(false) }
    var showTemplate by rememberSaveable { mutableStateOf(false) }

    val chevron by animateFloatAsState(
        targetValue = if (showTemplate) 180f else 0f,
        animationSpec = tween(250),
        label = "chevron",
    )

    val submit: () -> Unit = {
        val error = validateUrl(url)
        if (error != null) {
            urlError = error
        } else {
            urlError = null
            onPlayManual(url.trim(), continueEpisode)
        }
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 24.dp),
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.07f,
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .animateContentSize(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KairoIcons.Link,
                    contentDescription = null,
                    tint = KairoColors.IceCyan,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Uji stream manual",
                    style = MaterialTheme.typography.titleMedium,
                    color = KairoColors.TextPrimary,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tempel URL .m3u8 (HLS) atau .mp4 untuk langsung diputar sebagai Episode $continueEpisode.",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
            )
            Spacer(Modifier.height(12.dp))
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
                Spacer(Modifier.height(6.dp))
                Text(
                    text = urlError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.Danger,
                )
            }
            Spacer(Modifier.height(12.dp))
            GlassButton(
                text = "Putar URL",
                onClick = submit,
                icon = KairoIcons.Play,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
            )

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .kairoClickable { showTemplate = !showTemplate }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Sumber stream saya (opsional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = KairoIcons.ExpandMore,
                    contentDescription = null,
                    tint = KairoColors.TextSecondary,
                    modifier = Modifier.rotate(chevron),
                )
            }
            AnimatedVisibility(visible = showTemplate) {
                Column {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Isi template URL milik server/layanan berlisensi Anda. Placeholder: {title}, {slug}, " +
                            "{episode}, {episode2}. Contoh: https://server-anda.example/{slug}/ep{episode2}/index.m3u8. " +
                            "Jika kosong, tempel URL .m3u8 / .mp4 langsung di kolom URL manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassTextField(
                        value = templateText,
                        onValueChange = {
                            templateText = it
                            templateSaved = false
                        },
                        placeholder = "https://server-anda.example/{slug}/ep{episode2}/index.m3u8",
                        keyboardType = KeyboardType.Uri,
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassButton(
                        text = if (templateSaved) "Tersimpan ✓" else "Simpan template",
                        onClick = {
                            onSaveTemplate(templateText)
                            templateSaved = true
                        },
                        primary = false,
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp,
                    )
                }
            }
        }
    }
}
