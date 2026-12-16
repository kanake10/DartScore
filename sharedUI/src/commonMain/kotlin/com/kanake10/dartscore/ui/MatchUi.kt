package com.kanake10.dartscore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanake10.dartscore.data.SavedLeg
import com.kanake10.dartscore.dart.LegResult
import com.kanake10.dartscore.dart.MatchState
import com.kanake10.dartscore.dart.legsToWin

fun matchLengthLabel(bestOf: Int): String =
    if (bestOf == 1) "Single leg" else "Best of $bestOf · first to ${legsToWin(bestOf)}"

fun LegResult.toSavedLeg() = SavedLeg(number, winner, startingPlayer, winnerDarts)

/** "LEG 2" with the match length, above the scoreboard. Hidden for single-leg games. */
@Composable
fun LegBar(match: MatchState) {
    if (match.bestOf == 1) return
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DartColors.Field)
            .border(1.dp, DartColors.CardBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("LEG ${match.legNumber}", color = DartColors.Neon, fontSize = 15.sp, fontWeight = FontWeight.Black)
        Text(
            matchLengthLabel(match.bestOf).uppercase(),
            Modifier.weight(1f),
            color = DartColors.Muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
        )
    }
}

/** Legs won as filled dots out of the legs needed; a count when there are too many to draw. */
@Composable
fun LegPips(won: Int, toWin: Int, modifier: Modifier = Modifier) {
    if (toWin > 6) {
        Text("$won / $toWin legs", modifier, color = DartColors.Neon, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(toWin) { i ->
            val filled = i < won
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (filled) DartColors.Neon else DartColors.Field)
                    .border(1.5.dp, if (filled) DartColors.Neon else DartColors.Muted, CircleShape),
            )
        }
    }
}

/** Each player's legs won, side by side, with the leader (or winner) highlighted. */
@Composable
fun MatchScoreCard(names: List<String>, scores: List<Int>, bestOf: Int, highlight: Int?) {
    DartCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("MATCH SCORE", color = DartColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                names.forEachIndexed { i, name ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            scores[i].toString(),
                            color = if (i == highlight) DartColors.Neon else DartColors.Text,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            name,
                            color = if (i == highlight) DartColors.Neon else DartColors.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Text(matchLengthLabel(bestOf), color = DartColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** One row per leg: who won it, in how many darts, and who threw first. */
@Composable
fun LegRecord(legs: List<SavedLeg>, names: List<String>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DartColors.Card)
            .border(1.dp, DartColors.CardBorder, RoundedCornerShape(14.dp)),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            HeaderCell("LEG", Modifier.width(40.dp))
            HeaderCell("WINNER", Modifier.weight(1f))
            HeaderCell("DARTS", Modifier.width(56.dp), TextAlign.End)
            HeaderCell("THREW 1ST", Modifier.weight(1f), TextAlign.End)
        }
        legs.forEach { leg ->
            HorizontalDivider(color = DartColors.CardBorder)
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${leg.number}", Modifier.width(40.dp), color = DartColors.Muted, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    names.getOrElse(leg.winner) { "?" },
                    Modifier.weight(1f),
                    color = DartColors.Neon,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("${leg.winnerDarts}", Modifier.width(56.dp), color = DartColors.Text, fontSize = 15.sp, textAlign = TextAlign.End)
                Text(
                    names.getOrElse(leg.startingPlayer) { "?" },
                    Modifier.weight(1f),
                    color = DartColors.Muted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier, align: TextAlign = TextAlign.Start) {
    Text(text, modifier, color = DartColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = align)
}
