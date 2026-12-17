package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EngineConfigDao {
    @Query("SELECT * FROM engine_configs")
    fun observeAll(): Flow<List<EngineConfigEntity>>

    @Query("SELECT * FROM engine_configs WHERE consoleId = :consoleId LIMIT 1")
    suspend fun getByConsole(consoleId: String): EngineConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: EngineConfigEntity)
}
