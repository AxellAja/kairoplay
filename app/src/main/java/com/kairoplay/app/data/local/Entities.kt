package com.kairoplay.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Anime favorit pengguna. */
@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val malId: Int,
    val title: String,
    val imageUrl: String?,
    val type: String?,
    val episodes: Int?,
    val status: String?,
    val score: Double?,
    val addedAt: Long,
)

/** Satu baris per judul: episode terakhir yang ditonton + posisi terakhir. */
@Entity(tableName = "anime_history")
data class AnimeHistoryEntity(
    @PrimaryKey val malId: Int,
    val title: String,
    val imageUrl: String?,
    val type: String?,
    val episodes: Int?,
    val status: String?,
    val score: Double?,
    val lastEpisode: Int,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)

/** Progres per episode: episode yang pernah dibuka & apakah sudah selesai. */
@Entity(tableName = "episode_progress", primaryKeys = ["malId", "episode"])
data class EpisodeProgressEntity(
    val malId: Int,
    val episode: Int,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val updatedAt: Long,
)
