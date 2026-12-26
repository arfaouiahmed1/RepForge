package com.repforge.core.designsystem.component

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/** Offers to take back [change], and calls [onForget] once it is too late for that. */
@Composable
fun <T : Any> UndoBar(
    change: T?,
    message: String,
    undoLabel: String,
    onUndo: () -> Unit,
    onForget: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(change) {
        if (change == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(message, actionLabel = undoLabel, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) onUndo() else onForget(change)
    }
    SnackbarHost(hostState = snackbar, modifier = modifier)
}
