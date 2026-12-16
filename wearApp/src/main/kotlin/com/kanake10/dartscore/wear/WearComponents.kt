package com.kanake10.dartscore.wear

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.kanake10.dartscore.dart.PlayerState
import com.kanake10.dartscore.dart.cricketTargets
import com.kanake10.dartscore.ui.DartColors

/**
 * A scrolling watch screen: items shrink as they near the round edges, the crown scrolls it, and
 * [edgeButton], if any, hugs the bottom edge.
 */
@Composable
fun WearList(
    edgeButton: (@Composable BoxScope.() -> Unit)? = null,
    initialCenterItemIndex: Int = 1,
    content: ScalingLazyListScope.() -> Unit,
) {
    val state = rememberScalingLazyListState(initialCenterItemIndex = initialCenterItemIndex)
    val list = @Composable { padding: androidx.compose.foundation.layout.PaddingValues ->
        ScalingLazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = padding, content = content)
    }
    if (edgeButton != null) {
        ScreenScaffold(scrollState = state, edgeButton = edgeButton) { padding -> list(padding) }
    } else {
        ScreenScaffold(scrollState = state) { padding -> list(padding) }
    }
}

/** The main action of a screen, pinned to the bottom edge. */
@Composable
fun MainEdgeButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    EdgeButton(onClick = onClick, enabled = enabled) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

/** A full-width list button, with an optional second line. */
@Composable
fun ListButton(
    text: String,
    secondary: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        secondaryLabel = secondary?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        colors = if (destructive) {
            ButtonDefaults.filledTonalButtonColors(contentColor = DartColors.Bust)
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        label = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    )
}

/** A primary-coloured list button. */
@Composable
fun PrimaryListButton(text: String, secondary: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        secondaryLabel = secondary?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        label = { Text(text, fontWeight = FontWeight.Bold, maxLines = 1) },
    )
}

@Composable
fun Header(text: String) {
    ListHeader { Text(text, color = DartColors.Muted, fontWeight = FontWeight.Bold) }
}

/** A line of centred text. */
@Composable
fun CenterText(
    text: String,
    color: Color = DartColors.Text,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.Normal,
) {
    Text(
        text,
        Modifier.fillMaxWidth(),
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** A name on the left and a value on the right. */
@Composable
fun ValueRow(label: String, value: String, highlighted: Boolean = false, valueColor: Color? = null) {
    // Inset so both ends stay clear of the round screen's edge.
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            Modifier.weight(1f),
            color = if (highlighted) DartColors.Neon else DartColors.Text,
            fontSize = 14.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            color = valueColor ?: if (highlighted) DartColors.Neon else DartColors.Text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** A player's Cricket marks: each number with an empty ring, a slash, a cross or a filled disc. */
@Composable
fun CricketMarksRow(player: PlayerState) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        cricketTargets.forEach { target ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (target == 25) "B" else "$target",
                    color = DartColors.Muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                MarkIcon(player.marks(target))
            }
        }
    }
}

@Composable
private fun MarkIcon(marks: Int) {
    Canvas(Modifier.size(12.dp)) {
        val r = size.minDimension / 2
        val stroke = 1.3.dp.toPx()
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

/** Confirms leaving a match in progress, which discards its scores. */
@Composable
fun QuitMatchAlert(visible: Boolean, onQuit: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = { Text("Leave this match?", textAlign = TextAlign.Center) },
        text = { Text("The scores for this match will be lost.", textAlign = TextAlign.Center) },
        confirmButton = { AlertDialogDefaults.ConfirmButton(onClick = onQuit) },
        dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
    )
}

/** Confirms deleting every saved match. */
@Composable
fun ClearHistoryAlert(visible: Boolean, onClear: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = { Text("Clear history?", textAlign = TextAlign.Center) },
        text = { Text("Every saved match will be deleted.", textAlign = TextAlign.Center) },
        confirmButton = { AlertDialogDefaults.ConfirmButton(onClick = onClear) },
        dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
    )
}
