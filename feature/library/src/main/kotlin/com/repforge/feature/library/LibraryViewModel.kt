package com.repforge.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.Repositories
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.PlannedExercise
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val exercises: List<Exercise>,
    /** The plan day a tap adds to, or null when only looking around. */
    val dayName: String?,
    /** Already on that day. */
    val plannedIds: Set<String>,
)

/** All exercises. With a [dayId], tapping one adds it to that day of the plan. */
class LibraryViewModel(
    private val exercises: ExerciseRepository,
    private val plan: PlanRepository,
    private val dayId: String?,
) : ViewModel() {
    /** Null while loading. */
    val state: StateFlow<LibraryUiState?> = libraryState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private fun libraryState(): Flow<LibraryUiState> = combine(exercises.exercises, plan.days) { all, days ->
        val day = days.find { it.id == dayId }
        LibraryUiState(all, day?.name, day?.exercises.orEmpty().map { it.exercise.id }.toSet())
    }

    fun addToDay(exercise: Exercise, onAdded: () -> Unit) {
        val day = dayId ?: return
        viewModelScope.launch {
            plan.save(
                day,
                PlannedExercise(
                    id = UUID.randomUUID().toString(),
                    exercise = exercise,
                    sets = DEFAULT_SETS,
                    reps = DEFAULT_REPS,
                    restSeconds = exercise.restSeconds,
                    targetRepsLeft = DEFAULT_REPS_LEFT,
                ),
            )
            onAdded()
        }
    }

    fun saveOwn(exercise: Exercise) {
        viewModelScope.launch { exercises.save(exercise) }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val DEFAULT_SETS = 3
        private const val DEFAULT_REPS_LEFT = 2
        private val DEFAULT_REPS = 8..12

        fun factory(repositories: Repositories, dayId: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer { LibraryViewModel(repositories.exercises, repositories.plan, dayId) }
        }
    }
}

/** Every word of [query] has to appear in one of the [texts] of an exercise. */
internal fun matches(query: String, texts: List<String>): Boolean =
    query.split(' ').filter { it.isNotBlank() }.all { word -> texts.any { it.contains(word, ignoreCase = true) } }

internal fun List<Exercise>.ofKind(kind: EquipmentKind?): List<Exercise> =
    if (kind == null) this else filter { it.kind == kind }
