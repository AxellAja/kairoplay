package com.kairoplay.app.data.model

import com.kairoplay.app.data.remote.AniMedia

private val BR_TAG = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
private val ANY_TAG = Regex("<[^>]+>")
private val BLANK_LINES = Regex("\n{3,}")

/**
 * Memetakan media AniList ke [Anime]. Mengembalikan null jika item tidak punya id MyAnimeList
 * (id itu dipakai seluruh aplikasi) atau bertanda dewasa.
 *
 * [latestEpisode]/[isNew] diisi pemanggil bila diketahui dari jadwal tayang; jika tidak,
 * episode terbaru diturunkan dari `nextAiringEpisode - 1`.
 */
fun AniMedia.toDomain(latestEpisode: Int? = null, isNew: Boolean = false, airingAt: Long? = null): Anime? {
    val id = idMal ?: return null
    if (isAdult == true) return null
    val name = title?.romaji?.takeIf { it.isNotBlank() }
        ?: title?.english?.takeIf { it.isNotBlank() }
        ?: return null

    val derivedLatest = nextAiringEpisode?.episode?.minus(1)?.takeIf { it > 0 }
    return Anime(
        malId = id,
        title = name,
        imageUrl = coverImage?.large ?: coverImage?.extraLarge,
        type = mapFormat(format),
        episodes = episodes?.takeIf { it > 0 },
        status = mapStatus(status),
        score = averageScore?.takeIf { it > 0 }?.let { it / 10.0 },
        synopsis = cleanDescription(description),
        year = seasonYear ?: startDate?.year,
        season = season?.lowercase(),
        duration = duration?.takeIf { it > 0 }?.let { "$it min per ep" },
        genres = genres.orEmpty().filter { it.isNotBlank() },
        studios = studios?.nodes.orEmpty().mapNotNull { it.name?.takeIf { n -> n.isNotBlank() } },
        latestEpisode = latestEpisode ?: derivedLatest,
        isNew = isNew,
        airingAt = airingAt,
        trailerUrl = trailerLink(trailer?.site, trailer?.id),
        bannerUrl = bannerImage?.takeIf { it.isNotBlank() },
        popularity = popularity?.takeIf { it > 0 },
        watchLinks = officialWatchLinks(),
        premiereYear = startDate?.year,
        premiereMonth = startDate?.month,
        premiereDay = startDate?.day,
        cast = toCastMembers(),
    )
}

/** Karakter utama (fallback: semua karakter jika tidak ada yang bertanda MAIN) + pengisi suara Jepang pertama. */
private fun AniMedia.toCastMembers(): List<CastMember> {
    val edges = characters?.edges.orEmpty()
    val chosen = edges.filter { it.role == "MAIN" }.ifEmpty { edges }
    return chosen.mapNotNull { edge ->
        val name = edge.node?.name?.full?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val voiceActor = edge.voiceActors?.firstOrNull()
        CastMember(
            characterName = name,
            characterImageUrl = edge.node.image?.large,
            voiceActorName = voiceActor?.name?.full?.takeIf { it.isNotBlank() },
            voiceActorImageUrl = voiceActor?.image?.large,
        )
    }.take(10)
}

/** Tautan streaming resmi dari AniList: hanya tipe STREAMING berskema https, satu per situs, maksimal 6. */
private fun AniMedia.officialWatchLinks(): List<WatchLink> =
    externalLinks.orEmpty()
        .asSequence()
        .filter { it.type.equals("STREAMING", ignoreCase = true) }
        .mapNotNull { link ->
            val site = link.site?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val url = link.url?.trim()?.takeIf { it.startsWith("https://") } ?: return@mapNotNull null
            WatchLink(site, url)
        }
        .distinctBy { it.site.lowercase() }
        .take(6)
        .toList()

/** Jumlah episode tertinggi yang sudah tayang menurut AniList (0 jika belum diketahui). */
fun AniMedia.airedEpisodes(): Int {
    val next = nextAiringEpisode?.episode
    return when {
        next != null -> (next - 1).coerceAtLeast(0)
        status == "NOT_YET_RELEASED" -> 0
        else -> episodes ?: 0
    }
}

private fun trailerLink(site: String?, id: String?): String? {
    if (id.isNullOrBlank()) return null
    return when (site?.lowercase()) {
        "youtube" -> "https://www.youtube.com/watch?v=$id"
        "dailymotion" -> "https://www.dailymotion.com/video/$id"
        else -> null
    }
}

private fun mapFormat(format: String?): String? = when (format) {
    "TV", "TV_SHORT" -> "TV"
    "MOVIE" -> "Movie"
    "SPECIAL" -> "Special"
    "OVA" -> "OVA"
    "ONA" -> "ONA"
    "MUSIC" -> "Music"
    else -> null
}

/** Memakai kosakata status Jikan supaya [Anime.isAiring] dan label status tetap bekerja. */
private fun mapStatus(status: String?): String? = when (status) {
    "RELEASING" -> "Currently Airing"
    "FINISHED" -> "Finished Airing"
    "NOT_YET_RELEASED" -> "Not yet aired"
    "CANCELLED" -> "Cancelled"
    "HIATUS" -> "On Hiatus"
    else -> null
}

/** Deskripsi AniList berisi tag HTML dan entitas; ubah menjadi teks polos. */
private fun cleanDescription(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return raw
        .replace(BR_TAG, "\n")
        .replace(ANY_TAG, "")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .replace(BLANK_LINES, "\n\n")
        .trim()
        .ifBlank { null }
}
