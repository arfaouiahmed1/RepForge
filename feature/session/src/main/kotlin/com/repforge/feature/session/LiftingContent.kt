package com.repforge.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ActionRow
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.StepAction
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.format

/** Readable from the floor: the weight, and one button big enough to hit with shaking hands. */
@Composable
internal fun LiftingContent(state: SessionUiState.Lifting, actions: SessionActions) {
    val colors = RepForgeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.lift)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
    ) {
        Header(
            start = state.exerciseName,
            end = stringResource(R.string.session_set_of, state.setNumber, state.setsPlanned),
            color = colors.onLift,
        )
        LinearWavyProgressIndicator(
            progress = { state.setNumber.toFloat() / state.setsPlanned.coerceAtLeast(state.setNumber) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            color = colors.onLift,
            trackColor = colors.liftControl,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            BigNumber(
                text = state.weight.format(state.unit),
                maxSize = 260.sp,
                modifier = Modifier.fillMaxWidth(),
                color = colors.onLift,
                textAlign = TextAlign.Center,
            )
        }
        Header(
            start = weightUnitText(state.kind, state.unit),
            end = pluralStringResource(R.plurals.session_reps, state.reps, state.reps),
            color = colors.onLift,
            style = MaterialTheme.typography.headlineMedium,
        )
        ActionRow(
            actions = listOf(
                StepAction(
                    label = stringResource(R.string.session_one_rep_less),
                    onClick = { actions.setReps(state.reps - 1) },
                    enabled = state.reps > 1,
                ),
                StepAction(
                    stringResource(R.string.session_one_rep_more),
                    onClick = { actions.setReps(state.reps + 1) },
                ),
                StepAction(stringResource(R.string.session_change_weight), onClick = actions::changeWeight),
            ),
            modifier = Modifier.padding(vertical = 12.dp),
            height = 60.dp,
            containerColor = colors.liftControl,
            contentColor = colors.onLift,
        )
        ActionButton(
            text = stringResource(R.string.session_done),
            onClick = actions::completeSet,
            height = 144.dp,
            containerColor = colors.onLift,
            contentColor = colors.liftAccent,
        )
    }
}

@Composable
internal fun Header(
    start: String,
    end: String,
    color: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = start, modifier = Modifier.weight(1f), color = color, style = style)
        Text(text = end, color = color, style = style)
    }
}
