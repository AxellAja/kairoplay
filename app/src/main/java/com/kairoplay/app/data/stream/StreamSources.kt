package com.kairoplay.app.data.stream

import com.kairoplay.app.data.local.SettingsStore
import kotlinx.coroutines.flow.first
import java.net.URLEncoder

/**
 * Sumber milik pengguna: URL dibentuk dari template yang disimpan di pengaturan.
 * Placeholder: {title} (di-encode), {slug}, {episode}, {episode2} (2 digit).
 * Contoh: https://server-saya.example/{slug}/ep{episode2}/index.m3u8
 * Jika template kosong, sumber ini dilewati.
 */
class TemplateStreamSource(private val settings: SettingsStore) : StreamSource {

    override val name: String = "Sumber saya"

    override suspend fun resolve(request: StreamRequest): String? {
        val template = settings.streamTemplate.first().trim()
        if (template.isEmpty()) return null

        val slug = request.animeTitle
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
        val encodedTitle = URLEncoder.encode(request.animeTitle, "UTF-8").replace("+", "%20")

        return template
            .replace("{title}", encodedTitle)
            .replace("{slug}", slug)
            .replace("{episode2}", request.episodeNumber.toString().padStart(2, '0'))
            .replace("{episode}", request.episodeNumber.toString())
    }
}

/**
 * Sumber cadangan yang aman: stream uji publik (bukan episode anime sebenarnya) supaya pemutar,
 * riwayat, dan alur aplikasi selalu bisa diuji meski belum ada provider yang terhubung.
 */
class DemoStreamSource : StreamSource {

    override val name: String = NAME
    override val isFallback: Boolean = true

    override suspend fun resolve(request: StreamRequest): String =
        STREAM_URLS[(request.episodeNumber - 1).mod(STREAM_URLS.size)]

    companion object {
        const val NAME = "Stream demo"

        val STREAM_URLS: List<String> = listOf(
            // HLS (.m3u8)
            "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_4x3/bipbop_4x3_variant.m3u8",
            // Progressive (.mp4)
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4",
        )
    }
}
