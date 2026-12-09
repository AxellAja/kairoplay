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
