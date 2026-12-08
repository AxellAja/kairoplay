package com.kairoplay.app.data.remote

import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

/** Pabrik objek jaringan (OkHttp + Retrofit + kotlinx.serialization). */
object NetworkModule {

    val json: Json = Json {
        ignoreUnknownKeys = true   // Jikan punya banyak field yang tidak kita pakai
        coerceInputValues = true   // null pada field non-null -> pakai nilai default
        isLenient = true
        explicitNulls = false
    }

    /**
     * AniList (sumber utama): timeout sengaja lebih ketat supaya cadangan (Jikan) cepat diambil
     * jika AniList lambat. Permintaan POST tidak di-cache oleh OkHttp.
     */
    fun createAniListApi(): AniListApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "KairoPlay/1.0 (Android)")
                    .build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(AniListApi.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AniListApi::class.java)
    }

    fun createJikanApi(cacheDir: File): JikanApi {
        val client = OkHttpClient.Builder()
            .cache(Cache(File(cacheDir, "http_cache"), 10L * 1024 * 1024))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "KairoPlay/1.0 (Android)")
                    .build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(JikanApi.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(JikanApi::class.java)
    }
}
