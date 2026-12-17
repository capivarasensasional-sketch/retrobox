package com.example.domain.model

data class LibretroCoreSpec(
    val coreId: String,
    val coreName: String,
    val sharedLibraryName: String,
    val recommendedRamMb: Int,
    val requiresBios: Boolean,
    val biosHint: String,
    val isExperimentalOnLowRam: Boolean = false,
    val supportedAbis: List<String> = listOf("armeabi-v7a", "arm64-v8a", "x86_64")
)

enum class ConsoleSystem(
    val id: String,
    val displayName: String,
    val shortName: String,
    val manufacturer: String,
    val releaseYear: Int,
    val accentHex: Long,
    val secondaryAccentHex: Long,
    val folderAliases: Set<String>,
    val extensions: Set<String>,
    val coreSpec: LibretroCoreSpec
) {
    NES(
        id = "nes",
        displayName = "Nintendo Entertainment System",
        shortName = "NES",
        manufacturer = "Nintendo",
        releaseYear = 1983,
        accentHex = 0xFFEF4444,
        secondaryAccentHex = 0xFFA855F7,
        folderAliases = setOf("nes", "fc", "famicom", "nintendo"),
        extensions = setOf("nes", "unf", "unif", "fds"),
        coreSpec = LibretroCoreSpec(
            coreId = "fceumm",
            coreName = "FCEUmm (Libretro)",
            sharedLibraryName = "libretro_fceumm.so",
            recommendedRamMb = 32,
            requiresBios = false,
            biosHint = "Sem BIOS obrigatória (.fds requer disksys.rom opcional)"
        )
    ),
    MASTER_SYSTEM(
        id = "sms",
        displayName = "Master System",
        shortName = "Master System",
        manufacturer = "Sega",
        releaseYear = 1985,
        accentHex = 0xFF00E5FF,
        secondaryAccentHex = 0xFF3B82F6,
        folderAliases = setOf("sms", "mastersystem", "master system", "master_system"),
        extensions = setOf("sms", "sg"),
        coreSpec = LibretroCoreSpec(
            coreId = "genesis_plus_gx",
            coreName = "Genesis Plus GX (Libretro)",
            sharedLibraryName = "libretro_genesis_plus_gx.so",
            recommendedRamMb = 48,
            requiresBios = false,
            biosHint = "BIOS opcional para região específica"
        )
    ),
    GAME_BOY(
        id = "gb",
        displayName = "Game Boy",
        shortName = "Game Boy",
        manufacturer = "Nintendo",
        releaseYear = 1989,
        accentHex = 0xFFA3E635,
        secondaryAccentHex = 0xFF00E5FF,
        folderAliases = setOf("gb", "gameboy", "game boy", "game_boy"),
        extensions = setOf("gb"),
        coreSpec = LibretroCoreSpec(
            coreId = "gambatte",
            coreName = "Gambatte (Libretro)",
            sharedLibraryName = "libretro_gambatte.so",
            recommendedRamMb = 24,
            requiresBios = false,
            biosHint = "Sem BIOS obrigatória"
        )
    ),
    GAME_AND_WATCH(
        id = "gw",
        displayName = "Game & Watch",
        shortName = "Game & Watch",
        manufacturer = "Nintendo",
        releaseYear = 1980,
        accentHex = 0xFFF59E0B,
        secondaryAccentHex = 0xFFA855F7,
        folderAliases = setOf("gw", "gameandwatch", "game & watch", "game_and_watch"),
        extensions = setOf("mgw"),
        coreSpec = LibretroCoreSpec(
            coreId = "gw",
            coreName = "GW-Libretro",
            sharedLibraryName = "libretro_gw.so",
            recommendedRamMb = 20,
            requiresBios = false,
            biosHint = "Sem BIOS necessária"
        )
    ),
    SNES(
        id = "snes",
        displayName = "Super Nintendo",
        shortName = "SNES",
        manufacturer = "Nintendo",
        releaseYear = 1990,
        accentHex = 0xFFA855F7,
        secondaryAccentHex = 0xFF00E5FF,
        folderAliases = setOf("snes", "sfc", "super nintendo", "super_nintendo", "superfamicom"),
        extensions = setOf("sfc", "smc", "swc", "fig"),
        coreSpec = LibretroCoreSpec(
            coreId = "snes9x2010",
            coreName = "Snes9x 2010 (Libretro)",
            sharedLibraryName = "libretro_snes9x.so",
            recommendedRamMb = 56,
            requiresBios = false,
            biosHint = "Sem BIOS obrigatória para a maioria das ROMs"
        )
    ),
    MEGA_DRIVE(
        id = "md",
        displayName = "Mega Drive",
        shortName = "Mega Drive",
        manufacturer = "Sega",
        releaseYear = 1988,
        accentHex = 0xFF38BDF8,
        secondaryAccentHex = 0xFFA855F7,
        folderAliases = setOf("md", "megadrive", "mega drive", "mega_drive", "genesis"),
        extensions = setOf("md", "gen", "smd", "bin"),
        coreSpec = LibretroCoreSpec(
            coreId = "genesis_plus_gx",
            coreName = "Genesis Plus GX (Libretro)",
            sharedLibraryName = "libretro_genesis_plus_gx.so",
            recommendedRamMb = 64,
            requiresBios = false,
            biosHint = "Sem BIOS obrigatória para cartuchos"
        )
    ),
    GAME_BOY_COLOR(
        id = "gbc",
        displayName = "Game Boy Color",
        shortName = "GBC",
        manufacturer = "Nintendo",
        releaseYear = 1998,
        accentHex = 0xFFE879F9,
        secondaryAccentHex = 0xFF00E5FF,
        folderAliases = setOf("gbc", "gameboycolor", "game boy color", "game_boy_color"),
        extensions = setOf("gbc"),
        coreSpec = LibretroCoreSpec(
            coreId = "gambatte",
            coreName = "Gambatte (Libretro)",
            sharedLibraryName = "libretro_gambatte.so",
            recommendedRamMb = 28,
            requiresBios = false,
            biosHint = "Sem BIOS obrigatória"
        )
    ),
    GAME_BOY_ADVANCE(
        id = "gba",
        displayName = "Game Boy Advance",
        shortName = "GBA",
        manufacturer = "Nintendo",
        releaseYear = 2001,
        accentHex = 0xFF818CF8,
        secondaryAccentHex = 0xFF00E5FF,
        folderAliases = setOf("gba", "gameboyadvance", "game boy advance", "game_boy_advance"),
        extensions = setOf("gba"),
        coreSpec = LibretroCoreSpec(
            coreId = "mgba",
            coreName = "mGBA (Libretro)",
            sharedLibraryName = "libretro_mgba.so",
            recommendedRamMb = 72,
            requiresBios = false,
            biosHint = "BIOS HLE integrada; gba_bios.bin opcional"
        )
    ),
    PC_ENGINE(
        id = "pce",
        displayName = "PC Engine",
        shortName = "PC Engine",
        manufacturer = "NEC / Hudson",
        releaseYear = 1987,
        accentHex = 0xFFF472B6,
        secondaryAccentHex = 0xFF00E5FF,
        folderAliases = setOf("pce", "pcengine", "pc engine", "pc_engine", "tg16", "turbografx"),
        extensions = setOf("pce", "sgx"),
        coreSpec = LibretroCoreSpec(
            coreId = "mednafen_pce_fast",
            coreName = "Beetle PCE Fast (Libretro)",
            sharedLibraryName = "libretro_mednafen_pce_fast.so",
            recommendedRamMb = 64,
            requiresBios = false,
            biosHint = "HuCard sem BIOS; CD requer syscard3.pce"
        )
    ),
    PLAYSTATION_1(
        id = "ps1",
        displayName = "PlayStation 1",
        shortName = "PS1",
        manufacturer = "Sony",
        releaseYear = 1994,
        accentHex = 0xFF00E5FF,
        secondaryAccentHex = 0xFFA855F7,
        folderAliases = setOf("ps1", "psx", "playstation", "playstation 1", "playstation_1"),
        extensions = setOf("chd", "pbp", "cue", "iso", "img"),
        coreSpec = LibretroCoreSpec(
            coreId = "pcsx_rearmed",
            coreName = "PCSX ReARMed (Libretro)",
            sharedLibraryName = "libretro_pcsx_rearmed.so",
            recommendedRamMb = 160,
            requiresBios = true,
            biosHint = "Requer scph5501.bin / scph1001.bin na pasta BIOS"
        )
    ),
    SEGA_SATURN(
        id = "saturn",
        displayName = "Sega Saturn",
        shortName = "Saturn",
        manufacturer = "Sega",
        releaseYear = 1994,
        accentHex = 0xFF60A5FA,
        secondaryAccentHex = 0xFFE879F9,
        folderAliases = setOf("saturn", "segasaturn", "sega saturn", "sega_saturn"),
        extensions = setOf("chd", "cue", "iso", "mds"),
        coreSpec = LibretroCoreSpec(
            coreId = "yabause",
            coreName = "Yabause (Libretro)",
            sharedLibraryName = "libretro_yabause.so",
            recommendedRamMb = 240,
            requiresBios = true,
            biosHint = "Experimental em 1 GB RAM: usar .chd e saturn_bios.bin em CONFIG/BIOS",
            isExperimentalOnLowRam = true
        )
    ),
    ATARI_JAGUAR(
        id = "jaguar",
        displayName = "Atari Jaguar",
        shortName = "Jaguar",
        manufacturer = "Atari",
        releaseYear = 1993,
        accentHex = 0xFFFB7185,
        secondaryAccentHex = 0xFFA855F7,
        folderAliases = setOf("jaguar", "atarijaguar", "atari jaguar", "atari_jaguar"),
        extensions = setOf("j64", "jag", "rom", "abs", "cof"),
        coreSpec = LibretroCoreSpec(
            coreId = "virtualjaguar",
            coreName = "Virtual Jaguar (Libretro)",
            sharedLibraryName = "libretro_virtualjaguar.so",
            recommendedRamMb = 140,
            requiresBios = false,
            biosHint = "Experimental em 1 GB RAM: interpretação pesada de CPU",
            isExperimentalOnLowRam = true
        )
    );

    companion object {
        fun fromId(id: String): ConsoleSystem? = entries.find { it.id.equals(id, ignoreCase = true) }

        fun detectSystem(folderHints: List<String>, extension: String): ConsoleSystem? {
            val normalizedExt = extension.lowercase()
            // 1. Prioritize folder name match (crucial for ambiguous extensions like .bin, .cue, .iso, .chd, .zip)
            for (hint in folderHints.asReversed()) {
                val cleanHint = hint.trim().lowercase()
                val byFolder = entries.find { system ->
                    system.folderAliases.contains(cleanHint)
                }
                if (byFolder != null) {
                    if (normalizedExt == "zip" || byFolder.extensions.contains(normalizedExt)) {
                        return byFolder
                    }
                    // Even if extension isn't strictly listed, trust explicit console folder for unambiguous ROMs
                    if (normalizedExt !in setOf("png", "jpg", "jpeg", "webp", "txt", "nfo", "xml")) {
                        return byFolder
                    }
                }
            }
            // 2. Fallback to unambiguous extension match
            return when (normalizedExt) {
                "nes", "unf", "unif", "fds" -> NES
                "sms", "sg" -> MASTER_SYSTEM
                "gb" -> GAME_BOY
                "mgw" -> GAME_AND_WATCH
                "sfc", "smc", "swc", "fig" -> SNES
                "md", "gen", "smd" -> MEGA_DRIVE
                "gbc" -> GAME_BOY_COLOR
                "gba" -> GAME_BOY_ADVANCE
                "pce", "sgx" -> PC_ENGINE
                "pbp" -> PLAYSTATION_1
                "j64", "jag", "abs", "cof" -> ATARI_JAGUAR
                else -> null
            }
        }
    }
}
