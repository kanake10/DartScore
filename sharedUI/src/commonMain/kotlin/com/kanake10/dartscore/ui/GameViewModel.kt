package com.kanake10.dartscore.ui

import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.savedstate.SavedState
import androidx.savedstate.read
import androidx.savedstate.savedState as savedStateOf
import com.kanake10.dartscore.dart.DartHit
import com.kanake10.dartscore.dart.GameType
import com.kanake10.dartscore.dart.MatchEngine
import com.kanake10.dartscore.dart.MatchState
import com.kanake10.dartscore.dart.TurnRecord
import com.kanake10.dartscore.data.MatchHistory
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Which screen of a match in progress is showing. */
@Serializable
enum class MatchScreen { Game, TurnResult, LegResult, GameOver, Stats }

@Serializable
data class GameUiState(
    /** The match in progress, or null on the setup screen. */
    val match: MatchState? = null,
    val screen: MatchScreen = MatchScreen.Game,
    /** The turn just played, for the turn result screen. */
    val lastTurn: TurnRecord? = null,
)

/**
 * The match in progress and where the player is in it. Saves to [history] as legs are won.
 *
 * The ViewModel itself outlives configuration changes (rotation, folding, resizing). The state is
 * also written to [savedState] so an unfinished match comes back after the OS kills the app's
 * process in the background.
 */
@AssistedInject
class GameViewModel(
    private val history: MatchHistory,
    @Assisted private val savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    init {
        savedState.setSavedStateProvider(STATE_KEY) {
            val json = Json.encodeToString(GameUiState.serializer(), _state.value)
            // Saved state travels through a Binder transaction with a ~1 MB limit; a match too
            // long to fit is skipped rather than crashing the app.
            savedStateOf {
                if (json.length <= MAX_SAVED_CHARS) putString(STATE_KEY, json)
            }
        }
        // Save whenever a leg is won, a winning turn is undone, or the match is decided.
        viewModelScope.launch {
            _state.map { it.match }
                .filterNotNull()
                .distinctUntilChangedBy { it.id to it.finishedLegs.size }
                .collectLatest { history.save(it, now()) }
        }
    }

    fun startMatch(type: GameType, names: List<String>, bestOf: Int) {
        _state.value = GameUiState(match = MatchEngine.newMatch(type, names, bestOf, startedAt = now()))
    }

    fun submitTurn(darts: List<DartHit>) = _state.update { state ->
        val match = state.match ?: return@update state
        val (next, result) = MatchEngine.submitTurn(match, darts)
        if (!result.accepted) return@update state
        state.copy(
            match = next,
            lastTurn = result.record,
            screen = when {
                next.isOver -> MatchScreen.GameOver
                next.isLegOver -> MatchScreen.LegResult
                else -> MatchScreen.TurnResult
            },
        )
    }

    fun undo() = updateMatch(MatchEngine::undo)

    fun nextLeg() = updateMatch(MatchEngine::nextLeg)

    fun showStats() = _state.update { it.copy(screen = MatchScreen.Stats) }

    /** Back to the game from the turn result screen. */
    fun continueGame() = _state.update { it.copy(screen = MatchScreen.Game) }

    /** Leaves the stats screen for wherever the match stands. */
    fun closeStats() = _state.update { state ->
        val match = state.match ?: return@update state
        state.copy(
            screen = when {
                match.isOver -> MatchScreen.GameOver
                match.isLegOver -> MatchScreen.LegResult
                else -> MatchScreen.Game
            },
        )
    }

    /** Ends the match and goes back to setup. What was saved stays saved. */
    fun endMatch() {
        _state.value = GameUiState()
    }

    private fun updateMatch(change: (MatchState) -> MatchState) = _state.update { state ->
        val match = state.match ?: return@update state
        state.copy(match = change(match), screen = MatchScreen.Game)
    }

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private fun restoreState(): GameUiState {
        val saved = savedState.get<SavedState>(STATE_KEY) ?: return GameUiState()
        val json = saved.read { getStringOrNull(STATE_KEY) } ?: return GameUiState()
        // A state from an older app version that no longer decodes just means starting fresh.
        return runCatching { Json.decodeFromString(GameUiState.serializer(), json) }.getOrDefault(GameUiState())
    }

    /** Creates the ViewModel with a [SavedStateHandle] from the host (Activity or UIViewController). */
    @AssistedFactory
    @ViewModelAssistedFactoryKey(GameViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): GameViewModel {
            // Hosts without a saved-state registry (previews, tests) get a handle that isn't persisted.
            val canSave = extras[SAVED_STATE_REGISTRY_OWNER_KEY] != null && extras[VIEW_MODEL_STORE_OWNER_KEY] != null
            return create(if (canSave) extras.createSavedStateHandle() else SavedStateHandle())
        }

        fun create(@Assisted savedState: SavedStateHandle): GameViewModel
    }

    private companion object {
        const val STATE_KEY = "game"

        /** About 400 KB as UTF-16, well under the Binder limit. */
        const val MAX_SAVED_CHARS = 200_000
    }
}
