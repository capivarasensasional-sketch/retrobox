package com.example.domain.model

data class GameRom(
    val id: String,
    val title: String,
    val fileName: String,
    val consoleId: String,
    val documentUri: String,
    val coverUri: String?,
    val sizeBytes: Long,
    val extension: String,
    val relativeFolder: String,
    val isFavorite: Boolean,
    val lastPlayedAt: Long,
    val playCount: Int,
    val lastVerifiedAt: Long
) {
    val console: ConsoleSystem?
        get() = ConsoleSystem.fromId(consoleId)

    val formattedSize: String
        get() = when {
            sizeBytes < 1024L -> "$sizeBytes B"
            sizeBytes < 1024L * 1024L -> "${sizeBytes / 1024L} KB"
            sizeBytes < 1024L * 1024L * 1024L -> String.format("%.1f MB", sizeBytes / (1024f * 1024f))
            else -> String.format("%.2f GB", sizeBytes / (1024f * 1024f * 1024f))
        }
}
