package com.kairoplay.app.data.model

/**
 * Satu chip genre. AniList memisahkan "genre" resmi dan "tag"; [genre] atau [tag] berisi nama persis
 * di AniList (salah satunya saja yang diisi), sedangkan [label] adalah teks yang ditampilkan.
 */
data class GenreSpec(
    val label: String,
    val genre: String? = null,
    val tag: String? = null,
)

object Genres {
    private fun g(name: String, label: String = name) = GenreSpec(label, genre = name)
    private fun t(name: String, label: String = name) = GenreSpec(label, tag = name)

    /** Daftar chip pada Beranda (urut abjad, seperti aplikasi referensi). */
    val all: List<GenreSpec> = listOf(
        g("Action"),
        g("Adventure"),
        g("Comedy"),
        t("Demons"),
        g("Drama"),
        g("Ecchi"),
        g("Fantasy"),
        t("Video Games", "Game"),
        t("Harem"),
        t("Historical"),
        g("Horror"),
        t("Isekai"),
        t("Josei"),
        g("Mahou Shoujo", "Magic"),
        t("Martial Arts"),
        g("Mecha"),
        t("Military"),
        g("Music"),
        g("Mystery"),
        t("Parody"),
        t("Police"),
        g("Psychological"),
        g("Romance"),
        t("Samurai"),
        t("School"),
        g("Sci-Fi"),
        t("Seinen"),
        t("Shoujo"),
        t("Shounen"),
        g("Slice of Life"),
        t("Space"),
        g("Sports"),
        t("Super Power"),
        g("Supernatural"),
        g("Thriller"),
        t("Vampire"),
    )

    /** Genre yang ditampilkan sebagai bagian di Beranda (dimuat saat digulir ke sana). */
    val homeSections: List<GenreSpec> = listOf(
        g("Action"),
        g("Mecha"),
        g("Thriller"),
        g("Romance"),
        t("Isekai"),
    )

    fun byLabel(label: String): GenreSpec? = all.firstOrNull { it.label.equals(label, ignoreCase = true) }
}
