package com.kairoplay.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    // ---------------- Watchlist ----------------

    @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
    fun observeWatchlist(): Flow<List<WatchlistEntity>>

    @Query("SELECT malId FROM watchlist")
    fun observeWatchlistIds(): Flow<List<Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist WHERE malId = :malId)")
    fun observeInWatchlist(malId: Int): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist WHERE malId = :malId)")
    suspend fun isInWatchlist(malId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlist(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE malId = :malId")
    suspend fun removeWatchlist(malId: Int)

    // ---------------- Riwayat per judul ----------------

    @Query("SELECT * FROM anime_history ORDER BY updatedAt DESC")
    fun observeHistory(): Flow<List<AnimeHistoryEntity>>

    @Query("SELECT malId FROM anime_history")
    fun observeHistoryIds(): Flow<List<Int>>

    @Query("SELECT * FROM anime_history WHERE malId = :malId")
    fun observeHistoryFor(malId: Int): Flow<AnimeHistoryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: AnimeHistoryEntity)

    @Query(
        "UPDATE anime_history SET lastEpisode = :episode, positionMs = :positionMs, " +
            "durationMs = :durationMs, updatedAt = :updatedAt WHERE malId = :malId",
    )
    suspend fun updateHistoryProgress(
        malId: Int,
        episode: Int,
        positionMs: Long,
        durationMs: Long,
        updatedAt: Long,
    ): Int

    @Query("DELETE FROM anime_history WHERE malId = :malId")
    suspend fun removeHistory(malId: Int)

    @Query("DELETE FROM anime_history")
    suspend fun clearHistory()

    // ---------------- Progres per episode ----------------

    @Query("SELECT * FROM episode_progress WHERE malId = :malId")
    fun observeEpisodeProgress(malId: Int): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress WHERE malId = :malId AND episode = :episode")
    suspend fun getEpisodeProgress(malId: Int, episode: Int): EpisodeProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodeProgress(item: EpisodeProgressEntity)

    @Query("DELETE FROM episode_progress WHERE malId = :malId")
    suspend fun removeEpisodeProgress(malId: Int)

    @Query("DELETE FROM episode_progress WHERE malId = :malId AND episode = :episode")
    suspend fun removeEpisodeProgressItem(malId: Int, episode: Int)

    /** Log semua episode yang pernah dibuka (terbaru dulu), lengkap dengan judul dan poster. */
    @Query(
        "SELECT p.malId AS malId, h.title AS title, h.imageUrl AS imageUrl, p.episode AS episode, " +
            "p.positionMs AS positionMs, p.durationMs AS durationMs, p.completed AS completed, " +
            "p.updatedAt AS updatedAt " +
            "FROM episode_progress AS p INNER JOIN anime_history AS h ON h.malId = p.malId " +
            "ORDER BY p.updatedAt DESC",
    )
    fun observeEpisodeLog(): Flow<List<EpisodeLogRow>>

    @Query("DELETE FROM episode_progress")
    suspend fun clearEpisodeProgress()

    // ---------------- Statistik profil ----------------

    @Query("SELECT COUNT(*) FROM episode_progress WHERE completed = 1")
    fun observeCompletedEpisodes(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT malId) FROM episode_progress")
    fun observeWatchedTitles(): Flow<Int>

    @Query("SELECT COALESCE(SUM(positionMs), 0) FROM episode_progress")
    fun observeWatchedMs(): Flow<Long>

    @Query("SELECT COUNT(*) FROM watchlist")
    fun observeWatchlistCount(): Flow<Int>
}
