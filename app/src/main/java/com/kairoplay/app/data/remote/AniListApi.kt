package com.kairoplay.app.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

/**
 * AniList GraphQL (https://graphql.anilist.co). Satu endpoint POST untuk semua query.
 * Dipakai sebagai sumber data utama: cepat, dan satu permintaan bisa membawa banyak data.
 */
interface AniListApi {

    @POST("/")
    suspend fun query(@Body body: GraphQlRequest): GraphQlResponse

    companion object {
        const val BASE_URL = "https://graphql.anilist.co/"
    }
}

/** Kumpulan query GraphQL. Tanda § diganti menjadi $ (menghindari template string Kotlin). */
internal object AniListQueries {

    private fun gql(text: String): String = text.replace('§', '$').trimIndent()

    private const val MEDIA_FIELDS = """
        fragment M on Media {
          idMal
          title { romaji english }
          coverImage { large }
          format
          episodes
          status
          averageScore
          genres
          isAdult
          bannerImage
          popularity
          nextAiringEpisode { episode airingAt }
        }
    """

    /** Daftar anime berpaginasi dengan filter opsional. */
    val MEDIA_PAGE: String = gql(
        """
        query (§page: Int, §perPage: Int, §sort: [MediaSort], §status: MediaStatus, §format: MediaFormat,
               §genre: String, §tag: String, §search: String, §popMin: Int, §seasonYear: Int,
               §country: CountryCode) {
          Page(page: §page, perPage: §perPage) {
            pageInfo { hasNextPage }
            media(type: ANIME, isAdult: false, sort: §sort, status: §status, format: §format,
                  genre: §genre, tag: §tag, search: §search, popularity_greater: §popMin,
                  seasonYear: §seasonYear, countryOfOrigin: §country) {
              ...M
              startDate { year month day }
            }
          }
        }
        """ + MEDIA_FIELDS,
    )

    /** Episode yang baru tayang dalam rentang waktu (untuk "New Update Anime"), terbaru dulu. */
    val RECENT_EPISODES: String = gql(
        """
        query (§page: Int, §perPage: Int, §from: Int, §to: Int) {
          Page(page: §page, perPage: §perPage) {
            pageInfo { hasNextPage }
            airingSchedules(airingAt_greater: §from, airingAt_lesser: §to, sort: TIME_DESC) {
              episode
              airingAt
              media { ...M }
            }
          }
        }
        """ + MEDIA_FIELDS,
    )

    /** Jadwal tayang dalam rentang waktu (untuk satu hari), urut jam tayang. */
    val SCHEDULE: String = gql(
        """
        query (§page: Int, §perPage: Int, §from: Int, §to: Int) {
          Page(page: §page, perPage: §perPage) {
            pageInfo { hasNextPage }
            airingSchedules(airingAt_greater: §from, airingAt_lesser: §to, sort: TIME) {
              episode
              airingAt
              media { ...M }
            }
          }
        }
        """ + MEDIA_FIELDS,
    )

    /** Detail satu anime berdasarkan id MyAnimeList. */
    val DETAIL: String = gql(
        """
        query (§idMal: Int) {
          Media(idMal: §idMal, type: ANIME) {
            ...M
            description(asHtml: false)
            trailer { id site }
            externalLinks { site url type }
            season
            seasonYear
            startDate { year }
            duration
            studios(isMain: true) { nodes { name } }
            characters(sort: ROLE, perPage: 8) {
              edges {
                role
                node { name { full } image { large } }
                voiceActors(language: JAPANESE) { name { full } image { large } }
              }
            }
          }
        }
        """ + MEDIA_FIELDS,
    )

    /** Banyak anime sekaligus berdasarkan id MyAnimeList. */
    val BY_IDS: String = gql(
        """
        query (§ids: [Int], §perPage: Int) {
          Page(page: 1, perPage: §perPage) {
            media(idMal_in: §ids, type: ANIME) {
              ...M
            }
          }
        }
        """ + MEDIA_FIELDS,
    )

    /** Hanya data penghitung episode (ringan; dipakai detail dan worker notifikasi). */
    val EPISODE_INFO: String = gql(
        """
        query (§idMal: Int) {
          Media(idMal: §idMal, type: ANIME) {
            status
            episodes
            nextAiringEpisode { episode airingAt }
          }
        }
        """,
    )
}
