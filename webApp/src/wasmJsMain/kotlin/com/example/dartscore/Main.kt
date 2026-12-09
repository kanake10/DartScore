package com.example.dartscore

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.example.dartscore.data.databasePath
import com.example.dartscore.di.createAppGraph
import kotlinx.browser.document

/** Entry point for the web app: the shared Compose [DartApp], filling the page. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val graph = createAppGraph(databasePath())
    ComposeViewport(document.body!!) {
        DartApp(graph)
    }
}
