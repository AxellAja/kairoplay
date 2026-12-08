package com.kairoplay.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Pembungkus respons daftar Jikan v4: { "data": [...], "pagination": {...} } */
@Serializable
data class JikanListResponse<T>(
    val data: List<T> = emptyList(),
    val pagination: PaginationDto? = null,
)

/** Pembungkus respons item tunggal Jikan v4: { "data": {...} } */
@Serializable
data class JikanItemResponse<T>(
    val data: T,
)

@Serializable
data class PaginationDto(
    @SerialName("last_visible_page") val lastVisiblePage: Int = 1,
    @SerialName("has_next_page") val hasNextPage: Boolean = false,
    @SerialName("current_page") val currentPage: Int = 1,
)

@Serializable
data class AnimeDto(
    @SerialName("mal_id") val malId: Int,
    val title: String = "",
    @SerialName("title_english") val titleEnglish: String? = null,
    val images: ImagesDto? = null,
    val type: String? = null,
    val episodes: Int? = null,
    val status: String? = null,
    val score: Double? = null,
    val synopsis: String? = null,
    val year: Int? = null,
    val season: String? = null,
    val duration: String? = null,
    val rating: String? = null,
    val genres: List<NamedDto> = emptyList(),
    val studios: List<NamedDto> = emptyList(),
)

@Serializable
data class ImagesDto(
    val jpg: ImageUrlsDto? = null,
    val webp: ImageUrlsDto? = null,
)

@Serializable
data class ImageUrlsDto(
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("large_image_url") val largeImageUrl: String? = null,
)

@Serializable
data class NamedDto(
    @SerialName("mal_id") val malId: Int = 0,
    val name: String = "",
)

/** Item dari /anime/{id}/episodes — "mal_id" di sini adalah nomor episode. */
@Serializable
data class EpisodeDto(
    @SerialName("mal_id") val number: Int,
    val title: String? = null,
    val aired: String? = null,
)
