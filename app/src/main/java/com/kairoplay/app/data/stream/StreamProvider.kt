package com.kairoplay.app.data.stream

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URI
import java.net.URISyntaxException

/** Jenis stream; membantu ExoPlayer memilih pemuat yang tepat. */
enum class StreamKind { HLS, PROGRESSIVE, AUTO }

/** Permintaan stream untuk satu episode. */
data class StreamRequest(
    val animeTitle: String,
    val episodeNumber: Int,
)

/** Stream yang sudah divalidasi dan siap diputar. */
data class ResolvedStream(
    val url: String,
    val sourceName: String,
    val isFallback: Boolean,
    val kind: StreamKind,
)

sealed interface StreamResult {
    data class Success(val stream: ResolvedStream) : StreamResult
    data class Failure(val message: String, val cause: Throwable? = null) : StreamResult
}

/**
 * Satu sumber stream. Untuk menghubungkan layanan Anda sendiri (server pribadi / layanan berlisensi),
 * buat kelas yang mengimplementasikan antarmuka ini lalu daftarkan di [com.kairoplay.app.di.AppContainer].
 * Kembalikan null jika sumber ini tidak punya stream untuk permintaan tersebut.
 */
interface StreamSource {
    val name: String
    val isFallback: Boolean get() = false
    suspend fun resolve(request: StreamRequest): String?
}

/**
 * Titik tunggal pengambilan URL stream. Sumber dicoba berurutan; yang pertama menghasilkan URL valid
 * dipakai. KairoPlay TIDAK membawa video anime sendiri: bila tidak ada sumber yang menghasilkan URL,
 * pemanggil menerima [StreamResult.Failure] dengan petunjuk mengatur sumber video.
 */
class StreamProvider(
    private val sources: List<StreamSource>,
    private val perSourceTimeoutMs: Long = 8_000L,
) {

    /** Mencari stream untuk episode tertentu dengan urutan sumber + fallback. */
    suspend fun resolveEpisodeStream(animeTitle: String, episodeNumber: Int): StreamResult {
        val request = StreamRequest(animeTitle.trim(), episodeNumber)
        val problems = mutableListOf<String>()

        for (source in sources) {
            try {
                val raw = withTimeoutOrNull(perSourceTimeoutMs) { source.resolve(request) }
                if (raw == null) continue
                val stream = buildStream(raw, source.name, source.isFallback)
                if (stream != null) return StreamResult.Success(stream)
                problems += "${source.name}: URL tidak valid"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                problems += "${source.name}: ${e.message ?: e.javaClass.simpleName}"
            }
        }

        if (problems.isEmpty()) {
            return StreamResult.Failure(
                "Sumber video belum diatur. KairoPlay tidak membawa video anime sendiri. " +
                    "Atur template sumber video milik Anda di Pengaturan, atau tempel URL .m3u8 / .mp4 " +
                    "langsung di halaman detail anime.",
            )
        }
        return StreamResult.Failure("Stream episode $episodeNumber gagal didapat. ${problems.joinToString("; ")}")
    }

    /** Memvalidasi URL yang diketik pengguna (.m3u8 / .mp4 / URL http(s) lain). */
    fun resolveManualUrl(raw: String): StreamResult {
        val text = raw.trim()
        if (text.isEmpty()) {
            return StreamResult.Failure("Masukkan URL stream (.m3u8 atau .mp4) terlebih dahulu.")
        }
        val stream = buildStream(text, "URL manual", isFallback = false)
            ?: return StreamResult.Failure("URL tidak valid. Gunakan alamat lengkap berawalan http:// atau https://")
        return StreamResult.Success(stream)
    }

    private fun buildStream(raw: String, sourceName: String, isFallback: Boolean): ResolvedStream? {
        val url = raw.trim()
        val uri = try {
            URI(url)
        } catch (e: URISyntaxException) {
            return null
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrBlank()) return null
        return ResolvedStream(url, sourceName, isFallback, detectKind(url))
    }

    private fun detectKind(url: String): StreamKind {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        return when {
            path.endsWith(".m3u8") -> StreamKind.HLS
            path.endsWith(".mp4") || path.endsWith(".m4v") || path.endsWith(".webm") || path.endsWith(".mkv") ->
                StreamKind.PROGRESSIVE
            else -> StreamKind.AUTO
        }
    }
}
