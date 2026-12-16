package com.kanake10.dartscore.data

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal actual fun platformSQLiteDriver(): SQLiteDriver = BundledSQLiteDriver()

internal actual val databaseQueryContext: CoroutineContext = Dispatchers.IO
