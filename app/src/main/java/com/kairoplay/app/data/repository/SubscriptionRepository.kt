package com.kairoplay.app.data.repository

import com.kairoplay.app.data.local.SubscriptionDao
import com.kairoplay.app.data.local.SubscriptionEntity
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.Subscription
import com.kairoplay.app.data.model.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Daftar anime yang di-subscribe untuk notifikasi episode baru (disimpan lokal). */
class SubscriptionRepository(private val dao: SubscriptionDao) {

    val subscriptions: Flow<List<Subscription>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun isSubscribed(malId: Int): Flow<Boolean> = dao.observeIsSubscribed(malId)

    suspend fun getAll(): List<SubscriptionEntity> = dao.getAll()

    /**
     * Menambah subscribe jika belum ada, atau menghapusnya jika sudah ada.
     * [knownEpisodes] = nomor episode tertinggi yang sudah tayang saat ini (-1 jika belum diketahui).
     * Mengembalikan true jika sekarang dalam keadaan subscribe.
     */
    suspend fun toggle(anime: Anime, knownEpisodes: Int): Boolean {
        if (dao.isSubscribed(anime.malId)) {
            dao.remove(anime.malId)
            return false
        }
        val now = System.currentTimeMillis()
        dao.upsert(
            SubscriptionEntity(
                malId = anime.malId,
                title = anime.title,
                imageUrl = anime.imageUrl,
                knownEpisodes = if (knownEpisodes > 0) knownEpisodes else -1,
                subscribedAt = now,
                lastNotifiedAt = 0L,
            ),
        )
        return true
    }

    suspend fun unsubscribe(malId: Int) = dao.remove(malId)

    suspend fun updateKnown(malId: Int, known: Int, notified: Boolean) {
        dao.updateKnown(malId, known, if (notified) System.currentTimeMillis() else 0L)
    }
}
