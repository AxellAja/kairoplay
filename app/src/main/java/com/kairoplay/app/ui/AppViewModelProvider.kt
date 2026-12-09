package com.kairoplay.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kairoplay.app.KairoPlayApp
import com.kairoplay.app.ui.detail.DetailViewModel
import com.kairoplay.app.ui.history.HistoryViewModel
import com.kairoplay.app.ui.home.HomeViewModel
import com.kairoplay.app.ui.list.ListViewModel
import com.kairoplay.app.ui.main.CatalogViewModel
import com.kairoplay.app.ui.player.PlayerViewModel
import com.kairoplay.app.ui.profile.ProfileViewModel
import com.kairoplay.app.ui.schedule.ScheduleViewModel
import com.kairoplay.app.ui.settings.SettingsViewModel
import com.kairoplay.app.ui.subscribed.SubscribedViewModel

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
            SubscribedViewModel(
                animeRepository = container.animeRepository,
                library = container.libraryRepository,
                subscriptions = container.subscriptionRepository,
            )
        }
        initializer {
            SettingsViewModel(kairoApp().container.settings)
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
            val container = kairoApp().container
            PlayerViewModel(
                handle = createSavedStateHandle(),
                streamProvider = container.streamProvider,
                library = container.libraryRepository,
                settings = container.settings,
            )
        }
    }
}

private fun CreationExtras.kairoApp(): KairoPlayApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KairoPlayApp
