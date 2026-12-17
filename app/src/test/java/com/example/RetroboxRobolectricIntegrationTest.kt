package com.example

import android.content.Context
import android.view.KeyEvent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.EngineConfigEntity
import com.example.data.local.RetroboxDatabase
import com.example.data.local.RomEntity
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.CoreAvailability
import com.example.domain.model.RetroButton
import com.example.emulation.NativeLibretroBridge
import com.example.input.DualShockControllerManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h720dp-land")
class RetroboxRobolectricIntegrationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `room database persists catalog, favorites, play history and engine configs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, RetroboxDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val romDao = db.romDao()
            val engineDao = db.engineConfigDao()

            val rom1 = RomEntity(
                id = "rom_nes_1",
                title = "Super Mario Bros",
                fileName = "Super Mario Bros.nes",
                consoleId = ConsoleSystem.NES.id,
                documentUri = "content://usb/SuperMarioBros.nes",
                coverUri = null,
                sizeBytes = 40_976L,
                extension = "nes",
                relativeFolder = "ROMS/NES"
            )
            val rom2 = RomEntity(
                id = "rom_ps1_1",
                title = "Ridge Racer",
                fileName = "Ridge Racer.chd",
                consoleId = ConsoleSystem.PLAYSTATION_1.id,
                documentUri = "content://usb/RidgeRacer.chd",
                coverUri = null,
                sizeBytes = 350_000_000L,
                extension = "chd",
                relativeFolder = "ROMS/PS1"
            )

            romDao.replaceCatalogPreservingUserState(listOf(rom1, rom2))
            assertEquals(2, romDao.observeAllRoms().first().size)

            romDao.setFavorite("rom_nes_1", true)
            assertEquals(1, romDao.observeFavorites().first().size)

            romDao.recordAccess("rom_ps1_1", 123456789L)
            val history = romDao.observeHistory().first()
            assertEquals(1, history.size)
            assertEquals("rom_ps1_1", history.first().id)
            assertEquals(1, history.first().playCount)

            // Re-scan preserving favorite and play history state
            romDao.replaceCatalogPreservingUserState(listOf(rom1.copy(isFavorite = false), rom2))
            val reloadedFavs = romDao.observeFavorites().first()
            assertEquals(1, reloadedFavs.size)
            assertEquals("rom_nes_1", reloadedFavs.first().id)

            engineDao.upsert(
                EngineConfigEntity(
                    consoleId = ConsoleSystem.SEGA_SATURN.id,
                    frameSkip = 2,
                    audioBufferMs = 64,
                    bilinearFilter = false,
                    maxMemoryMb = 240,
                    directSafStreaming = true
                )
            )
            val saturnCfg = engineDao.observeAll().first().find { it.consoleId == ConsoleSystem.SEGA_SATURN.id }
            assertNotNull(saturnCfg)
            assertEquals(2, saturnCfg?.frameSkip)
        } finally {
            db.close()
        }
    }

    @Test
    fun `dualshock controller manager builds accurate retroPad bitmask and releases keys`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = DualShockControllerManager(context)
        val mapping = RetroButton.defaultMap()

        manager.recordKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A))
        manager.recordKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_L1))
        manager.recordKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_THUMBL))
        manager.recordKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))

        val pressed = manager.buildRetroPadInputFrame(mapping)
        assertTrue((pressed.buttonMask and NativeLibretroBridge.BIT_A) != 0)
        assertTrue((pressed.buttonMask and NativeLibretroBridge.BIT_L) != 0)
        assertTrue((pressed.buttonMask and NativeLibretroBridge.BIT_L3) != 0)
        assertTrue((pressed.buttonMask and NativeLibretroBridge.BIT_RIGHT) != 0)
        assertFalse((pressed.buttonMask and NativeLibretroBridge.BIT_B) != 0)

        manager.recordKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_A))
        val afterRelease = manager.buildRetroPadInputFrame(mapping)
        assertFalse((afterRelease.buttonMask and NativeLibretroBridge.BIT_A) != 0)
        assertTrue((afterRelease.buttonMask and NativeLibretroBridge.BIT_L) != 0)
    }

    @Test
    fun `libretro bridge enforces single game slot and embeds all 10 license assets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bridge = NativeLibretroBridge(context)

        assertTrue(bridge.acquireSingleGameSlot("game_a"))
        assertEquals("game_a", bridge.activeSessionRomId.value)
        assertTrue(bridge.acquireSingleGameSlot("game_b"))
        assertEquals("game_b", bridge.activeSessionRomId.value)
        bridge.releaseSingleGameSlot()
        assertEquals(null, bridge.activeSessionRomId.value)

        // When nativeLibraryDir does not have .so in Robolectric JVM host, availability is never faked
        val statuses = bridge.inspectAllCores(emptyMap())
        assertEquals(12, statuses.size)
        if (!bridge.isBridgeLoaded) {
            assertTrue(statuses.all { it.availability == CoreAvailability.AWAITING_NATIVE_INTEGRATION })
        }

        val licenses = context.assets.list("licenses")?.toList().orEmpty()
        assertEquals(10, licenses.size)
        licenses.forEach { fileName ->
            val content = context.assets.open("licenses/$fileName").bufferedReader().use { it.readText() }
            assertTrue("Expected non-empty license $fileName", content.isNotBlank())
        }
    }

    @Test
    fun `bundled jniLibs contain all 10 real compiled libretro cores across 3 ABIs`() {
        val expectedCores = ConsoleSystem.entries.map { it.coreSpec.sharedLibraryName }.distinct()
        assertEquals(10, expectedCores.size)

        val abis = listOf("armeabi-v7a", "arm64-v8a", "x86_64")
        val jniLibsBase = File("src/main/jniLibs").let {
            if (it.exists()) it else File("app/src/main/jniLibs")
        }
        assertTrue("Missing jniLibs directory at ${jniLibsBase.absolutePath}", jniLibsBase.exists())

        abis.forEach { abi ->
            val abiDir = File(jniLibsBase, abi)
            assertTrue("Missing ABI dir $abi", abiDir.isDirectory)
            expectedCores.forEach { libName ->
                val soFile = File(abiDir, libName)
                assertTrue("Missing compiled core $abi/$libName", soFile.exists() && soFile.length() > 10_000L)
            }
        }
    }

    @Test
    fun `tv 16_9 widescreen ps5 interface supports controller navigation across all top bar sections`() {
        composeRule.waitForIdle()

        assertEquals(
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
            composeRule.activity.requestedOrientation
        )

        val enterNodes = composeRule.onAllNodesWithTag("splash_enter_button").fetchSemanticsNodes()
        if (enterNodes.isNotEmpty()) {
            composeRule.onNodeWithTag("splash_enter_button").performClick()
            composeRule.waitForIdle()
        }

        // PS5-style floating top bar (no mobile bottom bar)
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_library").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_consoles").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_favorites").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_history").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_usb").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_controller").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_engines").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("home_games_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("home_primary_cta").assertIsDisplayed()

        // R1 controller navigation cycles Home -> Library -> Consoles
        composeRule.runOnUiThread {
            composeRule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_R1))
            composeRule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_R1))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_search_input").assertIsDisplayed()

        composeRule.runOnUiThread {
            composeRule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_R1))
            composeRule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_R1))
        }
        composeRule.waitForIdle()

        // Horizontal console selection on TV
        composeRule.onNodeWithTag("console_open_library_button").assertIsDisplayed()
        composeRule.onNodeWithTag("console_card_nes").assertIsDisplayed()
        composeRule.onNodeWithTag("consoles_horizontal_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("console_card_snes"))
        composeRule.onNodeWithTag("console_card_snes").assertIsDisplayed()

        // START (Options) opens General Settings; Circle (BACK_B) returns
        composeRule.runOnUiThread {
            composeRule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_START))
            composeRule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_START))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("setting_autoscan"))
        composeRule.onNodeWithTag("setting_autoscan").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_engines").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("engines_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("engine_card_nes"))
        composeRule.onNodeWithTag("engine_card_nes").assertIsDisplayed()
    }
}
