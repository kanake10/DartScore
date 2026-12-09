package com.example.dartscore.data

import android.content.Context
import kotlinx.coroutines.Dispatchers

@Volatile
private var instance: MatchRepository? = null

/** The app's match history, stored in its private databases folder. Opened once per process. */
fun matchRepository(context: Context): MatchRepository =
    instance ?: synchronized(MatchRepository::class) {
        instance ?: run {
            val path = context.applicationContext.getDatabasePath(DATABASE_NAME).absolutePath
            MatchRepository(buildDartDatabase(path, Dispatchers.IO)).also { instance = it }
        }
    }
