package com.kairoplay.app.ui.schedule

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.ui.theme.kairoGlow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.SectionError
import com.kairoplay.app.ui.components.SegmentedToggle
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.components.StatusPill
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.clockLabel
import com.kairoplay.app.util.countdownLabel
import com.kairoplay.app.util.dayMonthLabel
import com.kairoplay.app.util.dayNameFull
import com.kairoplay.app.util.dayNameShort
import kotlinx.coroutines.delay
import java.time.LocalDate

private val TimeColumnWidth = 60.dp
private val RailWidth = 22.dp
private val SidePadding = 16.dp
private val GreenNow = Color(0xFF34D399)
private const val NEW_WINDOW_SECONDS = 2 * 86_400L

/**
 * Tab Jadwal: pilihan Semua/Subscribed, strip minggu (Min-Sab), lalu timeline tayang hari terpilih
 * dengan penanda "NEW" (sudah tayang), hitung mundur (belum tayang) dan garis "SEKARANG".
 */
@Composable
fun ScheduleContent(
    viewModel: ScheduleViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
) {
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()

    val nowSeconds by produceState(initialValue = System.currentTimeMillis() / 1000L) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis() / 1000L
        }
    }

    val state = days[selected] ?: PagedState(loading = true)
    val visible = state.items.filter { mode == ScheduleMode.ALL || it.malId in savedIds }
    val timed = visible.filter { it.airingAt != null }.sortedBy { it.airingAt }
    val untimed = visible.filter { it.airingAt == null }
    val isToday = selected == viewModel.today

    Column(modifier = Modifier.fillMaxSize()) {
        Header(
            week = viewModel.week,
            today = viewModel.today,
            selected = selected,
            mode = mode,
            onSelect = viewModel::select,
            onModeChange = viewModel::setMode,
            modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "day-header") {
                DayHeader(date = selected, count = visible.size, showCount = !state.loading && state.error == null)
            }

            when {
                state.loading && state.items.isEmpty() -> items(count = 4, key = { "skeleton-$it" }) { SkeletonRow() }

                state.error != null -> item(key = "error") {
                    Box(modifier = Modifier.padding(top = 16.dp)) {
                        SectionError(message = state.error, onRetry = { viewModel.retry(selected) })
                    }
                }

                visible.isEmpty() -> item(key = "empty") {
                    StateMessage(
                        icon = KairoIcons.Calendar,
                        title = if (mode == ScheduleMode.SUBSCRIBED) "Tidak ada anime Subscribed" else "Tidak ada jadwal",
                        message = if (mode == ScheduleMode.SUBSCRIBED) {
                            "Tidak ada anime tersimpan Anda yang tayang pada hari ini."
                        } else {
                            "Belum ada episode yang dijadwalkan pada hari ini."
                        },
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }

                else -> {
                    val firstUpcoming = if (isToday) timed.indexOfFirst { (it.airingAt ?: 0L) > nowSeconds } else -1
                    timed.forEachIndexed { index, anime ->
                        if (isToday && index == firstUpcoming) {
                            item(key = "now-line") { NowLine(nowSeconds = nowSeconds) }
                        }
                        item(key = "t-${anime.malId}-${anime.airingAt}") {
                            TimelineRow(anime = anime, nowSeconds = nowSeconds, onClick = { onOpenAnime(anime.malId) })
                        }
                    }
                    if (isToday && firstUpcoming == -1 && timed.isNotEmpty()) {
                        item(key = "now-line") { NowLine(nowSeconds = nowSeconds) }
                    }
                    if (untimed.isNotEmpty()) {
                        item(key = "untimed-label") {
                            Text(
                                text = "JAM TAYANG BELUM DIKETAHUI",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFF59E0B),
                                modifier = Modifier.padding(start = SidePadding, top = 18.dp, bottom = 6.dp),
                            )
                        }
                        items(items = untimed, key = { "u-${it.malId}" }) { anime ->
                            TimelineRow(anime = anime, nowSeconds = nowSeconds, onClick = { onOpenAnime(anime.malId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(
    week: List<LocalDate>,
    today: LocalDate,
    selected: LocalDate,
    mode: ScheduleMode,
    onSelect: (LocalDate) -> Unit,
    onModeChange: (ScheduleMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Kartu Liquid Glass dengan glow tipis, biar header Jadwal senada dengan layar lain
    // (permintaan: "dibikin lebih bagus, tapi tetap simpel").
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SidePadding, vertical = 8.dp)
            .kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(24.dp), alpha = 0.16f, spread = 8.dp),
        shape = RoundedCornerShape(24.dp),
        tintAlpha = 0.06f,
        borderAlpha = 0.4f,
        shadowElevation = 8.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Jadwal",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = KairoColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                SegmentedToggle(
                    options = ScheduleMode.entries.map { it.label },
                    selectedIndex = mode.ordinal,
                    onSelect = { onModeChange(ScheduleMode.entries[it]) },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, top = 6.dp, end = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                week.forEach { date ->
                    DayCell(
                        date = date,
                        isToday = date == today,
                        selected = date == selected,
                        onClick = { onSelect(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Transisi halus (microinteraction) waktu pindah hari, daripada ganti warna mendadak.
    val bg by animateColorAsState(
        targetValue = if (selected) KairoColors.IceCyan else Color.Transparent,
        animationSpec = tween(200),
        label = "dayBg",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else KairoColors.TextTertiary,
        animationSpec = tween(200),
        label = "dayLabel",
    )
    val numberColor by animateColorAsState(
        targetValue = if (selected) Color.White else KairoColors.TextSecondary,
        animationSpec = tween(200),
        label = "dayNumber",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (selected) 0.3f else 0f,
        animationSpec = tween(200),
        label = "dayGlow",
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .kairoGlow(color = KairoColors.IceCyan, shape = RoundedCornerShape(16.dp), alpha = glowAlpha, spread = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(bg)
                .kairoClickable(onClick = onClick)
                .padding(horizontal = 11.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = date.dayNameShort(),
                style = MaterialTheme.typography.labelMedium,
                color = labelColor,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = numberColor,
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            !isToday -> Color.Transparent
                            selected -> Color.White
                            else -> KairoColors.IceCyan
                        },
                    ),
            )
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate, count: Int, showCount: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Brush.horizontalGradient(listOf(KairoColors.IceCyan, KairoColors.IceCyanDeep))),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(KairoColors.Surface)
                .padding(horizontal = SidePadding, vertical = 16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = date.dayNameFull(),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = KairoColors.TextPrimary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = date.dayMonthLabel(),
                style = MaterialTheme.typography.bodyMedium,
                color = KairoColors.TextSecondary,
                modifier = Modifier.padding(bottom = 2.dp),
            )
            Spacer(Modifier.weight(1f))
            if (showCount) {
                Text(
                    text = "$count anime",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextTertiary,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

/** Garis rel vertikal timeline (digambar di tiap baris agar tersambung) + titik penanda. */
private fun Modifier.timelineRail(aired: Boolean, dotY: androidx.compose.ui.unit.Dp, hasDot: Boolean = true): Modifier =
    drawBehind {
        val x = (SidePadding + TimeColumnWidth + RailWidth / 2).toPx()
        drawLine(
            color = Color.White.copy(alpha = 0.16f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 2.dp.toPx(),
        )
        if (hasDot) {
            val center = Offset(x, dotY.toPx())
            if (aired) {
                drawCircle(color = KairoColors.Blue, radius = 7.dp.toPx(), center = center)
            } else {
                drawCircle(color = KairoColors.BgTop, radius = 7.dp.toPx(), center = center)
                drawCircle(color = Color.White.copy(alpha = 0.4f), radius = 7.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
            }
        }
    }

@Composable
private fun TimelineRow(anime: Anime, nowSeconds: Long, onClick: () -> Unit) {
    val airingAt = anime.airingAt
    val aired = airingAt != null && airingAt <= nowSeconds

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kairoClickable(onClick = onClick)
            .timelineRail(aired = aired, dotY = 28.dp, hasDot = airingAt != null)
            .padding(horizontal = SidePadding, vertical = 9.dp),
    ) {
        Column(modifier = Modifier.width(TimeColumnWidth)) {
            if (airingAt != null) {
                Text(
                    text = clockLabel(airingAt),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = KairoColors.TextPrimary,
                )
                Spacer(Modifier.height(5.dp))
                if (aired) {
                    if (nowSeconds - airingAt <= NEW_WINDOW_SECONDS) StatusPill(text = "NEW")
                } else {
                    StatusPill(
                        text = countdownLabel(airingAt - nowSeconds),
                        background = Color(0xFF3B3A5A),
                        contentColor = Color(0xFFC7C6F2),
                    )
                }
            } else {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.titleMedium,
                    color = KairoColors.TextTertiary,
                )
            }
        }
        Spacer(Modifier.width(RailWidth))
        PosterImage(
            url = anime.imageUrl,
            contentDescription = anime.title,
            modifier = Modifier
                .width(64.dp)
                .height(92.dp)
                .clip(RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .align(Alignment.CenterVertically),
        ) {
            Text(
                text = anime.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            anime.latestEpisode?.let { episode ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Episode $episode",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun NowLine(nowSeconds: Long) {
    // Microinteraction kecil: titik & garis "SEKARANG" berdenyut halus, biar kerasa live.
    val pulse = rememberInfiniteTransition(label = "nowPulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "nowPulseAlpha",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = (SidePadding + TimeColumnWidth + RailWidth / 2).toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2.dp.toPx(),
                )
                drawCircle(color = GreenNow.copy(alpha = pulseAlpha), radius = 7.dp.toPx(), center = Offset(x, size.height / 2f))
            }
            .padding(horizontal = SidePadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = clockLabel(nowSeconds),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = GreenNow,
            modifier = Modifier.width(TimeColumnWidth),
        )
        Spacer(Modifier.width(RailWidth))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .background(GreenNow.copy(alpha = pulseAlpha)),
        )
        Spacer(Modifier.width(4.dp))
        StatusPill(text = "SEKARANG", background = GreenNow, contentColor = KairoColors.OnCyan)
    }
}

@Composable
private fun SkeletonRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SidePadding, vertical = 9.dp),
    ) {
        Spacer(Modifier.width(TimeColumnWidth + RailWidth))
        ShimmerBox(
            modifier = Modifier
                .width(64.dp)
                .height(92.dp),
            shape = RoundedCornerShape(10.dp),
        )
        Spacer(Modifier.width(12.dp))
        ShimmerBox(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .align(Alignment.CenterVertically),
            shape = RoundedCornerShape(10.dp),
        )
    }
}
