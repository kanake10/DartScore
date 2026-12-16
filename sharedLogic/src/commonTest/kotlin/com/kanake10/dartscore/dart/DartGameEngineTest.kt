package com.kanake10.dartscore.dart

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DartGameEngineTest {

    private fun d(target: Int, multiplier: Int = 1) = DartHit(target, multiplier)
    private val miss = DartHit.MISS

    private fun game501() = DartGameEngine.newGame(GameType.GAME_501, listOf("A", "B"))

    private fun withRemaining(state: GameState, remaining: Int) =
        state.copy(players = state.players.map { it.copy(remaining = remaining) })

    @Test
    fun scoringReducesRemainingAndPassesTurn() {
        val result = DartGameEngine.submitTurn(game501(), listOf(d(20, 3), d(20), d(20)))
        assertEquals(401, result.state.players[0].remaining)
        assertEquals(1, result.state.currentPlayer)
        assertEquals(100, result.record?.scored)
    }

    @Test
    fun goingBelowZeroIsABust() {
        val state = withRemaining(game501(), 40)
        val result = DartGameEngine.submitTurn(state, listOf(d(20, 3), miss, miss))
        assertTrue(result.bust)
        assertEquals(40, result.state.players[0].remaining)
        assertEquals(1, result.state.currentPlayer)
    }

    @Test
    fun leavingOneIsABust() {
        val result = DartGameEngine.submitTurn(withRemaining(game501(), 41), listOf(d(20, 2), miss, miss))
        assertTrue(result.bust)
    }

    @Test
    fun finishingOnASingleIsABust() {
        val result = DartGameEngine.submitTurn(withRemaining(game501(), 40), listOf(d(20), d(20), miss))
        assertTrue(result.bust)
        assertNull(result.state.winner)
    }

    @Test
    fun finishingOnADoubleWins() {
        val result = DartGameEngine.submitTurn(withRemaining(game501(), 60), listOf(d(20), d(20, 2), miss))
        assertFalse(result.bust)
        assertEquals(0, result.state.winner)
        assertTrue(result.record!!.checkout)
    }

    @Test
    fun bullseyeCountsAsADouble() {
        val result = DartGameEngine.submitTurn(withRemaining(game501(), 50), listOf(d(25, 2), miss, miss))
        assertEquals(0, result.state.winner)
    }

    @Test
    fun invalidDartsAreRejected() {
        val state = game501()
        assertFalse(DartGameEngine.submitTurn(state, listOf(d(25, 3), miss, miss)).accepted)
        assertFalse(DartGameEngine.submitTurn(state, listOf(d(21), miss, miss)).accepted)
        assertFalse(DartGameEngine.submitTurn(state, listOf(miss, miss)).accepted)
    }

    @Test
    fun undoRestoresScoresAndHistory() {
        val first = DartGameEngine.submitTurn(game501(), listOf(d(20, 3), d(20), d(20))).state
        val undone = DartGameEngine.undo(first)
        assertEquals(501, undone.players[0].remaining)
        assertEquals(0, undone.currentPlayer)
        assertTrue(undone.turns.isEmpty())
        assertFalse(undone.canUndo)
    }

    @Test
    fun cricketMarksCloseAndExtraMarksScore() {
        val state = DartGameEngine.newGame(GameType.CRICKET, listOf("A", "B"))
        val result = DartGameEngine.submitTurn(state, listOf(d(20, 3), d(20, 2), d(1)))
        val player = result.state.players[0]
        assertEquals(3, player.marks(20))
        assertEquals(40, player.cricketScore)
        assertEquals(5, result.record?.marks)
    }

    @Test
    fun cricketNoPointsOnNumberAllPlayersClosed() {
        var state = DartGameEngine.newGame(GameType.CRICKET, listOf("A", "B"))
        state = DartGameEngine.submitTurn(state, listOf(d(20, 3), miss, miss)).state
        state = DartGameEngine.submitTurn(state, listOf(d(20, 3), miss, miss)).state
        state = DartGameEngine.submitTurn(state, listOf(d(20, 3), miss, miss)).state
        assertEquals(0, state.players[0].cricketScore)
    }

    @Test
    fun cricketWinnerNeedsAllClosedAndTheLead() {
        val closed = cricketTargets.associateWith { 3 } + (25 to 2)
        val state = DartGameEngine.newGame(GameType.CRICKET, listOf("A", "B")).let {
            it.copy(players = listOf(it.players[0].copy(cricketMarks = closed), it.players[1]))
        }
        val result = DartGameEngine.submitTurn(state, listOf(d(25), miss, miss))
        assertEquals(0, result.state.winner)
    }

    @Test
    fun statsAverageAndCheckout() {
        var state = withRemaining(game501(), 100)
        state = DartGameEngine.submitTurn(state, listOf(d(20), d(20), miss)).state // A: 60 left
        state = DartGameEngine.submitTurn(state, listOf(d(5), miss, miss)).state // B
        state = DartGameEngine.submitTurn(state, listOf(d(20), d(20, 2), miss)).state // A checks out
        val a = MatchStats.forGame(state)[0]
        assertEquals(2, a.turns)
        assertEquals(50.0, a.threeDartAverage)
        assertEquals(60, a.highestTurn)
        assertEquals(2, a.checkoutAttempts)
        assertEquals(1, a.checkouts)
        assertEquals("50.0", a.checkoutPercent.oneDecimal())
    }
}
