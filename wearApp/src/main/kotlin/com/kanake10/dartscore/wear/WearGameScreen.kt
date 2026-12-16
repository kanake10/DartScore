package com.kanake10.dartscore.wear

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Picker
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.rememberPickerState
import com.kanake10.dartscore.dart.DartGameEngine
import com.kanake10.dartscore.dart.DartHit
import com.kanake10.dartscore.dart.GameType
import com.kanake10.dartscore.dart.MatchState
import com.kanake10.dartscore.ui.CircleChoice
import com.kanake10.dartscore.ui.DartColors

/**
 * The match in play: whose throw it is and their score, the darts picked so far this turn, the
 * other players, and the turn's actions. Darts are added one at a time with [DartPickerScreen].
 */
@Composable
fun WearGameScreen(
    match: MatchState,
    darts: List<DartHit>,
    onAddDart: () -> Unit,
    onRemoveDart: () -> Unit,
    onSubmit: () -> Unit,
    onUndo: () -> Unit,
    onStats: () -> Unit,
    onLeave: () -> Unit,
) {
    val state = match.currentLeg
    val player = state.players[state.currentPlayer]
    val countdown = state.gameType.isCountdown
    val total = darts.sumOf { it.points }
    val bust = countdown && DartGameEngine.wouldBust(player.remaining, darts)
    // A finished checkout ends the turn early: nothing left to throw for.
    val checkedOut = countdown && !bust && player.remaining - total == 0
    val turnDone = darts.size == 3 || bust || checkedOut

    // Opens on the score, the darts and the button to throw, so play needs no scrolling.
    WearList(initialCenterItemIndex = 2) {
        item {
            Text(
                if (match.bestOf > 1) "LEG ${match.legNumber} · ${state.gameType.label}" else state.gameType.label,
                color = DartColors.Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        item { CenterText(player.name, DartColors.Neon, 15.sp, FontWeight.Bold) }
        item {
            Text(
                (if (countdown) player.remaining else player.cricketScore).toString(),
                color = DartColors.Text,
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
            )
        }
        if (!countdown) item { CricketMarksRow(player) }

        item { TurnDarts(darts, onClick = if (turnDone) null else onAddDart) }
        if (countdown && darts.isNotEmpty()) {
            item {
                CenterText(
                    if (bust) "BUST" else "$total → ${player.remaining - total}",
                    if (bust) DartColors.Bust else DartColors.Neon,
                    14.sp,
                    FontWeight.Bold,
                )
            }
        }
        item {
            if (turnDone) {
                PrimaryListButton("Submit turn", onClick = onSubmit)
            } else {
                PrimaryListButton("Dart ${darts.size + 1}", secondary = "Pick where it landed", onClick = onAddDart)
            }
        }
        if (!turnDone) {
            item { ListButton("Submit turn", secondary = "Darts left = misses", onClick = onSubmit) }
        }
        if (darts.isNotEmpty()) {
            item { ListButton("Remove last dart", onClick = onRemoveDart) }
        }

        item { Header("SCORES") }
        state.players.forEachIndexed { index, p ->
            item {
                val legs = if (match.bestOf > 1) "  (${match.legsWon(index)})" else ""
                ValueRow(
                    p.name,
                    (if (countdown) p.remaining else p.cricketScore).toString() + legs,
                    highlighted = index == state.currentPlayer,
                )
            }
        }

        item { ListButton("Undo last turn", enabled = state.canUndo, onClick = onUndo) }
        item { ListButton("Match stats", onClick = onStats) }
        item { ListButton("Leave match", destructive = true, onClick = onLeave) }
    }
}

/** Three slots for this turn's darts: the ones picked, then dashes. Tapping them adds a dart. */
@Composable
private fun TurnDarts(darts: List<DartHit>, onClick: (() -> Unit)?) {
    Row(
        Modifier.then(if (onClick != null) Modifier.clickable(onClickLabel = "Add a dart", onClick = onClick) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(3) { i ->
            val dart = darts.getOrNull(i)
            val shape = RoundedCornerShape(10.dp)
            Box(
                Modifier
                    .width(44.dp)
                    .height(28.dp)
                    .clip(shape)
                    .background(DartColors.Field)
                    .border(1.dp, if (dart != null) DartColors.Neon else DartColors.CardBorder, shape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    dart?.label ?: "–",
                    color = if (dart != null) DartColors.Text else DartColors.Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** What the crown picks from: 1–20, then the bull, then a miss. */
private val pickerTargets = (1..20).toList() + listOf(25, 0)

/**
 * Picks one dart: turn the crown (or swipe) to the number, tap the ring, then add it.
 * Starts on 20, the most thrown-at number.
 */
@Composable
fun DartPickerScreen(dartNumber: Int, onPick: (DartHit) -> Unit) {
    val pickerState = rememberPickerState(
        initialNumberOfOptions = pickerTargets.size,
        initiallySelectedIndex = pickerTargets.indexOf(20),
    )
    var multiplier by rememberSaveable { mutableIntStateOf(1) }
    val target = pickerTargets[pickerState.selectedOptionIndex]
    // A bull can't be trebled; a miss has no ring.
    val ring = when {
        target == 0 -> 1
        target == 25 && multiplier == 3 -> 1
        else -> multiplier
    }
    val hit = DartHit(target, ring)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(top = 26.dp, bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("DART $dartNumber", color = DartColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Picker(
                state = pickerState,
                contentDescription = { "Dart $dartNumber: ${hit.label}" },
                modifier = Modifier.size(width = 110.dp, height = 72.dp),
            ) { index ->
                val value = pickerTargets[index]
                Text(
                    when (value) {
                        0 -> "Miss"
                        25 -> "Bull"
                        else -> "$value"
                    },
                    Modifier.fillMaxWidth(),
                    color = if (index == selectedOptionIndex) DartColors.Neon else DartColors.Muted,
                    fontSize = if (index == selectedOptionIndex) 30.sp else 20.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                )
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "S", 2 to "D", 3 to "T").forEach { (m, label) ->
                    CircleChoice(
                        text = label,
                        selected = target != 0 && ring == m,
                        enabled = target != 0 && !(target == 25 && m == 3),
                        onClick = { multiplier = m },
                    )
                }
            }
        }
        EdgeButton(onClick = { onPick(hit) }, modifier = Modifier.align(Alignment.BottomCenter)) {
            Text("ADD ${hit.label.uppercase()}", fontWeight = FontWeight.Bold)
        }
    }
}
