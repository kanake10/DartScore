package com.kanake10.dartscore.dart

import kotlinx.serialization.Serializable

@Serializable
enum class GameType(val startingScore: Int, val label: String) {
    GAME_301(301, "301"),
    GAME_501(501, "501"),
    CRICKET(0, "Cricket");

    val isCountdown: Boolean get() = this != CRICKET
}

/** Cricket numbers in board order; 25 is the bull. */
val cricketTargets = listOf(20, 19, 18, 17, 16, 15, 25)

/**
 * One dart. [target] is 1..20, 25 for the bull, or 0 for a miss.
 * [multiplier] is 1 (single), 2 (double) or 3 (treble).
 */
@Serializable
data class DartHit(
    val target: Int,
    val multiplier: Int = 1,
) {
    val isMiss: Boolean get() = target == 0
    val points: Int get() = if (isMiss) 0 else target * multiplier
    val isDouble: Boolean get() = !isMiss && multiplier == 2

    val label: String
        get() = when {
            isMiss -> "Miss"
            target == 25 -> if (multiplier == 2) "Bull" else "25"
            else -> when (multiplier) {
                2 -> "D$target"
                3 -> "T$target"
                else -> "$target"
            }
        }

    companion object {
        val MISS = DartHit(0, 1)
    }
}

@Serializable
data class PlayerState(
    val name: String,
    val remaining: Int,
    val cricketScore: Int = 0,
    val cricketMarks: Map<Int, Int> = cricketTargets.associateWith { 0 },
) {
    fun marks(target: Int): Int = cricketMarks[target] ?: 0
}

/** What happened in one submitted turn, kept for history and statistics. */
@Serializable
data class TurnRecord(
    val playerIndex: Int,
    val playerName: String,
    val darts: List<DartHit>,
    /** Points that counted this turn (0 on a bust). */
    val scored: Int,
    /** Score before the turn: remaining for 301/501, points for Cricket. */
    val scoreBefore: Int,
    /** Score after the turn: remaining for 301/501, points for Cricket. */
    val scoreAfter: Int,
    val bust: Boolean = false,
    val checkout: Boolean = false,
    /** Cricket marks hit on 15–20 and bull this turn. */
    val marks: Int = 0,
)

@Serializable
data class GameSnapshot(
    val players: List<PlayerState>,
    val currentPlayer: Int,
    val winner: Int?,
)

@Serializable
data class GameState(
    val gameType: GameType,
    val players: List<PlayerState>,
    val currentPlayer: Int = 0,
    val winner: Int? = null,
    val history: List<GameSnapshot> = emptyList(),
    val turns: List<TurnRecord> = emptyList(),
) {
    val isOver: Boolean get() = winner != null
    val canUndo: Boolean get() = history.isNotEmpty()
}

data class TurnResult(
    val state: GameState,
    /** False when the input was rejected and the state is unchanged. */
    val accepted: Boolean = true,
    val bust: Boolean = false,
    val message: String = "",
    val record: TurnRecord? = null,
)
