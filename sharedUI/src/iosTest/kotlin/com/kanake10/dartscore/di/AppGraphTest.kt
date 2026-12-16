package com.kanake10.dartscore.di

import androidx.lifecycle.viewmodel.CreationExtras
import com.kanake10.dartscore.ui.GameViewModel
import com.kanake10.dartscore.ui.HistoryViewModel
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertSame
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

@OptIn(ExperimentalForeignApi::class)
class AppGraphTest {

    private val path = NSTemporaryDirectory() + "app-graph-test-${kotlin.random.Random.nextLong()}.db"

    @AfterTest
    fun cleanUp() {
        NSFileManager.defaultManager.removeItemAtPath(path, null)
    }

    @Test
    fun graphCreatesViewModels() {
        val graph = createAppGraph(path)
        val factory = graph.metroViewModelFactory
        factory.create(GameViewModel::class, CreationExtras.Empty)
        factory.create(HistoryViewModel::class, CreationExtras.Empty)
        assertSame(factory, graph.metroViewModelFactory, "factory is a singleton")
    }
}
