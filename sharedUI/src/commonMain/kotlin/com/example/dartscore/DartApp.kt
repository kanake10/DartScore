package com.example.dartscore

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.example.dartscore.dart.MatchEngine
import com.example.dartscore.dart.MatchState
import com.example.dartscore.dart.TurnRecord
import com.example.dartscore.data.MatchRepository
import com.example.dartscore.ui.BackHandler
import com.example.dartscore.ui.DartTheme
import com.example.dartscore.ui.GameOverScreen
import com.example.dartscore.ui.GameScreen
import com.example.dartscore.ui.HistoryScreen
import com.example.dartscore.ui.LegResultScreen
import com.example.dartscore.ui.QuitMatchDialog
import com.example.dartscore.ui.SetupScreen
import com.example.dartscore.ui.StatsScreen
import com.example.dartscore.ui.TurnResultScreen
import kotlin.time.Clock
import kotlinx.coroutines.launch

private enum class Screen { Game, TurnResult, LegResult, GameOver, Stats }

private fun now(): Long = Clock.System.now().toEpochMilliseconds()

/**
 * The whole app. [repository] saves finished legs and matches; without one (e.g. in previews)
 * the app works the same but keeps no history.
 */
@Composable
@Preview
fun DartApp(repository: MatchRepository? = null) {
    DartTheme {
        var match by remember { mutableStateOf<MatchState?>(null) }
        var screen by remember { mutableStateOf(Screen.Game) }
        var showHistory by remember { mutableStateOf(false) }
        var lastTurn by remember { mutableStateOf<TurnRecord?>(null) }
        var confirmQuit by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        val current = match

        // Save whenever a leg is won, a winning turn is undone, or the match is decided.
        if (current != null && repository != null) {
            LaunchedEffect(current.id, current.finishedLegs.size) {
                repository.save(current, now())
            }
        }

        if (current == null) {
            if (showHistory && repository != null) {
                val matches by remember(repository) { repository.matches }.collectAsState(emptyList())
                BackHandler { showHistory = false }
                HistoryScreen(
                    matches = matches,
                    onBack = { showHistory = false },
                    onClear = { scope.launch { repository.clearHistory() } },
                )
            } else {
                SetupScreen(
                    onStart = { type, names, bestOf ->
                        match = MatchEngine.newMatch(type, names, bestOf, startedAt = now())
                        screen = Screen.Game
                    },
                    onHistory = repository?.let { { showHistory = true } },
                )
            }
            return@DartTheme
        }

        val newGame = {
            match = null
            screen = Screen.Game
        }
        val undo = {
            match = MatchEngine.undo(current)
            screen = Screen.Game
        }
        val nextLeg = {
            match = MatchEngine.nextLeg(current)
            screen = Screen.Game
        }
        val afterLeg = when {
            current.isOver -> Screen.GameOver
            current.isLegOver -> Screen.LegResult
            else -> Screen.Game
        }

        // Back button (Android) / edge swipe (iOS). While the quit dialog is open, the dialog
        // handles back itself.
        BackHandler(enabled = !confirmQuit) {
            when (screen) {
                Screen.Game, Screen.LegResult -> confirmQuit = true
                Screen.TurnResult -> screen = Screen.Game
                Screen.Stats -> screen = afterLeg
                Screen.GameOver -> newGame()
            }
        }
        if (confirmQuit) {
            QuitMatchDialog(
                onQuit = {
                    confirmQuit = false
                    newGame()
                },
                onDismiss = { confirmQuit = false },
            )
        }

        when (screen) {
            Screen.Game -> GameScreen(
                match = current,
                onSubmit = { darts ->
                    val (next, result) = MatchEngine.submitTurn(current, darts)
                    if (result.accepted) {
                        match = next
                        lastTurn = result.record
                        screen = when {
                            next.isOver -> Screen.GameOver
                            next.isLegOver -> Screen.LegResult
                            else -> Screen.TurnResult
                        }
                    }
                },
                onUndo = undo,
                onStats = { screen = Screen.Stats },
                onNewGame = { confirmQuit = true },
            )

            Screen.TurnResult -> lastTurn?.let { record ->
                TurnResultScreen(state = current.currentLeg, record = record, onContinue = { screen = Screen.Game })
            }

            Screen.LegResult -> LegResultScreen(
                match = current,
                onNextLeg = nextLeg,
                onStats = { screen = Screen.Stats },
                onUndo = undo,
            )

            Screen.GameOver -> GameOverScreen(
                match = current,
                onNewGame = newGame,
                onStats = { screen = Screen.Stats },
                onUndo = undo,
            )

            Screen.Stats -> StatsScreen(
                match = current,
                onBack = { screen = afterLeg },
            )
        }
    }
}

