package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RomEntity::class, EngineConfigEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RetroboxDatabase : RoomDatabase() {
    abstract fun romDao(): RomDao
    abstract fun engineConfigDao(): EngineConfigDao

    companion object {
        @Volatile
        private var instance: RetroboxDatabase? = null

        fun getInstance(context: Context): RetroboxDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RetroboxDatabase::class.java,
                    "retrobox_catalog.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
