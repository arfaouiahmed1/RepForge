package com.repforge.core.equipment

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.repforge.core.designsystem.component.RangeStepper
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.model.Goal

private val RepBounds = 1..50
private val RepsLeftBounds = 0..4

/** What to aim for in every set of a lift: rows [index] and the one after it out of [count]. */
@Composable
fun GoalRows(
    reps: IntRange,
    onReps: (IntRange) -> Unit,
    repsLeft: IntRange,
    onRepsLeft: (IntRange) -> Unit,
    index: Int = 0,
    count: Int = 2,
) {
    SegmentedRow(
        index = index,
        count = count,
        title = stringResource(R.string.set_reps),
        below = {
            RangeStepper(
                value = reps,
                onChange = onReps,
                bounds = RepBounds,
                lowLabel = stringResource(R.string.goal_fewest_reps),
                highLabel = stringResource(R.string.goal_most_reps),
            )
        },
    )
    SegmentedRow(
        index = index + 1,
        count = count,
        title = stringResource(R.string.goal_reps_left),
        supporting = stringResource(R.string.goal_reps_left_hint),
        below = {
            RangeStepper(
                value = repsLeft,
                onChange = onRepsLeft,
                bounds = RepsLeftBounds,
                lowLabel = stringResource(R.string.goal_fewest_reps_left),
                highLabel = stringResource(R.string.goal_most_reps_left),
            )
        },
    )
}

/** "4–6 reps, 1–2 left" */
@Composable
fun goalText(reps: IntRange, repsLeft: IntRange): String =
    stringResource(R.string.goal_text, rangeText(reps), rangeText(repsLeft))

@Composable
private fun rangeText(range: IntRange): String = if (range.first == range.last) {
    range.first.toString()
} else {
    stringResource(R.string.goal_range, range.first, range.last)
}

@Composable
fun trainingGoalName(goal: Goal): String = stringResource(
    when (goal) {
        Goal.Strength -> R.string.training_goal_strength
        Goal.Muscle -> R.string.training_goal_muscle
        Goal.Fitness -> R.string.training_goal_fitness
    },
)

@Composable
fun trainingGoalSummary(goal: Goal): String = stringResource(
    when (goal) {
        Goal.Strength -> R.string.training_goal_strength_hint
        Goal.Muscle -> R.string.training_goal_muscle_hint
        Goal.Fitness -> R.string.training_goal_fitness_hint
    },
)
