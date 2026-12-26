package com.repforge.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.TextAction

/** An unplanned workout before its first lift. */
@Composable
internal fun EmptyContent(state: SessionUiState.Empty, actions: SessionActions, onLeave: () -> Unit) {
    var isAdding by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = state.workoutName,
            backLabel = stringResource(R.string.session_leave_workout),
            onBack = onLeave,
        )
        Text(
            text = stringResource(R.string.session_no_lifts),
            modifier = Modifier
                .weight(1f)
                .padding(4.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        // Nothing is logged yet, so there is nothing to ask about.
        TextAction(
            text = stringResource(R.string.session_discard_workout),
            onClick = actions::discardWorkout,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        ActionButton(text = stringResource(R.string.session_add_lift), onClick = { isAdding = true })
    }
    if (isAdding) AddLiftSheet(state.exercises, onPick = actions::addLift, onDismiss = { isAdding = false })
}
