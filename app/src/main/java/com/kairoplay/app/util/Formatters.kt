package com.kairoplay.app.util

import com.kairoplay.app.data.remote.ApiException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale

/** Mengubah error teknis menjadi pesan Bahasa Indonesia yang ramah pengguna. */
fun Throwable.toUserMessage(): String = when (this) {
    is HttpException -> when (code()) {
        429 -> "Terlalu banyak permintaan. Tunggu beberapa detik lalu coba lagi."
        404 -> "Data tidak ditemukan."
        in 500..599 -> "Server data sedang bermasalah (HTTP ${code()}). Coba lagi nanti."
        else -> "Permintaan gagal (HTTP ${code()})."
    }
    is UnknownHostException, is ConnectException -> "Tidak ada koneksi internet atau server data diblokir jaringan Anda."
    is SocketTimeoutException -> "Server data tidak merespons. Coba lagi, atau ganti jaringan (Wi-Fi / data seluler)."
    is IOException -> "Gangguan jaringan. Periksa koneksi Anda."
    is SerializationException, is ApiException -> "Data dari server tidak bisa dibaca. Coba lagi nanti."
    else -> message ?: "Terjadi kesalahan yang tidak terduga."
}

/** 83_000 ms -> "01:23", 3_700_000 ms -> "1:01:40". */
fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/** Waktu relatif singkat untuk riwayat: "Baru saja", "5 mnt lalu", "3 jam lalu", "2 hari lalu". */
fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diffMinutes = ((nowMs - timestampMs) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMinutes < 1L -> "Baru saja"
        diffMinutes < 60L -> "$diffMinutes mnt lalu"
        diffMinutes < 60L * 24L -> "${diffMinutes / 60L} jam lalu"
        diffMinutes < 60L * 24L * 30L -> "${diffMinutes / (60L * 24L)} hari lalu"
        else -> "Lebih dari sebulan lalu"
    }
}
