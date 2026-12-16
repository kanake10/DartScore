package com.kanake10.dartscore.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanake10.dartscore.dart.GameType

object DartColors {
    val Background = Color(0xFF0B1219)
    val BackgroundTop = Color(0xFF142231)
    val Card = Color(0xFF162330)
    val CardBorder = Color(0xFF2A3B4C)
    val Field = Color(0xFF0E1822)
    val Neon = Color(0xFF2EE58A)
    val NeonDark = Color(0xFF0E4A31)
    val OnNeon = Color(0xFF062015)
    val Text = Color.White
    val Muted = Color(0xFF93A3B3)
    val Bust = Color(0xFFFF5A5F)
    val Gold = Color(0xFFFFC93C)
    val GoldDark = Color(0xFFB7790F)
}

val ScreenBrush = Brush.verticalGradient(listOf(DartColors.BackgroundTop, DartColors.Background))

@Composable
fun DartTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DartColors.Neon,
            onPrimary = DartColors.OnNeon,
            background = DartColors.Background,
            surface = DartColors.Card,
            onSurface = DartColors.Text,
        ),
        content = content,
    )
}

/**
 * True when the app runs on a TV and is driven by a remote. Screens then keep the recommended 5%
 * margin from the screen edges (48dp × 27dp), which some TVs crop, and text fields open the
 * keyboard only when OK is pressed on them, not whenever focus passes through.
 */
val LocalIsTv = staticCompositionLocalOf { false }

private val TvScreenPadding = PaddingValues(horizontal = 48.dp, vertical = 27.dp)

/** How a text field opens the keyboard: pass [options] to the field and put [modifier] on it. */
class DartKeyboard(val options: KeyboardOptions, val modifier: Modifier)

/**
 * Opens the keyboard as soon as a text field gains focus, except on TV: there focus passes through
 * fields on the way to other buttons, so the keyboard waits until OK is pressed on the field.
 */
@Composable
fun rememberDartKeyboard(keyboardType: KeyboardType = KeyboardType.Unspecified): DartKeyboard {
    val isTv = LocalIsTv.current
    // On TV: whether OK was pressed since the field gained focus.
    var opened by remember { mutableStateOf(false) }
    val options = KeyboardOptions(keyboardType = keyboardType, showKeyboardOnFocus = !isTv || opened)
    val modifier = if (!isTv) {
        Modifier
    } else {
        Modifier
            .onFocusChanged { if (!it.isFocused) opened = false }
            .onPreviewKeyEvent { event ->
                val ok = event.key == Key.DirectionCenter || event.key == Key.Enter
                // Turning showKeyboardOnFocus on while focused starts typing and shows the keyboard.
                if (ok && event.type == KeyEventType.KeyDown && !opened) {
                    opened = true
                    true
                } else {
                    false
                }
            }
    }
    return DartKeyboard(options, modifier)
}

/** How wide a single column of content grows: wider screens centre it instead of stretching it. */
val MaxContentWidth = 600.dp

/**
 * Full-screen gradient background that keeps content clear of system bars and the keyboard.
 * Content is centred and at most [maxContentWidth] wide.
 * Tapping empty space dismisses the keyboard (the iOS number pad has no Done key).
 */
@Composable
fun DartScreen(maxContentWidth: Dp = MaxContentWidth, content: @Composable BoxScope.() -> Unit) {
    val focusManager = LocalFocusManager.current
    Box(
        Modifier
            .fillMaxSize()
            .background(ScreenBrush)
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
            .safeDrawingPadding()
            .padding(if (LocalIsTv.current) TvScreenPadding else PaddingValues(0.dp)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.fillMaxHeight().widthIn(max = maxContentWidth).fillMaxWidth(), content = content)
    }
}

/**
 * Outlines an element in white while it has focus, so a TV remote or a keyboard shows where it
 * is. Put it before the element's `clickable` (or on a Material button). Touch and mouse don't
 * focus buttons, so they never show it.
 */
fun Modifier.focusHighlight(shape: Shape): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    onFocusChanged { focused = it.hasFocus }
        .then(if (focused) Modifier.border(3.dp, DartColors.Text, shape) else Modifier)
}

@Composable
fun Wordmark(fontSize: TextUnit = 24.sp, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = DartColors.Text)) { append("DART") }
            withStyle(SpanStyle(color = DartColors.Neon)) { append("SCORE") }
        },
        modifier = modifier,
        fontSize = fontSize,
        fontWeight = FontWeight.Black,
        fontStyle = FontStyle.Italic,
    )
}

@Composable
fun GameBadge(gameType: GameType) {
    val text = when (gameType) {
        GameType.CRICKET -> "CRICKET"
        else -> "${gameType.label} MATCH"
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(DartColors.NeonDark)
            .border(1.5.dp, DartColors.Neon, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(text, color = DartColors.Neon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GameHeader(gameType: GameType) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Wordmark(22.sp)
        GameBadge(gameType)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        color = DartColors.Text,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
    )
}

/** Rounded selectable pill, as used for game type and player count. */
@Composable
fun Pill(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .height(46.dp)
            .focusHighlight(shape)
            .clip(shape)
            .background(if (selected) DartColors.Neon else DartColors.Card)
            .border(1.dp, if (selected) DartColors.Neon else DartColors.CardBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) DartColors.OnNeon else DartColors.Text,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
    }
}

@Composable
fun NeonButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .focusHighlight(shape)
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.verticalGradient(listOf(Color(0xFF5CF5A6), DartColors.Neon))
                } else {
                    Brush.verticalGradient(listOf(DartColors.CardBorder, DartColors.CardBorder))
                },
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) DartColors.OnNeon else DartColors.Muted,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            letterSpacing = 0.5.sp,
        )
    }
}

@Composable
fun OutlineButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .fillMaxWidth()
            .height(46.dp)
            .focusHighlight(shape)
            .clip(shape)
            .background(DartColors.Card)
            .border(1.5.dp, if (enabled) DartColors.Text.copy(alpha = 0.8f) else DartColors.CardBorder, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) DartColors.Text else DartColors.Muted,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            letterSpacing = 0.5.sp,
        )
    }
}

@Composable
fun DartCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .clip(shape)
            .background(
                if (highlighted) {
                    Brush.verticalGradient(listOf(Color(0xFF16764A), DartColors.NeonDark))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF1C2B3A), DartColors.Card))
                },
            )
            .border(
                if (highlighted) 2.5.dp else 1.dp,
                if (highlighted) DartColors.Neon else DartColors.CardBorder,
                shape,
            ),
    ) { content() }
}

/** Round status icon: a tick in a green disc, or a cross in a red disc for a bust. */
@Composable
fun StatusIcon(success: Boolean, size: Dp = 96.dp) {
    Canvas(Modifier.size(size)) {
        val color = if (success) DartColors.Neon else DartColors.Bust
        drawCircle(color.copy(alpha = 0.18f), radius = this.size.minDimension / 2)
        drawCircle(color, radius = this.size.minDimension / 2 * 0.86f)
        val w = this.size.width
        val stroke = Stroke(width = w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val ink = Color(0xFF0B1219)
        if (success) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.29f, w * 0.52f)
                lineTo(w * 0.44f, w * 0.66f)
                lineTo(w * 0.71f, w * 0.37f)
            }
            drawPath(path, ink, style = stroke)
        } else {
            drawLine(ink, Offset(w * 0.34f, w * 0.34f), Offset(w * 0.66f, w * 0.66f), stroke.width, stroke.cap)
            drawLine(ink, Offset(w * 0.66f, w * 0.34f), Offset(w * 0.34f, w * 0.66f), stroke.width, stroke.cap)
        }
    }
}

@Composable
fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
fun CircleChoice(
    text: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(38.dp)
            .focusHighlight(CircleShape)
            .clip(CircleShape)
            .background(if (selected) DartColors.Neon else DartColors.Field)
            .border(1.5.dp, if (selected) DartColors.Neon else DartColors.CardBorder, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = when {
                selected -> DartColors.OnNeon
                enabled -> DartColors.Text
                else -> DartColors.CardBorder
            },
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
    }
}
