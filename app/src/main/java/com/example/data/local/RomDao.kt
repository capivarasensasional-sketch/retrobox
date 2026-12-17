package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class ConsoleCountTuple(
    val consoleId: String,
    val total: Int
)

@Dao
interface RomDao {
    @Query("SELECT * FROM roms ORDER BY title COLLATE NOCASE ASC")
    fun observeAllRoms(): Flow<List<RomEntity>>

    @Query("SELECT * FROM roms WHERE consoleId = :consoleId ORDER BY title COLLATE NOCASE ASC")
    fun observeRomsByConsole(consoleId: String): Flow<List<RomEntity>>

    @Query("SELECT * FROM roms WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<RomEntity>>

    @Query("SELECT * FROM roms WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 50")
    fun observeHistory(): Flow<List<RomEntity>>

    @Query("SELECT consoleId, COUNT(*) AS total FROM roms GROUP BY consoleId")
    fun observeConsoleCounts(): Flow<List<ConsoleCountTuple>>

    @Query("SELECT * FROM roms WHERE id = :id LIMIT 1")
    fun observeRomById(id: String): Flow<RomEntity?>

    @Query("SELECT * FROM roms WHERE id = :id LIMIT 1")
    suspend fun getRomById(id: String): RomEntity?

    @Query("SELECT * FROM roms")
    suspend fun getAllSnapshot(): List<RomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(roms: List<RomEntity>)

    @Query("DELETE FROM roms")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceCatalogPreservingUserState(newRoms: List<RomEntity>) {
        val existingByUri = getAllSnapshot().associateBy { it.documentUri }
        val merged = newRoms.map { incoming ->
            val prev = existingByUri[incoming.documentUri]
            if (prev != null) {
                incoming.copy(
                    isFavorite = prev.isFavorite,
                    lastPlayedAt = prev.lastPlayedAt,
                    playCount = prev.playCount
                )
            } else {
                incoming
            }
        }
        clearAll()
        if (merged.isNotEmpty()) {
            insertAll(merged)
        }
    }

    @Query("UPDATE roms SET isFavorite = :isFavorite WHERE id = :romId")
    suspend fun setFavorite(romId: String, isFavorite: Boolean)

    @Query("UPDATE roms SET lastPlayedAt = :timestamp, playCount = playCount + 1, lastVerifiedAt = :timestamp WHERE id = :romId")
    suspend fun recordAccess(romId: String, timestamp: Long)

    @Query("UPDATE roms SET lastVerifiedAt = :timestamp WHERE id = :romId")
    suspend fun updateVerifiedAt(romId: String, timestamp: Long)

    @Query("UPDATE roms SET lastPlayedAt = 0, playCount = 0")
    suspend fun clearHistory()
}
