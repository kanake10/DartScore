package com.example.dartscore.data

import androidx.room3.withWriteTransaction
import com.example.dartscore.dart.GameType
import com.example.dartscore.dart.MatchState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** A match as stored in match history. */
data class SavedMatch(
    val id: Long,
    val gameType: GameType,
    val bestOf: Int,
    val players: List<String>,
    val winner: Int?,
    val legs: List<SavedLeg>,
) {
    val legScores: List<Int> get() = players.indices.map { p -> legs.count { it.winner == p } }
    val isFinished: Boolean get() = winner != null
}

data class SavedLeg(val number: Int, val winner: Int, val startingPlayer: Int, val winnerDarts: Int)

class MatchRepository internal constructor(private val db: DartDatabase) {

    /** Saved matches, newest first. */
    val matches: Flow<List<SavedMatch>> = db.matches.observeMatches().map { rows -> rows.map { it.toSavedMatch() } }

    /**
     * Records the match as it stands: every leg won so far and, once decided, the winner.
     * A match with no won legs (e.g. its first winning turn was undone) is removed.
     */
    suspend fun save(match: MatchState, now: Long) {
        val legs = match.finishedLegs
        db.withWriteTransaction {
            val dao = db.matches
            if (legs.isEmpty()) {
                dao.deleteMatch(match.id)
                return@withWriteTransaction
            }
            dao.upsertMatch(
                MatchEntity(
                    id = match.id,
                    gameType = match.gameType.name,
                    bestOf = match.bestOf,
                    players = match.playerNames,
                    winner = match.winner,
                    finishedAt = if (match.isOver) now else null,
                ),
            )
            dao.deleteLegs(match.id)
            dao.insertLegs(
                legs.map { LegEntity(match.id, it.number, it.winner, it.startingPlayer, it.winnerDarts) },
            )
        }
    }

    suspend fun clearHistory() = db.matches.deleteAll()

    fun close() = db.close()
}

private fun MatchWithLegs.toSavedMatch() = SavedMatch(
    id = match.id,
    gameType = GameType.entries.firstOrNull { it.name == match.gameType } ?: GameType.GAME_501,
    bestOf = match.bestOf,
    players = match.players,
    winner = match.winner,
    legs = legs.sortedBy { it.number }.map { SavedLeg(it.number, it.winner, it.startingPlayer, it.winnerDarts) },
)
