package com.example.dartscore.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** The app's match history, stored in its Application Support folder. Opened on first use. */
val matchRepository: MatchRepository by lazy { openMatchRepository() }

@OptIn(ExperimentalForeignApi::class)
private fun openMatchRepository(): MatchRepository {
    val directory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val path = requireNotNull(directory?.path) { "No Application Support folder" } + "/$DATABASE_NAME"
    return MatchRepository(buildDartDatabase(path, Dispatchers.IO))
}
