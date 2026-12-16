package com.kanake10.dartscore.data

import com.kanake10.dartscore.dart.MatchState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Saved matches. [MatchRepository] keeps them on disk; [InMemoryMatchHistory] for previews and tests. */
interface MatchHistory {
    /** Saved matches, newest first. */
    val matches: Flow<List<SavedMatch>>

    /**
     * Records the match as it stands: every leg won so far and, once decided, the winner.
     * A match with no won legs (e.g. its first winning turn was undone) is removed.
     */
    suspend fun save(match: MatchState, now: Long)

    suspend fun clearHistory()
}

/** Match history kept in memory only. */
class InMemoryMatchHistory(initial: List<SavedMatch> = emptyList()) : MatchHistory {
    private val state = MutableStateFlow(initial)

    override val matches: Flow<List<SavedMatch>> = state.asStateFlow()

    override suspend fun save(match: MatchState, now: Long) {
        state.update { saved ->
            val others = saved.filter { it.id != match.id }
            if (match.finishedLegs.isEmpty()) {
                others
            } else {
                val legs = match.finishedLegs.map { SavedLeg(it.number, it.winner, it.startingPlayer, it.winnerDarts) }
                val entry = SavedMatch(match.id, match.gameType, match.bestOf, match.playerNames, match.winner, legs)
                listOf(entry) + others
            }
        }
    }

    override suspend fun clearHistory() {
        state.value = emptyList()
    }
}
