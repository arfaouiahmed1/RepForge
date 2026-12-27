package com.repforge.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ActionRow
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.RepBall
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.StepAction
import com.repforge.core.designsystem.component.StretchyScreen
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.setTypeName
import com.repforge.core.model.SetType
import com.repforge.core.model.format

/** Readable from the floor: the weight, and one button big enough to hit with shaking hands. */
@Composable
internal fun LiftingContent(state: SessionUiState.Lifting, actions: SessionActions) {
    val colors = RepForgeTheme.colors
    StretchyScreen(
        middleAtLeast = 160.dp,
        middle = { WeightOnly(state) },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.lift)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        top = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.exerciseName, color = colors.onLift, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = when (state.type) {
                            SetType.Working -> stringResource(
                                R.string.session_set_of,
                                state.setNumber,
                                state.setsPlanned,
                            )

                            else -> setTypeName(state.type)
                        },
                        color = colors.onLift,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                RepBall(
                    reps = state.reps,
                    sets = state.setsPlanned.coerceAtLeast(state.setNumber),
                    setsDone = state.setNumber - 1,
                    description = ballText(state.reps, state.setNumber - 1, state.setsPlanned),
                    numberSize = 66.sp,
                    modifier = Modifier.size(148.dp),
                    color = colors.onLift,
                    contentColor = colors.liftAccent,
                )
            }
        },
        bottom = {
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
        },
    )
}

/** The weight as large as the screen allows, with its unit right under it. */
@Composable
private fun WeightOnly(state: SessionUiState.Lifting) {
    val colors = RepForgeTheme.colors
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BigNumber(
            text = state.weight.format(state.unit),
            maxSize = 260.sp,
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
            color = colors.onLift,
            textAlign = TextAlign.Center,
        )
        Text(
            text = weightUnitText(state.kind, state.unit, state.isOneDumbbell),
            color = colors.onLift,
            style = MaterialTheme.typography.headlineMedium,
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
