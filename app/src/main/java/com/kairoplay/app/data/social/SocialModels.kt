package com.kairoplay.app.data.social

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.OffsetDateTime

/** Profil pengguna (juga dipakai sebagai data penulis yang ditempel pada komentar dan pesan). */
@Serializable
data class Profile(
    val id: String = "",
    @SerialName("id_num") val idNum: Long = 0L,
    val username: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val xp: Long = 0L,
    @SerialName("is_premium") val isPremium: Boolean = false,
    @SerialName("premium_until") val premiumUntil: String? = null,
    @SerialName("is_admin") val isAdmin: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
) {
    /** Premium aktif: bertanda premium dan belum lewat tanggal berakhir (jika ada). */
    val premiumActive: Boolean
        get() = isPremium && (premiumUntil == null || parseIsoMillis(premiumUntil) > System.currentTimeMillis())

    /** Level dihitung dengan rumus yang sama seperti statistik lokal: kumulatif 50 * L * (L - 1). */
    val level: Int
        get() {
            var current = 1
            while (50L * (current + 1) * current <= xp) current++
            return current
        }
}

@Serializable
data class Comment(
    val id: Long = 0L,
    @SerialName("user_id") val userId: String = "",
    @SerialName("anime_id") val animeId: Int = 0,
    @SerialName("anime_title") val animeTitle: String = "",
    @SerialName("anime_image") val animeImage: String? = null,
    val episode: Int = 0,
    @SerialName("parent_id") val parentId: Long? = null,
    val body: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val profiles: Profile? = null,
) {
    val createdMillis: Long
        get() = parseIsoMillis(createdAt)
}

@Serializable
data class ChatMessage(
    val id: Long = 0L,
    val room: String = "",
    @SerialName("user_id") val userId: String = "",
    val body: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val profiles: Profile? = null,
) {
    val createdMillis: Long
        get() = parseIsoMillis(createdAt)
}

@Serializable
data class CountRef(val count: Int = 0)

@Serializable
data class Clan(
    val id: Long = 0L,
    val name: String = "",
    val tag: String = "",
    val description: String = "",
    @SerialName("owner_id") val ownerId: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("clan_members") val memberCount: List<CountRef>? = null,
) {
    val members: Int
        get() = memberCount?.firstOrNull()?.count ?: 0
}

@Serializable
data class ClanMember(
    @SerialName("clan_id") val clanId: Long = 0L,
    @SerialName("user_id") val userId: String = "",
    val role: String = "member",
    @SerialName("joined_at") val joinedAt: String? = null,
    val profiles: Profile? = null,
    val clans: Clan? = null,
) {
    val isOwner: Boolean
        get() = role == "owner"
}

@Serializable
data class ConfigRow(val key: String = "", val value: String = "")

@Serializable
data class ReplyCountRow(@SerialName("parent_id") val parentId: Long? = null)

/** Sesi masuk yang disimpan di perangkat. [expiresAt] dalam detik epoch. */
@Serializable
data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Long,
    val userId: String,
    val email: String = "",
)

/** Teks konfigurasi yang diatur admin (donasi, premium). */
data class AppInfo(
    val donationUrl: String = "",
    val donationText: String = "",
    val premiumPrice: String = "",
    val premiumText: String = "",
    val premiumContactUrl: String = "",
)

fun parseIsoMillis(iso: String): Long = try {
    OffsetDateTime.parse(iso).toInstant().toEpochMilli()
} catch (e: Exception) {
    0L
}
