package com.example.dartscore

import androidx.compose.ui.window.ComposeUIViewController
import com.example.dartscore.data.databasePath
import com.example.dartscore.di.AppGraph
import com.example.dartscore.di.createAppGraph
import platform.UIKit.UIViewController

/** The app's dependency graph, created on first use and kept for the life of the process. */
private val appGraph: AppGraph by lazy { createAppGraph(databasePath()) }

/** Entry point for the iOS app: hosts the shared Compose [DartApp] in a UIKit view controller. */
fun MainViewController(): UIViewController = ComposeUIViewController { DartApp(appGraph) }
