package com.example.dartscore.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dartscore.dart.DartGameEngine
import com.example.dartscore.dart.DartHit
import com.example.dartscore.dart.GameState
import com.example.dartscore.dart.GameType
import com.example.dartscore.dart.MatchState
import com.example.dartscore.dart.PlayerState
import com.example.dartscore.dart.cricketTargets

/** What the player has typed for one dart. Blank means a miss. */
private data class DartEntry(val text: String = "", val multiplier: Int = 1) {
    val target: Int? get() = if (text.isBlank()) 0 else text.toIntOrNull()
    val hit: DartHit?
        get() = target?.let { t -> DartHit(t, if (t == 0) 1 else multiplier) }?.takeIf(DartGameEngine::isValid)
}

/** Saves the typed darts as text, multiplier, text, multiplier … */
private val DartEntriesSaver = listSaver<List<DartEntry>, Any>(
    save = { entries -> entries.flatMap { listOf(it.text, it.multiplier) } },
    restore = { saved -> saved.chunked(2).map { (text, multiplier) -> DartEntry(text as String, multiplier as Int) } },
)

@Composable
fun GameScreen(
    match: MatchState,
    onSubmit: (List<DartHit>) -> Unit,
    onUndo: () -> Unit,
    onStats: () -> Unit,
    onNewGame: () -> Unit,
) {
    val state = match.currentLeg
    // Fresh, empty darts whenever a turn is submitted or undone, and for each new leg. Saveable so
    // half-typed darts survive rotation, folding and process death.
    var entries by rememberSaveable(match.legNumber, state.turns.size, stateSaver = DartEntriesSaver) {
        mutableStateOf(List(3) { DartEntry() })
    }
    val hits = entries.map { it.hit }
    val allValid = hits.all { it != null }
    val darts = hits.map { it ?: DartHit.MISS }
    val player = state.players[state.currentPlayer]

    DartScreen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GameHeader(state.gameType)
            LegBar(match)
            Scoreboard(state, match)

            if (state.gameType == GameType.CRICKET) {
                Text(
                    "${player.name} Turn",
                    Modifier.fillMaxWidth(),
                    color = DartColors.Neon,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                HorizontalDivider(color = DartColors.CardBorder)
                Text(
                    "Hit the numbers to score points\nand close your marks.",
                    Modifier.fillMaxWidth(),
                    color = DartColors.Text,
                    textAlign = TextAlign.Center,
                )
            }

            SectionTitle("ENTER THREE DARTS", Modifier.fillMaxWidth().padding(top = 4.dp))
            Text(
                "Type the number (25 = bull, blank = miss) and pick the ring.",
                color = DartColors.Muted,
                fontSize = 12.sp,
            )
            entries.forEachIndexed { index, entry ->
                DartInputRow(index, entry) { updated ->
                    entries = entries.toMutableList().also { it[index] = updated }
                }
            }

            if (state.gameType.isCountdown) {
                val total = darts.sumOf { it.points }
                val bust = allValid && DartGameEngine.wouldBust(player.remaining, darts)
                TurnTotalCard(total, if (bust) null else player.remaining - total)

                val finishing = entries.indexOfLast { (it.target ?: 0) != 0 }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = finishing >= 0 && entries[finishing].multiplier == 2,
                        enabled = finishing >= 0,
                        onCheckedChange = { checked ->
                            entries = entries.toMutableList().also {
                                it[finishing] = it[finishing].copy(multiplier = if (checked) 2 else 1)
                            }
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = DartColors.Neon,
                            checkmarkColor = DartColors.OnNeon,
                            uncheckedColor = DartColors.Muted,
                        ),
                    )
                    Text("Last dart was a double", color = DartColors.Text)
                }
            }

            NeonButton("SUBMIT TURN", enabled = allValid && !state.isOver) { onSubmit(darts) }
            OutlineButton("UNDO LAST TURN", enabled = state.canUndo, onClick = onUndo)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onStats) { Text("MATCH STATS", color = DartColors.Neon) }
                TextButton(onClick = onNewGame) { Text("NEW GAME", color = DartColors.Muted) }
            }
        }
    }
}

@Composable
fun Scoreboard(state: GameState, match: MatchState? = null) {
    state.players.withIndex().chunked(2).forEach { row ->
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            row.forEach { (index, player) ->
                PlayerCard(state, index, player, match, Modifier.weight(1f).fillMaxHeight())
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlayerCard(state: GameState, index: Int, player: PlayerState, match: MatchState?, modifier: Modifier) {
    val active = index == state.currentPlayer && !state.isOver
    val cricket = state.gameType == GameType.CRICKET
    val compact = state.players.size > 2

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DartCard(Modifier.fillMaxWidth(), highlighted = active || state.winner == index) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(player.name, color = DartColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                // Leg tally only matters when more than one leg is played.
                if (match != null && match.bestOf > 1) {
                    LegPips(match.legsWon(index), match.legsToWin, Modifier.padding(top = 4.dp))
                }
                Text(
                    (if (cricket) player.cricketScore else player.remaining).toString(),
                    color = DartColors.Text,
                    fontSize = if (compact) 40.sp else 52.sp,
                    fontWeight = FontWeight.Black,
                )
                if (!cricket) {
                    Text(
                        when {
                            state.winner == index -> "WINNER"
                            active -> "YOUR TURN"
                            else -> "Waiting…"
                        },
                        color = if (active || state.winner == index) DartColors.Neon else DartColors.Muted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        if (cricket) CricketMarks(player)
    }
}

@Composable
private fun CricketMarks(player: PlayerState) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DartColors.Card)
            .border(1.dp, DartColors.CardBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        cricketTargets.forEach { target ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (target == 25) "B" else "$target",
                    color = DartColors.Text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                MarkIcon(player.marks(target))
            }
        }
    }
}

/** Cricket mark: empty ring, one slash, a cross, or a filled disc once closed. */
@Composable
private fun MarkIcon(marks: Int) {
    Canvas(Modifier.size(17.dp)) {
        val r = size.minDimension / 2
        val stroke = 1.6.dp.toPx()
        if (marks >= 3) {
            drawCircle(DartColors.Neon, r)
            return@Canvas
        }
        drawCircle(if (marks > 0) DartColors.Neon else DartColors.Muted, r - stroke / 2, style = Stroke(stroke))
        val inset = r * 0.55f
        if (marks >= 1) {
            drawLine(DartColors.Neon, Offset(size.width - inset, inset), Offset(inset, size.height - inset), stroke)
        }
        if (marks >= 2) {
            drawLine(DartColors.Neon, Offset(inset, inset), Offset(size.width - inset, size.height - inset), stroke)
        }
    }
}

@Composable
private fun DartInputRow(index: Int, entry: DartEntry, onChange: (DartEntry) -> Unit) {
    val target = entry.target
    val invalid = entry.hit == null
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DartColors.Card)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Dart ${index + 1}", color = DartColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)

        val fieldShape = RoundedCornerShape(10.dp)
        BasicTextField(
            value = entry.text,
            onValueChange = { value ->
                val digits = value.filter(Char::isDigit).take(2)
                // A bull can't be trebled; drop back to single.
                val multiplier = if (digits == "25" && entry.multiplier == 3) 1 else entry.multiplier
                onChange(entry.copy(text = digits, multiplier = multiplier))
            },
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(fieldShape)
                .background(DartColors.Field)
                .border(1.dp, if (invalid) DartColors.Bust else DartColors.CardBorder, fieldShape),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(
                color = DartColors.Text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(DartColors.Neon),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (entry.text.isEmpty()) {
                        Text("–", color = DartColors.Muted, fontSize = 22.sp)
                    }
                    inner()
                }
            },
        )

        val isBull = target == 25
        val miss = target == 0
        listOf(1 to "S", 2 to "D", 3 to "T").forEach { (m, label) ->
            CircleChoice(
                text = label,
                selected = !miss && entry.multiplier == m,
                enabled = !(isBull && m == 3),
                onClick = { onChange(entry.copy(multiplier = m)) },
            )
        }
    }
}

@Composable
private fun TurnTotalCard(total: Int, newScore: Int?) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(DartColors.Field)
            .border(1.dp, DartColors.CardBorder, RoundedCornerShape(14.dp)),
    ) {
        TotalCell("TURN TOTAL", total.toString(), DartColors.Text, Modifier.weight(1f))
        Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 10.dp).background(DartColors.CardBorder))
        TotalCell(
            "NEW SCORE",
            newScore?.toString() ?: "BUST",
            if (newScore == null) DartColors.Bust else DartColors.Neon,
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun TotalCell(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = DartColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = color, fontSize = 42.sp, fontWeight = FontWeight.Black)
    }
}
