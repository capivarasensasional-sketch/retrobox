package com.example

import android.view.KeyEvent
import com.example.domain.model.ConsoleSystem
import com.example.domain.model.RetroButton
import com.example.emulation.NativeLibretroBridge
import com.example.input.DualShockControllerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RetroboxCoreDomainTest {

    @Test
    fun `all 12 consoles have unique ids and valid libretro specs`() {
        assertEquals(12, ConsoleSystem.entries.size)
        val ids = ConsoleSystem.entries.map { it.id }.toSet()
        assertEquals(12, ids.size)

        ConsoleSystem.entries.forEach { console ->
            assertTrue(console.coreSpec.sharedLibraryName.startsWith("libretro_"))
            assertTrue(console.coreSpec.sharedLibraryName.endsWith(".so"))
            assertTrue(console.coreSpec.recommendedRamMb > 0)
        }

        // Apenas Saturn e Jaguar são marcados como experimentais para 1 GB RAM
        val experimental = ConsoleSystem.entries.filter { it.coreSpec.isExperimentalOnLowRam }
        assertEquals(
            setOf(ConsoleSystem.SEGA_SATURN, ConsoleSystem.ATARI_JAGUAR),
            experimental.toSet()
        )
    }

    @Test
    fun `detectSystem disambiguates shared extensions using folder hierarchy`() {
        assertEquals(
            ConsoleSystem.PLAYSTATION_1,
            ConsoleSystem.detectSystem(listOf("ROMS", "PS1", "Metal Gear"), "cue")
        )
        assertEquals(
            ConsoleSystem.SEGA_SATURN,
            ConsoleSystem.detectSystem(listOf("ROMS", "Saturn"), "chd")
        )
        assertEquals(
            ConsoleSystem.MEGA_DRIVE,
            ConsoleSystem.detectSystem(listOf("ROMS", "Mega Drive"), "bin")
        )
        assertEquals(
            ConsoleSystem.PC_ENGINE,
            ConsoleSystem.detectSystem(listOf("ROMS", "PC Engine"), "pce")
        )
        assertEquals(
            ConsoleSystem.GAME_AND_WATCH,
            ConsoleSystem.detectSystem(emptyList(), "mgw")
        )
        assertEquals(
            ConsoleSystem.ATARI_JAGUAR,
            ConsoleSystem.detectSystem(emptyList(), "j64")
        )
        assertNull(ConsoleSystem.detectSystem(emptyList(), "txt"))
    }

    @Test
    fun `retroButton default map covers DualShock 4 controls`() {
        val defaults = RetroButton.defaultMap()
        assertEquals(KeyEvent.KEYCODE_BUTTON_A, defaults[RetroButton.CONFIRM_A])
        assertEquals(KeyEvent.KEYCODE_BUTTON_B, defaults[RetroButton.BACK_B])
        assertEquals(KeyEvent.KEYCODE_BUTTON_X, defaults[RetroButton.ACTION_X])
        assertEquals(KeyEvent.KEYCODE_BUTTON_Y, defaults[RetroButton.ACTION_Y])
        assertEquals(KeyEvent.KEYCODE_BUTTON_L1, defaults[RetroButton.L1])
        assertEquals(KeyEvent.KEYCODE_BUTTON_R1, defaults[RetroButton.R1])
        assertEquals(KeyEvent.KEYCODE_BUTTON_L2, defaults[RetroButton.L2])
        assertEquals(KeyEvent.KEYCODE_BUTTON_R2, defaults[RetroButton.R2])
        assertEquals(KeyEvent.KEYCODE_BUTTON_START, defaults[RetroButton.START])
        assertEquals(KeyEvent.KEYCODE_BUTTON_SELECT, defaults[RetroButton.SELECT])
        assertFalse(defaults.isEmpty())
    }

    @Test
    fun `formatKeyCodeName returns readable labels`() {
        assertTrue(
            DualShockControllerManager.formatKeyCodeName(KeyEvent.KEYCODE_BUTTON_A)
                .contains("Cruz", ignoreCase = true)
        )
        assertTrue(
            DualShockControllerManager.formatKeyCodeName(KeyEvent.KEYCODE_BUTTON_START)
                .contains("OPTIONS", ignoreCase = true)
        )
        assertNotNull(NativeLibretroBridge.RETROBOX_OK)
    }
}
