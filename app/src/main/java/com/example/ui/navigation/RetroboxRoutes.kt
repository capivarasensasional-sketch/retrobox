package com.example.ui.navigation

import android.net.Uri

object RetroboxRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val CONSOLES = "consoles"
    const val LIBRARY = "library"
    const val LIBRARY_WITH_CONSOLE = "library?consoleId={consoleId}"
    const val GAME_DETAILS = "game_details/{romId}"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val USB_MANAGER = "usb_manager"
    const val CONTROLLER_CONFIG = "controller_config"
    const val ENGINES_CONFIG = "engines_config"
    const val GENERAL_SETTINGS = "general_settings"
    const val EMULATION = "emulation"

    fun libraryForConsole(consoleId: String? = null): String {
        return if (consoleId.isNullOrBlank()) LIBRARY else "library?consoleId=${Uri.encode(consoleId)}"
    }

    fun gameDetails(romId: String): String = "game_details/${Uri.encode(romId)}"
}
