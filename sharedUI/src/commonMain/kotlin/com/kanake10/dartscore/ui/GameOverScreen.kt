package com.kanake10.dartscore.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanake10.dartscore.dart.MatchState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val goldBrushColors = listOf(Color(0xFFFFE680), DartColors.Gold, DartColors.GoldDark)

@Composable
fun GameOverScreen(
    match: MatchState,
    onNewGame: () -> Unit,
    onStats: () -> Unit,
    onUndo: () -> Unit,
) {
    val winnerIndex = match.winner ?: 0
    val winner = match.playerNames[winnerIndex]
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF1E3550), DartColors.Background),
                    radius = 1400f,
                ),
            ),
    ) {
        Confetti(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spacer(Modifier.height(36.dp))
                Box(contentAlignment = Alignment.BottomCenter) {
                    Trophy(Modifier.size(260.dp).padding(bottom = 40.dp))
                    GameOverRibbon(Modifier.fillMaxWidth().height(92.dp))
                }
                Text(winner, color = DartColors.Text, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                Text(
                    "WINS!",
                    style = TextStyle(
                        brush = Brush.verticalGradient(goldBrushColors),
                        fontSize = 76.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 6f), 8f),
                        textAlign = TextAlign.Center,
                    ),
                )
                if (match.bestOf > 1) {
                    val scores = match.legScores
                    Text(
                        "the match ${scores[winnerIndex]}–${scores.filterIndexed { i, _ -> i != winnerIndex }.max()}",
                        color = DartColors.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    MatchScoreCard(match.playerNames, scores, match.bestOf, highlight = winnerIndex)
                    LegRecord(match.finishedLegs.map { it.toSavedLeg() }, match.playerNames)
                }
                Spacer(Modifier.height(16.dp))
                NeonButton("NEW GAME", onClick = onNewGame)
                OutlineButton("MATCH STATISTICS", onClick = onStats)
                OutlineButton("UNDO WINNING TURN", onClick = onUndo)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun Confetti(modifier: Modifier) {
    val colors = listOf(Color(0xFFFFC93C), Color(0xFF2EE58A), Color(0xFFB45CFF), Color(0xFF38C8FF), Color(0xFFFF5A8A))
    Canvas(modifier) {
        val random = Random(7)
        repeat(70) {
            val x = random.nextFloat() * size.width
            // Keep the middle of the screen clearer.
            val y = random.nextFloat() * size.height * 0.62f
            val w = 5.dp.toPx() + random.nextFloat() * 6.dp.toPx()
            rotate(random.nextFloat() * 360f, Offset(x, y)) {
                drawRect(colors[it % colors.size], Offset(x, y), Size(w, w * 0.55f))
            }
        }
    }
}

@Composable
private fun Trophy(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2
        val gold = Brush.horizontalGradient(goldBrushColors.reversed() + goldBrushColors, 0f, w)

        drawLaurel(Offset(cx, h * 0.36f), w * 0.43f, left = true)
        drawLaurel(Offset(cx, h * 0.36f), w * 0.43f, left = false)

        // Handles
        val handleStroke = Stroke(w * 0.045f)
        drawArc(gold, 90f, 180f, false, Offset(cx - w * 0.34f, h * 0.12f), Size(w * 0.22f, h * 0.30f), style = handleStroke)
        drawArc(gold, -90f, 180f, false, Offset(cx + w * 0.12f, h * 0.12f), Size(w * 0.22f, h * 0.30f), style = handleStroke)

        // Cup
        val cup = Path().apply {
            moveTo(cx - w * 0.25f, h * 0.08f)
            lineTo(cx + w * 0.25f, h * 0.08f)
            cubicTo(cx + w * 0.25f, h * 0.42f, cx + w * 0.12f, h * 0.55f, cx, h * 0.56f)
            cubicTo(cx - w * 0.12f, h * 0.55f, cx - w * 0.25f, h * 0.42f, cx - w * 0.25f, h * 0.08f)
            close()
        }
        drawPath(cup, gold)
        drawOval(Color(0xFFFFF1B0), Offset(cx - w * 0.25f, h * 0.05f), Size(w * 0.5f, h * 0.06f))

        // Star
        drawStar(Offset(cx, h * 0.27f), w * 0.08f, DartColors.GoldDark)

        // Stem and base
        drawRect(gold, Offset(cx - w * 0.04f, h * 0.55f), Size(w * 0.08f, h * 0.14f))
        drawRect(gold, Offset(cx - w * 0.13f, h * 0.68f), Size(w * 0.26f, h * 0.05f))
        drawRect(Brush.verticalGradient(listOf(Color(0xFF6B4A12), Color(0xFF3A260A))), Offset(cx - w * 0.18f, h * 0.73f), Size(w * 0.36f, h * 0.10f))
    }
}

private fun DrawScope.drawLaurel(center: Offset, radius: Float, left: Boolean) {
    val leaf = Brush.verticalGradient(listOf(Color(0xFFFFD45C), Color(0xFFC98A16)))
    repeat(8) { i ->
        val t = i / 7f
        // Sweep up the side of the cup, from the bottom towards the rim.
        val deg = if (left) 125f + t * 95f else 55f - t * 95f
        val a = deg * PI.toFloat() / 180f
        val p = Offset(center.x + cos(a) * radius, center.y + sin(a) * radius)
        val len = radius * (0.30f - t * 0.08f)
        rotate(deg + if (left) 20f else -20f, p) {
            drawOval(leaf, Offset(p.x - len / 2, p.y - len * 0.2f), Size(len, len * 0.4f))
        }
    }
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    repeat(10) { i ->
        val r = if (i % 2 == 0) radius else radius * 0.45f
        val a = (-90f + i * 36f) * PI.toFloat() / 180f
        val p = Offset(center.x + cos(a) * r, center.y + sin(a) * r)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color)
}

@Composable
private fun GameOverRibbon(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tail = Brush.verticalGradient(listOf(DartColors.GoldDark, Color(0xFF7A4E08)))
            // Folded tails behind the banner.
            listOf(false, true).forEach { right ->
                val x0 = if (right) w * 0.84f else w * 0.16f
                val x1 = if (right) w else 0f
                val notch = if (right) w * 0.95f else w * 0.05f
                val path = Path().apply {
                    moveTo(x0, h * 0.30f)
                    lineTo(x1, h * 0.30f)
                    lineTo(notch, h * 0.60f)
                    lineTo(x1, h * 0.90f)
                    lineTo(x0, h * 0.90f)
                    close()
                }
                drawPath(path, tail)
            }
            val banner = Path().apply {
                moveTo(w * 0.08f, h * 0.12f)
                quadraticTo(w / 2, h * -0.02f, w * 0.92f, h * 0.12f)
                lineTo(w * 0.92f, h * 0.76f)
                quadraticTo(w / 2, h * 0.62f, w * 0.08f, h * 0.76f)
                close()
            }
            drawPath(banner, Brush.verticalGradient(goldBrushColors))
            drawPath(banner, Color(0xFF8A5A0A), style = Stroke(2.dp.toPx()))
        }
        Text(
            "GAME OVER",
            modifier = Modifier.padding(bottom = 14.dp),
            style = TextStyle(
                color = Color(0xFF3B2604),
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                shadow = Shadow(Color(0xFFFFF1B0), Offset(0f, 2f), 0f),
            ),
        )
    }
}
