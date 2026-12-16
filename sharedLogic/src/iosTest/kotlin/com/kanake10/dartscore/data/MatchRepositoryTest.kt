package com.kanake10.dartscore.data

import com.kanake10.dartscore.dart.DartHit
import com.kanake10.dartscore.dart.GameType
import com.kanake10.dartscore.dart.MatchEngine
import com.kanake10.dartscore.dart.MatchState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

@OptIn(ExperimentalForeignApi::class)
class MatchRepositoryTest {

    private val path = NSTemporaryDirectory() + "match-repo-test-${kotlin.random.Random.nextLong()}.db"
    private val repo = MatchRepository(buildDartDatabase(path, Dispatchers.IO))

    @AfterTest
    fun cleanUp() {
        repo.close()
        NSFileManager.defaultManager.removeItemAtPath(path, null)
    }

    private fun winLeg(match: MatchState): MatchState {
        val leg = match.currentLeg
        val ready = leg.copy(
            players = leg.players.mapIndexed { i, p -> if (i == leg.currentPlayer) p.copy(remaining = 40) else p },
        )
        return MatchEngine.submitTurn(match.copy(currentLeg = ready), listOf(DartHit(20, 2), DartHit.MISS, DartHit.MISS)).first
    }

    private val start = MatchEngine.newMatch(GameType.GAME_501, listOf("Ann", "Bo"), bestOf = 3, startedAt = 1000L)

    @Test
    fun matchWithNoWonLegsIsNotSaved() = runBlocking {
        repo.save(start, now = 2000L)
        assertTrue(repo.matches.first().isEmpty())
    }

    @Test
    fun savesLegsAndTheWinner() = runBlocking {
        var m = winLeg(start)
        repo.save(m, now = 2000L)
        var saved = repo.matches.first().single()
        assertNull(saved.winner)
        assertEquals(listOf(1, 0), saved.legScores)

        m = winLeg(MatchEngine.nextLeg(m)) // Bo wins leg 2
        m = winLeg(MatchEngine.nextLeg(m)) // Ann wins leg 3
        repo.save(m, now = 3000L)
        saved = repo.matches.first().single()
        assertEquals(0, saved.winner)
        assertEquals(listOf("Ann", "Bo"), saved.players)
        assertEquals(listOf(2, 1), saved.legScores)
        assertEquals(listOf(0, 1, 0), saved.legs.map { it.startingPlayer })
        assertEquals(listOf(3, 3, 3), saved.legs.map { it.winnerDarts })
        assertEquals(GameType.GAME_501, saved.gameType)
    }

    @Test
    fun undoingTheOnlyWonLegRemovesTheMatch() = runBlocking {
        val won = winLeg(start)
        repo.save(won, now = 2000L)
        repo.save(MatchEngine.undo(won), now = 2001L)
        assertTrue(repo.matches.first().isEmpty())
    }

    @Test
    fun clearHistoryDeletesEverything() = runBlocking {
        repo.save(winLeg(start), now = 2000L)
        repo.save(winLeg(start.copy(id = 5000L)), now = 6000L)
        assertEquals(listOf(5000L, 1000L), repo.matches.first().map { it.id })
        repo.clearHistory()
        assertTrue(repo.matches.first().isEmpty())
    }
}
