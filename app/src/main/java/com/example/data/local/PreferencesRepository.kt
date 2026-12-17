package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.RetroButton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.retroboxDataStore: DataStore<Preferences> by preferencesDataStore(name = "retrobox_prefs")

data class StoredUsbConfig(
    val treeUri: String? = null,
    val folderName: String = "",
    val lastScanEpochMs: Long = 0L
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val USB_TREE_URI = stringPreferencesKey("usb_tree_uri")
        val USB_FOLDER_NAME = stringPreferencesKey("usb_folder_name")
        val USB_LAST_SCAN_MS = longPreferencesKey("usb_last_scan_ms")

        val COVER_CACHE_LIMIT_MB = intPreferencesKey("cover_cache_limit_mb")
        val AUTO_SCAN_USB_BOOT = booleanPreferencesKey("auto_scan_usb_boot")
        val LOW_MOTION_MODE = booleanPreferencesKey("low_motion_mode")
        val OVERSCAN_MARGIN_DP = intPreferencesKey("overscan_margin_dp")
        val SHOW_TECH_BADGES = booleanPreferencesKey("show_tech_badges")

        val ANALOG_DEADZONE = floatPreferencesKey("analog_deadzone")

        fun buttonKey(button: RetroButton) = intPreferencesKey("btn_map_${button.id}")
    }

    val usbConfigFlow: Flow<StoredUsbConfig> = context.retroboxDataStore.data.map { prefs ->
        StoredUsbConfig(
            treeUri = prefs[Keys.USB_TREE_URI],
            folderName = prefs[Keys.USB_FOLDER_NAME] ?: "",
            lastScanEpochMs = prefs[Keys.USB_LAST_SCAN_MS] ?: 0L
        )
    }

    val appSettingsFlow: Flow<AppSettings> = context.retroboxDataStore.data.map { prefs ->
        AppSettings(
            coverCacheLimitMb = prefs[Keys.COVER_CACHE_LIMIT_MB] ?: 16,
            autoScanUsbOnBoot = prefs[Keys.AUTO_SCAN_USB_BOOT] ?: true,
            lowMotionMode = prefs[Keys.LOW_MOTION_MODE] ?: true,
            overscanMarginDp = prefs[Keys.OVERSCAN_MARGIN_DP] ?: 12,
            showTechnicalBadges = prefs[Keys.SHOW_TECH_BADGES] ?: true
        )
    }

    val buttonMappingFlow: Flow<Map<RetroButton, Int>> = context.retroboxDataStore.data.map { prefs ->
        RetroButton.entries.associateWith { button ->
            prefs[Keys.buttonKey(button)] ?: button.defaultKeyCode
        }
    }

    val analogDeadzoneFlow: Flow<Float> = context.retroboxDataStore.data.map { prefs ->
        prefs[Keys.ANALOG_DEADZONE] ?: 0.22f
    }

    suspend fun saveUsbConfig(treeUri: String, folderName: String, lastScanMs: Long) {
        context.retroboxDataStore.edit { prefs ->
            prefs[Keys.USB_TREE_URI] = treeUri
            prefs[Keys.USB_FOLDER_NAME] = folderName
            prefs[Keys.USB_LAST_SCAN_MS] = lastScanMs
        }
    }

    suspend fun clearUsbConfig() {
        context.retroboxDataStore.edit { prefs ->
            prefs.remove(Keys.USB_TREE_URI)
            prefs.remove(Keys.USB_FOLDER_NAME)
            prefs.remove(Keys.USB_LAST_SCAN_MS)
        }
    }

    suspend fun updateAppSettings(transform: (AppSettings) -> AppSettings) {
        context.retroboxDataStore.edit { prefs ->
            val current = AppSettings(
                coverCacheLimitMb = prefs[Keys.COVER_CACHE_LIMIT_MB] ?: 16,
                autoScanUsbOnBoot = prefs[Keys.AUTO_SCAN_USB_BOOT] ?: true,
                lowMotionMode = prefs[Keys.LOW_MOTION_MODE] ?: true,
                overscanMarginDp = prefs[Keys.OVERSCAN_MARGIN_DP] ?: 12,
                showTechnicalBadges = prefs[Keys.SHOW_TECH_BADGES] ?: true
            )
            val updated = transform(current)
            prefs[Keys.COVER_CACHE_LIMIT_MB] = updated.coverCacheLimitMb.coerceIn(8, 32)
            prefs[Keys.AUTO_SCAN_USB_BOOT] = updated.autoScanUsbOnBoot
            prefs[Keys.LOW_MOTION_MODE] = updated.lowMotionMode
            prefs[Keys.OVERSCAN_MARGIN_DP] = updated.overscanMarginDp.coerceIn(0, 32)
            prefs[Keys.SHOW_TECH_BADGES] = updated.showTechnicalBadges
        }
    }

    suspend fun setButtonMapping(button: RetroButton, keyCode: Int) {
        context.retroboxDataStore.edit { prefs ->
            prefs[Keys.buttonKey(button)] = keyCode
        }
    }

    suspend fun resetButtonMappings() {
        context.retroboxDataStore.edit { prefs ->
            RetroButton.entries.forEach { prefs.remove(Keys.buttonKey(it)) }
            prefs[Keys.ANALOG_DEADZONE] = 0.22f
        }
    }

    suspend fun setAnalogDeadzone(deadzone: Float) {
        context.retroboxDataStore.edit { prefs ->
            prefs[Keys.ANALOG_DEADZONE] = deadzone.coerceIn(0.05f, 0.50f)
        }
    }
}
