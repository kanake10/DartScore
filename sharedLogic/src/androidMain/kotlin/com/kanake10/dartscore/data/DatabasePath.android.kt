package com.kanake10.dartscore.data

import android.content.Context

/** Where the app keeps its match history: its private databases folder. */
fun databasePath(context: Context): String =
    context.applicationContext.getDatabasePath(DATABASE_NAME).absolutePath
