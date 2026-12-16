package com.kanake10.dartscore.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.kanake10.dartscore.DartApp

/** The shared app on a TV, laid out and driven for a remote. */
class TvActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graph = (application as TvApplication).appGraph
        setContent {
            DartApp(graph, isTv = true)
        }
    }
}
