package com.kanake10.dartscore.ui

import com.kanake10.dartscore.dart.DartHit
import com.kanake10.dartscore.dart.GameType
import com.kanake10.dartscore.data.InMemoryMatchHistory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val history = InMemoryMatchHistory()
    private lateinit var vm: GameViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = GameViewModel(history)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val triple20 = listOf(DartHit(20, 3), DartHit(20, 3), DartHit(20, 3))

    /** Player one wins a 301 leg: 180 (121 left), player two misses, then T20 T17 D5 checks out. */
    private fun winFirstLeg() {
        vm.submitTurn(triple20) // P1: 121 left
        vm.continueGame()
        vm.submitTurn(listOf(DartHit.MISS, DartHit.MISS, DartHit.MISS)) // P2
        vm.continueGame()
        vm.submitTurn(listOf(DartHit(20, 3), DartHit(17, 3), DartHit(5, 2))) // P1 checks out
    }

    @Test
    fun startsOnSetupWithNoMatch() {
        assertNull(vm.state.value.match)
    }

    @Test
    fun acceptedTurnShowsTurnResult() {
        vm.startMatch(GameType.GAME_301, listOf("Ann", "Bo"), bestOf = 3)
        vm.submitTurn(triple20)
        val state = vm.state.value
        assertEquals(MatchScreen.TurnResult, state.screen)
        assertNotNull(state.lastTurn)
        vm.continueGame()
        assertEquals(MatchScreen.Game, vm.state.value.screen)
    }

    @Test
    fun wonLegIsSavedAndUndoRemovesIt() = runTest {
        vm.startMatch(GameType.GAME_301, listOf("Ann", "Bo"), bestOf = 3)
        winFirstLeg()
        assertEquals(MatchScreen.LegResult, vm.state.value.screen)
        assertEquals(1, history.matches.first().single().legs.size)

        vm.undo()
        assertEquals(MatchScreen.Game, vm.state.value.screen)
        assertTrue(history.matches.first().isEmpty())
    }

    @Test
    fun statsReturnsToWhereTheMatchStands() {
        vm.startMatch(GameType.GAME_301, listOf("Ann", "Bo"), bestOf = 3)
        winFirstLeg()
        vm.showStats()
        assertEquals(MatchScreen.Stats, vm.state.value.screen)
        vm.closeStats()
        assertEquals(MatchScreen.LegResult, vm.state.value.screen)
    }

    @Test
    fun endMatchGoesBackToSetup() {
        vm.startMatch(GameType.GAME_501, listOf("Ann"), bestOf = 1)
        vm.endMatch()
        assertNull(vm.state.value.match)
    }
}
