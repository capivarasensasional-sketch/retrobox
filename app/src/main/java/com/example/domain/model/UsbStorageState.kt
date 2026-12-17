package com.example.domain.model

sealed class UsbStorageState {
    data object NotConfigured : UsbStorageState()

    data class Scanning(
        val folderName: String,
        val scannedFiles: Int,
        val foundRoms: Int,
        val currentFolder: String
    ) : UsbStorageState()

    data class Connected(
        val treeUri: String,
        val folderName: String,
        val totalRoms: Int,
        val lastScanEpochMs: Long,
        val usbDeviceDetected: Boolean,
        val readModeNote: String = "Leitura direta do pendrive via SAF (sem cópia permanente)"
    ) : UsbStorageState()

    data class Disconnected(
        val previousFolderName: String,
        val treeUri: String,
        val reason: String
    ) : UsbStorageState()

    data class Error(
        val title: String,
        val message: String,
        val treeUri: String? = null
    ) : UsbStorageState()
}

data class UsbScanSummary(
    val totalRomsFound: Int,
    val coversMatched: Int,
    val skippedFiles: Int,
    val durationMs: Long,
    val perConsoleCounts: Map<String, Int>
)
