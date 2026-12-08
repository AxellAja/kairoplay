package com.kairoplay.app.data.model

import java.util.Locale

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
) {
    val isAiring: Boolean
        get() = status?.contains("Currently", ignoreCase = true) == true

    val isMovie: Boolean
        get() = type.equals("Movie", ignoreCase = true)

    val statusLabel: String
        get() = when {
            isAiring -> "Sedang tayang"
            status?.contains("Finished", ignoreCase = true) == true -> "Tamat"
            status?.contains("Not yet", ignoreCase = true) == true -> "Segera tayang"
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

/** Progres satu episode (dipakai untuk menandai episode yang sudah dibuka/selesai). */
data class EpisodeProgress(
    val episode: Int,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
)
