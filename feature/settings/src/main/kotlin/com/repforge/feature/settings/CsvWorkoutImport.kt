package com.repforge.feature.settings

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.training.CsvImportResult
import java.time.ZoneId
import java.util.UUID
import kotlin.math.roundToInt

private const val DEFAULT_REST_SECONDS = 120
private const val DEFAULT_SET_SECONDS = 60L

/**
 * Groups parsed Strong/Hevy CSV rows into [Workout] records with deterministic IDs so importing the
 * same file twice never duplicates workouts.
 */
internal fun buildImportedWorkouts(
    result: CsvImportResult,
    existingExercises: List<Exercise>,
    zone: ZoneId = ZoneId.systemDefault(),
): List<Workout> {
    val byName = existingExercises.associateBy { normalizeName(it.name) }
    return result.sets
        .groupBy { it.date to it.workoutName }
        .entries
        .sortedBy { (key, _) -> key.first }
        .map { (key, rows) ->
            val (date, workoutName) = key
            val workoutId = stableId("${result.source}:$date:$workoutName")
            val startedAt = date.atTime(9, 0).atZone(zone).toInstant()
            val lifts = rows.groupBy { it.exerciseName }.entries.map { (rawName, setRows) ->
                val exercise = byName[normalizeName(rawName)] ?: inferredExercise(rawName)
                val sets = setRows.sortedBy { it.setOrder }.mapIndexed { idx, row ->
                    WorkoutSet(
                        id = stableId("$workoutId:${rawName}:$idx:${row.reps}:${row.weight.grams}"),
                        type = row.type,
                        weight = row.weight,
                        reps = row.reps,
                        repsLeft = row.rpe?.let { (10.0 - it).roundToInt().coerceIn(0, 4) },
                        completedAt = startedAt.plusSeconds(DEFAULT_SET_SECONDS * (idx + 1)),
                    )
                }
                val reps = setRows.map { it.reps }
                WorkoutLift(
                    id = stableId("$workoutId:${exercise.id}:$rawName"),
                    exercise = exercise,
                    plannedSets = sets.size,
                    reps = (reps.minOrNull() ?: 1)..(reps.maxOrNull() ?: 1),
                    targetRepsLeft = 1..2,
                    restSeconds = exercise.restSeconds,
                    note = "",
                    sets = sets,
                )
            }
            Workout(
                id = workoutId,
                name = workoutName,
                planDayId = null,
                startedAt = startedAt,
                endedAt = startedAt.plusSeconds(DEFAULT_SET_SECONDS * rows.size.coerceAtLeast(1)),
                bodyWeight = null,
                note = "Imported from ${result.source.name}",
                lifts = lifts,
            )
        }
}

private fun normalizeName(name: String): String = name.substringBefore('(').trim().lowercase()

private fun inferredExercise(rawName: String): Exercise {
    val lower = rawName.lowercase()
    val kind = when {
        "dumbbell" in lower -> EquipmentKind.Dumbbell
        "cable" in lower || "machine" in lower || "pushdown" in lower -> EquipmentKind.Stack
        "pull-up" in lower || "pull up" in lower || "bodyweight" in lower || "dip" in lower -> EquipmentKind.BodyWeight
        else -> EquipmentKind.Barbell
    }
    return Exercise(
        id = stableId("csv-exercise:${normalizeName(rawName)}"),
        name = rawName.trim(),
        kind = kind,
        muscle = Muscle.Back,
        helpers = emptySet(),
        restSeconds = DEFAULT_REST_SECONDS,
        cues = emptyList(),
        isOwn = true,
    )
}

private fun stableId(seed: String): String = UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()
