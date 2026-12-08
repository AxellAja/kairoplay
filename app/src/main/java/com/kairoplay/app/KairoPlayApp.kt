package com.kairoplay.app

import android.app.Application
import com.kairoplay.app.di.AppContainer
import com.kairoplay.app.notify.EpisodeCheckScheduler
import com.kairoplay.app.notify.EpisodeNotifier

class KairoPlayApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        EpisodeNotifier.ensureChannel(this)
        EpisodeCheckScheduler.schedulePeriodic(this)
    }
}
