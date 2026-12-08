package com.example.dartscore.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Handles "back" on both platforms: the Android back button/gesture (including predictive back)
 * and the iOS swipe from the left screen edge. When [enabled] is false the system default
 * applies (on Android that closes the app).
 */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val state = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(state = state, isBackEnabled = enabled, onBackCompleted = onBack)
}

/** Confirms leaving a match in progress, which discards its scores. */
@Composable
fun QuitMatchDialog(onQuit: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DartColors.Card,
        titleContentColor = DartColors.Text,
        textContentColor = DartColors.Muted,
        title = { Text("Leave this match?", fontWeight = FontWeight.Bold) },
        text = { Text("The scores for this match will be lost.") },
        confirmButton = {
            TextButton(onClick = onQuit) {
                Text("LEAVE MATCH", color = DartColors.Bust, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("KEEP PLAYING", color = DartColors.Neon, fontWeight = FontWeight.Bold)
            }
        },
    )
}
