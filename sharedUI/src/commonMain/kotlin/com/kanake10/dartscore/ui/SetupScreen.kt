package com.kanake10.dartscore.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanake10.dartscore.dart.GameType
import com.kanake10.dartscore.dart.bestOfOptions
import com.kanake10.dartscore.dart.legsToWin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val GameTypeSaver = Saver<GameType, String>(save = { it.name }, restore = { GameType.valueOf(it) })

private val NameFieldsSaver = listSaver<List<TextFieldState>, String>(
    save = { fields -> fields.map { it.text.toString() } },
    restore = { names -> names.map(::TextFieldState) },
)

/** Player names are cut to 14 characters, so they fit on the scoreboard. */
private val NameLength = InputTransformation {
    if (length > 14) delete(14, length)
}

@Composable
fun SetupScreen(
    onStart: (gameType: GameType, names: List<String>, bestOf: Int) -> Unit,
    onHistory: (() -> Unit)? = null,
) {
    // Saveable so choices and typed names survive rotation, folding and process death.
    var gameType by rememberSaveable(stateSaver = GameTypeSaver) { mutableStateOf(GameType.GAME_501) }
    var bestOf by rememberSaveable { mutableIntStateOf(3) }
    var playerCount by rememberSaveable { mutableIntStateOf(2) }
    val names = rememberSaveable(saver = NameFieldsSaver) { List(4) { TextFieldState() } }

    DartScreen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(250.dp)) {
                DartboardHero(Modifier.fillMaxSize())
                Column(
                    Modifier.align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Wordmark(46.sp)
//                    Text(
//                        "Set up your match",
//                        color = DartColors.Text,
//                        fontSize = 20.sp,
//                        fontWeight = FontWeight.SemiBold,
//                    )
                }
            }

            Column(
                Modifier.padding(horizontal = 20.dp).padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SectionTitle("SELECT GAME MODE")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameType.entries.forEach { type ->
                        Pill(type.label, gameType == type, Modifier.weight(1f)) { gameType = type }
                    }
                }

                Spacer(Modifier.height(4.dp))
                SectionTitle("NUMBER OF PLAYERS")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    (2..4).forEach { count ->
                        Pill("$count Players", playerCount == count, Modifier.weight(1f)) { playerCount = count }
                    }
                }

                Spacer(Modifier.height(4.dp))
                SectionTitle("MATCH LENGTH")
                MatchLengthPicker(bestOf) { bestOf = it }

                Spacer(Modifier.height(4.dp))
                SectionTitle("PLAYER NAMES")
                repeat(playerCount) { index ->
                    val keyboard = rememberDartKeyboard()
                    OutlinedTextField(
                        state = names[index],
                        inputTransformation = NameLength,
                        placeholder = { Text("Player ${index + 1}", color = DartColors.Muted) },
                        modifier = Modifier.fillMaxWidth().then(keyboard.modifier),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = keyboard.options,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DartColors.Text,
                            unfocusedTextColor = DartColors.Text,
                            focusedContainerColor = DartColors.Card,
                            unfocusedContainerColor = DartColors.Card,
                            focusedBorderColor = DartColors.Neon,
                            unfocusedBorderColor = DartColors.CardBorder,
                            cursorColor = DartColors.Neon,
                        ),
                    )
                }

                Spacer(Modifier.height(10.dp))
                val finalNames = List(playerCount) { i -> names[i].text.toString().trim() }
                NeonButton("START GAME", enabled = finalNames.none { it.isBlank() }) {
                    onStart(gameType, finalNames, bestOf)
                }
                if (onHistory != null) {
                    OutlineButton("PAST MATCHES", onClick = onHistory)
                }
            }
        }
    }
}

/** Best of 1, 3, 5 … legs: minus and plus either side of the current length. */
@Composable
private fun MatchLengthPicker(bestOf: Int, onChange: (Int) -> Unit) {
    val index = bestOfOptions.indexOf(bestOf)
    DartCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleChoice("–", selected = false, enabled = index > 0) { onChange(bestOfOptions[index - 1]) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (bestOf == 1) "Single leg" else "Best of $bestOf legs",
                    color = DartColors.Text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (bestOf == 1) "One game decides it" else "First to ${legsToWin(bestOf)} legs wins",
                    color = DartColors.Muted,
                    fontSize = 13.sp,
                )
            }
            CircleChoice("+", selected = false, enabled = index < bestOfOptions.lastIndex) {
                onChange(bestOfOptions[index + 1])
            }
        }
    }
}

/** Board order clockwise from the top. */
private val boardNumbers = listOf(20, 1, 18, 4, 13, 6, 10, 15, 2, 17, 3, 19, 7, 16, 8, 11, 14, 9, 12, 5)

/** The top of a dartboard with two darts in it, fading into the background. */
@Composable
fun DartboardHero(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.clipToBounds().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        // Phone-sized board on wider screens too, so the same part shows above the wordmark.
        val radius = minOf(size.width * 0.46f, 190.dp.toPx())
        val center = Offset(size.width / 2, radius + 18.dp.toPx())

        drawCircle(Color(0xFF05080B), radius, center)
        drawCircle(Color(0xFF3A4A5A), radius, center, style = Stroke(2.dp.toPx()))

        val rings = listOf(
            0.80f to true, // double ring
            0.74f to false, // outer single
            0.50f to true, // treble ring
            0.44f to false, // inner single
        )
        rings.forEach { (fraction, isRing) ->
            boardNumbers.indices.forEach { i ->
                val dark = i % 2 == 0
                val color = if (isRing) {
                    if (dark) Color(0xFFD7262E) else Color(0xFF16A05A)
                } else {
                    if (dark) Color(0xFF15181B) else Color(0xFFEADFC4)
                }
                val r = radius * fraction
                drawArc(
                    color = color,
                    startAngle = -90f - 9f + i * 18f,
                    sweepAngle = 18f,
                    useCenter = true,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                )
            }
        }
        drawCircle(Color(0xFF16A05A), radius * 0.08f, center)
        drawCircle(Color(0xFFD7262E), radius * 0.035f, center)

        // Wires
        boardNumbers.indices.forEach { i ->
            val angle = (-99f + i * 18f) * PI.toFloat() / 180f
            drawLine(
                Color(0xFFB8C2CC).copy(alpha = 0.5f),
                center + Offset(cos(angle), sin(angle)) * radius * 0.08f,
                center + Offset(cos(angle), sin(angle)) * radius * 0.80f,
                1f,
            )
        }

        // Numbers
        val style = TextStyle(color = Color(0xFFDDE4EA), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        boardNumbers.forEachIndexed { i, number ->
            val angle = (-90f + i * 18f) * PI.toFloat() / 180f
            val layout = measurer.measure(number.toString(), style)
            val p = center + Offset(cos(angle), sin(angle)) * radius * 0.90f
            rotate(i * 18f, p) {
                drawText(layout, topLeft = p - Offset(layout.size.width / 2f, layout.size.height / 2f))
            }
        }

        drawDart(tip = center + Offset(radius * 0.18f, -radius * 0.46f), angleDeg = -55f, length = radius * 0.95f)
        drawDart(tip = center + Offset(radius * 0.30f, -radius * 0.40f), angleDeg = -40f, length = radius * 0.85f)

        // Fade the board out so the wordmark reads over it and there is no hard edge.
        drawRect(
            Brush.verticalGradient(0f to Color.Black, 0.4f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }
}

private fun DrawScope.drawDart(tip: Offset, angleDeg: Float, length: Float) {
    val a = angleDeg * PI.toFloat() / 180f
    val dir = Offset(cos(a), sin(a))
    val normal = Offset(-dir.y, dir.x)
    val at = { t: Float -> tip + dir * (length * t) }

    drawLine(Color(0xFFCCD3DA), tip, at(0.18f), length * 0.018f, StrokeCap.Round) // point
    drawLine(Color(0xFF8E99A4), at(0.18f), at(0.46f), length * 0.05f, StrokeCap.Round) // barrel
    drawLine(Color(0xFF5E6A76), at(0.46f), at(0.78f), length * 0.022f, StrokeCap.Round) // shaft

    val flightBase = at(0.70f)
    val flightEnd = at(1f)
    listOf(1f, -1f).forEach { side ->
        val path = Path().apply {
            moveTo(flightBase.x, flightBase.y)
            val wing = flightEnd + normal * (length * 0.13f * side)
            lineTo(wing.x, wing.y)
            lineTo(flightEnd.x, flightEnd.y)
            close()
        }
        drawPath(path, Brush.linearGradient(listOf(Color(0xFF1E7BFF), Color(0xFF38C8FF)), flightBase, flightEnd))
    }
}
