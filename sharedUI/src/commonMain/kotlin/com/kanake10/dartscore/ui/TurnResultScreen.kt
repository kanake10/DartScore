package com.kanake10.dartscore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanake10.dartscore.dart.GameState
import com.kanake10.dartscore.dart.TurnRecord

@Composable
fun TurnResultScreen(state: GameState, record: TurnRecord, onContinue: () -> Unit) {
    val countdown = state.gameType.isCountdown
    DartScreen {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GameHeader(state.gameType)
            Scoreboard(state)

            Spacer(Modifier.height(8.dp))
            StatusIcon(success = !record.bust)
            Text(
                when {
                    record.bust -> "Bust!"
                    countdown -> "Scored ${record.scored} points"
                    else -> "${record.marks} marks · ${record.scored} points"
                },
                color = DartColors.Text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                when {
                    record.bust -> "Score stays at ${record.scoreAfter}"
                    countdown -> "New score: ${record.scoreAfter}"
                    else -> "Total points: ${record.scoreAfter}"
                },
                color = if (record.bust) DartColors.Bust else DartColors.Neon,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                record.darts.joinToString("   ") { it.label },
                color = DartColors.Muted,
                fontSize = 15.sp,
            )

            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = DartColors.CardBorder)
            SectionTitle("MATCH HISTORY", Modifier.fillMaxWidth())
            HistoryList(state, limit = 5)
        }
        // Pinned below the scrolling content so it is always reachable.
        OutlineButton("CONTINUE", Modifier.padding(top = 12.dp), onClick = onContinue)
        }
    }
}

/** Numbered list of turns: player, points scored and the score that left. */
@Composable
fun HistoryList(state: GameState, limit: Int = Int.MAX_VALUE, showDarts: Boolean = false) {
    val numbered = state.turns.withIndex().toList().takeLast(limit)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (numbered.isEmpty()) {
            Text("No turns recorded yet.", color = DartColors.Muted)
        }
        numbered.forEach { (i, turn) ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DartColors.Card)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}.", color = DartColors.Text, fontSize = 17.sp, modifier = Modifier.width(34.dp))
                    Text(turn.playerName, color = DartColors.Text, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Text(
                        if (turn.bust) "BUST" else turn.scored.toString(),
                        color = if (turn.bust) DartColors.Bust else DartColors.Text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(56.dp),
                    )
                    Text("  →  ", color = DartColors.Muted, fontSize = 17.sp)
                    Text(
                        turn.scoreAfter.toString(),
                        color = if (turn.checkout) DartColors.Neon else DartColors.Text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(48.dp),
                    )
                }
                if (showDarts) {
                    Text(
                        turn.darts.joinToString("  ·  ") { it.label },
                        color = DartColors.Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 34.dp, top = 2.dp),
                    )
                }
            }
        }
    }
}
