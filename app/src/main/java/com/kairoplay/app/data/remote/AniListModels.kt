package com.kairoplay.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** Badan permintaan GraphQL AniList. */
@Serializable
data class GraphQlRequest(
    val query: String,
    val variables: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class GraphQlError(val message: String? = null)

/** Respons mentah GraphQL; [data] didekode per jenis query oleh AniListSource. */
@Serializable
data class GraphQlResponse(
    val data: JsonObject? = null,
    val errors: List<GraphQlError>? = null,
)

/** Pembungkus hasil `Page { ... }`. */
@Serializable
data class AniPageEnvelope(
    @SerialName("Page") val page: AniPage? = null,
)

/** Pembungkus hasil `Media(...) { ... }`. */
@Serializable
data class AniMediaEnvelope(
    @SerialName("Media") val media: AniMedia? = null,
)

@Serializable
data class AniPage(
    val pageInfo: AniPageInfo? = null,
    val media: List<AniMedia>? = null,
    val airingSchedules: List<AniSchedule>? = null,
)

@Serializable
data class AniPageInfo(val hasNextPage: Boolean? = null)

@Serializable
data class AniSchedule(
    val episode: Int? = null,
    val airingAt: Long? = null,
    val media: AniMedia? = null,
)

@Serializable
data class AniMedia(
    val idMal: Int? = null,
    val title: AniTitle? = null,
    val coverImage: AniCover? = null,
    val format: String? = null,
    val episodes: Int? = null,
    val status: String? = null,
    val averageScore: Int? = null,
    val genres: List<String>? = null,
    val isAdult: Boolean? = null,
    val description: String? = null,
    val season: String? = null,
    val seasonYear: Int? = null,
    val startDate: AniDate? = null,
    val duration: Int? = null,
    val studios: AniStudios? = null,
    val nextAiringEpisode: AniNextEpisode? = null,
    val trailer: AniTrailer? = null,
    val externalLinks: List<AniExternalLink>? = null,
    val bannerImage: String? = null,
    val popularity: Int? = null,
    val characters: AniCharacterConnection? = null,
)

@Serializable
data class AniExternalLink(
    val site: String? = null,
    val url: String? = null,
    val type: String? = null,
)

@Serializable
data class AniTrailer(
    val id: String? = null,
    val site: String? = null,
)

@Serializable
data class AniTitle(
    val romaji: String? = null,
    val english: String? = null,
)

@Serializable
data class AniCover(
    val large: String? = null,
    val extraLarge: String? = null,
)

@Serializable
data class AniDate(val year: Int? = null, val month: Int? = null, val day: Int? = null)

@Serializable
data class AniStudios(val nodes: List<AniStudio>? = null)

@Serializable
data class AniStudio(val name: String? = null)

@Serializable
data class AniNextEpisode(
    val episode: Int? = null,
    val airingAt: Long? = null,
)

/** Daftar karakter (untuk baris "Karakter & Pengisi Suara" di halaman detail). */
@Serializable
data class AniCharacterConnection(val edges: List<AniCharacterEdge>? = null)

@Serializable
data class AniCharacterEdge(
    val role: String? = null,
    val node: AniCharacterNode? = null,
    val voiceActors: List<AniCharacterNode>? = null,
)

/** Dipakai untuk karakter maupun pengisi suara (keduanya cuma butuh nama + satu gambar). */
@Serializable
data class AniCharacterNode(
    val name: AniPersonName? = null,
    val image: AniCover? = null,
)

@Serializable
data class AniPersonName(val full: String? = null)
