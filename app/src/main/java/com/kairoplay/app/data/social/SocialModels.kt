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
    val bio: String = "",
    val koin: Long = 0L,
    @SerialName("watch_minutes") val watchMinutes: Long = 0L,
    @SerialName("checkin_streak") val checkinStreak: Int = 0,
    @SerialName("last_checkin_day") val lastCheckinDay: String? = null,
    @SerialName("premium_months_total") val premiumMonthsTotal: Long = 0L,
    @SerialName("claimed_achievements") val claimedAchievements: List<String> = emptyList(),
    @SerialName("equipped_banner_id") val equippedBannerId: Long? = null,
    @SerialName("equipped_frame_id") val equippedFrameId: Long? = null,
    @SerialName("equipped_effect_id") val equippedEffectId: Long? = null,
    @SerialName("equipped_avatar_id") val equippedAvatarId: Long? = null,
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

    /** Cek-in hari ini sudah diklaim (dibandingkan terhadap tanggal perangkat). */
    val checkedInToday: Boolean
        get() = lastCheckinDay == java.time.LocalDate.now().toString()
}

/** Satu item kosmetik di katalog: banner (gacha saja), bingkai/efek/avatar (Style Shop, pakai koin). */
@Serializable
data class Cosmetic(
    val id: Long = 0L,
    val type: String = "",
    val title: String = "",
    val subtitle: String = "",
    val rarity: String = "common",
    @SerialName("accent_from") val accentFrom: String = "#5AC8FA",
    @SerialName("accent_to") val accentTo: String = "#0A84FF",
    val icon: String = "sparkle",
    @SerialName("price_koin") val priceKoin: Long? = null,
    @SerialName("gacha_only") val gachaOnly: Boolean = false,
    @SerialName("gacha_weight") val gachaWeight: Int = 10,
    val limited: Boolean = false,
    val active: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

/** Baris kepemilikan kosmetik: dipakai untuk tab Kolektor dan riwayat gacha. */
@Serializable
data class UserCosmetic(
    @SerialName("user_id") val userId: String = "",
    @SerialName("cosmetic_id") val cosmeticId: Long = 0L,
    @SerialName("acquired_at") val acquiredAt: String = "",
    val cosmetics: Cosmetic? = null,
)

/** Satu baris leaderboard dari rpc/get_leaderboard. */
@Serializable
data class LeaderboardRow(
    @SerialName("user_id") val userId: String = "",
    val username: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("is_premium") val isPremium: Boolean = false,
    @SerialName("premium_until") val premiumUntil: String? = null,
    val value: Long = 0L,
) {
    val premiumActive: Boolean
        get() = isPremium && (premiumUntil == null || parseIsoMillis(premiumUntil) > System.currentTimeMillis())
}

/** Hasil rpc/get_my_rank: posisi & skor milik sendiri pada satu kategori. */
@Serializable
data class MyRank(
    val value: Long = 0L,
    val rank: Long = 0L,
    val total: Long = 0L,
)

/** Hasil rpc/claim_checkin. */
@Serializable
data class CheckinResult(
    val streak: Int = 0,
    @SerialName("xp_gained") val xpGained: Int = 0,
    @SerialName("koin_gained") val koinGained: Int = 0,
    @SerialName("already_claimed") val alreadyClaimed: Boolean = false,
)

/** Hasil rpc/claim_achievement. */
@Serializable
data class AchievementClaimResult(
    @SerialName("koin_gained") val koinGained: Int = 0,
    @SerialName("already_claimed") val alreadyClaimed: Boolean = false,
)

/** Hasil rpc/buy_cosmetic. */
@Serializable
data class BuyResult(
    val ok: Boolean = false,
    val message: String = "",
)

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
