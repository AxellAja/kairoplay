package com.kairoplay.app.data.social

/**
 * Katalog achievement yang tersedia di KairoPlay.
 *
 * PENTING: id dan jumlah koin di sini HARUS persis sama dengan logika
 * fungsi SQL `claim_achievement` di backend/supabase_schema.sql, karena
 * validasi dan pemberian hadiah selalu dilakukan di server — daftar ini
 * hanya dipakai untuk menampilkan judul/deskripsi di UI.
 */
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val koin: Long,
)

object Achievements {
    val all: List<AchievementDef> = listOf(
        AchievementDef(
            id = "nonton_10_episode",
            title = "Penonton Setia",
            description = "Tonton 10 episode anime apa saja.",
            koin = 100,
        ),
        AchievementDef(
            id = "streak_7_hari",
            title = "Konsisten",
            description = "Cek-in harian 7 hari berturut-turut.",
            koin = 150,
        ),
        AchievementDef(
            id = "komentator_pertama",
            title = "Suara Pertama",
            description = "Tulis komentar pertamamu.",
            koin = 50,
        ),
        AchievementDef(
            id = "kolektor_pemula",
            title = "Kolektor Pemula",
            description = "Miliki minimal 1 item kosmetik.",
            koin = 100,
        ),
        AchievementDef(
            id = "leveling_5",
            title = "Mulai Berkembang",
            description = "Capai level 5.",
            koin = 150,
        ),
        AchievementDef(
            id = "anggota_clan",
            title = "Tidak Sendirian",
            description = "Bergabung dengan sebuah clan.",
            koin = 80,
        ),
    )

    fun byId(id: String): AchievementDef? = all.find { it.id == id }
}
