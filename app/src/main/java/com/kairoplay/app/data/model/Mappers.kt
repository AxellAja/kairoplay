package com.kairoplay.app.data.model

import com.kairoplay.app.data.local.AnimeHistoryEntity
import com.kairoplay.app.data.local.EpisodeProgressEntity
import com.kairoplay.app.data.local.SubscriptionEntity
import com.kairoplay.app.data.local.WatchlistEntity
import com.kairoplay.app.data.remote.AnimeDto
import com.kairoplay.app.data.remote.JikanListResponse

fun AnimeDto.toDomain(): Anime = Anime(
    malId = malId,
    title = titleEnglish?.takeIf { it.isNotBlank() } ?: title,
    imageUrl = images?.webp?.largeImageUrl
        ?: images?.jpg?.largeImageUrl
        ?: images?.webp?.imageUrl
        ?: images?.jpg?.imageUrl,
    type = type,
    episodes = episodes,
    status = status,
    score = score,
    synopsis = synopsis?.trim(),
    year = year,
    season = season,
    duration = duration,
    rating = rating,
    genres = genres.map { it.name }.filter { it.isNotBlank() },
    studios = studios.map { it.name }.filter { it.isNotBlank() },
)

fun JikanListResponse<AnimeDto>.toPaged(): PagedResult<Anime> = PagedResult(
    items = data.map { it.toDomain() },
    hasNext = pagination?.hasNextPage ?: false,
)

fun Anime.toWatchlistEntity(now: Long): WatchlistEntity = WatchlistEntity(
    malId = malId,
    title = title,
    imageUrl = imageUrl,
    type = type,
    episodes = episodes,
    status = status,
    score = score,
    addedAt = now,
)

fun WatchlistEntity.toAnime(): Anime = Anime(
    malId = malId,
    title = title,
    imageUrl = imageUrl,
    type = type,
    episodes = episodes,
    status = status,
    score = score,
)

fun AnimeHistoryEntity.toHistoryItem(): HistoryItem = HistoryItem(
    anime = Anime(
        malId = malId,
        title = title,
        imageUrl = imageUrl,
        type = type,
        episodes = episodes,
        status = status,
        score = score,
    ),
    lastEpisode = lastEpisode,
    positionMs = positionMs,
    durationMs = durationMs,
    updatedAt = updatedAt,
)

fun EpisodeProgressEntity.toDomain(): EpisodeProgress = EpisodeProgress(
    episode = episode,
    positionMs = positionMs,
    durationMs = durationMs,
    completed = completed,
)

fun SubscriptionEntity.toDomain(): Subscription = Subscription(
    malId = malId,
    title = title,
    imageUrl = imageUrl,
    knownEpisodes = knownEpisodes,
    subscribedAt = subscribedAt,
)
