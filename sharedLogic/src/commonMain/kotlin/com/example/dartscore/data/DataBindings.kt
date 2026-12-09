package com.example.dartscore.data

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.Qualifier
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/** The full path of the app's database file, supplied by each platform when it creates the graph. */
@Qualifier
annotation class DatabasePath

@ContributesTo(AppScope::class)
interface DataBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideDartDatabase(@DatabasePath path: String): DartDatabase = buildDartDatabase(path, Dispatchers.IO)
}
