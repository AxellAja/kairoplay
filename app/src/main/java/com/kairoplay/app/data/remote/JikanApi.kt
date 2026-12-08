package com.kairoplay.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Antarmuka Retrofit untuk Jikan API v4 (https://docs.api.jikan.moe).
 * Batas Jikan: ±3 request/detik dan 60 request/menit, sehingga repository
 * melakukan retry otomatis saat menerima HTTP 429.
 */
interface JikanApi {

    /** Anime yang sedang tayang musim ini. [filter]: tv, movie, ova, special, ona, music. */
    @GET("seasons/now")
    suspend fun seasonsNow(
        @Query("page") page: Int,
        @Query("limit") limit: Int = PAGE_SIZE,
        @Query("filter") filter: String? = null,
        @Query("sfw") sfw: Boolean = true,
    ): JikanListResponse<AnimeDto>

    /** Peringkat anime terpopuler. [type]: tv, movie, ova, special, ona, music. */
    @GET("top/anime")
    suspend fun topAnime(
        @Query("page") page: Int,
        @Query("limit") limit: Int = PAGE_SIZE,
        @Query("type") type: String? = null,
        @Query("sfw") sfw: Boolean = true,
    ): JikanListResponse<AnimeDto>

    /** Jadwal tayang mingguan. [day]: monday, tuesday, wednesday, thursday, friday, saturday, sunday. */
    @GET("schedules")
    suspend fun schedule(
        @Query("filter") day: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int = PAGE_SIZE,
        @Query("sfw") sfw: Boolean = true,
    ): JikanListResponse<AnimeDto>

    /** Pencarian anime berdasarkan kata kunci. */
    @GET("anime")
    suspend fun searchAnime(
        @Query("q") query: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int = PAGE_SIZE,
        @Query("type") type: String? = null,
        @Query("sfw") sfw: Boolean = true,
    ): JikanListResponse<AnimeDto>

    /** Detail lengkap satu anime. */
    @GET("anime/{id}/full")
    suspend fun animeFull(
        @Path("id") id: Int,
    ): JikanItemResponse<AnimeDto>

    /** Daftar episode yang sudah tayang (100 per halaman). */
    @GET("anime/{id}/episodes")
    suspend fun episodes(
        @Path("id") id: Int,
        @Query("page") page: Int = 1,
    ): JikanListResponse<EpisodeDto>

    companion object {
        const val BASE_URL = "https://api.jikan.moe/v4/"
        const val PAGE_SIZE = 24
    }
}
