package com.kanake10.dartscore.dart

data class PlayerStats(
    val name: String,
    val turns: Int,
    val dartsThrown: Int,
    val totalScored: Int,
    val highestTurn: Int,
    val busts: Int,
    val checkoutAttempts: Int,
    val checkouts: Int,
    val totalMarks: Int,
) {
    /** Average points per turn of three darts. */
    val threeDartAverage: Double get() = if (turns == 0) 0.0 else totalScored.toDouble() / turns

    /** Cricket marks per round. */
    val marksPerRound: Double get() = if (turns == 0) 0.0 else totalMarks.toDouble() / turns

    val checkoutPercent: Double get() =
        if (checkoutAttempts == 0) 0.0 else checkouts * 100.0 / checkoutAttempts
}

object MatchStats {

    /** Scores from which no three-dart double-out finish exists. */
    private val noFinish = setOf(159, 162, 163, 165, 166, 168, 169)

    /** A turn started on a score that could be finished this turn. */
    fun isOnAFinish(remaining: Int): Boolean = remaining in 2..170 && remaining !in noFinish

    fun forGame(state: GameState): List<PlayerStats> =
        forTurns(state.gameType, state.players.map { it.name }, state.turns)

    /** Stats across every leg of a match, including the one in progress. */
    fun forMatch(match: MatchState): List<PlayerStats> =
        forTurns(match.gameType, match.playerNames, match.completedLegs.flatMap { it.game.turns } + match.currentLeg.turns)

    private fun forTurns(gameType: GameType, names: List<String>, allTurns: List<TurnRecord>): List<PlayerStats> =
        names.mapIndexed { index, name ->
            val turns = allTurns.filter { it.playerIndex == index }
            PlayerStats(
                name = name,
                turns = turns.size,
                dartsThrown = turns.size * 3,
                totalScored = turns.sumOf { it.scored },
                highestTurn = turns.maxOfOrNull { if (gameType.isCountdown) it.scored else it.marks } ?: 0,
                busts = turns.count { it.bust },
                checkoutAttempts = if (gameType.isCountdown) turns.count { isOnAFinish(it.scoreBefore) } else 0,
                checkouts = turns.count { it.checkout },
                totalMarks = turns.sumOf { it.marks },
            )
        }
}

fun Double.oneDecimal(): String {
    val tenths = kotlin.math.round(this * 10).toLong()
    return "${tenths / 10}.${kotlin.math.abs(tenths % 10)}"
}
