package com.kairoplay.app.data.repository

import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.GenreSpec
import com.kairoplay.app.data.model.PagedResult
import com.kairoplay.app.data.model.toDomain
import com.kairoplay.app.data.model.toPaged
import com.kairoplay.app.data.remote.AniListSource
import com.kairoplay.app.data.remote.JikanApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId

/**
 * Sumber data katalog. AniList dipakai lebih dulu (cepat, satu permintaan bisa membawa banyak data);
 * jika gagal, otomatis memakai Jikan (MyAnimeList) sebagai cadangan. Semua fungsi mengembalikan
 * [Result] (tidak melempar error jaringan). Id anime selalu id MyAnimeList.
 */
class AnimeRepository(
    private val aniList: AniListSource,
    private val jikan: JikanApi,
) {

    /** Setelah AniList gagal karena jaringan, lewati AniList sebentar supaya tidak menunggu timeout berulang. */
    @Volatile
    private var aniListBlockedUntil = 0L

    // ---------------- Daftar ----------------

    /** Anime yang sedang tayang musim ini. [type]: tv, movie, ova, ona (null = semua). */
    suspend fun seasonNow(page: Int, type: String?): Result<PagedResult<Anime>> = sourced(
        primary = {
            aniList.media(page, PAGE, sort = "POPULARITY_DESC", status = "RELEASING", format = type?.uppercase())
        },
        fallback = { jikan.seasonsNow(page = page, filter = type).toPaged() },
    )

    /** Peringkat anime terpopuler. */
    suspend fun top(page: Int, type: String?): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.media(page, PAGE, sort = "POPULARITY_DESC", format = type?.uppercase()) },
        fallback = { jikan.topAnime(page = page, type = type, filter = "bypopularity").toPaged() },
    )

    /** "New Update Anime": judul dengan episode yang baru tayang (terbaru dulu), lengkap dengan nomor episode. */
    suspend fun recentUpdates(page: Int, perPage: Int = RECENT_PAGE): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.recentEpisodes(page, perPage) },
        fallback = { jikan.seasonsNow(page = page, limit = perPage).toPaged() },
    )

    /** Sedang ramai dibicarakan (untuk banner Beranda). */
    suspend fun trending(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.media(page, perPage, sort = "TRENDING_DESC") },
        fallback = { jikan.topAnime(page = page, limit = perPage, filter = "airing").toPaged() },
    )

    /** "Hot Anime": anime yang sedang tayang dan paling populer. */
    suspend fun hot(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.media(page, perPage, sort = "POPULARITY_DESC", status = "RELEASING") },
        fallback = { jikan.seasonsNow(page = page, limit = perPage).toPaged() },
    )

    /** "Completed Anime": serial TV yang sudah tamat, yang baru selesai lebih dulu. */
    suspend fun completed(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = {
            aniList.media(
                page, perPage,
                sort = "END_DATE_DESC", status = "FINISHED", format = "TV", popularityMin = COMPLETED_MIN_POPULARITY,
            )
        },
        fallback = {
            jikan.browseAnime(
                page = page, limit = perPage, type = "tv", status = "complete", orderBy = "members", sort = "desc",
            ).toPaged()
        },
    )

    /** Anime dalam satu genre/tag, yang paling populer dulu. Hanya tersedia dari AniList. */
    suspend fun byGenre(spec: GenreSpec, page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = {
            aniList.media(page, perPage, sort = "POPULARITY_DESC", genre = spec.genre, tag = spec.tag)
        },
        fallback = null,
    )

    /** "Segera Tayang": anime yang belum tayang, paling populer dulu (untuk Jelajahi). */
    suspend fun upcoming(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.media(page, perPage, sort = "POPULARITY_DESC", status = "NOT_YET_RELEASED") },
        fallback = { jikan.topAnime(page = page, limit = perPage, filter = "upcoming").toPaged() },
    )

    /** "Rating Tertinggi": diurutkan dari skor rata-rata tertinggi (untuk Jelajahi). */
    suspend fun topRated(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.media(page, perPage, sort = "SCORE_DESC", popularityMin = COMPLETED_MIN_POPULARITY) },
        fallback = { jikan.topAnime(page = page, limit = perPage).toPaged() },
    )

    /** "Jelajah per Tahun": anime yang rilis pada tahun tertentu, paling populer dulu. Hanya dari AniList. */
    suspend fun byYear(year: Int, page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.media(page, perPage, sort = "POPULARITY_DESC", seasonYear = year) },
        fallback = null,
    )

    /**
     * Anime/donghua berdasarkan negara asal (mis. "CN" = donghua Tiongkok, "JP" = anime Jepang).
     * Hanya tersedia dari AniList (Jikan/MAL tidak punya filter negara asal).
     */
    suspend fun byCountry(countryCode: String, page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.media(page, perPage, sort = "POPULARITY_DESC", countryOfOrigin = countryCode) },
        fallback = null,
    )

    /** Urut abjad judul (tab "A-Z" di Jelajahi). Hanya dari AniList. */
    suspend fun alphabetical(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> = sourced(
        primary = { aniList.media(page, perPage, sort = "TITLE_ROMAJI") },
        fallback = null,
    )

    /** Jadwal tayang pada satu tanggal (waktu setempat), urut jam tayang. */
    suspend fun schedule(date: LocalDate, page: Int): Result<PagedResult<Anime>> = sourced(
        primary = {
            val zone = ZoneId.systemDefault()
            val from = date.atStartOfDay(zone).toEpochSecond()
            aniList.schedule(page, SCHEDULE_PAGE, from, date.plusDays(1).atStartOfDay(zone).toEpochSecond())
        },
        fallback = { jikan.schedule(day = date.dayOfWeek.name.lowercase(), page = page).toPaged() },
    )

    /** Data terbaru banyak anime sekaligus (untuk tab Subscribed). Tanpa cadangan: gagal = tampilkan data lokal. */
    suspend fun byIds(ids: List<Int>): Result<List<Anime>> = sourced(
        primary = { aniList.byIds(ids) },
        fallback = null,
    )

    suspend fun search(query: String, page: Int, type: String?): Result<PagedResult<Anime>> = sourced(
        primary = {
            aniList.media(page, PAGE, sort = "SEARCH_MATCH", format = type?.uppercase(), search = query)
        },
        fallback = { jikan.searchAnime(query = query, page = page, type = type).toPaged() },
    )

    // ---------------- Detail & episode ----------------

    suspend fun detail(malId: Int): Result<Anime> = sourced(
        primary = { aniList.detail(malId) },
        fallback = { jikan.animeFull(malId).data.toDomain() },
    )

    /**
     * Nomor episode tertinggi yang sudah tayang (0 jika belum diketahui).
     * Dipakai untuk anime yang masih tayang atau yang jumlah episodenya belum diketahui.
     */
    suspend fun airedEpisodeCount(malId: Int): Result<Int> = sourced(
        primary = { aniList.airedEpisodes(malId) },
        fallback = {
            var highest = 0
            var page = 1
            while (page <= MAX_EPISODE_PAGES) {
                val response = jikan.episodes(malId, page)
                highest = maxOf(highest, response.data.maxOfOrNull { it.number } ?: 0)
                if (response.pagination?.hasNextPage != true) break
                page++
                delay(INTER_PAGE_DELAY_MS) // hormati batas 3 request/detik milik Jikan
            }
            highest
        },
    )

    // ---------------- Mesin: AniList dulu, Jikan sebagai cadangan ----------------

    private suspend fun <T> sourced(
        primary: suspend () -> T,
        fallback: (suspend () -> T)?,
    ): Result<T> {
        val primaryAllowed = fallback == null || System.currentTimeMillis() >= aniListBlockedUntil
        var primaryFailure: Result<T>? = null

        if (primaryAllowed) {
            val first = apiCall(maxRetries = PRIMARY_RETRIES, retryNetwork = false, block = primary)
            if (first.isSuccess) {
                aniListBlockedUntil = 0L
                return first
            }
            if (first.exceptionOrNull() is IOException) {
                aniListBlockedUntil = System.currentTimeMillis() + BLOCK_MS
            }
            primaryFailure = first
        }

        if (fallback == null) {
            return primaryFailure ?: Result.failure(IOException("Sumber data tidak tersedia."))
        }
        return apiCall(maxRetries = FALLBACK_RETRIES, retryNetwork = true, block = fallback)
    }

    /**
     * Menjalankan panggilan API. HTTP 429/5xx diulang (menghormati Retry-After bila pendek);
     * gangguan jaringan hanya diulang jika [retryNetwork] (sumber utama langsung beralih ke cadangan).
     */
    private suspend fun <T> apiCall(
        maxRetries: Int,
        retryNetwork: Boolean,
        block: suspend () -> T,
    ): Result<T> {
        var attempt = 0
        while (true) {
            try {
                return Result.success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                val retryAfterMs = e.response()?.headers()?.get("Retry-After")?.toLongOrNull()?.times(1_000L)
                val retryable = (e.code() == 429 || e.code() in 500..599) &&
                    (retryAfterMs == null || retryAfterMs <= MAX_RETRY_AFTER_MS)
                if (retryable && attempt < maxRetries) {
                    attempt++
                    delay(maxOf(RETRY_DELAY_MS * attempt, retryAfterMs ?: 0L))
                } else {
                    return Result.failure(e)
                }
            } catch (e: IOException) {
                if (retryNetwork && attempt < 1) {
                    attempt++
                    delay(RETRY_DELAY_MS)
                } else {
                    return Result.failure(e)
                }
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }
    }

    private companion object {
        const val PAGE = 24
        const val RECENT_PAGE = 30
        const val SCHEDULE_PAGE = 50
        const val COMPLETED_MIN_POPULARITY = 4_000
        const val PRIMARY_RETRIES = 1
        const val FALLBACK_RETRIES = 2
        const val BLOCK_MS = 60_000L
        const val MAX_RETRY_AFTER_MS = 4_000L
        const val RETRY_DELAY_MS = 1_100L
        const val INTER_PAGE_DELAY_MS = 400L
        const val MAX_EPISODE_PAGES = 6
    }
}
