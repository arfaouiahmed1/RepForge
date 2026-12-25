package com.repforge.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.model.Exercise
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutSet
import com.repforge.core.training.StrengthPoint
import com.repforge.core.training.bestSet
import com.repforge.core.training.strengthHistory
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One earlier workout with this exercise. */
data class PastSession(val workoutId: String, val date: LocalDate, val sets: List<WorkoutSet>)

data class ExerciseUiState(
    /** Null when it was deleted. */
    val exercise: Exercise?,
    val strength: List<StrengthPoint>,
    val best: WorkoutSet?,
    /** Newest first. */
    val sessions: List<PastSession>,
    val unit: WeightUnit,
)

class ExerciseViewModel(
    private val exercises: ExerciseRepository,
    workouts: WorkoutRepository,
    settings: SettingsRepository,
    private val exerciseId: String,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    /** Null while loading. */
    val state: StateFlow<ExerciseUiState?> =
        combine(exercises.exercises, workouts.history, settings.settings) { all, history, currentSettings ->
            ExerciseUiState(
                exercise = all.find { it.id == exerciseId },
                strength = strengthHistory(history, exerciseId, clock.zone),
                best = bestSet(history, exerciseId),
                sessions = history.mapNotNull { it.session() },
                unit = currentSettings.unit,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun save(exercise: Exercise) {
        viewModelScope.launch { exercises.save(exercise) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            exercises.delete(exerciseId)
            onDeleted()
        }
    }

    private fun Workout.session(): PastSession? {
        val sets = lifts.filter { it.exercise.id == exerciseId }.flatMap { it.sets }
        return if (sets.isEmpty()) null else PastSession(id, startedAt.atZone(clock.zone).toLocalDate(), sets)
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(repositories: Repositories, exerciseId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ExerciseViewModel(repositories.exercises, repositories.workouts, repositories.settings, exerciseId)
            }
        }
    }
}
