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

    fun createJikanApi(cacheDir: File): JikanApi {
        val client = OkHttpClient.Builder()
            .cache(Cache(File(cacheDir, "http_cache"), 10L * 1024 * 1024))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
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
