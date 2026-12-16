package com.kanake10.dartscore

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.kanake10.dartscore.data.databasePath
import com.kanake10.dartscore.di.createAppGraph
import kotlinx.browser.document

/** Entry point for the web app: the shared Compose [DartApp], filling the page. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val graph = createAppGraph(databasePath())
    ComposeViewport(document.body!!) {
        DartApp(graph)
    }
}
