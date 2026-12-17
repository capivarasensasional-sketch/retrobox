package com.example

import com.example.domain.model.ConsoleSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetroboxDomainTest {

    @Test
    fun `all 12 retro consoles are registered`() {
        assertEquals(12, ConsoleSystem.entries.size)
        val expectedIds = setOf(
            "nes", "sms", "gb", "gw", "snes", "md",
            "gbc", "gba", "pce", "ps1", "saturn", "jaguar"
        )
        assertEquals(expectedIds, ConsoleSystem.entries.map { it.id }.toSet())
    }

    @Test
    fun `detectSystem resolves ambiguous extensions by folder name`() {
        assertEquals(
            ConsoleSystem.PLAYSTATION_1,
            ConsoleSystem.detectSystem(listOf("ROMS", "PS1"), "bin")
        )
        assertEquals(
            ConsoleSystem.MEGA_DRIVE,
            ConsoleSystem.detectSystem(listOf("ROMS", "Mega Drive"), "bin")
        )
        assertEquals(
            ConsoleSystem.SEGA_SATURN,
            ConsoleSystem.detectSystem(listOf("ROMS", "Saturn"), "chd")
        )
        assertEquals(
            ConsoleSystem.PC_ENGINE,
            ConsoleSystem.detectSystem(listOf("ROMS", "PC Engine"), "cue")
        )
    }

    @Test
    fun `detectSystem resolves unique extensions without console folder`() {
        assertEquals(ConsoleSystem.NES, ConsoleSystem.detectSystem(listOf("ROMS"), "nes"))
        assertEquals(ConsoleSystem.SNES, ConsoleSystem.detectSystem(listOf("ROMS"), "sfc"))
        assertEquals(ConsoleSystem.GAME_BOY_ADVANCE, ConsoleSystem.detectSystem(listOf("ROMS"), "gba"))
        assertEquals(ConsoleSystem.GAME_AND_WATCH, ConsoleSystem.detectSystem(listOf("ROMS"), "mgw"))
        assertEquals(ConsoleSystem.ATARI_JAGUAR, ConsoleSystem.detectSystem(listOf("ROMS"), "j64"))
        assertNull(ConsoleSystem.detectSystem(listOf("ROMS"), "txt"))
    }
}
