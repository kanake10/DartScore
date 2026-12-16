package com.kanake10.dartscore.wear

import android.app.Application
import com.kanake10.dartscore.data.databasePath
import com.kanake10.dartscore.di.AppGraph
import com.kanake10.dartscore.di.createAppGraph

class WearApplication : Application() {
    /** The app's dependency graph, one per process. */
    val appGraph: AppGraph by lazy { createAppGraph(databasePath(this)) }
}
