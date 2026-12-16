package com.kanake10.dartscore.dart

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MatchEngineTest {

    private val checkout = listOf(DartHit(20, 2), DartHit.MISS, DartHit.MISS)

    private fun match(bestOf: Int = 3, players: List<String> = listOf("A", "B")) =
        MatchEngine.newMatch(GameType.GAME_501, players, bestOf, startedAt = 1L)

    /** Puts the current thrower on 40 and checks out with D20. */
    private fun winLeg(match: MatchState): MatchState {
        val leg = match.currentLeg
        val ready = leg.copy(
            players = leg.players.mapIndexed { i, p -> if (i == leg.currentPlayer) p.copy(remaining = 40) else p },
        )
        return MatchEngine.submitTurn(match.copy(currentLeg = ready), checkout).first
    }

    @Test
    fun legsToWinIsMoreThanHalf() {
        assertEquals(1, legsToWin(1))
        assertEquals(2, legsToWin(3))
        assertEquals(3, legsToWin(5))
        assertEquals(4, legsToWin(7))
    }

    @Test
    fun winningALegDoesNotEndABestOfThree() {
        val m = winLeg(match())
        assertTrue(m.isLegOver)
        assertFalse(m.isOver)
        assertEquals(listOf(1, 0), m.legScores)
    }

    @Test
    fun bestOfOneEndsAfterOneLeg() {
        val m = winLeg(match(bestOf = 1))
        assertEquals(0, m.winner)
    }

    @Test
    fun throwFirstAlternatesEachLeg() {
        val leg2 = MatchEngine.nextLeg(winLeg(match()))
        assertEquals(2, leg2.legNumber)
        assertEquals(1, leg2.currentLeg.currentPlayer)
        assertEquals(1, leg2.currentLegStarter)
        assertEquals(1, leg2.completedLegs.size)

        val leg3 = MatchEngine.nextLeg(winLeg(leg2))
        assertEquals(0, leg3.currentLeg.currentPlayer)
    }

    @Test
    fun throwRotatesThroughThreePlayers() {
        var m = match(bestOf = 5, players = listOf("A", "B", "C"))
        val starters = mutableListOf<Int>()
        repeat(3) {
            starters += m.currentLeg.currentPlayer
            m = MatchEngine.nextLeg(winLeg(m))
        }
        assertEquals(listOf(0, 1, 2), starters)
    }

    @Test
    fun matchIsWonOnReachingLegsToWin() {
        // Leg 1: A wins (A throws first). Leg 2: B wins (B throws first). Leg 3: A wins.
        var m = winLeg(match())
        m = winLeg(MatchEngine.nextLeg(m))
        assertEquals(listOf(1, 1), m.legScores)
        assertNull(m.winner)
        m = winLeg(MatchEngine.nextLeg(m))
        assertEquals(0, m.winner)
        assertEquals(listOf(2, 1), m.legScores)
        assertEquals(listOf(0, 1, 0), m.finishedLegs.map { it.winner })
    }

    @Test
    fun undoingTheWinningTurnReopensTheLeg() {
        val won = winLeg(match())
        val undone = MatchEngine.undo(won)
        assertFalse(undone.isLegOver)
        assertEquals(listOf(0, 0), undone.legScores)
    }

    @Test
    fun nextLegDoesNothingUntilTheLegIsWonOrAfterTheMatch() {
        val m = match()
        assertSame(m, MatchEngine.nextLeg(m))
        val over = winLeg(match(bestOf = 1))
        assertSame(over, MatchEngine.nextLeg(over))
    }

    @Test
    fun matchStatsCoverEveryLeg() {
        var m = winLeg(match())
        m = winLeg(MatchEngine.nextLeg(m))
        val stats = MatchStats.forMatch(m)
        assertEquals(1, stats[0].turns)
        assertEquals(1, stats[1].turns)
        assertEquals(1, stats[0].checkouts)
    }
}
