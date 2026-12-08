package com.kairoplay.app.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kairoplay.app.MainActivity
import com.kairoplay.app.R
import com.kairoplay.app.data.local.SubscriptionEntity

/** Membuat saluran notifikasi dan mengirim notifikasi "episode baru". Semua lokal, tanpa server. */
object EpisodeNotifier {

    const val CHANNEL_ID = "new_episodes"

    /** Extra Intent: id MAL anime yang harus dibuka saat notifikasi diketuk. */
    const val EXTRA_OPEN_MAL_ID = "open_mal_id"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Episode baru",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Pemberitahuan saat anime yang Anda subscribe punya episode baru."
        }
        manager.createNotificationChannel(channel)
    }

    /** Android 13+ mewajibkan izin POST_NOTIFICATIONS; di bawahnya selalu true. */
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // izin sudah dicek lewat hasPermission()
    fun notifyNewEpisode(context: Context, subscription: SubscriptionEntity, episode: Int) {
        val compat = NotificationManagerCompat.from(context)
        if (!hasPermission(context) || !compat.areNotificationsEnabled()) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_MAL_ID, subscription.malId)
        }
        val pending = PendingIntent.getActivity(
            context,
            subscription.malId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_kairo)
            .setColor(0xFF38BDF8.toInt())
            .setContentTitle(subscription.title)
            .setContentText("Episode $episode sudah tayang. Ketuk untuk menonton.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        compat.notify(subscription.malId, notification)
    }
}
