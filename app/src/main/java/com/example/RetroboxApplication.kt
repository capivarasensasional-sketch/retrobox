package com.example

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.PreferencesRepository
import com.example.data.local.RetroboxDatabase
import com.example.data.local.RomRepository
import com.example.data.usb.SafRomScanner
import com.example.data.usb.UsbMonitor
import com.example.emulation.NativeLibretroBridge
import com.example.input.DualShockControllerManager

class RetroboxApplication : Application(), ImageLoaderFactory {

    lateinit var database: RetroboxDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var romRepository: RomRepository
        private set
    lateinit var safRomScanner: SafRomScanner
        private set
    lateinit var usbMonitor: UsbMonitor
        private set
    lateinit var controllerManager: DualShockControllerManager
        private set
    lateinit var libretroBridge: NativeLibretroBridge
        private set

    override fun onCreate() {
        super.onCreate()
        database = RetroboxDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        romRepository = RomRepository(
            romDao = database.romDao(),
            engineConfigDao = database.engineConfigDao()
        )
        safRomScanner = SafRomScanner(this)
        usbMonitor = UsbMonitor(this)
        controllerManager = DualShockControllerManager(this)
        libretroBridge = NativeLibretroBridge(this)
    }

    override fun newImageLoader(): ImageLoader {
        // Perfil otimizado para 1 GB RAM / 8 GB internos (projetor AL-S338):
        // cache de memória limitado a 16 MB, RGB_565 e cache em disco máximo de 24 MB.
        return ImageLoader.Builder(this)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .allowRgb565(true)
            .crossfade(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizeBytes(16 * 1024 * 1024)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("retrobox_covers"))
                    .maxSizeBytes(24L * 1024L * 1024L)
                    .build()
            }
            .build()
    }
}
