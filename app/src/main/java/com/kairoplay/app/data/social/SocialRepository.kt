package com.kairoplay.app.data.social

import com.kairoplay.app.data.remote.NetworkModule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Komentar, Timeline, chat, clan, laporan, dan konfigurasi (donasi/premium) di server Supabase. */
class SocialRepository(
    private val client: SupabaseClient,
    private val blocked: BlockedUsersStore,
) {
    private val json = NetworkModule.json

    private val commentSelect =
        "id,user_id,anime_id,anime_title,anime_image,episode,parent_id,body,created_at," +
            "profiles(id,id_num,username,avatar_url,xp,is_premium,premium_until,is_admin)"

    private val messageSelect =
        "id,room,user_id,body,created_at," +
            "profiles(id,id_num,username,avatar_url,xp,is_premium,premium_until,is_admin)"

    private val profileColumns = "id,id_num,username,avatar_url,xp,is_premium,premium_until,is_admin,created_at"

    private suspend fun comments(query: List<Pair<String, String>>): List<Comment> {
        val text = client.rest("GET", "comments", query)
        val hidden = blocked.ids.first()
        return json.decodeFromString(ListSerializer(Comment.serializer()), text)
            .filter { it.userId !in hidden }
    }

    /** Pengguna yang diblokir: kontennya disembunyikan dari komentar, Timeline, dan chat. */
    val blockedUsers: Flow<List<BlockedUser>> = blocked.users

    suspend fun blockUser(userId: String, name: String) = blocked.block(userId, name)

    suspend fun unblockUser(userId: String) = blocked.unblock(userId)

    // ---------------- Komentar ----------------

    /** Komentar utama (bukan balasan) pada satu anime, terbaru dulu. [episode] > 0 menyaring ke satu episode. */
    suspend fun rootComments(animeId: Int, episode: Int = 0, limit: Int = 30): Result<List<Comment>> = attempt {
        val query = buildList {
            add("select" to commentSelect)
            add("anime_id" to "eq.$animeId")
            add("parent_id" to "is.null")
            if (episode > 0) add("episode" to "eq.$episode")
            add("order" to "created_at.desc")
            add("limit" to limit.toString())
        }
        comments(query)
    }

    suspend fun replies(parentId: Long, limit: Int = 50): Result<List<Comment>> = attempt {
        comments(
            listOf(
                "select" to commentSelect,
                "parent_id" to "eq.$parentId",
                "order" to "created_at.asc",
                "limit" to limit.toString(),
            ),
        )
    }

    /** Jumlah balasan untuk beberapa komentar sekaligus: peta id komentar -> jumlah balasan. */
    suspend fun replyCounts(parentIds: List<Long>): Map<Long, Int> {
        if (parentIds.isEmpty()) return emptyMap()
        val text = try {
            client.rest(
                "GET",
                "comments",
                listOf(
                    "select" to "parent_id",
                    "parent_id" to "in.(${parentIds.joinToString(",")})",
                    "limit" to "1000",
                ),
            )
        } catch (e: SupabaseException) {
            return emptyMap()
        }
        val rows = try {
            json.decodeFromString(ListSerializer(ReplyCountRow.serializer()), text)
        } catch (e: Exception) {
            return emptyMap()
        }
        return rows.mapNotNull { it.parentId }.groupingBy { it }.eachCount()
    }

    suspend fun postComment(
        animeId: Int,
        animeTitle: String,
        animeImage: String?,
        episode: Int,
        body: String,
        parentId: Long? = null,
    ): Result<Comment> = attempt {
        val text = body.trim()
        if (text.isEmpty()) throw SupabaseException("Komentar tidak boleh kosong.")
        if (text.length > 500) throw SupabaseException("Komentar maksimal 500 karakter.")
        val payload = buildJsonObject {
            put("anime_id", animeId)
            put("anime_title", animeTitle)
            if (animeImage != null) put("anime_image", animeImage)
            put("episode", episode)
            if (parentId != null) put("parent_id", parentId)
            put("body", text)
        }.toString()
        val response = client.rest(
            method = "POST",
            path = "comments",
            query = listOf("select" to commentSelect),
            body = payload,
            requireAuth = true,
            prefer = "return=representation",
        )
        json.decodeFromString(ListSerializer(Comment.serializer()), response).firstOrNull()
            ?: throw SupabaseException("Komentar gagal dikirim.")
    }

    suspend fun deleteComment(id: Long): Result<Unit> = attempt {
        client.rest("DELETE", "comments", listOf("id" to "eq.$id"), requireAuth = true)
        Unit
    }

    /** Timeline: komentar utama terbaru dari semua anime. */
    suspend fun timeline(limit: Int = 40, offset: Int = 0): Result<List<Comment>> = attempt {
        comments(
            listOf(
                "select" to commentSelect,
                "parent_id" to "is.null",
                "order" to "created_at.desc",
                "limit" to limit.toString(),
                "offset" to offset.toString(),
            ),
        )
    }

    suspend fun commentsBy(userId: String, limit: Int = 40): Result<List<Comment>> = attempt {
        comments(
            listOf(
                "select" to commentSelect,
                "user_id" to "eq.$userId",
                "order" to "created_at.desc",
                "limit" to limit.toString(),
            ),
        )
    }

    suspend fun commentCount(userId: String): Int = try {
        val text = client.rest(
            "GET",
            "comments",
            listOf("select" to "id", "user_id" to "eq.$userId", "limit" to "1000"),
        )
        json.parseToJsonElement(text).let { (it as? kotlinx.serialization.json.JsonArray)?.size ?: 0 }
    } catch (e: Exception) {
        0
    }

    // ---------------- Chat ----------------

    /** Pesan terbaru pada sebuah ruang ("global" atau "clan:<id>"), urut dari terbaru ke terlama. */
    suspend fun messages(room: String, limit: Int = 60): Result<List<ChatMessage>> = attempt {
        val text = client.rest(
            "GET",
            "messages",
            listOf(
                "select" to messageSelect,
                "room" to "eq.$room",
                "order" to "created_at.desc",
                "limit" to limit.toString(),
            ),
        )
        val hidden = blocked.ids.first()
        json.decodeFromString(ListSerializer(ChatMessage.serializer()), text)
            .filter { it.userId !in hidden }
    }

    suspend fun latestMessage(room: String = "global"): ChatMessage? =
        messages(room, 10).getOrNull()?.firstOrNull()

    suspend fun sendMessage(room: String, body: String): Result<ChatMessage> = attempt {
        val text = body.trim()
        if (text.isEmpty()) throw SupabaseException("Pesan tidak boleh kosong.")
        if (text.length > 300) throw SupabaseException("Pesan maksimal 300 karakter.")
        val payload = buildJsonObject {
            put("room", room)
            put("body", text)
        }.toString()
        val response = client.rest(
            method = "POST",
            path = "messages",
            query = listOf("select" to messageSelect),
            body = payload,
            requireAuth = true,
            prefer = "return=representation",
        )
        json.decodeFromString(ListSerializer(ChatMessage.serializer()), response).firstOrNull()
            ?: throw SupabaseException("Pesan gagal dikirim.")
    }

    suspend fun deleteMessage(id: Long): Result<Unit> = attempt {
        client.rest("DELETE", "messages", listOf("id" to "eq.$id"), requireAuth = true)
        Unit
    }

    // ---------------- Clan ----------------

    suspend fun clans(search: String = "", limit: Int = 40): Result<List<Clan>> = attempt {
        val query = buildList {
            add("select" to "id,name,tag,description,owner_id,created_at,clan_members(count)")
            val term = search.trim().replace("*", "").replace(",", " ").replace("(", " ").replace(")", " ")
            if (term.isNotEmpty()) add("or" to "(name.ilike.*$term*,tag.ilike.*$term*)")
            add("order" to "created_at.desc")
            add("limit" to limit.toString())
        }
        val text = client.rest("GET", "clans", query)
        json.decodeFromString(ListSerializer(Clan.serializer()), text)
    }

    /** Keanggotaan clan milik pengguna (null jika belum bergabung). */
    suspend fun myMembership(userId: String): Result<ClanMember?> = attempt {
        val text = client.rest(
            "GET",
            "clan_members",
            listOf(
                "select" to "clan_id,user_id,role,joined_at,clans(id,name,tag,description,owner_id,created_at,clan_members(count))",
                "user_id" to "eq.$userId",
                "limit" to "1",
            ),
            requireAuth = true,
        )
        json.decodeFromString(ListSerializer(ClanMember.serializer()), text).firstOrNull()
    }

    suspend fun clan(id: Long): Result<Clan> = attempt {
        val text = client.rest(
            "GET",
            "clans",
            listOf(
                "select" to "id,name,tag,description,owner_id,created_at,clan_members(count)",
                "id" to "eq.$id",
                "limit" to "1",
            ),
        )
        json.decodeFromString(ListSerializer(Clan.serializer()), text).firstOrNull()
            ?: throw SupabaseException("Clan tidak ditemukan.")
    }

    suspend fun clanMembers(clanId: Long): Result<List<ClanMember>> = attempt {
        val text = client.rest(
            "GET",
            "clan_members",
            listOf(
                "select" to "clan_id,user_id,role,joined_at,profiles($profileColumns)",
                "clan_id" to "eq.$clanId",
                "order" to "joined_at.asc",
                "limit" to "100",
            ),
        )
        json.decodeFromString(ListSerializer(ClanMember.serializer()), text)
    }

    suspend fun createClan(name: String, tag: String, description: String): Result<Unit> = attempt {
        client.rest(
            method = "POST",
            path = "rpc/create_clan",
            body = buildJsonObject {
                put("p_name", name.trim())
                put("p_tag", tag.trim().uppercase())
                put("p_description", description.trim())
            }.toString(),
            requireAuth = true,
        )
        Unit
    }

    suspend fun joinClan(clanId: Long): Result<Unit> = attempt {
        client.rest(
            method = "POST",
            path = "rpc/join_clan",
            body = buildJsonObject { put("p_clan_id", clanId) }.toString(),
            requireAuth = true,
        )
        Unit
    }

    suspend fun leaveClan(): Result<Unit> = attempt {
        client.rest("POST", "rpc/leave_clan", body = "{}", requireAuth = true)
        Unit
    }

    // ---------------- Leaderboard ----------------

    /** Top N pengguna berdasarkan XP (peringkat EXP keseluruhan), dipakai cuplikan "Top Leveling" di Jelajahi dan layar Leaderboard. */
    suspend fun topByXp(limit: Int = 3): Result<List<Profile>> = attempt {
        val text = client.rest(
            "GET",
            "profiles",
            listOf(
                "select" to profileColumns,
                "order" to "xp.desc",
                "limit" to limit.toString(),
            ),
        )
        json.decodeFromString(ListSerializer(Profile.serializer()), text)
    }

    // ---------------- Laporan & konfigurasi ----------------

    suspend fun report(targetType: String, targetId: Long, reason: String): Result<Unit> = attempt {
        client.rest(
            method = "POST",
            path = "reports",
            body = buildJsonObject {
                put("target_type", targetType)
                put("target_id", targetId)
                put("reason", reason.trim().take(200))
            }.toString(),
            requireAuth = true,
        )
        Unit
    }

    suspend fun appInfo(): Result<AppInfo> = attempt {
        val text = client.rest("GET", "app_config", listOf("select" to "key,value"))
        val map = json.decodeFromString(ListSerializer(ConfigRow.serializer()), text).associate { it.key to it.value }
        AppInfo(
            donationUrl = map["donation_url"].orEmpty(),
            donationText = map["donation_text"].orEmpty(),
            premiumPrice = map["premium_price"].orEmpty(),
            premiumText = map["premium_text"].orEmpty(),
            premiumContactUrl = map["premium_contact_url"].orEmpty(),
        )
    }
}
