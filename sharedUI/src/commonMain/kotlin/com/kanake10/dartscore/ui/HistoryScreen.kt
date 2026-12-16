package com.kanake10.dartscore.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.kanake10.dartscore.data.SavedMatch
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Back arrow and title, as used at the top of the stats and history screens. */
@Composable
fun TopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).focusHighlight(CircleShape).clip(CircleShape).clickable(onClick = onBack),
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
        Text(title, Modifier.weight(1f), color = DartColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        actions()
    }
}

/** Every saved match, newest first, with its score and leg-by-leg record. */
@Composable
fun HistoryScreen(matches: List<SavedMatch>, onBack: () -> Unit, onClear: () -> Unit) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = DartColors.Card,
            title = { Text("Clear match history?", color = DartColors.Text) },
            text = { Text("Every saved match will be deleted. This can't be undone.", color = DartColors.Muted) },
            confirmButton = {
                TextButton(
                    onClick = { confirmClear = false; onClear() },
                    modifier = Modifier.focusHighlight(RoundedCornerShape(50)),
                ) { Text("CLEAR", color = DartColors.Bust) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmClear = false },
                    modifier = Modifier.focusHighlight(RoundedCornerShape(50)),
                ) { Text("CANCEL", color = DartColors.Text) }
            },
        )
    }

    DartScreen {
        Column(Modifier.fillMaxSize()) {
            TopBar("Past Matches", onBack) {
                if (matches.isNotEmpty()) {
                    TextButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.focusHighlight(RoundedCornerShape(50)),
                    ) { Text("CLEAR", color = DartColors.Muted) }
                }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (matches.isEmpty()) {
                    Text(
                        "No matches yet. A match is saved here as soon as its first leg is won.",
                        Modifier.fillMaxWidth().padding(top = 40.dp),
                        color = DartColors.Muted,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                matches.forEach { MatchCard(it) }
            }
        }
    }
}

@Composable
private fun MatchCard(match: SavedMatch) {
    val scores = match.legScores
    DartCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatDate(match.id), Modifier.weight(1f), color = DartColors.Muted, fontSize = 13.sp)
                GameBadge(match.gameType)
            }
            match.players.forEachIndexed { i, name ->
                val won = match.winner == i
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        Modifier.weight(1f),
                        color = if (won) DartColors.Neon else DartColors.Text,
                        fontSize = 18.sp,
                        fontWeight = if (won) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (won) {
                        Text("WINNER  ", color = DartColors.Neon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        scores[i].toString(),
                        color = if (won) DartColors.Neon else DartColors.Text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(matchLengthLabel(match.bestOf), Modifier.weight(1f), color = DartColors.Muted, fontSize = 13.sp)
                if (!match.isFinished) {
                    Text(
                        "UNFINISHED",
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(DartColors.Field)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        color = DartColors.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (match.bestOf > 1) LegRecord(match.legs, match.players)
        }
    }
}

private val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "9 Dec 2026 · 16:45" in the device's time zone. */
private fun formatDate(epochMillis: Long): String {
    val t = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    val minute = t.minute.toString().padStart(2, '0')
    return "${t.day} ${months[t.month.ordinal]} ${t.year} · ${t.hour}:$minute"
}
