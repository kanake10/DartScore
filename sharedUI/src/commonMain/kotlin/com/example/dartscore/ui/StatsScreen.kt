package com.example.dartscore.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dartscore.dart.GameState
import com.example.dartscore.dart.MatchStats
import com.example.dartscore.dart.PlayerStats
import com.example.dartscore.dart.cricketTargets
import com.example.dartscore.dart.oneDecimal

private val tabs = listOf("Overview", "History", "Stats")

@Composable
fun StatsScreen(state: GameState, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val stats = MatchStats.forGame(state)

    DartScreen {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(18.dp)) {
                        val s = size.width
                        val stroke = 2.5.dp.toPx()
                        drawLine(DartColors.Text, Offset(s * 0.7f, 0f), Offset(s * 0.2f, s / 2), stroke, StrokeCap.Round)
                        drawLine(DartColors.Text, Offset(s * 0.2f, s / 2), Offset(s * 0.7f, s), stroke, StrokeCap.Round)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text("Match Statistics", color = DartColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                tabs.forEachIndexed { i, label ->
                    Column(
                        Modifier.weight(1f).clickable { tab = i }.padding(top = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            label,
                            color = if (tab == i) DartColors.Neon else DartColors.Muted,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            Modifier.fillMaxWidth().height(3.dp)
                                .background(if (tab == i) DartColors.Neon else DartColors.CardBorder),
                        )
                    }
                }
            }

            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (tab) {
                    0 -> Overview(state, stats) { tab = 1 }
                    1 -> HistoryList(state, showDarts = true)
                    else -> stats.forEachIndexed { i, s -> DetailCard(state, i, s) }
                }
            }
        }
    }
}

@Composable
private fun Overview(state: GameState, stats: List<PlayerStats>, onHistory: () -> Unit) {
    val countdown = state.gameType.isCountdown
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(DartColors.Card)
            .border(1.dp, DartColors.CardBorder, RoundedCornerShape(14.dp)),
    ) {
        SummaryCell("Game Type", state.gameType.label, Modifier.weight(1f))
        VerticalRule()
        SummaryCell("Players", state.players.size.toString(), Modifier.weight(1f))
        VerticalRule()
        SummaryCell("Winner", state.winner?.let { state.players[it].name } ?: "—", Modifier.weight(1f))
    }

    Spacer(Modifier.height(4.dp))
    Text("Player Statistics", color = DartColors.Text, fontSize = 19.sp, fontWeight = FontWeight.Bold)

    val rows: List<Pair<String, (PlayerStats) -> String>> = if (countdown) {
        listOf(
            "Average Score" to { s -> s.threeDartAverage.oneDecimal() },
            "Highest Score" to { s -> s.highestTurn.toString() },
            "Checkout %" to { s -> if (s.checkoutAttempts == 0) "—" else "${s.checkoutPercent.oneDecimal()}%" },
        )
    } else {
        listOf(
            "Marks / Round" to { s -> s.marksPerRound.oneDecimal() },
            "Best Round" to { s -> "${s.highestTurn} marks" },
            "Points" to { s -> s.totalScored.toString() },
        )
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DartColors.Card)
            .padding(vertical = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Spacer(Modifier.weight(1.4f))
            stats.forEach { s ->
                Text(
                    s.name,
                    Modifier.weight(1f),
                    color = DartColors.Text,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        rows.forEach { (label, value) ->
            HorizontalDivider(color = DartColors.CardBorder)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(label, Modifier.weight(1.4f), color = DartColors.Muted, fontSize = 14.sp)
                stats.forEach { s ->
                    Text(
                        value(s),
                        Modifier.weight(1f),
                        color = DartColors.Text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(4.dp))
    OutlineButton("View Match History", onClick = onHistory)
}

@Composable
private fun DetailCard(state: GameState, index: Int, s: PlayerStats) {
    val countdown = state.gameType.isCountdown
    val player = state.players[index]
    val lines = if (countdown) {
        listOf(
            "Remaining" to player.remaining.toString(),
            "Turns" to s.turns.toString(),
            "Darts thrown" to s.dartsThrown.toString(),
            "Points scored" to s.totalScored.toString(),
            "3-dart average" to s.threeDartAverage.oneDecimal(),
            "Highest turn" to s.highestTurn.toString(),
            "Busts" to s.busts.toString(),
            "Checkouts" to "${s.checkouts} / ${s.checkoutAttempts}",
        )
    } else {
        listOf(
            "Points" to player.cricketScore.toString(),
            "Rounds" to s.turns.toString(),
            "Total marks" to s.totalMarks.toString(),
            "Marks per round" to s.marksPerRound.oneDecimal(),
            "Numbers closed" to "${cricketTargets.count { player.marks(it) >= 3 }} / ${cricketTargets.size}",
        )
    }
    DartCard(Modifier.fillMaxWidth(), highlighted = state.winner == index) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(s.name, color = DartColors.Text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            lines.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth()) {
                    Text(label, Modifier.weight(1f), color = DartColors.Muted, fontSize = 15.sp)
                    Text(value, color = DartColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SummaryCell(label: String, value: String, modifier: Modifier) {
    Column(modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = DartColors.Muted, fontSize = 13.sp)
        Text(
            value,
            color = DartColors.Text,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VerticalRule() {
    Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 10.dp).background(DartColors.CardBorder))
}
