package com.kanake10.dartscore

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.kanake10.dartscore.data.InMemoryMatchHistory
import com.kanake10.dartscore.di.AppGraph
import com.kanake10.dartscore.ui.BackHandler
import com.kanake10.dartscore.ui.DartTheme
import com.kanake10.dartscore.ui.GameOverScreen
import com.kanake10.dartscore.ui.GameScreen
import com.kanake10.dartscore.ui.GameViewModel
import com.kanake10.dartscore.ui.HistoryScreen
import com.kanake10.dartscore.ui.HistoryViewModel
import com.kanake10.dartscore.ui.LocalIsTv
import com.kanake10.dartscore.ui.LegResultScreen
import com.kanake10.dartscore.ui.MatchScreen
import com.kanake10.dartscore.ui.QuitMatchDialog
import com.kanake10.dartscore.ui.SetupScreen
import com.kanake10.dartscore.ui.StatsScreen
import com.kanake10.dartscore.ui.TurnResultScreen
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.reflect.KClass

/** The whole app, with its ViewModels created from [graph]. Pass [isTv] when driven by a TV remote. */
@Composable
fun DartApp(graph: AppGraph, isTv: Boolean = false) {
    CompositionLocalProvider(
        LocalMetroViewModelFactory provides graph.metroViewModelFactory,
        LocalIsTv provides isTv,
    ) {
        DartAppContent()
    }
}

/** The app with an in-memory match history, for previews. */
@Composable
@Preview
fun DartAppPreview() {
    val owner = remember {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    val factory = remember {
        val history = InMemoryMatchHistory()
        object : MetroViewModelFactory() {
            override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel> = mapOf(
                GameViewModel::class to { GameViewModel(history) },
                HistoryViewModel::class to { HistoryViewModel(history) },
            )
        }
    }
    CompositionLocalProvider(
        LocalViewModelStoreOwner provides owner,
        LocalMetroViewModelFactory provides factory,
    ) {
        DartAppContent()
    }
}

@Composable
private fun DartAppContent() {
    DartTheme {
        val game = metroViewModel<GameViewModel>()
        val state by game.state.collectAsStateWithLifecycle()
        var showHistory by rememberSaveable { mutableStateOf(false) }
        var confirmQuit by rememberSaveable { mutableStateOf(false) }

        val match = state.match
        if (match == null) {
            if (showHistory) {
                val history = metroViewModel<HistoryViewModel>()
                val matches by history.matches.collectAsStateWithLifecycle()
                BackHandler { showHistory = false }
                HistoryScreen(
                    matches = matches,
                    onBack = { showHistory = false },
                    onClear = history::clearHistory,
                )
            } else {
                SetupScreen(
                    onStart = game::startMatch,
                    onHistory = { showHistory = true },
                )
            }
            return@DartTheme
        }

        // Back button (Android, TV remote) / edge swipe (iOS) / Escape (desktop). While the quit
        // dialog is open, the dialog handles back itself.
        BackHandler(enabled = !confirmQuit) {
            when (state.screen) {
                MatchScreen.Game, MatchScreen.LegResult -> confirmQuit = true
                MatchScreen.TurnResult -> game.continueGame()
                MatchScreen.Stats -> game.closeStats()
                MatchScreen.GameOver -> game.endMatch()
            }
        }
        if (confirmQuit) {
            QuitMatchDialog(
                onQuit = {
                    confirmQuit = false
                    game.endMatch()
                },
                onDismiss = { confirmQuit = false },
            )
        }

        when (state.screen) {
            MatchScreen.Game -> GameScreen(
                match = match,
                onSubmit = game::submitTurn,
                onUndo = game::undo,
                onStats = game::showStats,
                onNewGame = { confirmQuit = true },
            )

            MatchScreen.TurnResult -> state.lastTurn?.let { record ->
                TurnResultScreen(state = match.currentLeg, record = record, onContinue = game::continueGame)
            }

            MatchScreen.LegResult -> LegResultScreen(
                match = match,
                onNextLeg = game::nextLeg,
                onStats = game::showStats,
                onUndo = game::undo,
            )

            MatchScreen.GameOver -> GameOverScreen(
                match = match,
                onNewGame = game::endMatch,
                onStats = game::showStats,
                onUndo = game::undo,
            )

            MatchScreen.Stats -> StatsScreen(
                match = match,
                onBack = game::closeStats,
            )
        }
    }
}
