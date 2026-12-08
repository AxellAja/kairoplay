package com.kairoplay.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kairoplay.app.KairoPlayApp
import com.kairoplay.app.ui.detail.DetailViewModel
import com.kairoplay.app.ui.main.CatalogViewModel
import com.kairoplay.app.ui.main.HistoryViewModel
import com.kairoplay.app.ui.main.WatchlistViewModel
import com.kairoplay.app.ui.player.PlayerViewModel

/** Satu factory untuk semua ViewModel; dependensi diambil dari AppContainer milik Application. */
object AppViewModelProvider {

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val container = kairoApp().container
            CatalogViewModel(container.animeRepository, container.libraryRepository)
        }
        initializer {
            WatchlistViewModel(kairoApp().container.libraryRepository)
        }
        initializer {
            HistoryViewModel(kairoApp().container.libraryRepository)
        }
        initializer {
            val container = kairoApp().container
            DetailViewModel(
                handle = createSavedStateHandle(),
                animeRepository = container.animeRepository,
                library = container.libraryRepository,
                settings = container.settings,
                streamProvider = container.streamProvider,
            )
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
