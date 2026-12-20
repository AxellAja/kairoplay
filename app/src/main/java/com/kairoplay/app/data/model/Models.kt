package com.kairoplay.app.data.model

import java.util.Locale

/** Tautan ke platform streaming resmi (mis. Crunchyroll, Netflix, Bilibili). */
data class WatchLink(val site: String, val url: String)

/** Satu karakter + pengisi suaranya (opsional) untuk baris "Karakter & Pengisi Suara" di halaman detail. */
data class CastMember(
    val characterName: String,
    val characterImageUrl: String?,
    val voiceActorName: String?,
    val voiceActorImageUrl: String?,
)

/** Model domain anime yang dipakai seluruh UI (dipetakan dari Jikan atau dari database lokal). */
data class Anime(
    val malId: Int,
    val title: String,
    val imageUrl: String? = null,
    val type: String? = null,
    val episodes: Int? = null,
    val status: String? = null,
    val score: Double? = null,
    val synopsis: String? = null,
    val year: Int? = null,
    val season: String? = null,
    val duration: String? = null,
    val rating: String? = null,
    val genres: List<String> = emptyList(),
    val studios: List<String> = emptyList(),
    /** Episode terbaru yang sudah tayang (dari jadwal tayang); null jika tidak diketahui. */
    val latestEpisode: Int? = null,
    /** True jika episode terbarunya baru tayang (≤ 2 hari) — memunculkan lencana "New". */
    val isNew: Boolean = false,
    /** Waktu tayang episode (detik epoch) dari jadwal tayang; null jika tidak diketahui. */
    val airingAt: Long? = null,
    /** Tautan trailer resmi (YouTube/Dailymotion) bila tersedia. */
    val trailerUrl: String? = null,
    /** Gambar banner lebar (untuk carousel Beranda). */
    val bannerUrl: String? = null,
    /** Jumlah pengguna yang memasukkan anime ini ke daftar mereka di AniList (ukuran popularitas). */
    val popularity: Int? = null,
    /** Tautan resmi untuk menonton di platform berlisensi (data AniList); kosong jika tidak ada. */
    val watchLinks: List<WatchLink> = emptyList(),
    /** Tanggal rencana tayang perdana (untuk anime "Segera Tayang"); null jika tidak diketahui. */
    val premiereYear: Int? = null,
    val premiereMonth: Int? = null,
    val premiereDay: Int? = null,
    /** Karakter utama + pengisi suara (dari AniList); kosong jika tidak tersedia. */
    val cast: List<CastMember> = emptyList(),
) {
    /** Hari tersisa sampai tayang perdana (null jika tanggal belum lengkap atau sudah lewat). */
    val daysUntilPremiere: Long?
        get() {
            val y = premiereYear ?: return null
            val m = premiereMonth ?: return null
            val d = premiereDay ?: return null
            return try {
                val target = java.time.LocalDate.of(y, m, d)
                val diff = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), target)
                diff.takeIf { it >= 0 }
            } catch (e: Exception) {
                null
            }
        }

    val isAiring: Boolean
        get() = status?.contains("Currently", ignoreCase = true) == true

    val isMovie: Boolean
        get() = type.equals("Movie", ignoreCase = true)

    val statusLabel: String
        get() = when {
            isAiring -> "Sedang tayang"
            status?.contains("Finished", ignoreCase = true) == true -> "Tamat"
            status?.contains("Not yet", ignoreCase = true) == true -> "Segera tayang"
            status?.contains("Cancelled", ignoreCase = true) == true -> "Dibatalkan"
            status?.contains("Hiatus", ignoreCase = true) == true -> "Hiatus"
            else -> "Status tidak diketahui"
        }

    /** Status sangat singkat untuk kartu; null jika tidak diketahui. */
    val statusShort: String?
        get() = when {
            isAiring -> "Tayang"
            status?.contains("Finished", ignoreCase = true) == true -> "Tamat"
            status?.contains("Not yet", ignoreCase = true) == true -> "Segera"
            else -> null
        }

    /** Label singkat untuk kartu: "TV • 12 eps". */
    val episodeLabel: String
        get() = when {
            isMovie -> "Movie"
            episodes != null -> "${type ?: "TV"} • $episodes eps"
            else -> "${type ?: "TV"} • ? eps"
        }

    /** Teks lencana episode pada kartu: "Eps 10" (episode terbaru, atau total episode jika tamat). */
    val episodeBadge: String?
        get() = when {
            isMovie -> null
            latestEpisode != null && latestEpisode > 0 -> "Eps $latestEpisode"
            episodes != null && episodes > 0 -> "Eps $episodes"
            else -> null
        }

    val scoreLabel: String?
        get() = score?.let { String.format(Locale.US, "%.1f", it) }
}

/** Hasil satu halaman dari API berpaginasi. */
data class PagedResult<T>(
    val items: List<T>,
    val hasNext: Boolean,
)

/** Satu baris riwayat tontonan (episode terakhir per judul). */
data class HistoryItem(
    val anime: Anime,
    val lastEpisode: Int,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** Satu baris log episode (mode "Multi" di Riwayat): satu episode = satu baris. */
data class EpisodeLogItem(
    val malId: Int,
    val title: String,
    val imageUrl: String?,
    val episode: Int,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val updatedAt: Long,
) {
    val progress: Float
        get() = when {
            completed -> 1f
            durationMs > 0L -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
            else -> 0f
        }
}

/** Progres satu episode (dipakai untuk menandai episode yang sudah dibuka/selesai). */
data class EpisodeProgress(
    val episode: Int,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
)

/** Anime yang di-subscribe untuk notifikasi episode baru. */
data class Subscription(
    val malId: Int,
    val title: String,
    val imageUrl: String?,
    val knownEpisodes: Int,
    val subscribedAt: Long,
)

/**
 * Statistik profil yang dihitung lokal dari riwayat tontonan.
 * XP = 1 per menit ditonton + 20 per episode selesai. Kebutuhan XP kumulatif level L = 50 * L * (L - 1).
 */
data class ProfileStats(
    val completedEpisodes: Int,
    val watchedTitles: Int,
    val watchedMs: Long,
    val watchlistCount: Int,
    val subscriptionCount: Int,
    /** Premium: bonus EXP +50%. */
    val premiumBonus: Boolean = false,
) {
    val watchedMinutes: Long
        get() = watchedMs / 60_000L

    val watchedHoursLabel: String
        get() = String.format(Locale.US, "%.1f", watchedMs / 3_600_000.0)

    val xp: Long
        get() {
            val base = watchedMinutes + completedEpisodes * XP_PER_EPISODE
            return if (premiumBonus) base + base / 2 else base
        }

    val level: Int
        get() {
            var current = 1
            while (xpAtLevel(current + 1) <= xp) current++
            return current
        }

    /** XP yang sudah terkumpul di dalam level saat ini. */
    val xpIntoLevel: Long
        get() = xp - xpAtLevel(level)

    /** Total XP yang dibutuhkan untuk menaikkan level saat ini ke level berikutnya. */
    val xpForNextLevel: Long
        get() = xpAtLevel(level + 1) - xpAtLevel(level)

    val levelProgress: Float
        get() = (xpIntoLevel.toFloat() / xpForNextLevel.toFloat()).coerceIn(0f, 1f)

    val rank: String
        get() = when {
            level < 3 -> "Pemula"
            level < 6 -> "Penonton"
            level < 10 -> "Otaku"
            level < 15 -> "Senpai"
            else -> "Legenda"
        }

    private companion object {
        const val XP_PER_EPISODE = 20L

        fun xpAtLevel(level: Int): Long = 50L * level * (level - 1)
    }
}
