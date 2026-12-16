package com.kanake10.dartscore.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

/** The app on a watch: the shared game logic and ViewModels with screens made for a small, round display. */
class WearActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graph = (application as WearApplication).appGraph
        setContent {
            WearDartApp(graph)
        }
    }
}
