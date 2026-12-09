package com.example.dartscore

import android.app.Application
import com.example.dartscore.data.databasePath
import com.example.dartscore.di.AppGraph
import com.example.dartscore.di.createAppGraph

class DartScoreApplication : Application() {
    /** The app's dependency graph, one per process. */
    val appGraph: AppGraph by lazy { createAppGraph(databasePath(this)) }
}
