package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.EngineConfig

@Entity(tableName = "engine_configs")
data class EngineConfigEntity(
    @PrimaryKey val consoleId: String,
    val frameSkip: Int,
    val audioBufferMs: Int,
    val bilinearFilter: Boolean,
    val maxMemoryMb: Int,
    val directSafStreaming: Boolean
) {
    fun toDomain(): EngineConfig = EngineConfig(
        consoleId = consoleId,
        frameSkip = frameSkip,
        audioBufferMs = audioBufferMs,
        bilinearFilter = bilinearFilter,
        maxMemoryMb = maxMemoryMb,
        directSafStreaming = directSafStreaming
    )

    companion object {
        fun fromDomain(config: EngineConfig): EngineConfigEntity = EngineConfigEntity(
            consoleId = config.consoleId,
            frameSkip = config.frameSkip,
            audioBufferMs = config.audioBufferMs,
            bilinearFilter = config.bilinearFilter,
            maxMemoryMb = config.maxMemoryMb,
            directSafStreaming = config.directSafStreaming
        )
    }
}
