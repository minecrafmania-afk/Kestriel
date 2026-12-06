package com.kestriel.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MediaEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        VaultEntity::class,
        TaskEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KestrielDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun vaultDao(): VaultDao
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile private var instance: KestrielDatabase? = null

        fun get(context: Context): KestrielDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KestrielDatabase::class.java,
                    "kestriel.db",
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
