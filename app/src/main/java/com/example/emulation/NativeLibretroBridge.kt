package com.example.emulation

import android.content.Context
import android.os.Build
import android.view.Surface
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.CoreAvailability
import com.example.domain.model.EngineConfig
import com.example.domain.model.EngineCoreStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Ponte JNI/NDK real compatível com núcleos Libretro compilados nativamente.
 * Gerencia carregamento dinâmico via dlopen, renderização OpenGL ES 2.0,
 * áudio OpenSL ES, entrada DualShock 4, save states e SRAM.
 */
class NativeLibretroBridge(private val context: Context) {

    private val _activeSessionRomId = MutableStateFlow<String?>(null)
    val activeSessionRomId: StateFlow<String?> = _activeSessionRomId.asStateFlow()

    val isBridgeLoaded: Boolean = try {
        System.loadLibrary("retrobox_libretro")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    val primaryAbi: String
        get() = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"

    val supportedAbis: List<String>
        get() = Build.SUPPORTED_ABIS.toList()

    fun coreSharedLibraryPath(console: ConsoleSystem): String? {
        val nativeDir = context.applicationInfo.nativeLibraryDir ?: return null
        val coreFile = File(nativeDir, console.coreSpec.sharedLibraryName)
        return if (coreFile.exists() && coreFile.canRead()) coreFile.absolutePath else null
    }

    fun isCoreSharedLibraryPresent(console: ConsoleSystem): Boolean =
        coreSharedLibraryPath(console) != null

    fun inspectCoreStatus(
        console: ConsoleSystem,
        config: EngineConfig
    ): EngineCoreStatus {
        val libPresent = isCoreSharedLibraryPresent(console)
        val availability = when {
            !isBridgeLoaded || !libPresent -> CoreAvailability.AWAITING_NATIVE_INTEGRATION
            console.coreSpec.isExperimentalOnLowRam -> CoreAvailability.EXPERIMENTAL_LOW_RAM
            else -> CoreAvailability.READY
        }
        return EngineCoreStatus(
            console = console,
            availability = availability,
            nativeBridgeLoaded = isBridgeLoaded,
            sharedLibFound = libPresent,
            detectedAbi = primaryAbi,
            config = config
        )
    }

    fun inspectAllCores(configs: Map<String, EngineConfig>): List<EngineCoreStatus> {
        return ConsoleSystem.entries.map { console ->
            val cfg = configs[console.id] ?: EngineConfig(
                consoleId = console.id,
                frameSkip = if (console == ConsoleSystem.SEGA_SATURN) 1 else 0,
                audioBufferMs = 64,
                bilinearFilter = false,
                maxMemoryMb = console.coreSpec.recommendedRamMb,
                directSafStreaming = true
            )
            inspectCoreStatus(console, cfg)
        }
    }

    fun acquireSingleGameSlot(romId: String): Boolean {
        if (_activeSessionRomId.value != null && _activeSessionRomId.value != romId) {
            releaseSingleGameSlot()
        }
        _activeSessionRomId.value = romId
        return true
    }

    fun releaseSingleGameSlot() {
        if (isBridgeLoaded) {
            runCatching { nativeUnloadGame() }
        }
        _activeSessionRomId.value = null
    }

    fun ensureSystemAndSaveDirs(): Pair<File, File> {
        val base = context.filesDir
        val sysDir = File(base, "retrobox_system").apply { mkdirs() }
        val saveDir = File(base, "retrobox_saves").apply { mkdirs() }
        return sysDir to saveDir
    }

    // ========================================================================
    // Métodos JNI nativos (implementados em retrobox_libretro_jni.cpp)
    // ========================================================================
    external fun nativeGetBridgeVersion(): String
    external fun nativeGetLastError(): String
    external fun nativeLoadCore(
        coreSoPath: String,
        systemDirPath: String,
        saveDirPath: String,
        frameSkip: Int,
        bilinearFilter: Boolean
    ): Int
    external fun nativeCoreNeedsFullPath(): Boolean
    external fun nativeLoadGameFromFd(fileDescriptor: Int, romVirtualPath: String): Int
    external fun nativeLoadGameFromPath(romFilePath: String): Int
    external fun nativeSetSurface(surface: Surface?, width: Int, height: Int)
    external fun nativeSetPaused(paused: Boolean)
    external fun nativeResetGame()
    external fun nativeRunSingleStep()
    external fun nativeUnloadGame()
    external fun nativeSetInputState(
        port: Int,
        buttonMask: Int,
        leftX: Int,
        leftY: Int,
        rightX: Int,
        rightY: Int
    )
    external fun nativeSaveStateBytes(): ByteArray?
    external fun nativeLoadStateBytes(stateData: ByteArray): Boolean
    external fun nativeSaveSramBytes(): ByteArray?
    external fun nativeLoadSramBytes(sramData: ByteArray): Boolean
    external fun nativeGetRenderedFrames(): Long
    external fun nativeGetFps(): Double

    companion object {
        const val RETROBOX_OK = 0

        // Bits padrão RetroPad (RETRO_DEVICE_ID_JOYPAD_*)
        const val BIT_B = 1 shl 0
        const val BIT_Y = 1 shl 1
        const val BIT_SELECT = 1 shl 2
        const val BIT_START = 1 shl 3
        const val BIT_UP = 1 shl 4
        const val BIT_DOWN = 1 shl 5
        const val BIT_LEFT = 1 shl 6
        const val BIT_RIGHT = 1 shl 7
        const val BIT_A = 1 shl 8
        const val BIT_X = 1 shl 9
        const val BIT_L = 1 shl 10
        const val BIT_R = 1 shl 11
        const val BIT_L2 = 1 shl 12
        const val BIT_R2 = 1 shl 13
        const val BIT_L3 = 1 shl 14
        const val BIT_R3 = 1 shl 15
    }
}
