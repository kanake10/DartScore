package com.kanake10.dartscore

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.kanake10.dartscore.data.databasePath
import com.kanake10.dartscore.di.createAppGraph

/** Entry point for the desktop app: one window hosting the shared Compose [DartApp]. */
fun main() {
    val graph = createAppGraph(databasePath())
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "DartScore",
            state = rememberWindowState(width = 480.dp, height = 900.dp),
        ) {
            DartApp(graph)
        }
    }
}
