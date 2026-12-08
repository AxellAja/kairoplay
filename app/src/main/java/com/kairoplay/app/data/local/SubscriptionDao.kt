package com.kairoplay.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {

    @Query("SELECT * FROM subscriptions ORDER BY subscribedAt DESC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions")
    suspend fun getAll(): List<SubscriptionEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM subscriptions WHERE malId = :malId)")
    fun observeIsSubscribed(malId: Int): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM subscriptions WHERE malId = :malId)")
    suspend fun isSubscribed(malId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SubscriptionEntity)

    @Query("DELETE FROM subscriptions WHERE malId = :malId")
    suspend fun remove(malId: Int)

    @Query("UPDATE subscriptions SET knownEpisodes = :known, lastNotifiedAt = :notifiedAt WHERE malId = :malId")
    suspend fun updateKnown(malId: Int, known: Int, notifiedAt: Long): Int
}
