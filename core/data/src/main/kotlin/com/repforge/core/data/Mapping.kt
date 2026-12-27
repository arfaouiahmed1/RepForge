package com.repforge.core.data

import com.repforge.core.database.ExerciseDao
import com.repforge.core.database.ExerciseMuscleRow
import com.repforge.core.database.ExerciseRow
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle

/** Turns exercise rows into models, in the order given. */
internal suspend fun ExerciseDao.toModels(rows: List<ExerciseRow>): List<Exercise> {
    val muscles = muscles().groupBy { it.exerciseId }
    return rows.map { it.toModel(muscles[it.id].orEmpty()) }
}

private fun ExerciseRow.toModel(muscles: List<ExerciseMuscleRow>): Exercise {
    val exercise = asModel(muscles)
    return CATALOGUE_LOAD_TYPES[id]?.let { exercise.copy(loadType = it) } ?: exercise
}

private fun ExerciseRow.asModel(muscles: List<ExerciseMuscleRow>) = Exercise(
    id = id,
    name = name,
    kind = EquipmentKind.valueOf(kind),
    muscle = Muscle.valueOf(muscles.first { it.role == ExerciseMuscleRow.MAIN }.muscle),
    helpers = muscles.filter { it.role == ExerciseMuscleRow.HELPER }.map { Muscle.valueOf(it.muscle) }.toSet(),
    restSeconds = restSeconds,
    cues = cues.lines().filter { it.isNotEmpty() },
    isOwn = custom,
)
