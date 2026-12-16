package com.kanake10.dartscore.data

import androidx.room3.withWriteTransaction
import com.kanake10.dartscore.dart.GameType
import com.kanake10.dartscore.dart.MatchState
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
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

/** Match history stored in the app's Room database. */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class MatchRepository @Inject internal constructor(private val db: DartDatabase) : MatchHistory {

    override val matches: Flow<List<SavedMatch>> = db.matches.observeMatches().map { rows -> rows.map { it.toSavedMatch() } }

    override suspend fun save(match: MatchState, now: Long) {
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

    override suspend fun clearHistory() = db.matches.deleteAll()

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
