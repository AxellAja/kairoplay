package com.kairoplay.app.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kairoplay.app.KairoPlayApp
import kotlinx.coroutines.delay

/**
 * Memeriksa episode baru untuk semua anime yang di-subscribe lalu mengirim notifikasi.
 * Pengecekan pertama sebuah subscribe hanya mencatat acuan (tanpa notifikasi) agar episode lama tidak dianggap baru.
 */
class NewEpisodeWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as KairoPlayApp).container
        val subscriptions = container.subscriptionRepository.getAll()
        if (subscriptions.isEmpty()) return Result.success()

        var anyFailure = false
        subscriptions.forEachIndexed { index, subscription ->
            // Jikan membatasi ±3 request/detik; beri jeda antar judul.
            if (index > 0) delay(PAUSE_BETWEEN_TITLES_MS)

            val outcome = container.animeRepository.airedEpisodeCount(subscription.malId)
            val highest = outcome.getOrNull()
            if (highest == null) {
                anyFailure = true
                return@forEachIndexed
            }

            when {
                highest <= 0 -> Unit
                subscription.knownEpisodes < 0 ->
                    container.subscriptionRepository.updateKnown(subscription.malId, highest, notified = false)

                highest > subscription.knownEpisodes -> {
                    EpisodeNotifier.notifyNewEpisode(applicationContext, subscription, highest)
                    container.subscriptionRepository.updateKnown(subscription.malId, highest, notified = true)
                }
            }
        }
        return if (anyFailure) Result.retry() else Result.success()
    }

    private companion object {
        const val PAUSE_BETWEEN_TITLES_MS = 1_000L
    }
}
