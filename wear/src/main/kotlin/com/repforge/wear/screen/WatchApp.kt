package com.repforge.wear.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import com.repforge.wear.WatchViewModel
import kotlinx.serialization.Serializable

/** The days to choose from, or the lifts of the workout under way. */
@Serializable
internal data object HomeKey : NavKey

/** The coming set, or the rest before it. */
@Serializable
internal data object SetKey : NavKey

@Serializable
internal data class EditKey(val value: EditedValue) : NavKey

@Serializable
internal data object SummaryKey : NavKey

@Composable
internal fun WatchApp(viewModel: WatchViewModel, onWorkoutStarted: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(HomeKey)
    val now = viewModel.clock::instant
    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    // Raising the wrist in the middle of a workout should land on the set, not on the list.
    var isPlaced by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state != null) {
        if (state == null || isPlaced) return@LaunchedEffect
        if (state?.training != null && backStack.size == 1) backStack.add(SetKey)
        isPlaced = true
    }

    AppScaffold {
        val current = state ?: return@AppScaffold
        val training = current.training
        val finish = {
            val isEmpty = training?.last == null
            viewModel.finish()
            backStack.removeAll { it != HomeKey }
            if (!isEmpty) backStack.add(SummaryKey)
        }
        NavDisplay(
            backStack = backStack,
            onBack = ::back,
            sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
            entryProvider = entryProvider {
                entry<HomeKey> {
                    if (training == null) {
                        DaysScreen(
                            state = current,
                            onStart = { day ->
                                viewModel.begin(day)
                                onWorkoutStarted()
                                backStack.add(SetKey)
                            },
                        )
                    } else {
                        LiftsScreen(
                            training = training,
                            unit = current.unit,
                            onPick = { lift ->
                                viewModel.pick(lift)
                                backStack.add(SetKey)
                            },
                            onEditLast = { backStack.add(EditKey(EditedValue.LastReps)) },
                            onUndoLast = viewModel::undoLastSet,
                            onFinish = finish,
                        )
                    }
                }
                entry<SetKey> {
                    val next = training?.next
                    val rest = training?.rest
                    when {
                        // The start is still being written.
                        training == null -> Unit

                        next == null -> AllDoneScreen(training, onFinish = finish)

                        rest != null -> RestScreen(
                            rest = rest,
                            next = next,
                            isSameLift = next.lift.id == training.last?.first?.id,
                            unit = current.unit,
                            now = now,
                            onMove = viewModel::moveRestEnd,
                            onSkip = viewModel::skipRest,
                        )

                        else -> SetScreen(
                            next = next,
                            unit = current.unit,
                            onEdit = { backStack.add(EditKey(it)) },
                            onDone = viewModel::logSet,
                        )
                    }
                }
                entry<EditKey> { key ->
                    EditScreen(
                        value = key.value,
                        training = training,
                        unit = current.unit,
                        onWeight = viewModel::setWeight,
                        onReps = viewModel::setReps,
                        onLastReps = viewModel::changeLastReps,
                    )
                }
                entry<SummaryKey> {
                    current.lastFinished?.let { workout ->
                        SummaryScreen(
                            workout = workout,
                            unit = current.unit,
                            isWaiting = current.waiting.any { it.id == workout.id },
                            onClose = ::back,
                        )
                    }
                }
            },
        )
    }
}
