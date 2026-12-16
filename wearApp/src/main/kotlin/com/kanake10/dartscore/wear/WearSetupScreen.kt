package com.kanake10.dartscore.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanake10.dartscore.dart.GameType
import com.kanake10.dartscore.dart.bestOfOptions
import com.kanake10.dartscore.ui.CircleChoice
import com.kanake10.dartscore.ui.DartColors
import com.kanake10.dartscore.ui.Wordmark
import com.kanake10.dartscore.ui.matchLengthLabel
import androidx.wear.compose.material3.Text

private val GameTypeSaver = Saver<GameType, String>(save = { it.name }, restore = { GameType.valueOf(it) })

/**
 * Picks the game, players and match length. There is no keyboard worth typing names on at this
 * size, so players are "Player 1", "Player 2" …
 */
@Composable
fun WearSetupScreen(
    onStart: (gameType: GameType, names: List<String>, bestOf: Int) -> Unit,
    onHistory: () -> Unit,
) {
    var gameType by rememberSaveable(stateSaver = GameTypeSaver) { mutableStateOf(GameType.GAME_501) }
    var playerCount by rememberSaveable { mutableIntStateOf(2) }
    var bestOf by rememberSaveable { mutableIntStateOf(3) }

    WearList(
        edgeButton = {
            MainEdgeButton("START") {
                onStart(gameType, List(playerCount) { "Player ${it + 1}" }, bestOf)
            }
        },
    ) {
        item { Wordmark(20.sp, Modifier.padding(bottom = 4.dp)) }

        item { Header("GAME") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GameType.entries.forEach { type ->
                    CircleChoice(
                        text = if (type == GameType.CRICKET) "CR" else type.label,
                        selected = gameType == type,
                        onClick = { gameType = type },
                    )
                }
            }
        }
        item { Text(if (gameType.isCountdown) "Double out" else "Cricket", color = DartColors.Neon, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

        item { Header("PLAYERS") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (2..4).forEach { count ->
                    CircleChoice("$count", selected = playerCount == count, onClick = { playerCount = count })
                }
            }
        }

        item { Header("MATCH LENGTH") }
        item {
            val index = bestOfOptions.indexOf(bestOf)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CircleChoice("–", selected = false, enabled = index > 0) { bestOf = bestOfOptions[index - 1] }
                Text(
                    if (bestOf == 1) "1 leg" else "Best of $bestOf",
                    Modifier.weight(1f),
                    color = DartColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                CircleChoice("+", selected = false, enabled = index < bestOfOptions.lastIndex) {
                    bestOf = bestOfOptions[index + 1]
                }
            }
        }
        item { CenterText(matchLengthLabel(bestOf), DartColors.Muted, 12.sp) }

        item { ListButton("Past matches", onClick = onHistory) }
    }
}
