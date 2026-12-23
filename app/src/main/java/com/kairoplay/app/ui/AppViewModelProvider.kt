package com.kairoplay.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kairoplay.app.KairoPlayApp
import com.kairoplay.app.ui.auth.AuthViewModel
import com.kairoplay.app.ui.chat.ChatViewModel
import com.kairoplay.app.ui.clan.ClanDetailViewModel
import com.kairoplay.app.ui.clan.ClanHubViewModel
import com.kairoplay.app.ui.comments.CommentsViewModel
import com.kairoplay.app.ui.detail.DetailViewModel
import com.kairoplay.app.ui.explore.ExploreViewModel
import com.kairoplay.app.ui.history.HistoryViewModel
import com.kairoplay.app.ui.home.HomeViewModel
import com.kairoplay.app.ui.leaderboard.LeaderboardViewModel
import com.kairoplay.app.ui.list.ListViewModel
import com.kairoplay.app.ui.main.CatalogViewModel
import com.kairoplay.app.ui.minigame.ChessViewModel
import com.kairoplay.app.ui.minigame.LudoViewModel
import com.kairoplay.app.ui.minigame.MinigameViewModel
import com.kairoplay.app.ui.minigame.PokerViewModel
import com.kairoplay.app.ui.minigame.SusunBalokViewModel
import com.kairoplay.app.ui.minigame.TebakAnimeViewModel
import com.kairoplay.app.ui.player.PlayerViewModel
import com.kairoplay.app.ui.premium.PremiumViewModel
import com.kairoplay.app.ui.premium.SocialInfoViewModel
import com.kairoplay.app.ui.profile.AccountViewModel
import com.kairoplay.app.ui.profile.ProfileViewModel
import com.kairoplay.app.ui.profile.PublicProfileViewModel
import com.kairoplay.app.ui.schedule.ScheduleViewModel
import com.kairoplay.app.ui.settings.SettingsViewModel
import com.kairoplay.app.ui.shop.BannerGachaViewModel
import com.kairoplay.app.ui.shop.StyleShopViewModel
import com.kairoplay.app.ui.subscribed.SubscribedViewModel
import com.kairoplay.app.ui.timeline.TimelineViewModel
import com.kairoplay.app.ui.wallet.WalletViewModel

/** Satu factory untuk semua ViewModel; dependensi diambil dari AppContainer milik Application. */
object AppViewModelProvider {

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val container = kairoApp().container
            CatalogViewModel(container.animeRepository, container.libraryRepository)
        }
        initializer {
            val container = kairoApp().container
            HomeViewModel(container.animeRepository, container.libraryRepository, container.profileRepository)
        }
        initializer {
            val container = kairoApp().container
            ListViewModel(
                handle = createSavedStateHandle(),
                repository = container.animeRepository,
                library = container.libraryRepository,
            )
        }
        initializer {
            HistoryViewModel(kairoApp().container.libraryRepository)
        }
        initializer {
            val container = kairoApp().container
            ExploreViewModel(
                repository = container.animeRepository,
                social = container.socialRepository,
                library = container.libraryRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            SubscribedViewModel(
                animeRepository = container.animeRepository,
                library = container.libraryRepository,
                subscriptions = container.subscriptionRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            SettingsViewModel(container.settings, container.blockedUsers)
        }
        initializer {
            val container = kairoApp().container
            DetailViewModel(
                handle = createSavedStateHandle(),
                animeRepository = container.animeRepository,
                library = container.libraryRepository,
                settings = container.settings,
                streamProvider = container.streamProvider,
                subscriptions = container.subscriptionRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            ProfileViewModel(
                profile = container.profileRepository,
                library = container.libraryRepository,
                subscriptionRepository = container.subscriptionRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            ScheduleViewModel(container.animeRepository, container.libraryRepository, container.subscriptionRepository)
        }
        initializer {
            AuthViewModel(kairoApp().container.authRepository)
        }
        initializer {
            val container = kairoApp().container
            CommentsViewModel(
                handle = createSavedStateHandle(),
                auth = container.authRepository,
                social = container.socialRepository,
                wallet = container.walletRepository,
                premium = container.premiumRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            TimelineViewModel(
                auth = container.authRepository,
                social = container.socialRepository,
                profileRepository = container.profileRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            ChatViewModel(
                handle = createSavedStateHandle(),
                auth = container.authRepository,
                social = container.socialRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            ClanHubViewModel(auth = container.authRepository, social = container.socialRepository)
        }
        initializer {
            val container = kairoApp().container
            ClanDetailViewModel(
                handle = createSavedStateHandle(),
                auth = container.authRepository,
                social = container.socialRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            AccountViewModel(
                auth = container.authRepository,
                social = container.socialRepository,
                wallet = container.walletRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            PublicProfileViewModel(
                auth = container.authRepository,
                social = container.socialRepository,
                library = container.libraryRepository,
                profile = container.profileRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            SocialInfoViewModel(auth = container.authRepository, social = container.socialRepository)
        }
        initializer {
            val container = kairoApp().container
            LeaderboardViewModel(social = container.socialRepository)
        }
        initializer {
            val container = kairoApp().container
            StyleShopViewModel(auth = container.authRepository, social = container.socialRepository)
        }
        initializer {
            val container = kairoApp().container
            BannerGachaViewModel(
                auth = container.authRepository,
                social = container.socialRepository,
                wallet = container.walletRepository,
            )
        }
        initializer {
            val container = kairoApp().container
            PremiumViewModel(container.playBilling, container.premiumRepository)
        }
        initializer {
            val container = kairoApp().container
            WalletViewModel(container.walletRepository, container.premiumRepository, container.rewardedAds)
        }
        initializer {
            val container = kairoApp().container
            MinigameViewModel(container.walletRepository)
        }
        initializer {
            val container = kairoApp().container
            SusunBalokViewModel(container.minigameStats, container.walletRepository)
        }
        initializer {
            val container = kairoApp().container
            TebakAnimeViewModel(container.animeRepository, container.minigameStats, container.walletRepository)
        }
        initializer {
            val container = kairoApp().container
            LudoViewModel(container.minigameStats, container.walletRepository)
        }
        initializer {
            val container = kairoApp().container
            PokerViewModel(container.walletRepository)
        }
        initializer {
            val container = kairoApp().container
            ChessViewModel(container.minigameStats, container.walletRepository)
        }

        initializer {
            val container = kairoApp().container
            PlayerViewModel(
                handle = createSavedStateHandle(),
                streamProvider = container.streamProvider,
                library = container.libraryRepository,
                settings = container.settings,
                wallet = container.walletRepository,
                premium = container.premiumRepository,
                ads = container.rewardedAds,
            )
        }
    }
}

private fun CreationExtras.kairoApp(): KairoPlayApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KairoPlayApp
