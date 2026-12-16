package com.kanake10.dartscore.wear

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SwipeToDismissBox
import com.kanake10.dartscore.dart.DartHit
import com.kanake10.dartscore.di.AppGraph
import com.kanake10.dartscore.ui.DartColors
import com.kanake10.dartscore.ui.GameViewModel
import com.kanake10.dartscore.ui.HistoryViewModel
import com.kanake10.dartscore.ui.MatchScreen
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel

/** The whole watch app, with its ViewModels created from [graph]. */
@Composable
fun WearDartApp(graph: AppGraph) {
    CompositionLocalProvider(LocalMetroViewModelFactory provides graph.metroViewModelFactory) {
        WearDartTheme {
            AppScaffold { WearDartContent() }
        }
    }
}

/** The app's colours on Wear Material 3, so the watch looks like the phone, TV and desktop apps. */
@Composable
fun WearDartTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme(
            primary = DartColors.Neon,
            primaryDim = DartColors.Neon,
            onPrimary = DartColors.OnNeon,
            primaryContainer = DartColors.NeonDark,
            onPrimaryContainer = DartColors.Neon,
            surfaceContainerLow = DartColors.Field,
            surfaceContainer = DartColors.Card,
            surfaceContainerHigh = DartColors.CardBorder,
            onSurface = DartColors.Text,
            onSurfaceVariant = DartColors.Muted,
            outline = DartColors.CardBorder,
            outlineVariant = DartColors.CardBorder,
            background = DartColors.Background,
            onBackground = DartColors.Text,
            error = DartColors.Bust,
            errorDim = DartColors.Bust,
        ),
        content = content,
    )
}

@Composable
private fun WearDartContent() {
    val game = metroViewModel<GameViewModel>()
    val state by game.state.collectAsStateWithLifecycle()
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var confirmQuit by rememberSaveable { mutableStateOf(false) }

    val match = state.match
    if (match == null) {
        if (showHistory) {
            val history = metroViewModel<HistoryViewModel>()
            val matches by history.matches.collectAsStateWithLifecycle()
            SwipeBack("history", onBack = { showHistory = false }) {
                WearHistoryScreen(matches, onClear = history::clearHistory)
            }
        } else {
            // The first screen: swiping it away closes the app, as on any watch app.
            WearSetupScreen(onStart = game::startMatch, onHistory = { showHistory = true })
        }
        return
    }

    // Darts picked so far this turn, as target, multiplier, target, multiplier … Cleared when a
    // turn is submitted or undone and for each new leg; saveable so they survive process death.
    var picked by rememberSaveable(match.legNumber, match.currentLeg.turns.size) { mutableStateOf(listOf<Int>()) }
    val darts = picked.chunked(2).map { (target, multiplier) -> DartHit(target, multiplier) }
    var picking by rememberSaveable(match.legNumber, match.currentLeg.turns.size) { mutableStateOf(false) }

    QuitMatchAlert(
        visible = confirmQuit,
        onQuit = {
            confirmQuit = false
            game.endMatch()
        },
        onDismiss = { confirmQuit = false },
    )

    if (state.screen == MatchScreen.Game && picking) {
        SwipeBack("pick", onBack = { picking = false }) {
            DartPickerScreen(dartNumber = darts.size + 1) { hit ->
                picked = picked + listOf(hit.target, hit.multiplier)
                picking = false
            }
        }
        return
    }

    val onBack: () -> Unit = when (state.screen) {
        MatchScreen.Game, MatchScreen.LegResult -> { { confirmQuit = true } }
        MatchScreen.TurnResult -> game::continueGame
        MatchScreen.Stats -> game::closeStats
        MatchScreen.GameOver -> game::endMatch
    }
    SwipeBack(state.screen, onBack) {
        when (state.screen) {
            MatchScreen.Game -> WearGameScreen(
                match = match,
                darts = darts,
                onAddDart = { picking = true },
                onRemoveDart = { picked = picked.dropLast(2) },
                onSubmit = { game.submitTurn(darts + List(3 - darts.size) { DartHit.MISS }) },
                onUndo = game::undo,
                onStats = game::showStats,
                onLeave = { confirmQuit = true },
            )

            MatchScreen.TurnResult -> state.lastTurn?.let { record ->
                WearTurnResultScreen(match.currentLeg, record, onContinue = game::continueGame)
            }

            MatchScreen.LegResult -> WearLegResultScreen(
                match = match,
                onNextLeg = game::nextLeg,
                onStats = game::showStats,
                onUndo = game::undo,
            )

            MatchScreen.GameOver -> WearGameOverScreen(
                match = match,
                onNewGame = game::endMatch,
                onStats = game::showStats,
                onUndo = game::undo,
            )

            MatchScreen.Stats -> WearStatsScreen(match)
        }
    }
}

/**
 * A screen that goes back when swiped to the right, as watch screens do, or when the watch's back
 * button is pressed. Without it, the swipe would close the whole app.
 */
@Composable
private fun SwipeBack(screenKey: Any, onBack: () -> Unit, content: @Composable () -> Unit) {
    BackHandler(onBack = onBack)
    // Starts a fresh swipe state when a swipe doesn't leave the screen (it opens a dialog instead).
    var swipes by remember { mutableIntStateOf(0) }
    key(screenKey, swipes) {
        SwipeToDismissBox(
            onDismissed = {
                swipes++
                onBack()
            },
        ) { isBackground ->
            if (!isBackground) content()
        }
    }
}
