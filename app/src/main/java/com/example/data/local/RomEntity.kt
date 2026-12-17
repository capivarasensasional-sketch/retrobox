package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.GameRom

@Entity(
    tableName = "roms",
    indices = [
        Index(value = ["consoleId"]),
        Index(value = ["isFavorite"]),
        Index(value = ["lastPlayedAt"])
    ]
)
data class RomEntity(
    @PrimaryKey val id: String,
    val title: String,
    val fileName: String,
    val consoleId: String,
    val documentUri: String,
    val coverUri: String?,
    val sizeBytes: Long,
    val extension: String,
    val relativeFolder: String,
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val playCount: Int = 0,
    val lastVerifiedAt: Long = 0L
) {
    fun toDomain(): GameRom = GameRom(
        id = id,
        title = title,
        fileName = fileName,
        consoleId = consoleId,
        documentUri = documentUri,
        coverUri = coverUri,
        sizeBytes = sizeBytes,
        extension = extension,
        relativeFolder = relativeFolder,
        isFavorite = isFavorite,
        lastPlayedAt = lastPlayedAt,
        playCount = playCount,
        lastVerifiedAt = lastVerifiedAt
    )

    companion object {
        fun fromDomain(rom: GameRom): RomEntity = RomEntity(
            id = rom.id,
            title = rom.title,
            fileName = rom.fileName,
            consoleId = rom.consoleId,
            documentUri = rom.documentUri,
            coverUri = rom.coverUri,
            sizeBytes = rom.sizeBytes,
            extension = rom.extension,
            relativeFolder = rom.relativeFolder,
            isFavorite = rom.isFavorite,
            lastPlayedAt = rom.lastPlayedAt,
            playCount = rom.playCount,
            lastVerifiedAt = rom.lastVerifiedAt
        )
    }
}
