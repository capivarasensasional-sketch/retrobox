package com.example.ui

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.example.RetroboxApplication
import com.example.data.usb.UsbHardwareInfo
import com.example.domain.model.AppSettings
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.ControllerDeviceStatus
import com.example.domain.model.CoreAvailability
import com.example.domain.model.EngineConfig
import com.example.domain.model.EngineCoreStatus
import com.example.domain.model.GameLaunchResult
import com.example.domain.model.GameRom
import com.example.domain.model.LiveInputSnapshot
import com.example.domain.model.RetroButton
import com.example.domain.model.UsbScanSummary
import com.example.domain.model.UsbStorageState
import com.example.emulation.NativeLibretroBridge
import com.example.input.DualShockControllerManager
import com.example.ui.screens.ActiveEmulationUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class SystemMemoryStats(
    val usedRamMb: Long,
    val totalRamMb: Long,
    val availableInternalMb: Long,
    val totalInternalMb: Long,
    val primaryAbi: String,
    val supportedAbis: List<String>
)

class RetroboxViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RetroboxApplication
    private val romRepo = app.romRepository
    private val prefsRepo = app.preferencesRepository
    private val scanner = app.safRomScanner
    private val usbMonitor = app.usbMonitor
    private val controllerManager = app.controllerManager
    private val libretroBridge = app.libretroBridge

    private val tempRomDir = File(app.cacheDir, "retrobox_tmp_rom")

    private val _usbState = MutableStateFlow<UsbStorageState>(UsbStorageState.NotConfigured)
    val usbState: StateFlow<UsbStorageState> = _usbState.asStateFlow()

    private val _lastScanSummary = MutableStateFlow<UsbScanSummary?>(null)
    val lastScanSummary: StateFlow<UsbScanSummary?> = _lastScanSummary.asStateFlow()

    private val _bootComplete = MutableStateFlow(false)
    val bootComplete: StateFlow<Boolean> = _bootComplete.asStateFlow()

    private val _selectedConsoleFilter = MutableStateFlow<String?>(null)
    val selectedConsoleFilter: StateFlow<String?> = _selectedConsoleFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _remappingTarget = MutableStateFlow<RetroButton?>(null)
    val remappingTarget: StateFlow<RetroButton?> = _remappingTarget.asStateFlow()

    private val _launchModalState = MutableStateFlow<GameLaunchResult?>(null)
    val launchModalState: StateFlow<GameLaunchResult?> = _launchModalState.asStateFlow()

    private val _activeEmulationSession = MutableStateFlow<ActiveEmulationUiState?>(null)
    val activeEmulationSession: StateFlow<ActiveEmulationUiState?> = _activeEmulationSession.asStateFlow()

    private val _navigateToEmulation = MutableStateFlow(false)
    val navigateToEmulation: StateFlow<Boolean> = _navigateToEmulation.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    val usbHardwareInfo: StateFlow<UsbHardwareInfo> = usbMonitor.hardwareInfo
    val controllerStatus: StateFlow<ControllerDeviceStatus> = controllerManager.deviceStatus
    val liveInput: StateFlow<LiveInputSnapshot> = controllerManager.liveSnapshot

    val allRoms: StateFlow<List<GameRom>> = romRepo.allRoms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<GameRom>> = romRepo.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<GameRom>> = romRepo.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val consoleCounts: StateFlow<Map<String, Int>> = romRepo.consoleCounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val appSettings: StateFlow<AppSettings> = prefsRepo.appSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val buttonMapping: StateFlow<Map<RetroButton, Int>> = prefsRepo.buttonMappingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RetroButton.defaultMap())

    val analogDeadzone: StateFlow<Float> = prefsRepo.analogDeadzoneFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.22f)

    val engineConfigs: StateFlow<Map<String, EngineConfig>> = romRepo.engineConfigs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val coreStatuses: StateFlow<List<EngineCoreStatus>> = engineConfigs
        .combine(MutableStateFlow(Unit)) { configs, _ ->
            libretroBridge.inspectAllCores(configs)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            libretroBridge.inspectAllCores(emptyMap())
        )

    val filteredLibraryRoms: StateFlow<List<GameRom>> = combine(
        allRoms,
        selectedConsoleFilter,
        searchQuery
    ) { roms, consoleId, query ->
        val trimmed = query.trim()
        roms.filter { rom ->
            val matchesConsole = consoleId == null || rom.consoleId == consoleId
            val matchesQuery = trimmed.isEmpty() ||
                rom.title.contains(trimmed, ignoreCase = true) ||
                rom.fileName.contains(trimmed, ignoreCase = true)
            matchesConsole && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        initializeSystem()
    }

    private fun initializeSystem() {
        viewModelScope.launch {
            scanner.clearTempRomCache(tempRomDir)
            romRepo.ensureDefaultEngineConfigs()
            controllerManager.startListening()
            usbMonitor.startMonitoring { attached ->
                viewModelScope.launch {
                    if (!attached) {
                        handleUsbDetachedEvent()
                    } else {
                        verifyOrRescanSavedUsb()
                    }
                }
            }

            val savedUsb = prefsRepo.usbConfigFlow.first()
            val settings = prefsRepo.appSettingsFlow.first()
            if (!savedUsb.treeUri.isNullOrBlank()) {
                val (accessible, folderName) = scanner.isTreeAccessible(savedUsb.treeUri)
                if (accessible) {
                    if (settings.autoScanUsbOnBoot) {
                        scanSafFolder(savedUsb.treeUri)
                    } else {
                        val existingCount = romRepo.allRoms.first().size
                        _usbState.value = UsbStorageState.Connected(
                            treeUri = savedUsb.treeUri,
                            folderName = folderName ?: savedUsb.folderName.ifEmpty { "ROMS" },
                            totalRoms = existingCount,
                            lastScanEpochMs = savedUsb.lastScanEpochMs,
                            usbDeviceDetected = usbMonitor.refresh().massStorageConnected
                        )
                    }
                } else {
                    _usbState.value = UsbStorageState.Disconnected(
                        previousFolderName = savedUsb.folderName.ifEmpty { "ROMS" },
                        treeUri = savedUsb.treeUri,
                        reason = "Pendrive desconectado ou permissão SAF revogada. Reconecte o pendrive FAT32 e toque em Atualizar."
                    )
                }
            } else {
                _usbState.value = UsbStorageState.NotConfigured
            }

            delay(750)
            _bootComplete.value = true
        }
    }

    fun finishBootImmediately() {
        _bootComplete.value = true
    }

    fun onUsbFolderSelected(treeUri: Uri) {
        viewModelScope.launch {
            scanner.takePersistableReadPermission(treeUri)
            scanSafFolder(treeUri.toString())
        }
    }

    fun rescanUsbLibrary() {
        viewModelScope.launch {
            val saved = prefsRepo.usbConfigFlow.first()
            val uri = saved.treeUri
            if (uri.isNullOrBlank()) {
                _usbState.value = UsbStorageState.NotConfigured
                _statusBannerMessage.value = "Selecione a pasta RETROBOX ou ROMS do pendrive primeiro."
                return@launch
            }
            scanSafFolder(uri)
        }
    }

    fun verifyPendriveConnection() {
        viewModelScope.launch {
            verifyOrRescanSavedUsb()
        }
    }

    fun clearUsbConfiguration() {
        viewModelScope.launch {
            prefsRepo.clearUsbConfig()
            romRepo.clearCatalog()
            _lastScanSummary.value = null
            _usbState.value = UsbStorageState.NotConfigured
            _statusBannerMessage.value = "Vínculo com pendrive removido."
        }
    }

    private suspend fun verifyOrRescanSavedUsb() {
        val saved = prefsRepo.usbConfigFlow.first()
        val uri = saved.treeUri ?: return
        val hw = usbMonitor.refresh()
        val (accessible, folderName) = scanner.isTreeAccessible(uri)
        if (accessible) {
            val count = romRepo.allRoms.first().size
            _usbState.value = UsbStorageState.Connected(
                treeUri = uri,
                folderName = folderName ?: saved.folderName.ifEmpty { "ROMS" },
                totalRoms = count,
                lastScanEpochMs = saved.lastScanEpochMs,
                usbDeviceDetected = hw.massStorageConnected
            )
        } else {
            _usbState.value = UsbStorageState.Disconnected(
                previousFolderName = saved.folderName.ifEmpty { "ROMS" },
                treeUri = uri,
                reason = "Pendrive não encontrado no barramento ou pasta inacessível."
            )
        }
    }

    private suspend fun handleUsbDetachedEvent() {
        val saved = prefsRepo.usbConfigFlow.first()
        val uri = saved.treeUri ?: return
        val (accessible, _) = scanner.isTreeAccessible(uri)
        if (!accessible) {
            _usbState.value = UsbStorageState.Disconnected(
                previousFolderName = saved.folderName.ifEmpty { "ROMS" },
                treeUri = uri,
                reason = "O pendrive USB foi removido. Reconecte-o para ler as ROMs."
            )
        }
    }

    private suspend fun scanSafFolder(treeUriString: String) {
        val saved = prefsRepo.usbConfigFlow.first()
        val initialFolder = saved.folderName.ifEmpty { "ROMS" }
        _usbState.value = UsbStorageState.Scanning(
            folderName = initialFolder,
            scannedFiles = 0,
            foundRoms = 0,
            currentFolder = initialFolder
        )

        val result = scanner.scanTree(treeUriString) { progress ->
            _usbState.value = UsbStorageState.Scanning(
                folderName = initialFolder,
                scannedFiles = progress.scannedFiles,
                foundRoms = progress.foundRoms,
                currentFolder = progress.currentFolder
            )
        }

        result.onSuccess { scan ->
            romRepo.replaceCatalog(scan.roms)
            val now = System.currentTimeMillis()
            prefsRepo.saveUsbConfig(treeUriString, scan.folderName, now)
            _lastScanSummary.value = scan.summary
            val hw = usbMonitor.refresh()
            _usbState.value = UsbStorageState.Connected(
                treeUri = treeUriString,
                folderName = scan.folderName,
                totalRoms = scan.roms.size,
                lastScanEpochMs = now,
                usbDeviceDetected = hw.massStorageConnected
            )
            _statusBannerMessage.value = if (scan.roms.isEmpty()) {
                "Pasta '${scan.folderName}' lida, mas nenhuma ROM compatível foi encontrada."
            } else {
                "Biblioteca atualizada: ${scan.roms.size} jogos detectados no pendrive."
            }
        }.onFailure { err ->
            val msg = err.message ?: "Erro desconhecido ao acessar a pasta via SAF."
            val isDisconnected = msg.contains("desconectado", ignoreCase = true) ||
                msg.contains("inacessível", ignoreCase = true) ||
                err is SecurityException
            _usbState.value = if (isDisconnected && !saved.treeUri.isNullOrBlank()) {
                UsbStorageState.Disconnected(
                    previousFolderName = saved.folderName.ifEmpty { "ROMS" },
                    treeUri = treeUriString,
                    reason = "Pendrive desconectado ou sem permissão de leitura. Selecione a pasta novamente."
                )
            } else {
                UsbStorageState.Error(
                    title = "Falha na leitura do pendrive",
                    message = msg,
                    treeUri = treeUriString
                )
            }
        }
    }

    fun setLibraryConsoleFilter(consoleId: String?) {
        _selectedConsoleFilter.value = consoleId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(rom: GameRom) {
        viewModelScope.launch {
            romRepo.toggleFavorite(rom.id, rom.isFavorite)
        }
    }

    fun launchGame(rom: GameRom) {
        viewModelScope.launch {
            val console = rom.console
            if (console == null) {
                _launchModalState.value = GameLaunchResult.UsbAccessError(
                    rom = rom,
                    message = "Sistema '${rom.consoleId}' não reconhecido."
                )
                return@launch
            }

            if (rom.sizeBytes > 4_294_967_295L) {
                _launchModalState.value = GameLaunchResult.UsbAccessError(
                    rom = rom,
                    message = "O arquivo excede o limite de 4 GB do sistema de arquivos FAT32."
                )
                return@launch
            }

            val corePath = libretroBridge.coreSharedLibraryPath(console)
            if (!libretroBridge.isBridgeLoaded || corePath == null) {
                _launchModalState.value = GameLaunchResult.AwaitingNativeCore(
                    rom = rom,
                    console = console,
                    usbReadable = false,
                    fileDescriptorVerified = false,
                    reason = "Núcleo nativo ${console.coreSpec.sharedLibraryName} não encontrado para a ABI ${libretroBridge.primaryAbi}."
                )
                return@launch
            }

            // Garante somente 1 jogo ativo por vez (1 GB RAM)
            libretroBridge.acquireSingleGameSlot(rom.id)
            controllerManager.clearGameplayState()

            val cfg = engineConfigs.value[console.id] ?: EngineConfig(
                consoleId = console.id,
                frameSkip = if (console == ConsoleSystem.SEGA_SATURN) 1 else 0,
                maxMemoryMb = console.coreSpec.recommendedRamMb
            )
            val (sysDir, saveDir) = libretroBridge.ensureSystemAndSaveDirs()
            val savedUsb = prefsRepo.usbConfigFlow.first()

            // Sincroniza BIOS opcionais de RETROBOX/CONFIG ou BIOS/ se existirem
            scanner.syncBiosIfPresent(savedUsb.treeUri, sysDir)

            val loadStatus = withContext(Dispatchers.IO) {
                val initCode = libretroBridge.nativeLoadCore(
                    coreSoPath = corePath,
                    systemDirPath = sysDir.absolutePath,
                    saveDirPath = saveDir.absolutePath,
                    frameSkip = cfg.frameSkip,
                    bilinearFilter = cfg.bilinearFilter
                )
                if (initCode != NativeLibretroBridge.RETROBOX_OK) {
                    return@withContext Result.failure<Unit>(
                        IllegalStateException(libretroBridge.nativeGetLastError().ifBlank {
                            "Erro ao inicializar núcleo nativo ($initCode)."
                        })
                    )
                }

                val needsFullPath = libretroBridge.nativeCoreNeedsFullPath() ||
                    rom.extension.equals("cue", ignoreCase = true) ||
                    rom.sizeBytes > 128L * 1024L * 1024L

                val romLoadCode = if (!needsFullPath) {
                    val pfdRes = scanner.openRomParcelFileDescriptor(rom.documentUri)
                    if (pfdRes.isFailure) {
                        libretroBridge.nativeUnloadGame()
                        return@withContext Result.failure<Unit>(
                            pfdRes.exceptionOrNull() ?: IllegalStateException("Pendrive indisponível.")
                        )
                    }
                    pfdRes.getOrThrow().use { pfd ->
                        libretroBridge.nativeLoadGameFromFd(pfd.fd, rom.fileName)
                    }
                } else {
                    val staged = scanner.stageRomWithCompanionsToTempCache(
                        treeUriString = savedUsb.treeUri,
                        rom = rom,
                        tempDir = tempRomDir
                    )
                    if (staged.isFailure) {
                        libretroBridge.nativeUnloadGame()
                        return@withContext Result.failure<Unit>(
                            staged.exceptionOrNull() ?: IllegalStateException("Falha ao preparar arquivo temporário.")
                        )
                    }
                    libretroBridge.nativeLoadGameFromPath(staged.getOrThrow().absolutePath)
                }

                if (romLoadCode != NativeLibretroBridge.RETROBOX_OK) {
                    val err = libretroBridge.nativeGetLastError().ifBlank {
                        "Não foi possível abrir a ROM no núcleo ${console.coreSpec.coreName}."
                    }
                    libretroBridge.nativeUnloadGame()
                    scanner.clearTempRomCache(tempRomDir)
                    return@withContext Result.failure<Unit>(IllegalStateException(err))
                }

                // Carrega SRAM automática do pendrive (RETROBOX/SAVES/<id>.srm) se existir
                val sramBytes = scanner.readSaveBytes(savedUsb.treeUri, "${rom.id}.srm", saveDir)
                if (sramBytes != null && sramBytes.isNotEmpty()) {
                    libretroBridge.nativeLoadSramBytes(sramBytes)
                }
                Result.success(Unit)
            }

            loadStatus.onSuccess {
                romRepo.recordRomAccess(rom.id)
                _activeEmulationSession.value = ActiveEmulationUiState(
                    rom = rom,
                    console = console,
                    isPaused = false
                )
                _navigateToEmulation.value = true
            }.onFailure { err ->
                libretroBridge.releaseSingleGameSlot()
                scanner.clearTempRomCache(tempRomDir)
                _launchModalState.value = GameLaunchResult.UsbAccessError(
                    rom = rom,
                    message = err.message ?: "Erro ao iniciar o jogo."
                )
            }
        }
    }

    fun consumeEmulationNavigation() {
        _navigateToEmulation.value = false
    }

    fun toggleEmulationPause() {
        val current = _activeEmulationSession.value ?: return
        val nextPaused = !current.isPaused
        libretroBridge.nativeSetPaused(nextPaused)
        _activeEmulationSession.value = current.copy(isPaused = nextPaused, statusNotice = null)
    }

    fun saveStateToSlot(slot: Int) {
        val current = _activeEmulationSession.value ?: return
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { libretroBridge.nativeSaveStateBytes() }
            if (bytes == null || bytes.isEmpty()) {
                _activeEmulationSession.value = current.copy(
                    statusNotice = "Este núcleo/jogo não suportou Save State no momento."
                )
                return@launch
            }
            val savedUsb = prefsRepo.usbConfigFlow.first()
            val (_, saveDir) = libretroBridge.ensureSystemAndSaveDirs()
            val wroteUsb = scanner.writeSaveBytes(
                treeUriString = savedUsb.treeUri,
                saveFileName = "${current.rom.id}.state$slot",
                bytes = bytes,
                localFallbackDir = saveDir
            )
            _activeEmulationSession.value = current.copy(
                statusNotice = if (wroteUsb) {
                    "Estado salvo no pendrive (SAVES/${current.rom.id}.state$slot)."
                } else {
                    "Estado salvo localmente no Slot $slot."
                }
            )
        }
    }

    fun loadStateFromSlot(slot: Int) {
        val current = _activeEmulationSession.value ?: return
        viewModelScope.launch {
            val savedUsb = prefsRepo.usbConfigFlow.first()
            val (_, saveDir) = libretroBridge.ensureSystemAndSaveDirs()
            val bytes = scanner.readSaveBytes(
                treeUriString = savedUsb.treeUri,
                saveFileName = "${current.rom.id}.state$slot",
                localFallbackDir = saveDir
            )
            if (bytes == null || bytes.isEmpty()) {
                _activeEmulationSession.value = current.copy(
                    statusNotice = "Nenhum arquivo de Save State encontrado no Slot $slot."
                )
                return@launch
            }
            val ok = withContext(Dispatchers.IO) { libretroBridge.nativeLoadStateBytes(bytes) }
            _activeEmulationSession.value = current.copy(
                statusNotice = if (ok) {
                    "Save State do Slot $slot restaurado."
                } else {
                    "Save State incompatível com esta versão do núcleo."
                }
            )
        }
    }

    fun resetActiveGame() {
        val current = _activeEmulationSession.value ?: return
        libretroBridge.nativeResetGame()
        libretroBridge.nativeSetPaused(false)
        _activeEmulationSession.value = current.copy(isPaused = false, statusNotice = null)
    }

    fun exitActiveGame(onDone: () -> Unit) {
        val current = _activeEmulationSession.value
        viewModelScope.launch {
            if (current != null) {
                val sram = withContext(Dispatchers.IO) { libretroBridge.nativeSaveSramBytes() }
                if (sram != null && sram.isNotEmpty()) {
                    val savedUsb = prefsRepo.usbConfigFlow.first()
                    val (_, saveDir) = libretroBridge.ensureSystemAndSaveDirs()
                    scanner.writeSaveBytes(
                        treeUriString = savedUsb.treeUri,
                        saveFileName = "${current.rom.id}.srm",
                        bytes = sram,
                        localFallbackDir = saveDir
                    )
                }
            }
            withContext(Dispatchers.IO) {
                libretroBridge.releaseSingleGameSlot()
                scanner.clearTempRomCache(tempRomDir)
            }
            controllerManager.clearGameplayState()
            _activeEmulationSession.value = null
            onDone()
        }
    }

    fun forwardGameplayKeyEvent(event: KeyEvent): Boolean {
        val session = _activeEmulationSession.value ?: return false
        controllerManager.recordKeyEvent(event)

        if (event.action == KeyEvent.ACTION_DOWN) {
            val mapped = controllerManager.resolveMappedButton(event.keyCode, buttonMapping.value)
            if (mapped == RetroButton.MENU) {
                toggleEmulationPause()
                return true
            }
            if (session.isPaused) {
                return false
            }
        }

        if (session.isPaused) return false

        val frame = controllerManager.buildRetroPadInputFrame(buttonMapping.value)
        libretroBridge.nativeSetInputState(
            port = 0,
            buttonMask = frame.buttonMask,
            leftX = frame.leftX,
            leftY = frame.leftY,
            rightX = frame.rightX,
            rightY = frame.rightY
        )
        return true
    }

    fun forwardGameplayMotionEvent(event: MotionEvent): Boolean {
        val session = _activeEmulationSession.value ?: return false
        val nav = controllerManager.recordMotionEvent(event, analogDeadzone.value)
        if (session.isPaused) {
            return nav != null
        }
        val frame = controllerManager.buildRetroPadInputFrame(buttonMapping.value)
        libretroBridge.nativeSetInputState(
            port = 0,
            buttonMask = frame.buttonMask,
            leftX = frame.leftX,
            leftY = frame.leftY,
            rightX = frame.rightX,
            rightY = frame.rightY
        )
        return true
    }

    fun dismissLaunchModal() {
        libretroBridge.releaseSingleGameSlot()
        _launchModalState.value = null
    }

    fun clearHistory() {
        viewModelScope.launch {
            romRepo.clearHistory()
            _statusBannerMessage.value = "Histórico de jogos limpo."
        }
    }

    fun startRemapping(button: RetroButton) {
        _remappingTarget.value = button
    }

    fun cancelRemapping() {
        _remappingTarget.value = null
    }

    fun handleControllerKeyEvent(event: KeyEvent): RetroButton? {
        controllerManager.recordKeyEvent(event)
        if (event.action != KeyEvent.ACTION_DOWN) return null

        val target = _remappingTarget.value
        if (target != null) {
            if (event.keyCode != KeyEvent.KEYCODE_BACK && event.keyCode != KeyEvent.KEYCODE_ESCAPE) {
                viewModelScope.launch {
                    prefsRepo.setButtonMapping(target, event.keyCode)
                    _remappingTarget.value = null
                    _statusBannerMessage.value =
                        "Botão '${target.labelPt}' mapeado para ${DualShockControllerManager.formatKeyCodeName(event.keyCode)}."
                }
            } else {
                _remappingTarget.value = null
            }
            return null
        }

        return controllerManager.resolveMappedButton(event.keyCode, buttonMapping.value)
    }

    fun handleControllerMotionEvent(event: MotionEvent): RetroButton? {
        return controllerManager.recordMotionEvent(event, analogDeadzone.value)
    }

    fun resetControllerMappings() {
        viewModelScope.launch {
            prefsRepo.resetButtonMappings()
            _statusBannerMessage.value = "Mapeamento padrão do DualShock 4 restaurado."
        }
    }

    fun updateAnalogDeadzone(value: Float) {
        viewModelScope.launch {
            prefsRepo.setAnalogDeadzone(value)
        }
    }

    fun updateEngineConfig(config: EngineConfig) {
        viewModelScope.launch {
            romRepo.saveEngineConfig(config)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            prefsRepo.updateAppSettings(transform)
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearImageCache() {
        val loader = app.imageLoader
        loader.memoryCache?.clear()
        loader.diskCache?.clear()
        _statusBannerMessage.value = "Cache de capas reduzidas limpo."
    }

    suspend fun checkRomSavePresence(romId: String): Pair<Boolean, Boolean> = withContext(Dispatchers.IO) {
        val savedUsb = prefsRepo.usbConfigFlow.first()
        val (_, saveDir) = libretroBridge.ensureSystemAndSaveDirs()
        val hasSramLocal = File(saveDir, "$romId.srm").exists()
        val hasStateLocal = File(saveDir, "$romId.state1").exists()
        if (hasSramLocal && hasStateLocal) return@withContext true to true
        val hasSram = hasSramLocal || scanner.readSaveBytes(savedUsb.treeUri, "$romId.srm", saveDir) != null
        val hasState = hasStateLocal || scanner.readSaveBytes(savedUsb.treeUri, "$romId.state1", saveDir) != null
        hasSram to hasState
    }

    fun clearBannerMessage() {
        _statusBannerMessage.value = null
    }

    fun readSystemMemoryStats(): SystemMemoryStats {
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalInternalMb = (stat.blockCountLong * stat.blockSizeLong) / (1024L * 1024L)
        val availInternalMb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)

        return SystemMemoryStats(
            usedRamMb = usedRamMb,
            totalRamMb = totalRamMb,
            availableInternalMb = availInternalMb,
            totalInternalMb = totalInternalMb,
            primaryAbi = libretroBridge.primaryAbi,
            supportedAbis = libretroBridge.supportedAbis
        )
    }

    override fun onCleared() {
        super.onCleared()
        usbMonitor.stopMonitoring()
        controllerManager.stopListening()
        libretroBridge.releaseSingleGameSlot()
        scanner.clearTempRomCache(tempRomDir)
    }
}
