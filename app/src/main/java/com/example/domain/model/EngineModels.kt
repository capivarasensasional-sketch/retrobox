package com.example.domain.model

enum class CoreAvailability(val labelPt: String) {
    READY("Integrado e Pronto"),
    EXPERIMENTAL_LOW_RAM("Experimental (1 GB RAM)"),
    AWAITING_NATIVE_INTEGRATION("Núcleo ausente para esta ABI")
}

data class EngineCoreStatus(
    val console: ConsoleSystem,
    val availability: CoreAvailability,
    val nativeBridgeLoaded: Boolean,
    val sharedLibFound: Boolean,
    val detectedAbi: String,
    val config: EngineConfig
)

data class EngineConfig(
    val consoleId: String,
    val frameSkip: Int = 0,
    val audioBufferMs: Int = 64,
    val bilinearFilter: Boolean = false,
    val maxMemoryMb: Int = 96,
    val directSafStreaming: Boolean = true
)

sealed class GameLaunchResult {
    data class AwaitingNativeCore(
        val rom: GameRom,
        val console: ConsoleSystem,
        val usbReadable: Boolean,
        val fileDescriptorVerified: Boolean,
        val reason: String
    ) : GameLaunchResult()

    data class UsbAccessError(
        val rom: GameRom,
        val message: String
    ) : GameLaunchResult()

    data class ReadyToLaunch(
        val rom: GameRom,
        val console: ConsoleSystem
    ) : GameLaunchResult()
}

data class AppSettings(
    val coverCacheLimitMb: Int = 16,
    val autoScanUsbOnBoot: Boolean = true,
    val lowMotionMode: Boolean = true,
    val overscanMarginDp: Int = 12,
    val showTechnicalBadges: Boolean = true
)
