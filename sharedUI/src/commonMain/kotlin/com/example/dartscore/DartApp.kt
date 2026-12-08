package com.example.dartscore

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.example.dartscore.dart.DartGameEngine
import com.example.dartscore.dart.GameState
import com.example.dartscore.dart.TurnRecord
import com.example.dartscore.ui.BackHandler
import com.example.dartscore.ui.DartTheme
import com.example.dartscore.ui.GameOverScreen
import com.example.dartscore.ui.GameScreen
import com.example.dartscore.ui.QuitMatchDialog
import com.example.dartscore.ui.SetupScreen
import com.example.dartscore.ui.StatsScreen
import com.example.dartscore.ui.TurnResultScreen

private enum class Screen { Setup, Game, TurnResult, GameOver, Stats }

@Composable
@Preview
fun DartApp() {
    DartTheme {
        var game by remember { mutableStateOf<GameState?>(null) }
        var screen by remember { mutableStateOf(Screen.Setup) }
        var lastTurn by remember { mutableStateOf<TurnRecord?>(null) }
        var confirmQuit by remember { mutableStateOf(false) }

        val state = game
        if (state == null) {
            SetupScreen(onStart = { type, names ->
                game = DartGameEngine.newGame(type, names)
                screen = Screen.Game
            })
            return@DartTheme
        }

        val newGame = {
            game = null
            screen = Screen.Setup
        }
        val undo = {
            game = DartGameEngine.undo(state)
            screen = Screen.Game
        }
        val backFromStats = { screen = if (state.isOver) Screen.GameOver else Screen.Game }

        // Back button (Android) / edge swipe (iOS). Not registered on Setup, so there the
        // system default applies. While the quit dialog is open, the dialog handles back itself.
        BackHandler(enabled = !confirmQuit) {
            when (screen) {
                Screen.Setup, Screen.Game -> confirmQuit = true
                Screen.TurnResult -> screen = Screen.Game
                Screen.Stats -> backFromStats()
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
            Screen.Setup, Screen.Game -> GameScreen(
                state = state,
                onSubmit = { darts ->
                    val result = DartGameEngine.submitTurn(state, darts)
                    if (result.accepted) {
                        game = result.state
                        lastTurn = result.record
                        screen = if (result.state.isOver) Screen.GameOver else Screen.TurnResult
                    }
                },
                onUndo = undo,
                onStats = { screen = Screen.Stats },
                onNewGame = { confirmQuit = true },
            )

            Screen.TurnResult -> lastTurn?.let { record ->
                TurnResultScreen(state = state, record = record, onContinue = { screen = Screen.Game })
            }

            Screen.GameOver -> GameOverScreen(
                state = state,
                onNewGame = newGame,
                onStats = { screen = Screen.Stats },
                onUndo = undo,
            )

            Screen.Stats -> StatsScreen(
                state = state,
                onBack = backFromStats,
            )
        }
    }
}
