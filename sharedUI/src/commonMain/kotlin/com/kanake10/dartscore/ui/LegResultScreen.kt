package com.kanake10.dartscore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanake10.dartscore.dart.MatchState

/** Between legs: who won the leg, the match score so far, the leg-by-leg record and who throws next. */
@Composable
fun LegResultScreen(
    match: MatchState,
    onNextLeg: () -> Unit,
    onStats: () -> Unit,
    onUndo: () -> Unit,
) {
    val leg = match.finishedLegs.last()
    val winnerName = match.playerNames[leg.winner]
    val scores = match.legScores
    val leader = scores.indices.maxBy { scores[it] }.takeIf { i -> scores.count { it == scores[i] } == 1 }
    val nextStarter = match.playerNames[match.nextLegStarter]

    DartScreen {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GameHeader(match.gameType)
                Spacer(Modifier.height(4.dp))
                StatusIcon(success = true, size = 80.dp)
                Text(
                    "LEG ${leg.number} WON",
                    color = DartColors.Muted,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Text(winnerName, color = DartColors.Text, fontSize = 34.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Text(
                    "Checked out in ${leg.winnerDarts} darts",
                    color = DartColors.Neon,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                MatchScoreCard(match.playerNames, scores, match.bestOf, highlight = leader)

                SectionTitle("LEG BY LEG", Modifier.fillMaxWidth().padding(top = 4.dp))
                LegRecord(match.finishedLegs.map { it.toSavedLeg() }, match.playerNames)

                OutlineButton("MATCH STATISTICS", onClick = onStats)
                OutlineButton("UNDO WINNING TURN", onClick = onUndo)
            }
            // Pinned so it is always reachable.
            NeonButton("START LEG ${match.legNumber + 1}", Modifier.padding(top = 12.dp), onClick = onNextLeg)
            Text(
                "$nextStarter throws first",
                Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
                color = DartColors.Muted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
