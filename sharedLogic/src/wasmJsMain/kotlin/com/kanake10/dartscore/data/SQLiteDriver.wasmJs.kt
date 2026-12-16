@file:OptIn(ExperimentalWasmJsInterop::class)

package com.kanake10.dartscore.data

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import org.w3c.dom.Worker

/** SQLite WASM in a web worker (sharedLogic/web-worker/worker.js), bundled by webpack. */
internal actual fun platformSQLiteDriver(): SQLiteDriver = WebWorkerSQLiteDriver(sqliteWorker())

/** The browser has no IO dispatcher; the queries themselves run in the worker. */
internal actual val databaseQueryContext: CoroutineContext = Dispatchers.Default

private fun sqliteWorker(): Worker =
    js("""new Worker(new URL("dartscore-sqlite-worker/worker.js", import.meta.url), { type: "module" })""")
