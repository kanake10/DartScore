package com.kanake10.dartscore.dart

/** Pure scoring rules. Every function returns a new [GameState]; nothing is mutated. */
object DartGameEngine {

    /** A fresh leg. [startingPlayer] throws first. */
    fun newGame(gameType: GameType, playerNames: List<String>, startingPlayer: Int = 0): GameState {
        require(playerNames.isNotEmpty()) { "At least one player is needed" }
        require(startingPlayer in playerNames.indices) { "Starting player out of range" }
        return GameState(
            gameType = gameType,
            players = playerNames.map { PlayerState(name = it, remaining = gameType.startingScore) },
            currentPlayer = startingPlayer,
        )
    }

    fun isValid(hit: DartHit): Boolean = when (hit.target) {
        0 -> true
        in 1..20 -> hit.multiplier in 1..3
        25 -> hit.multiplier in 1..2
        else -> false
    }

    /** Submits three darts for the current player. Use [DartHit.MISS] for darts that missed. */
    fun submitTurn(state: GameState, hits: List<DartHit>): TurnResult {
        if (state.isOver) return TurnResult(state, accepted = false, message = "Game already finished")
        if (hits.size != 3) return TurnResult(state, accepted = false, message = "Enter three darts")
        if (!hits.all(::isValid)) return TurnResult(state, accepted = false, message = "Invalid dart entry")

        val snapshot = GameSnapshot(state.players, state.currentPlayer, state.winner)
        return if (state.gameType.isCountdown) {
            submitCountdown(state, hits, snapshot)
        } else {
            submitCricket(state, hits, snapshot)
        }
    }

    /** Whether a player on [remaining] would bust by scoring these darts (double-out rules). */
    fun wouldBust(remaining: Int, hits: List<DartHit>): Boolean {
        val after = remaining - hits.sumOf { it.points }
        val finishingDart = hits.lastOrNull { !it.isMiss }
        return after < 0 || after == 1 || (after == 0 && finishingDart?.isDouble != true)
    }

    private fun submitCountdown(state: GameState, hits: List<DartHit>, snapshot: GameSnapshot): TurnResult {
        val index = state.currentPlayer
        val player = state.players[index]
        val score = hits.sumOf { it.points }

        if (wouldBust(player.remaining, hits)) {
            val record = TurnRecord(
                playerIndex = index,
                playerName = player.name,
                darts = hits,
                scored = 0,
                scoreBefore = player.remaining,
                scoreAfter = player.remaining,
                bust = true,
            )
            return TurnResult(
                state = state.copy(
                    currentPlayer = (index + 1) % state.players.size,
                    history = state.history + snapshot,
                    turns = state.turns + record,
                ),
                bust = true,
                message = "Bust! Score stays at ${player.remaining}",
                record = record,
            )
        }

        val newRemaining = player.remaining - score
        val won = newRemaining == 0
        val players = state.players.toMutableList().also { it[index] = player.copy(remaining = newRemaining) }
        val record = TurnRecord(
            playerIndex = index,
            playerName = player.name,
            darts = hits,
            scored = score,
            scoreBefore = player.remaining,
            scoreAfter = newRemaining,
            checkout = won,
        )
        return TurnResult(
            state = state.copy(
                players = players,
                currentPlayer = if (won) index else (index + 1) % players.size,
                winner = if (won) index else null,
                history = state.history + snapshot,
                turns = state.turns + record,
            ),
            message = if (won) "${player.name} wins!" else "Scored $score points",
            record = record,
        )
    }

    private fun submitCricket(state: GameState, hits: List<DartHit>, snapshot: GameSnapshot): TurnResult {
        val index = state.currentPlayer
        val players = state.players.toMutableList()
        val before = players[index]
        var marksThisTurn = 0

        for (hit in hits) {
            if (hit.target !in cricketTargets) continue
            marksThisTurn += hit.multiplier

            val player = players[index]
            val total = player.marks(hit.target) + hit.multiplier
            val extraMarks = (total - 3).coerceAtLeast(0)
            val opponentStillOpen = players.indices.any { it != index && players[it].marks(hit.target) < 3 }
            val extraScore = if (opponentStillOpen) extraMarks * hit.target else 0

            players[index] = player.copy(
                cricketMarks = player.cricketMarks + (hit.target to total.coerceAtMost(3)),
                cricketScore = player.cricketScore + extraScore,
            )
        }

        val player = players[index]
        val allClosed = cricketTargets.all { player.marks(it) >= 3 }
        val leads = players.indices.all { it == index || player.cricketScore >= players[it].cricketScore }
        val won = allClosed && leads
        val gained = player.cricketScore - before.cricketScore

        val record = TurnRecord(
            playerIndex = index,
            playerName = player.name,
            darts = hits,
            scored = gained,
            scoreBefore = before.cricketScore,
            scoreAfter = player.cricketScore,
            checkout = won,
            marks = marksThisTurn,
        )
        return TurnResult(
            state = state.copy(
                players = players,
                currentPlayer = if (won) index else (index + 1) % players.size,
                winner = if (won) index else null,
                history = state.history + snapshot,
                turns = state.turns + record,
            ),
            message = if (won) "${player.name} wins Cricket!" else "$marksThisTurn marks, $gained points",
            record = record,
        )
    }

    fun undo(state: GameState): GameState {
        val previous = state.history.lastOrNull() ?: return state
        return state.copy(
            players = previous.players,
            currentPlayer = previous.currentPlayer,
            winner = previous.winner,
            history = state.history.dropLast(1),
            turns = state.turns.dropLast(1),
        )
    }
}
