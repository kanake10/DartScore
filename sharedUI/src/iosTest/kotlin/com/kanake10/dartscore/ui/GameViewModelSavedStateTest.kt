package com.kanake10.dartscore.ui

import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.testing.viewModelScenario
import com.kanake10.dartscore.dart.DartHit
import com.kanake10.dartscore.dart.GameType
import com.kanake10.dartscore.data.InMemoryMatchHistory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * The match in progress comes back after the process is killed and the ViewModel recreated.
 * Lives in iosTest because Android host tests have no real Bundle to save into.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelSavedStateTest {

    private val history = InMemoryMatchHistory()
    private val triple20 = listOf(DartHit(20, 3), DartHit(20, 3), DartHit(20, 3))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun matchInProgressSurvivesProcessDeath() {
        viewModelScenario { GameViewModel(history, createSavedStateHandle()) }.use { scenario ->
            scenario.viewModel.startMatch(GameType.GAME_301, listOf("Ann", "Bob"), bestOf = 3)
            scenario.viewModel.submitTurn(triple20)
            val before = scenario.viewModel.state.value

            scenario.recreate() // saves state, drops the ViewModel, creates a new one from what was saved

            val after = scenario.viewModel.state.value
            assertEquals(before, after)
            assertEquals(MatchScreen.TurnResult, after.screen)
            assertEquals(121, after.match?.currentLeg?.players?.first()?.remaining)

            // The restored match keeps working, undo history included.
            scenario.viewModel.undo()
            assertEquals(301, scenario.viewModel.state.value.match?.currentLeg?.players?.first()?.remaining)
        }
    }

    @Test
    fun setupScreenSurvivesProcessDeath() {
        viewModelScenario { GameViewModel(history, createSavedStateHandle()) }.use { scenario ->
            scenario.recreate()
            assertNull(scenario.viewModel.state.value.match)
        }
    }
}
