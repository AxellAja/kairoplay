package com.kairoplay.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WatchlistEntity::class,
        AnimeHistoryEntity::class,
        EpisodeProgressEntity::class,
        SubscriptionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class KairoDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        /** v1 -> v2: menambah tabel subscribe; data watchlist/riwayat lama tetap utuh. */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `subscriptions` (" +
                        "`malId` INTEGER NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`imageUrl` TEXT, " +
                        "`knownEpisodes` INTEGER NOT NULL, " +
                        "`subscribedAt` INTEGER NOT NULL, " +
                        "`lastNotifiedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`malId`))",
                )
            }
        }
    }
}
