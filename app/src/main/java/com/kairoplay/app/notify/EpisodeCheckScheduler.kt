package com.kairoplay.app.notify

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Menjadwalkan pengecekan episode baru (WorkManager, tetap jalan setelah aplikasi ditutup). */
object EpisodeCheckScheduler {

    private const val PERIODIC_NAME = "kairoplay_new_episode_periodic"
    private const val NOW_NAME = "kairoplay_new_episode_now"

    private val constraints: Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Pengecekan berkala tiap 3 jam. Aman dipanggil berulang (jadwal yang sudah ada dipertahankan). */
    fun schedulePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<NewEpisodeWorker>(3, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Satu kali pengecekan segera (dipakai setelah subscribe agar acuan episode langsung tercatat). */
    fun checkNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<NewEpisodeWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(NOW_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
