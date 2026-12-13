package com.kairoplay.app.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.LocalHazeState
import com.kairoplay.app.ui.components.RoundFab
import com.kairoplay.app.ui.explore.ExploreContent
import com.kairoplay.app.ui.explore.ExploreViewModel
import com.kairoplay.app.ui.home.HomeContent
import com.kairoplay.app.ui.home.HomeViewModel
import com.kairoplay.app.ui.list.ListKind
import com.kairoplay.app.ui.premium.SocialInfoViewModel
import com.kairoplay.app.ui.schedule.ScheduleContent
import com.kairoplay.app.ui.schedule.ScheduleViewModel
import com.kairoplay.app.ui.subscribed.SubscribedContent
import com.kairoplay.app.ui.subscribed.SubscribedViewModel
import com.kairoplay.app.ui.timeline.TimelineContent
import com.kairoplay.app.ui.timeline.TimelineViewModel
import com.kairoplay.app.ui.wallet.WalletViewModel
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.LocalAnimationsEnabled
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

/**
 * Layar utama dengan 5 tab: Home, Jadwal, Jelajahi, Subscribed, Profil (urutan seperti aplikasi referensi).
 * Latar aurora + konten tab adalah SUMBER blur (Modifier.haze); bottom bar kaca melayang di atasnya
 * dan mengaburkan apa pun yang ter-scroll di bawahnya.
 */
@Composable
fun MainScreen(
    onOpenAnime: (Int) -> Unit,
    onPlayEpisode: (malId: Int, title: String, episode: Int, total: Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenList: (kind: ListKind, genre: String) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenClan: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val catalogVm: CatalogViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val homeVm: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val scheduleVm: ScheduleViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val exploreVm: ExploreViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val subscribedVm: SubscribedViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val timelineVm: TimelineViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val socialVm: SocialInfoViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val walletVm: WalletViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val walletUi by walletVm.ui.collectAsStateWithLifecycle()
    val timelineState by timelineVm.state.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    BackHandler(enabled = tab != MainTab.HOME) { tab = MainTab.HOME }

    val hazeState = remember { HazeState() }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentPadding = PaddingValues(top = statusTop, bottom = BottomBarHeight + navInset + 24.dp)

    // Setiap tab punya state daftar sendiri (tidak boleh dibagi saat transisi antar-tab).
    val homeList = rememberLazyListState()
    val scheduleList = rememberLazyListState()
    val exploreList = rememberLazyListState()
    val subscribedList = rememberLazyListState()
    val timelineList = rememberLazyListState()

    val resumeEpisode: (HistoryItem) -> Unit = { item ->
        onPlayEpisode(
            item.anime.malId,
            item.anime.title,
            item.lastEpisode,
            item.anime.episodes ?: 0,
        )
    }

    val animationsOn = LocalAnimationsEnabled.current
    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Box(modifier = Modifier.fillMaxSize()) {

            // ---------- Sumber blur: latar aurora + konten tab ----------
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = hazeState),
            ) {
                AuroraBackground()

                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        if (!animationsOn) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            (fadeIn(tween(300)) + slideInHorizontally(tween(320)) { width -> direction * width / 12 }) togetherWith
                                (fadeOut(tween(180)) + slideOutHorizontally(tween(240)) { width -> -direction * width / 12 })
                        }
                    },
                    label = "tabContent",
                ) { current ->
                    when (current) {
                        MainTab.HOME -> HomeContent(
                            viewModel = homeVm,
                            catalog = catalogVm,
                            listState = homeList,
                            contentPadding = contentPadding,
                            displayName = DEFAULT_DISPLAY_NAME,
                            onOpenAnime = onOpenAnime,
                            onResume = resumeEpisode,
                            onOpenHistory = onOpenHistory,
                            onOpenSchedule = { tab = MainTab.SCHEDULE },
                            onOpenSubscribed = { tab = MainTab.SUBSCRIBED },
                            onOpenProfile = onOpenProfile,
                            onOpenList = onOpenList,
                            social = socialVm,
                            onOpenPremium = onOpenPremium,
                            wallet = walletUi,
                            onOpenWallet = onOpenWallet,
                            onOpenChat = onOpenChat,
                            onOpenClan = onOpenClan,
                        )

                        MainTab.SCHEDULE -> ScheduleContent(
                            viewModel = scheduleVm,
                            listState = scheduleList,
                            contentPadding = contentPadding,
                            onOpenAnime = onOpenAnime,
                        )

                        MainTab.EXPLORE -> ExploreContent(
                            viewModel = exploreVm,
                            catalog = catalogVm,
                            listState = exploreList,
                            contentPadding = contentPadding,
                            onOpenAnime = onOpenAnime,
                            onOpenList = onOpenList,
                        )

                        MainTab.SUBSCRIBED -> SubscribedContent(
                            viewModel = subscribedVm,
                            listState = subscribedList,
                            contentPadding = contentPadding,
                            onOpenAnime = onOpenAnime,
                        )

                        MainTab.TIMELINE -> TimelineContent(
                            viewModel = timelineVm,
                            listState = timelineList,
                            contentPadding = contentPadding,
                            onOpenAnime = onOpenAnime,
                            onLogin = onOpenAuth,
                            onOpenProfile = onOpenProfile,
                            onOpenClan = onOpenClan,
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            }

            // ---------- Penutup area status bar (konten yang digulir tidak tembus ke sana) ----------
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(KairoColors.BgTop),
            )

            // ---------- Tombol roda gigi melayang (hanya di Home) ----------
            if (tab == MainTab.HOME) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = BottomBarHeight + navInset + 16.dp)
                        .size(58.dp)
                        .shadow(elevation = 10.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .kairoClickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KairoIcons.Settings,
                        contentDescription = "Pengaturan",
                        tint = Color(0xFF111214),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            // ---------- Tombol melayang Timeline: Clan dan Chat Global ----------
            if (tab == MainTab.TIMELINE) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = BottomBarHeight + navInset + 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RoundFab(
                        icon = KairoIcons.People,
                        contentDescription = "Clan",
                        onClick = onOpenClan,
                    )
                    RoundFab(
                        icon = KairoIcons.Chat,
                        contentDescription = "Chat Global",
                        onClick = onOpenChat,
                    )
                }
            }

            // ---------- Bottom bar kaca ----------
            GlassBottomBar(
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.align(Alignment.BottomCenter),
                avatarName = if (timelineState.loggedIn) timelineState.me?.username ?: "?" else null,
                avatarUrl = timelineState.me?.avatarUrl,
            )
        }
    }
}

private const val DEFAULT_DISPLAY_NAME = "Pengguna KairoPlay"
