package com.kairoplay.app.data.repository

import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.PagedResult
import com.kairoplay.app.data.model.toDomain
import com.kairoplay.app.data.model.toPaged
import com.kairoplay.app.data.remote.JikanApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException

/** Sumber data katalog dari Jikan API v4. Semua fungsi mengembalikan [Result] (tidak melempar error jaringan). */
class AnimeRepository(private val api: JikanApi) {

    suspend fun seasonNow(page: Int, type: String?): Result<PagedResult<Anime>> =
        apiCall { api.seasonsNow(page = page, filter = type).toPaged() }

    suspend fun top(page: Int, type: String?): Result<PagedResult<Anime>> =
        apiCall { api.topAnime(page = page, type = type).toPaged() }

    /** Jadwal tayang untuk satu hari ([day] = nama hari bahasa Inggris huruf kecil, mis. "monday"). */
    suspend fun schedule(day: String, page: Int): Result<PagedResult<Anime>> =
        apiCall { api.schedule(day = day, page = page).toPaged() }

    suspend fun search(query: String, page: Int, type: String?): Result<PagedResult<Anime>> =
        apiCall { api.searchAnime(query = query, page = page, type = type).toPaged() }

    suspend fun detail(malId: Int): Result<Anime> =
        apiCall { api.animeFull(malId).data.toDomain() }

    /**
     * Nomor episode tertinggi yang sudah tayang menurut Jikan (0 jika data episode belum ada).
     * Dipakai untuk anime yang masih tayang atau yang jumlah episodenya belum diketahui.
     */
    suspend fun airedEpisodeCount(malId: Int): Result<Int> = apiCall {
        var highest = 0
        var page = 1
        while (page <= MAX_EPISODE_PAGES) {
            val response = api.episodes(malId, page)
            highest = maxOf(highest, response.data.maxOfOrNull { it.number } ?: 0)
            if (response.pagination?.hasNextPage != true) break
            page++
            delay(INTER_PAGE_DELAY_MS) // hormati batas 3 request/detik milik Jikan
        }
        highest
    }

    /** Menjalankan panggilan API dengan retry otomatis untuk HTTP 429/5xx dan gangguan jaringan singkat. */
    private suspend fun <T> apiCall(block: suspend () -> T): Result<T> {
        var attempt = 0
        while (true) {
            try {
                return Result.success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                val retryable = e.code() == 429 || e.code() in 500..599
                if (retryable && attempt < MAX_RETRIES) {
                    attempt++
                    delay(RETRY_DELAY_MS * attempt)
                } else {
                    return Result.failure(e)
                }
            } catch (e: IOException) {
                if (attempt < 1) {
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
        const val MAX_RETRIES = 2
        const val RETRY_DELAY_MS = 1_100L
        const val INTER_PAGE_DELAY_MS = 400L
        const val MAX_EPISODE_PAGES = 6
    }
}
