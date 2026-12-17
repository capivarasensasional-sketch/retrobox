package com.example.data.local

import com.example.domain.model.ConsoleSystem
import com.example.domain.model.EngineConfig
import com.example.domain.model.GameRom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RomRepository(
    private val romDao: RomDao,
    private val engineConfigDao: EngineConfigDao
) {
    val allRoms: Flow<List<GameRom>> = romDao.observeAllRoms().map { list ->
        list.map { it.toDomain() }
    }

    val favorites: Flow<List<GameRom>> = romDao.observeFavorites().map { list ->
        list.map { it.toDomain() }
    }

    val history: Flow<List<GameRom>> = romDao.observeHistory().map { list ->
        list.map { it.toDomain() }
    }

    val consoleCounts: Flow<Map<String, Int>> = romDao.observeConsoleCounts().map { tuples ->
        tuples.associate { it.consoleId to it.total }
    }

    val engineConfigs: Flow<Map<String, EngineConfig>> = engineConfigDao.observeAll().map { entities ->
        entities.associate { it.consoleId to it.toDomain() }
    }

    fun observeRomsByConsole(consoleId: String): Flow<List<GameRom>> =
        romDao.observeRomsByConsole(consoleId).map { list -> list.map { it.toDomain() } }

    fun observeRomById(romId: String): Flow<GameRom?> =
        romDao.observeRomById(romId).map { it?.toDomain() }

    suspend fun getRomById(romId: String): GameRom? = romDao.getRomById(romId)?.toDomain()

    suspend fun replaceCatalog(roms: List<RomEntity>) {
        romDao.replaceCatalogPreservingUserState(roms)
    }

    suspend fun clearCatalog() {
        romDao.clearAll()
    }

    suspend fun toggleFavorite(romId: String, currentFavorite: Boolean) {
        romDao.setFavorite(romId, !currentFavorite)
    }

    suspend fun recordRomAccess(romId: String) {
        romDao.recordAccess(romId, System.currentTimeMillis())
    }

    suspend fun updateVerifiedTimestamp(romId: String) {
        romDao.updateVerifiedAt(romId, System.currentTimeMillis())
    }

    suspend fun clearHistory() {
        romDao.clearHistory()
    }

    suspend fun saveEngineConfig(config: EngineConfig) {
        engineConfigDao.upsert(EngineConfigEntity.fromDomain(config))
    }

    suspend fun ensureDefaultEngineConfigs() {
        ConsoleSystem.entries.forEach { console ->
            if (engineConfigDao.getByConsole(console.id) == null) {
                engineConfigDao.upsert(
                    EngineConfigEntity(
                        consoleId = console.id,
                        frameSkip = if (console == ConsoleSystem.SEGA_SATURN) 1 else 0,
                        audioBufferMs = 64,
                        bilinearFilter = false,
                        maxMemoryMb = console.coreSpec.recommendedRamMb,
                        directSafStreaming = true
                    )
                )
            }
        }
    }
}
