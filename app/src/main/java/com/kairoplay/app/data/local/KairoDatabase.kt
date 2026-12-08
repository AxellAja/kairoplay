package com.kairoplay.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        WatchlistEntity::class,
        AnimeHistoryEntity::class,
        EpisodeProgressEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KairoDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}
