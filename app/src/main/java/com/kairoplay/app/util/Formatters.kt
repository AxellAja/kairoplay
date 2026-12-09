package com.kairoplay.app.util

import com.kairoplay.app.data.remote.ApiException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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

private val DAY_FULL = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
private val DAY_SHORT = arrayOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
private val MONTH_SHORT = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

/** Indeks hari dengan Minggu = 0 ... Sabtu = 6 (java.time: Senin = 1 ... Minggu = 7). */
private fun LocalDate.sundayIndex(): Int = dayOfWeek.value % 7

fun LocalDate.dayNameFull(): String = DAY_FULL[sundayIndex()]

fun LocalDate.dayNameShort(): String = DAY_SHORT[sundayIndex()]

/** "8 Des" */
fun LocalDate.dayMonthLabel(): String = "$dayOfMonth ${MONTH_SHORT[monthValue - 1]}"

/** "14 NOV 2026" (judul kelompok tanggal di Riwayat). */
fun LocalDate.groupLabel(): String = "$dayOfMonth ${MONTH_SHORT[monthValue - 1].uppercase()} $year"

/** "30 Nov" */
fun epochMsToDayMonth(ms: Long): String = epochMsToDate(ms).dayMonthLabel()

fun epochMsToDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

/** "08:21" dari detik epoch. */
fun clockLabel(epochSeconds: Long): String {
    val time = Instant.ofEpochSecond(epochSeconds).atZone(ZoneId.systemDefault()).toLocalTime()
    return String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
}

/** "10:48" dari milidetik epoch. */
fun clockLabelMs(epochMs: Long): String = clockLabel(epochMs / 1000L)

/** Hitung mundur singkat: "42m", "1j 54m", "3 hari". */
fun countdownLabel(seconds: Long): String {
    val minutes = (seconds / 60L).coerceAtLeast(0L)
    return when {
        minutes < 60L -> "${minutes}m"
        minutes < 60L * 24L -> "${minutes / 60L}j ${minutes % 60L}m"
        else -> "${minutes / (60L * 24L)} hari"
    }
}

/** 221076 -> "221.076" (pemisah ribuan gaya Indonesia). */
fun formatThousands(value: Number): String = String.format(Locale.US, "%,d", value.toLong()).replace(',', '.')

/** 12_800 -> "12.8K", 4_300_000 -> "4.3M". */
fun formatCompact(value: Int): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
    else -> value.toString()
}
