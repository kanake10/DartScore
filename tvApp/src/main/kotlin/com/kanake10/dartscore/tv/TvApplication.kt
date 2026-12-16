package com.kanake10.dartscore.tv

import android.app.Application
import com.kanake10.dartscore.data.databasePath
import com.kanake10.dartscore.di.AppGraph
import com.kanake10.dartscore.di.createAppGraph

class TvApplication : Application() {
    /** The app's dependency graph, one per process. */
    val appGraph: AppGraph by lazy { createAppGraph(databasePath(this)) }
}
