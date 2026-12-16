package com.kanake10.dartscore.data

import java.io.File

/**
 * Where the desktop app keeps its match history: the usual per-user app data folder.
 * macOS: ~/Library/Application Support/DartScore, Windows: %APPDATA%\DartScore,
 * Linux: $XDG_DATA_HOME/dartscore (default ~/.local/share/dartscore).
 */
fun databasePath(): String {
    val home = System.getProperty("user.home")
    val os = System.getProperty("os.name").lowercase()
    val directory = when {
        "mac" in os -> File(home, "Library/Application Support/DartScore")
        "win" in os -> File(System.getenv("APPDATA") ?: home, "DartScore")
        else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share", "dartscore")
    }
    directory.mkdirs()
    return File(directory, DATABASE_NAME).absolutePath
}
