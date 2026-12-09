package com.example.dartscore

import androidx.compose.ui.window.ComposeUIViewController
import com.example.dartscore.data.matchRepository
import platform.UIKit.UIViewController

/** Entry point for the iOS app: hosts the shared Compose [DartApp] in a UIKit view controller. */
fun MainViewController(): UIViewController = ComposeUIViewController { DartApp(matchRepository) }
