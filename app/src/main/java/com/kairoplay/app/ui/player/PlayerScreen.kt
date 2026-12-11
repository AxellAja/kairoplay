@file:OptIn(UnstableApi::class)

package com.kairoplay.app.ui.player

import android.app.Activity
import android.widget.Toast
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.kairoplay.app.data.stream.ResolvedStream
import com.kairoplay.app.data.stream.StreamKind
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassSurface
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.wallet.KeyGateDialog
import com.kairoplay.app.ui.theme.KairoIcons
import kotlinx.coroutines.delay

/** Detik hitung mundur sebelum episode berikutnya diputar otomatis. */
private const val AUTO_NEXT_SECONDS = 5

private enum class SeekHint(val label: String) {
    Back("−10 dtk"),
    Forward("+10 dtk"),
}

/**
 * Layar pemutar Media3 ExoPlayer dengan kontrol kaca kustom.
 * Mode default: fullscreen landscape (bar sistem disembunyikan). Tombol fullscreen beralih ke mode portrait
 * (video 16:9 di atas + panel info/URL manual di bawah). Tanpa iklan pop-up: hanya ExoPlayer + PlayerView tanpa
 * kontrol bawaan dan tanpa WebView.
 */
@Composable
fun PlayerScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenPremium: () -> Unit,
    viewModel: PlayerViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val adReady by viewModel.adReady.collectAsStateWithLifecycle()
    val gateMessage by viewModel.gateMessage.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    val episode by viewModel.episode.collectAsStateWithLifecycle()
    val savedSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val autoPlayNext by viewModel.autoPlayNext.collectAsStateWithLifecycle()
    val maxHeight by viewModel.maxVideoHeight.collectAsStateWithLifecycle()
    val inPip by PipState.isInPip

    var autoNextCountdown by remember { mutableStateOf<Int?>(null) }
    var fullscreen by rememberSaveable { mutableStateOf(true) }
    var volume by rememberSaveable { mutableStateOf(1f) }
    var controlsVisible by remember { mutableStateOf(true) }
    var settingsOpen by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var seekHint by remember { mutableStateOf<SeekHint?>(null) }
    var seekHintTick by remember { mutableIntStateOf(0) }

    // Dibuat PERTAMA agar di-release TERAKHIR (efek lain masih boleh membaca posisi saat dispose).
    val exoPlayer = rememberExoPlayer()
    val snapshot = rememberPlayerSnapshot(exoPlayer)
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val activity = context.findActivity()

    PlayerSystemEffects(fullscreen = fullscreen)
    BackHandler(enabled = settingsOpen) { settingsOpen = false }

    fun touch() {
        interactionTick++
        controlsVisible = true
    }

    // ---------- Sinkronisasi pemutar dengan keadaan ----------
    LaunchedEffect(savedSpeed) { exoPlayer.setPlaybackSpeed(savedSpeed) }
    LaunchedEffect(volume) { exoPlayer.volume = volume }

    // Kualitas video: batasi tinggi maksimum (0 = otomatis). ExoPlayer memilih varian terbaik di bawah batas.
    LaunchedEffect(maxHeight) {
        val limit = if (maxHeight > 0) maxHeight else Int.MAX_VALUE
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setMaxVideoSize(Int.MAX_VALUE, limit)
            .build()
    }

    LaunchedEffect(uiState) {
        when (val current = uiState) {
            is PlayerUiState.Ready -> {
                snapshot.error = null
                exoPlayer.setMediaItem(buildMediaItem(current.stream, viewModel.title), current.startPositionMs)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            }

            else -> exoPlayer.stop()
        }
    }

    // Simpan posisi tiap 5 detik selama memutar.
    LaunchedEffect(snapshot.isPlaying) {
        while (snapshot.isPlaying) {
            delay(5_000)
            viewModel.saveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
        }
    }

    // Episode selesai -> tandai selesai.
    LaunchedEffect(snapshot.playbackState) {
        if (snapshot.playbackState == Player.STATE_ENDED) {
            val duration = exoPlayer.duration.coerceAtLeast(0L)
            viewModel.saveProgress(duration, duration)
            controlsVisible = true
        }
    }

    // Putar otomatis episode berikutnya: hitung mundur setelah episode selesai (bisa dibatalkan).
    LaunchedEffect(snapshot.playbackState, autoPlayNext, episode) {
        val canAdvance = snapshot.playbackState == Player.STATE_ENDED &&
            autoPlayNext && viewModel.totalEpisodes > 0 && viewModel.hasNext()
        if (canAdvance) {
            autoNextCountdown = AUTO_NEXT_SECONDS
            while ((autoNextCountdown ?: 0) > 0) {
                delay(1_000)
                autoNextCountdown = autoNextCountdown?.minus(1)
            }
            if (autoNextCountdown == 0) {
                autoNextCountdown = null
                viewModel.goToEpisode(episode + 1)
            }
        } else {
            autoNextCountdown = null
        }
    }

    // Sembunyikan kontrol otomatis saat memutar.
    LaunchedEffect(controlsVisible, snapshot.isPlaying, interactionTick, settingsOpen) {
        if (controlsVisible && snapshot.isPlaying && !settingsOpen) {
            delay(3_500)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekHintTick) {
        if (seekHint != null) {
            delay(700)
            seekHint = null
        }
    }

    // Jeda + simpan saat aplikasi ke latar belakang; simpan lagi saat layar ditutup.
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
                viewModel.saveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.saveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
        }
    }

    // ---------- Aksi ----------
    val actions = PlayerOverlayActions(
        onBack = onBack,
        onTogglePlay = {
            togglePlayback(exoPlayer)
            touch()
        },
        onSeekBack = {
            exoPlayer.seekBack()
            touch()
        },
        onSeekForward = {
            exoPlayer.seekForward()
            touch()
        },
        onSeekTo = { positionMs ->
            exoPlayer.seekTo(positionMs)
            touch()
        },
        onToggleFullscreen = {
            fullscreen = !fullscreen
            settingsOpen = false
            touch()
        },
        onPrevious = { viewModel.goToEpisode(episode - 1) },
        onNext = { viewModel.goToEpisode(episode + 1) },
        onSpeedChange = { viewModel.setPlaybackSpeed(it) },
        onVolumeChange = { volume = it },
        onToggleSettings = {
            settingsOpen = !settingsOpen
            touch()
        },
        onInteraction = { touch() },
        onQualityChange = { height ->
                        if (!isPremium && height > PlayerViewModel.FREE_MAX_HEIGHT) {
                            Toast.makeText(context, "Kualitas di atas 720p khusus Premium.", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.setMaxVideoHeight(height)
                        }
                    },
        onToggleAutoNext = { viewModel.setAutoPlayNext(!autoPlayNext) },
        onSkipIntro = {
            val duration = exoPlayer.duration
            val target = exoPlayer.currentPosition + SKIP_INTRO_MS
            val limit = if (duration > 0L) maxOf(duration - 1_000L, exoPlayer.currentPosition) else Long.MAX_VALUE
            exoPlayer.seekTo(minOf(target, limit))
            touch()
        },
        onEnterPip = {
            if (isPremium) {
                PipState.enter(activity)
            } else {
                Toast.makeText(context, "Mini videoplayer khusus Premium.", Toast.LENGTH_SHORT).show()
            }
        },
    )

    (uiState as? PlayerUiState.Locked)?.let { locked ->
        KeyGateDialog(
            episode = locked.episode,
            animeTitle = viewModel.title,
            wallet = walletState,
            adReady = adReady,
            message = gateMessage,
            onUseKey = {
                viewModel.clearGateMessage()
                viewModel.unlockWithKey()
            },
            onBuyKey = {
                viewModel.clearGateMessage()
                viewModel.buyKeyAndUnlock()
            },
            onWatchAd = {
                viewModel.clearGateMessage()
                activity?.let { viewModel.watchAdAndUnlock(it) }
            },
            onOpenWallet = onOpenWallet,
            onOpenPremium = onOpenPremium,
            onClose = onBack,
        )
    }

    val ready = uiState as? PlayerUiState.Ready
    val resolveError = (uiState as? PlayerUiState.Error)?.message
    val errorMessage = resolveError ?: snapshot.error?.toUserMessage()
    val buffering = errorMessage == null &&
        (uiState is PlayerUiState.Loading || snapshot.playbackState == Player.STATE_BUFFERING)

    // PiP hanya masuk akal saat video berjalan tanpa error; MainActivity membaca flag ini di onUserLeaveHint.
    LaunchedEffect(snapshot.isPlaying, errorMessage, isPremium) {
        PipState.canEnter = snapshot.isPlaying && errorMessage == null && isPremium
    }
    DisposableEffect(Unit) {
        onDispose { PipState.canEnter = false }
    }

    // Di mode PiP tampilan dibuat seperti fullscreen (hanya video, tanpa kontrol/panel).
    val compact = fullscreen || inPip

    val overlayState = PlayerOverlayState(
        title = viewModel.title.ifBlank { "KairoPlay" },
        subtitle = buildString {
            append("Episode $episode")
            if (viewModel.totalEpisodes > 0) append(" / ${viewModel.totalEpisodes}")
            ready?.let { append(" • ${it.stream.sourceName}") }
        },
        isPlaying = snapshot.playWhenReady && snapshot.playbackState != Player.STATE_ENDED,
        positionMs = snapshot.positionMs,
        durationMs = snapshot.durationMs,
        bufferedMs = snapshot.bufferedMs,
        fullscreen = fullscreen,
        speed = savedSpeed,
        volume = volume,
        hasPrevious = viewModel.hasPrevious(),
        hasNext = viewModel.hasNext(),
        settingsOpen = settingsOpen,
        qualityOptions = snapshot.availableHeights,
        maxHeight = maxHeight,
        autoPlayNext = autoPlayNext,
    )

    val frameShape = RoundedCornerShape(24.dp)
    val frameEdge = remember {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.5f),
                Color.White.copy(alpha = 0.06f),
                KairoColors.IceCyan.copy(alpha = 0.3f),
            ),
        )
    }
    val stageModifier = if (compact) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .aspectRatio(16f / 9f)
            .clip(frameShape)
            .border(1.dp, frameEdge, frameShape)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (!compact) AuroraBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (compact) Modifier else Modifier.statusBarsPadding()),
        ) {
            // ---------- Panggung video ----------
            Box(modifier = stageModifier.background(Color.Black)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        PlayerView(context).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.BLACK)
                            player = exoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) view.player = exoPlayer
                    },
                )

                // Lapisan gestur: ketuk = tampil/sembunyi kontrol, ketuk dua kali kiri/kanan = ±10 dtk.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    controlsVisible = !controlsVisible
                                    if (!controlsVisible) settingsOpen = false
                                    interactionTick++
                                },
                                onDoubleTap = { offset ->
                                    val forward = offset.x >= size.width / 2f
                                    if (forward) exoPlayer.seekForward() else exoPlayer.seekBack()
                                    seekHint = if (forward) SeekHint.Forward else SeekHint.Back
                                    seekHintTick++
                                },
                            )
                        },
                )

                seekHint?.let { hint ->
                    SeekHintBubble(
                        text = hint.label,
                        modifier = Modifier
                            .align(if (hint == SeekHint.Forward) Alignment.CenterEnd else Alignment.CenterStart)
                            .padding(horizontal = 40.dp),
                    )
                }

                if (buffering) {
                    CircularProgressIndicator(
                        color = KairoColors.IceCyan,
                        strokeWidth = 3.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(46.dp),
                    )
                }

                autoNextCountdown?.let { seconds ->
                    if (!inPip && errorMessage == null) {
                        AutoNextCard(
                            seconds = seconds,
                            nextEpisode = episode + 1,
                            onPlayNow = {
                                autoNextCountdown = null
                                viewModel.goToEpisode(episode + 1)
                            },
                            onCancel = { autoNextCountdown = null },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 76.dp),
                        )
                    }
                }

                if (errorMessage != null && !inPip) {
                    PlayerErrorCard(
                        message = errorMessage,
                        title = if (resolveError != null) "Sumber video belum tersedia" else "Video tidak dapat diputar",
                        onRetry = {
                            snapshot.error = null
                            viewModel.retry()
                        },
                        onOpenSettings = onOpenSettings,
                        onBack = onBack,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                PlayerControlsOverlay(
                    visible = controlsVisible && errorMessage == null && !inPip && uiState !is PlayerUiState.Locked,
                    state = overlayState,
                    actions = actions,
                )
            }

            // ---------- Panel info (portrait) ----------
            if (!compact) {
                PlayerInfoPanel(
                    title = viewModel.title,
                    episode = episode,
                    totalEpisodes = viewModel.totalEpisodes,
                    stream = ready?.stream,
                    hasPrevious = viewModel.hasPrevious(),
                    hasNext = viewModel.hasNext(),
                    speed = savedSpeed,
                    volume = volume,
                    onPrevious = { viewModel.goToEpisode(episode - 1) },
                    onNext = { viewModel.goToEpisode(episode + 1) },
                    onSpeedChange = { viewModel.setPlaybackSpeed(it) },
                    onVolumeChange = { volume = it },
                    validateUrl = viewModel::validateManualUrl,
                    onPlayUrl = viewModel::playManualUrl,
                    qualityOptions = snapshot.availableHeights,
                    maxHeight = maxHeight,
                    onQualityChange = { height ->
                        if (!isPremium && height > PlayerViewModel.FREE_MAX_HEIGHT) {
                            Toast.makeText(context, "Kualitas di atas 720p khusus Premium.", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.setMaxVideoHeight(height)
                        }
                    },
                    autoPlayNext = autoPlayNext,
                    onAutoPlayChange = { viewModel.setAutoPlayNext(it) },
                    onSkipIntro = actions.onSkipIntro,
                    onEnterPip = actions.onEnterPip,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// =====================================================================================
// ExoPlayer + keadaan yang dibaca UI
// =====================================================================================

/** Salinan keadaan ExoPlayer sebagai Compose state. */
@Stable
private class PlayerSnapshot {
    var isPlaying by mutableStateOf(false)
    var playWhenReady by mutableStateOf(false)
    var playbackState by mutableIntStateOf(Player.STATE_IDLE)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var bufferedMs by mutableLongStateOf(0L)
    var error by mutableStateOf<PlaybackException?>(null)
    var availableHeights by mutableStateOf<List<Int>>(emptyList())
}

@Composable
private fun rememberExoPlayer(): ExoPlayer {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { exo ->
                exo.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    /* handleAudioFocus = */ true,
                )
            }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    return player
}

@Composable
private fun rememberPlayerSnapshot(player: Player): PlayerSnapshot {
    val snapshot = remember(player) { PlayerSnapshot() }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                snapshot.isPlaying = isPlaying
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                snapshot.playWhenReady = playWhenReady
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                snapshot.playbackState = playbackState
                if (playbackState == Player.STATE_READY) snapshot.error = null
            }

            override fun onPlayerError(error: PlaybackException) {
                snapshot.error = error
            }

            override fun onTracksChanged(tracks: Tracks) {
                snapshot.availableHeights = tracks.toVideoHeights()
            }
        }
        player.addListener(listener)
        snapshot.isPlaying = player.isPlaying
        snapshot.playWhenReady = player.playWhenReady
        snapshot.playbackState = player.playbackState
        onDispose { player.removeListener(listener) }
    }

    // Polling ringan (4x/detik) untuk posisi, durasi, dan buffer.
    LaunchedEffect(player) {
        while (true) {
            snapshot.positionMs = player.currentPosition
            snapshot.durationMs = player.duration.coerceAtLeast(0L)
            snapshot.bufferedMs = player.bufferedPosition
            delay(250)
        }
    }
    return snapshot
}

/** Tinggi video (piksel) yang didukung perangkat dari semua varian stream, terurut dari yang tertinggi. */
private fun Tracks.toVideoHeights(): List<Int> = groups
    .filter { group -> group.type == C.TRACK_TYPE_VIDEO }
    .flatMap { group ->
        (0 until group.length)
            .filter { index -> group.isTrackSupported(index) }
            .map { index -> group.getTrackFormat(index).height }
    }
    .filter { height -> height > 0 }
    .distinct()
    .sortedDescending()

private fun buildMediaItem(stream: ResolvedStream, title: String): MediaItem {
    val builder = MediaItem.Builder()
        .setUri(stream.url)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
    if (stream.kind == StreamKind.HLS) builder.setMimeType(MimeTypes.APPLICATION_M3U8)
    return builder.build()
}

private fun togglePlayback(player: Player) {
    when {
        player.playbackState == Player.STATE_ENDED -> {
            player.seekToDefaultPosition()
            player.play()
        }

        player.playWhenReady -> player.pause()

        else -> {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }
}

private fun PlaybackException.toUserMessage(): String = when (errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    -> "Tidak dapat terhubung ke server stream. Periksa koneksi internet Anda."

    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
        "Server stream menolak permintaan. URL mungkin kedaluwarsa atau tidak valid."

    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
        "File stream tidak ditemukan di server."

    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
    -> "Format stream tidak dikenali atau rusak."

    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    -> "Perangkat ini tidak dapat memutar format video tersebut."

    else -> "Gagal memutar video ($errorCodeName)."
}

// =====================================================================================
// Efek sistem: orientasi, bar sistem, layar tetap menyala
// =====================================================================================

@Composable
private fun PlayerSystemEffects(fullscreen: Boolean) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    // Layar tetap menyala selama pemutar terbuka; pulihkan portrait + bar sistem saat keluar.
    DisposableEffect(activity) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(activity, fullscreen) {
        val window = activity?.window
        if (activity != null && window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (fullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// =====================================================================================
// Potongan UI kecil
// =====================================================================================

@Composable
private fun SeekHintBubble(text: String, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        tint = Color.Black,
        tintAlpha = 0.35f,
        borderAlpha = 0.5f,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = KairoColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun PlayerErrorCard(
    title: String,
    message: String,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(24.dp),
        tint = Color(0xFF0B0F16),
        tintAlpha = 0.6f,
        borderAlpha = 0.5f,
        shadowElevation = 14.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KairoIcons.Error,
                    contentDescription = null,
                    tint = KairoColors.Danger,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = KairoColors.TextPrimary,
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(
                    text = "Coba lagi",
                    onClick = onRetry,
                    icon = KairoIcons.Retry,
                    height = 40.dp,
                )
                GlassButton(
                    text = "Pengaturan",
                    onClick = onOpenSettings,
                    primary = false,
                    height = 40.dp,
                )
                GlassButton(
                    text = "Kembali",
                    onClick = onBack,
                    primary = false,
                    height = 40.dp,
                )
            }
        }
    }
}

@Composable
private fun AutoNextCard(
    seconds: Int,
    nextEpisode: Int,
    onPlayNow: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        tint = Color(0xFF0B0F16),
        tintAlpha = 0.6f,
        borderAlpha = 0.5f,
        shadowElevation = 12.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Episode $nextEpisode dalam $seconds dtk",
                style = MaterialTheme.typography.labelLarge,
                color = KairoColors.TextPrimary,
            )
            GlassButton(
                text = "Putar",
                onClick = onPlayNow,
                icon = KairoIcons.Play,
                height = 36.dp,
            )
            GlassButton(
                text = "Batal",
                onClick = onCancel,
                primary = false,
                height = 36.dp,
            )
        }
    }
}
