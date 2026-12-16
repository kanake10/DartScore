package com.kanake10.dartscore.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Text
import com.kanake10.dartscore.dart.GameState
import com.kanake10.dartscore.dart.MatchState
import com.kanake10.dartscore.dart.MatchStats
import com.kanake10.dartscore.dart.TurnRecord
import com.kanake10.dartscore.dart.oneDecimal
import com.kanake10.dartscore.data.SavedMatch
import com.kanake10.dartscore.ui.DartColors
import com.kanake10.dartscore.ui.StatusIcon
import com.kanake10.dartscore.ui.matchLengthLabel

/**
 * The turn just played: what it scored, or a bust, and who throws next. It shows after every
 * turn, so it fits without scrolling and NEXT is always in reach.
 */
@Composable
fun WearTurnResultScreen(state: GameState, record: TurnRecord, onContinue: () -> Unit) {
    val countdown = state.gameType.isCountdown
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            StatusIcon(success = !record.bust, size = 30.dp)
            CenterText(
                when {
                    record.bust -> "${record.playerName}: bust!"
                    countdown -> "${record.playerName}: ${record.scored}"
                    else -> "${record.playerName}: ${record.marks} marks"
                },
                DartColors.Text,
                16.sp,
                FontWeight.Bold,
            )
            CenterText(
                when {
                    record.bust -> "Stays on ${record.scoreAfter}"
                    countdown -> "${record.scoreAfter} left"
                    else -> "${record.scoreAfter} points"
                },
                if (record.bust) DartColors.Bust else DartColors.Neon,
                15.sp,
                FontWeight.Bold,
            )
            CenterText(record.darts.joinToString("  ") { it.label }, DartColors.Muted, 12.sp)
            CenterText("${state.players[state.currentPlayer].name} to throw", DartColors.Text, 12.sp)
        }
        EdgeButton(onClick = onContinue, modifier = Modifier.align(Alignment.BottomCenter)) {
            Text("NEXT", fontWeight = FontWeight.Bold)
        }
    }
}

/** Between legs: who won the leg, the match score and who throws first next. */
@Composable
fun WearLegResultScreen(match: MatchState, onNextLeg: () -> Unit, onStats: () -> Unit, onUndo: () -> Unit) {
    val leg = match.finishedLegs.last()
    WearList(edgeButton = { MainEdgeButton("LEG ${match.legNumber + 1}", onClick = onNextLeg) }) {
        item { StatusIcon(success = true, size = 40.dp) }
        item { CenterText("LEG ${leg.number} WON", DartColors.Muted, 12.sp, FontWeight.Bold) }
        item { CenterText(match.playerNames[leg.winner], DartColors.Text, 20.sp, FontWeight.Black) }
        item { CenterText("in ${leg.winnerDarts} darts", DartColors.Neon, 13.sp, FontWeight.SemiBold) }
        item { Header("MATCH SCORE") }
        matchScoreItems(match.playerNames, match.legScores, highlight = null)
        item { CenterText(matchLengthLabel(match.bestOf), DartColors.Muted, 12.sp) }
        item { CenterText("${match.playerNames[match.nextLegStarter]} throws first", DartColors.Text, 13.sp) }
        item { ListButton("Match stats", onClick = onStats) }
        item { ListButton("Undo winning turn", onClick = onUndo) }
    }
}

/** The match is won. */
@Composable
fun WearGameOverScreen(match: MatchState, onNewGame: () -> Unit, onStats: () -> Unit, onUndo: () -> Unit) {
    val winner = match.winner ?: 0
    WearList(edgeButton = { MainEdgeButton("NEW GAME", onClick = onNewGame) }) {
        item { StatusIcon(success = true, size = 40.dp) }
        item { CenterText(match.playerNames[winner], DartColors.Text, 22.sp, FontWeight.Black) }
        item { CenterText("WINS!", DartColors.Gold, 26.sp, FontWeight.Black) }
        if (match.bestOf > 1) {
            item { Header("MATCH SCORE") }
            matchScoreItems(match.playerNames, match.legScores, highlight = winner)
        }
        item { ListButton("Match stats", onClick = onStats) }
        item { ListButton("Undo winning turn", onClick = onUndo) }
    }
}

private fun ScalingLazyListScope.matchScoreItems(
    names: List<String>,
    scores: List<Int>,
    highlight: Int?,
) {
    names.forEachIndexed { i, name ->
        item { ValueRow(name, scores[i].toString(), highlighted = i == highlight) }
    }
}

/** Each player's numbers across the whole match. Swipe right to go back. */
@Composable
fun WearStatsScreen(match: MatchState) {
    val countdown = match.gameType.isCountdown
    val stats = MatchStats.forMatch(match)
    WearList {
        item { CenterText("MATCH STATS", DartColors.Muted, 12.sp, FontWeight.Bold) }
        if (match.bestOf > 1) {
            item { CenterText("Legs ${match.legScores.joinToString("–")}", DartColors.Text, 14.sp, FontWeight.Bold) }
        }
        stats.forEach { s ->
            item { Header(s.name.uppercase()) }
            if (countdown) {
                item { ValueRow("Average", s.threeDartAverage.oneDecimal()) }
                item { ValueRow("Highest", s.highestTurn.toString()) }
                item {
                    ValueRow("Checkout", if (s.checkoutAttempts == 0) "—" else "${s.checkoutPercent.oneDecimal()}%")
                }
                item { ValueRow("Busts", s.busts.toString()) }
            } else {
                item { ValueRow("Marks/round", s.marksPerRound.oneDecimal()) }
                item { ValueRow("Best round", "${s.highestTurn} marks") }
                item { ValueRow("Points", s.totalScored.toString()) }
            }
        }
    }
}

/** Saved matches, newest first. Swipe right to go back. */
@Composable
fun WearHistoryScreen(matches: List<SavedMatch>, onClear: () -> Unit) {
    val confirmClear = rememberSaveable { mutableStateOf(false) }
    ClearHistoryAlert(
        visible = confirmClear.value,
        onClear = {
            confirmClear.value = false
            onClear()
        },
        onDismiss = { confirmClear.value = false },
    )
    WearList {
        item { CenterText("PAST MATCHES", DartColors.Muted, 12.sp, FontWeight.Bold) }
        if (matches.isEmpty()) {
            item { CenterText("No matches yet. Win a leg and it's saved here.", DartColors.Muted, 13.sp) }
        }
        matches.forEach { match ->
            val label = buildString {
                append(match.gameType.label)
                if (match.bestOf > 1) append(" · Bo${match.bestOf}")
                if (!match.isFinished) append(" · unfinished")
            }
            item { Header(label.uppercase()) }
            match.players.forEachIndexed { i, name ->
                item { ValueRow(name, match.legScores[i].toString(), highlighted = match.winner == i) }
            }
        }
        if (matches.isNotEmpty()) {
            item { ListButton("Clear history", destructive = true, onClick = { confirmClear.value = true }) }
        }
    }
}
