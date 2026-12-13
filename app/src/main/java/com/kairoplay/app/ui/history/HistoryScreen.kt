package com.kairoplay.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.EpisodeLogItem
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassIconButton
import com.kairoplay.app.ui.components.GlassTag
import com.kairoplay.app.ui.components.GroupLabel
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.SegmentedToggle
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.main.ProgressTrack
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.clockLabelMs
import com.kairoplay.app.util.epochMsToDate
import com.kairoplay.app.util.epochMsToDayMonth
import com.kairoplay.app.util.formatTime
import com.kairoplay.app.util.groupLabel

/**
 * Riwayat sebagai layar tersendiri (dibuka dari tautan "Lihat History" di Home atau dari Profil),
 * membungkus [HistoryContent] dengan tombol kembali kaca mengambang di pojok kiri atas.
 */
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenAnime: (Int) -> Unit,
    onPlayEpisode: (malId: Int, title: String, episode: Int, total: Int) -> Unit,
) {
    val viewModel: HistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val listState = rememberLazyListState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        HistoryContent(
            viewModel = viewModel,
            listState = listState,
            contentPadding = PaddingValues(top = statusTop + 44.dp, bottom = 24.dp),
            onOpenAnime = onOpenAnime,
            onPlayEpisode = onPlayEpisode,
        )
        GlassIconButton(
            icon = KairoIcons.Back,
            contentDescription = "Kembali",
            onClick = onBack,
            size = 38.dp,
            modifier = Modifier
                .statusBarsPadding()
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 3.dp),
        )
    }
}

private const val SINGLE = 0
private const val MULTI = 1

/** Satu baris yang bisa dipilih (dipakai bersama mode Single dan Multi). */
private data class LogRow(
    val key: String,
    val malId: Int,
    val title: String,
    val imageUrl: String?,
    val episode: Int,
    val positionMs: Long,
    val durationMs: Long,
    val progress: Float,
    val updatedAt: Long,
    val totalEpisodes: Int,
)

/**
 * Tab Riwayat ala aplikasi referensi: judul "Riwayat", pilihan Single/Multi, tombol pilih (hapus massal),
 * kartu LANJUTKAN untuk tontonan terakhir, lalu daftar dikelompokkan per tanggal.
 */
@Composable
fun HistoryContent(
    viewModel: HistoryViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
    onPlayEpisode: (malId: Int, title: String, episode: Int, total: Int) -> Unit,
) {
    val single by viewModel.single.collectAsStateWithLifecycle()
    val multi by viewModel.multi.collectAsStateWithLifecycle()

    var mode by rememberSaveable { mutableIntStateOf(SINGLE) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(emptySet<String>()) }

    // Pindah mode atau keluar dari mode pilih -> kosongkan pilihan.
    LaunchedEffect(mode, selecting) { selected = emptySet() }

    val rows: List<LogRow>? = if (mode == SINGLE) {
        single?.map { it.toRow() }
    } else {
        multi?.map { it.toRow() }
    }
    val hero: HistoryItem? = if (mode == SINGLE && !selecting) single?.firstOrNull() else null

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            HistoryHeader(
                mode = mode,
                onModeChange = { mode = it },
                selecting = selecting,
                onToggleSelecting = { selecting = !selecting },
                modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
            )

            when {
                rows == null -> Box(modifier = Modifier.fillMaxSize())

                rows.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = contentPadding.calculateBottomPadding()),
                    contentAlignment = Alignment.Center,
                ) {
                    StateMessage(
                        icon = KairoIcons.History,
                        title = "Belum ada riwayat",
                        message = "Episode yang Anda tonton akan muncul di sini lengkap dengan tombol Lanjutkan.",
                    )
                }

                else -> {
                    val listRows = if (hero != null) rows.drop(1) else rows
                    val groups = listRows.groupBy { epochMsToDate(it.updatedAt) }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            bottom = contentPadding.calculateBottomPadding() + if (selecting) 72.dp else 0.dp,
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (hero != null) {
                            item(key = "hero") {
                                HeroCard(
                                    item = hero,
                                    onClick = {
                                        onPlayEpisode(
                                            hero.anime.malId,
                                            hero.anime.title,
                                            hero.lastEpisode,
                                            hero.anime.episodes ?: 0,
                                        )
                                    },
                                )
                            }
                        }
                        groups.forEach { (date, group) ->
                            item(key = "group-$date") { GroupLabel(date.groupLabel()) }
                            items(items = group, key = { it.key }) { row ->
                                HistoryRow(
                                    row = row,
                                    selecting = selecting,
                                    checked = row.key in selected,
                                    onClick = {
                                        if (selecting) {
                                            selected = if (row.key in selected) selected - row.key else selected + row.key
                                        } else {
                                            onPlayEpisode(row.malId, row.title, row.episode, row.totalEpisodes)
                                        }
                                    },
                                    onPosterClick = { onOpenAnime(row.malId) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selecting) {
            SelectionBar(
                count = selected.size,
                allSelected = rows != null && rows.isNotEmpty() && selected.size == rows.size,
                onToggleAll = {
                    val all = rows.orEmpty()
                    selected = if (selected.size == all.size) emptySet() else all.map { it.key }.toSet()
                },
                onDelete = {
                    val chosen = rows.orEmpty().filter { it.key in selected }
                    if (mode == SINGLE) {
                        viewModel.removeTitles(chosen.map { it.malId })
                    } else {
                        viewModel.removeEpisodes(chosen.map { it.malId to it.episode })
                    }
                    selected = emptySet()
                    selecting = false
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (contentPadding.calculateBottomPadding() - 20.dp).coerceAtLeast(0.dp)),
            )
        }
    }
}

private fun HistoryItem.toRow(): LogRow = LogRow(
    key = "s-${anime.malId}",
    malId = anime.malId,
    title = anime.title,
    imageUrl = anime.imageUrl,
    episode = lastEpisode,
    positionMs = positionMs,
    durationMs = durationMs,
    progress = progress,
    updatedAt = updatedAt,
    totalEpisodes = anime.episodes ?: 0,
)

private fun EpisodeLogItem.toRow(): LogRow = LogRow(
    key = "m-$malId-$episode",
    malId = malId,
    title = title,
    imageUrl = imageUrl,
    episode = episode,
    positionMs = positionMs,
    durationMs = durationMs,
    progress = progress,
    updatedAt = updatedAt,
    totalEpisodes = 0,
)

// ---------------------------------------------------------------------------------------------

@Composable
private fun HistoryHeader(
    mode: Int,
    onModeChange: (Int) -> Unit,
    selecting: Boolean,
    onToggleSelecting: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Riwayat",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = KairoColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        SegmentedToggle(
            options = listOf("Single", "Multi"),
            selectedIndex = mode,
            onSelect = onModeChange,
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (selecting) KairoColors.Blue else KairoColors.Surface)
                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                .kairoClickable(onClick = onToggleSelecting),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selecting) KairoIcons.Close else KairoIcons.Checklist,
                contentDescription = if (selecting) "Selesai memilih" else "Pilih untuk dihapus",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun HeroCard(item: HistoryItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(190.dp)
            .clip(shape)
            .kairoClickable(onClick = onClick),
    ) {
        PosterImage(
            url = item.anime.imageUrl,
            contentDescription = item.anime.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.30f to Color.Transparent,
                        1f to Color(0xF2000000),
                    ),
                ),
        )
        GlassTag(
            text = "LANJUTKAN",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 84.dp, bottom = 16.dp),
        ) {
            Text(
                text = item.anime.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KairoIcons.Clock,
                    contentDescription = null,
                    tint = KairoColors.TextSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${epochMsToDayMonth(item.updatedAt)} · Eps ${item.lastEpisode} · ${remainingLabel(item)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 16.dp)
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = KairoIcons.Play,
                contentDescription = "Lanjutkan Episode ${item.lastEpisode}",
                tint = Color.Black,
                modifier = Modifier.size(30.dp),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(4.dp)
                .background(Color.White.copy(alpha = 0.25f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(item.progress.coerceIn(0.02f, 1f))
                    .background(KairoColors.Progress),
            )
        }
    }
}

private fun remainingLabel(item: HistoryItem): String {
    if (item.durationMs <= 0L) return "belum diputar"
    val minutes = ((item.durationMs - item.positionMs) / 60_000L).coerceAtLeast(1L)
    return "sisa $minutes menit"
}

@Composable
private fun HistoryRow(
    row: LogRow,
    selecting: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
    onPosterClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (selecting) {
            CheckCircle(checked = checked, modifier = Modifier.padding(top = 36.dp, end = 12.dp))
        }
        PosterImage(
            url = row.imageUrl,
            contentDescription = row.title,
            modifier = Modifier
                .width(66.dp)
                .height(96.dp)
                .clip(RoundedCornerShape(12.dp))
                .kairoClickable(onClick = if (selecting) onClick else onPosterClick),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                TimeChip(text = clockLabelMs(row.updatedAt))
            }
            Spacer(Modifier.height(8.dp))
            FlatCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = KairoColors.SurfaceHigh,
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Episode ${row.episode}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = KairoColors.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (row.durationMs > 0L) {
                                "${formatTime(row.positionMs)} / ${formatTime(row.durationMs)}"
                            } else {
                                "belum diputar"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = KairoColors.TextTertiary,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ProgressTrack(progress = row.progress, color = KairoColors.Progress)
                }
            }
        }
    }
}

@Composable
private fun TimeChip(text: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(KairoColors.Surface)
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = KairoIcons.Clock,
            contentDescription = null,
            tint = KairoColors.TextSecondary,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = KairoColors.TextPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun CheckCircle(checked: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (checked) KairoColors.Blue else Color.Transparent)
            .border(2.dp, if (checked) KairoColors.Blue else Color.White.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                imageVector = KairoIcons.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SelectionBar(
    count: Int,
    allSelected: Boolean,
    onToggleAll: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlatCard(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = KairoColors.SurfaceHigh,
        borderAlpha = 0.16f,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (count == 0) "Pilih item" else "$count dipilih",
                style = MaterialTheme.typography.labelLarge,
                color = KairoColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (allSelected) "Batal semua" else "Pilih semua",
                style = MaterialTheme.typography.labelLarge,
                color = KairoColors.IceCyanSoft,
                modifier = Modifier
                    .clip(CircleShape)
                    .kairoClickable(onClick = onToggleAll)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (count > 0) KairoColors.Progress else Color.White.copy(alpha = 0.12f))
                    .kairoClickable(enabled = count > 0, onClick = onDelete)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = "Hapus",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}
