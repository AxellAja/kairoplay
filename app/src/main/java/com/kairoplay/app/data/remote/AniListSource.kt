package com.kairoplay.app.data.remote

import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.PagedResult
import com.kairoplay.app.data.model.airedEpisodes
import com.kairoplay.app.data.model.toDomain
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.serializer

/** Penjemput data dari AniList: membuat permintaan GraphQL lalu memetakannya ke model domain. */
class AniListSource(private val api: AniListApi) {

    /** Daftar anime berpaginasi. [sort] = nama MediaSort AniList; [format]/[status] = enum AniList huruf besar. */
    suspend fun media(
        page: Int,
        perPage: Int,
        sort: String,
        status: String? = null,
        format: String? = null,
        genre: String? = null,
        tag: String? = null,
        search: String? = null,
        popularityMin: Int? = null,
        seasonYear: Int? = null,
        /** Kode negara asal ISO (mis. "CN" = donghua/Tiongkok, "JP" = Jepang, "KR" = Korea). */
        countryOfOrigin: String? = null,
    ): PagedResult<Anime> {
        val vars = variables(
            "page" to page,
            "perPage" to perPage,
            "sort" to listOf(sort),
            "status" to status,
            "format" to format,
            "genre" to genre,
            "tag" to tag,
            "search" to search,
            "popMin" to popularityMin,
            "seasonYear" to seasonYear,
            "country" to countryOfOrigin,
        )
        val envelope = run(AniListQueries.MEDIA_PAGE, vars).decode<AniPageEnvelope>()
        val data = envelope.page ?: throw ApiException("Data kosong dari AniList.")
        return PagedResult(
            items = data.media.orEmpty().mapNotNull { it.toDomain() }.distinctBy { it.malId },
            hasNext = data.pageInfo?.hasNextPage ?: false,
        )
    }

    /**
     * Episode yang tayang dalam [daysBack] hari terakhir, terbaru dulu. Satu judul hanya muncul sekali
     * (episode terbarunya). Episode yang tayang ≤ [NEW_WINDOW_SECONDS] lalu ditandai "New".
     */
    suspend fun recentEpisodes(page: Int, perPage: Int, daysBack: Int = 7): PagedResult<Anime> {
        val now = nowSeconds()
        val vars = variables(
            "page" to page,
            "perPage" to perPage,
            "from" to (now - daysBack * SECONDS_PER_DAY),
            "to" to now,
        )
        val envelope = run(AniListQueries.RECENT_EPISODES, vars).decode<AniPageEnvelope>()
        val data = envelope.page ?: throw ApiException("Data kosong dari AniList.")
        val items = data.airingSchedules.orEmpty().mapNotNull { schedule ->
            val media = schedule.media ?: return@mapNotNull null
            val fresh = schedule.airingAt?.let { now - it <= NEW_WINDOW_SECONDS } ?: false
            media.toDomain(latestEpisode = schedule.episode, isNew = fresh, airingAt = schedule.airingAt)
        }
        return PagedResult(
            items = items.distinctBy { it.malId },
            hasNext = data.pageInfo?.hasNextPage ?: false,
        )
    }

    /** Jadwal tayang dalam rentang waktu [fromSeconds, toSeconds) urut jam tayang. */
    suspend fun schedule(page: Int, perPage: Int, fromSeconds: Long, toSeconds: Long): PagedResult<Anime> {
        val vars = variables(
            "page" to page,
            "perPage" to perPage,
            "from" to fromSeconds,
            "to" to toSeconds,
        )
        val envelope = run(AniListQueries.SCHEDULE, vars).decode<AniPageEnvelope>()
        val data = envelope.page ?: throw ApiException("Data kosong dari AniList.")
        val items = data.airingSchedules.orEmpty().mapNotNull { schedule ->
            schedule.media?.toDomain(latestEpisode = schedule.episode, airingAt = schedule.airingAt)
        }
        return PagedResult(
            items = items.distinctBy { it.malId },
            hasNext = data.pageInfo?.hasNextPage ?: false,
        )
    }

    suspend fun detail(malId: Int): Anime {
        val envelope = run(AniListQueries.DETAIL, variables("idMal" to malId)).decode<AniMediaEnvelope>()
        val media = envelope.media ?: throw ApiException("Anime tidak ditemukan di AniList.")
        return media.toDomain() ?: throw ApiException("Anime tidak bisa ditampilkan.")
    }

    /** Episode tertinggi yang sudah tayang (0 jika belum diketahui). */
    suspend fun airedEpisodes(malId: Int): Int {
        val envelope = run(AniListQueries.EPISODE_INFO, variables("idMal" to malId)).decode<AniMediaEnvelope>()
        val media = envelope.media ?: throw ApiException("Anime tidak ditemukan di AniList.")
        return media.airedEpisodes()
    }

    /** Data terbaru banyak anime sekaligus berdasarkan id MyAnimeList (maks. 50 per permintaan). */
    suspend fun byIds(ids: List<Int>): List<Anime> {
        if (ids.isEmpty()) return emptyList()
        val result = mutableListOf<Anime>()
        for (chunk in ids.distinct().chunked(50)) {
            val vars = variables("ids" to chunk, "perPage" to chunk.size)
            val envelope = run(AniListQueries.BY_IDS, vars).decode<AniPageEnvelope>()
            val now = nowSeconds()
            result += envelope.page?.media.orEmpty().mapNotNull { media ->
                val anime = media.toDomain() ?: return@mapNotNull null
                // Perkiraan episode terakhir tayang = jadwal episode berikutnya dikurangi 1 minggu.
                val lastAired = media.nextAiringEpisode?.airingAt?.minus(7 * SECONDS_PER_DAY)
                if (lastAired != null && lastAired <= now) {
                    anime.copy(airingAt = lastAired, isNew = now - lastAired <= NEW_WINDOW_SECONDS)
                } else {
                    anime
                }
            }
        }
        return result
    }

    // ---------------- Internal ----------------

    private suspend fun run(query: String, variables: JsonObject): JsonObject {
        val response = api.query(GraphQlRequest(query = query, variables = variables))
        val data = response.data
        if (data == null) {
            val reason = response.errors?.firstNotNullOfOrNull { it.message }
            throw ApiException(reason?.let { "AniList: $it" } ?: "Respons AniList kosong.")
        }
        return data
    }

    private inline fun <reified T> JsonObject.decode(): T =
        NetworkModule.json.decodeFromJsonElement(serializer<T>(), this)

    private fun variables(vararg pairs: Pair<String, Any?>): JsonObject = buildJsonObject {
        for ((key, value) in pairs) {
            when (value) {
                null -> Unit
                is Int -> put(key, value)
                is Long -> put(key, value)
                is Boolean -> put(key, value)
                is String -> put(key, value)
                is List<*> -> put(
                    key,
                    JsonArray(value.map { item -> if (item is Number) JsonPrimitive(item) else JsonPrimitive(item.toString()) }),
                )
                else -> throw IllegalArgumentException("Tipe variabel tidak didukung: $key")
            }
        }
    }

    private fun nowSeconds(): Long = System.currentTimeMillis() / 1000L

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
        const val NEW_WINDOW_SECONDS = 2 * SECONDS_PER_DAY
    }
}
