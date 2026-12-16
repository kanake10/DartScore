package com.kanake10.dartscore.dart

import kotlinx.serialization.Serializable

/** Match lengths offered at setup: best of 1, 3, 5 … 21 legs. */
val bestOfOptions: List<Int> = (1..21 step 2).toList()

/** Legs needed to win a best-of-[bestOf] match (first to more than half). */
fun legsToWin(bestOf: Int): Int = bestOf / 2 + 1

/** A finished leg, kept for the leg-by-leg record. */
@Serializable
data class LegResult(
    /** 1-based. */
    val number: Int,
    val winner: Int,
    /** Who threw first in this leg. */
    val startingPlayer: Int,
    /** The whole leg, so stats can cover every leg of the match. */
    val game: GameState,
) {
    /** Darts the winner used (every turn is recorded as three darts). */
    val winnerDarts: Int get() = game.turns.count { it.playerIndex == winner } * 3
}

/**
 * A best-of-N-legs match. The leg being played is [currentLeg]; once it has a winner it is
 * still "current" (so the winning turn can be undone) until [MatchEngine.nextLeg] files it.
 */
@Serializable
data class MatchState(
    /** When the match started, in epoch milliseconds. Also its id in the database. */
    val id: Long,
    val gameType: GameType,
    val playerNames: List<String>,
    val bestOf: Int,
    val completedLegs: List<LegResult> = emptyList(),
    val currentLeg: GameState,
    val currentLegStarter: Int = 0,
) {
    val legsToWin: Int get() = legsToWin(bestOf)
    val legNumber: Int get() = completedLegs.size + 1

    /** Every leg that has a winner, including the current one once it is won. */
    val finishedLegs: List<LegResult>
        get() = completedLegs + listOfNotNull(
            currentLeg.winner?.let { LegResult(legNumber, it, currentLegStarter, currentLeg) },
        )

    fun legsWon(player: Int): Int = finishedLegs.count { it.winner == player }

    val legScores: List<Int> get() = playerNames.indices.map(::legsWon)

    val winner: Int? get() = playerNames.indices.firstOrNull { legsWon(it) >= legsToWin }
    val isOver: Boolean get() = winner != null
    val isLegOver: Boolean get() = currentLeg.isOver

    /** Who throws first in the next leg: it rotates each leg. */
    val nextLegStarter: Int get() = (currentLegStarter + 1) % playerNames.size
}

object MatchEngine {

    fun newMatch(
        gameType: GameType,
        playerNames: List<String>,
        bestOf: Int,
        startedAt: Long,
    ): MatchState {
        require(bestOf >= 1) { "A match needs at least one leg" }
        return MatchState(
            id = startedAt,
            gameType = gameType,
            playerNames = playerNames,
            bestOf = bestOf,
            currentLeg = DartGameEngine.newGame(gameType, playerNames, startingPlayer = 0),
        )
    }

    fun submitTurn(match: MatchState, hits: List<DartHit>): Pair<MatchState, TurnResult> {
        val result = DartGameEngine.submitTurn(match.currentLeg, hits)
        return match.copy(currentLeg = result.state) to result
    }

    fun undo(match: MatchState): MatchState = match.copy(currentLeg = DartGameEngine.undo(match.currentLeg))

    /** Files the won leg and starts the next one, with the throw passing to the next player. */
    fun nextLeg(match: MatchState): MatchState {
        if (!match.isLegOver || match.isOver) return match
        val starter = match.nextLegStarter
        return match.copy(
            completedLegs = match.finishedLegs,
            currentLeg = DartGameEngine.newGame(match.gameType, match.playerNames, startingPlayer = starter),
            currentLegStarter = starter,
        )
    }
}
