package com.kairoplay.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet Liquid Glass v2 KairoPlay: latar gelap dengan semburat biru (bukan abu netral) + aksen
 * light blue yang konsisten di semua tombol/aktif-state/progress, supaya identitas warna terasa
 * di satu keluarga biru — bukan campuran cyan+indigo+merah seperti versi sebelumnya.
 */
object KairoColors {
    // Latar: hitam-kebiruan, bukan abu netral. Cukup halus agar tetap terasa "gelap", bukan biru terang.
    val BgTop = Color(0xFF0A0E16)
    val BgBottom = Color(0xFF10151F)

    /** Permukaan kartu datar dan penanda progres tonton. */
    val Surface = Color(0xFF1B2030)
    val SurfaceHigh = Color(0xFF262C40)
    val Progress = Color(0xFFEF4444)
    val Blue = Color(0xFF4EA1FF)

    // Keluarga light blue tunggal: dipakai untuk SEMUA aksen/aktif-state/glow agar konsisten.
    val IceCyan = Color(0xFF4FC3FF)
    val IceCyanSoft = Color(0xFF93DBFF)
    val IceCyanDeep = Color(0xFF1C8FE0)
    val OnCyan = Color(0xFF04141F)

    /** Tint kaca yang dipakai GlassSurface: putih-kebiruan, bukan putih polos, supaya kaca terasa "light blue". */
    val GlassTint = Color(0xFFDCEEFF)

    val Indigo = Color(0xFF6366F1)
    val Teal = Color(0xFF14B8A6)

    val TextPrimary = Color(0xFFF2F6FB)
    val TextSecondary = Color(0xFFA7B6CC)
    val TextTertiary = Color(0xFF6E7D94)

    val Danger = Color(0xFFFB7185)
    val Success = Color(0xFF34D399)

    val PosterPlaceholder = Color(0xFF131826)
    val Scrim = Color(0xFF040710)
}
