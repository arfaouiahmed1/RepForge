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

private val NonWord = Regex("[^a-z0-9]+")
private val BodyWeightPhrases = listOf("pull up", "chin up", "push up")

/**
 * Groups parsed Strong/Hevy CSV rows into [Workout] records with deterministic IDs so importing the
 * same file twice never duplicates workouts.
 */
internal fun buildImportedWorkouts(
    result: CsvImportResult,
    existingExercises: List<Exercise>,
    zone: ZoneId = ZoneId.systemDefault(),
): List<Workout> {
    val byName = existingExercises.groupBy { normalizeTokens(it.name) }
    return result.sets
        .groupBy { it.date to it.workoutName }
        .entries
        .sortedBy { (key, _) -> key.first }
        .map { (key, rows) ->
            val (date, workoutName) = key
            val workoutId = stableId("${result.source}:$date:$workoutName")
            val startedAt = date.atTime(9, 0).atZone(zone).toInstant()
            val lifts = rows.groupBy { it.exerciseName }.entries.map { (rawName, setRows) ->
                val exercise = matchExercise(rawName, byName) ?: inferredExercise(rawName)
                val sets = setRows.sortedBy { it.setOrder }.mapIndexed { idx, row ->
                    WorkoutSet(
                        id = stableId("$workoutId:$rawName:$idx:${row.reps}:${row.weight.grams}"),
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

private fun matchExercise(rawName: String, byName: Map<String, List<Exercise>>): Exercise? {
    val fullKey = normalizeTokens(rawName)
    if (fullKey.isEmpty()) return null
    byName[fullKey]?.firstOrNull()?.let { return it }

    val qualifier = rawName
        .substringAfter('(', missingDelimiterValue = "")
        .substringBeforeLast(')')
        .let(::normalizeTokens)
    if (qualifier.isEmpty()) return null

    val base = normalizeTokens(rawName.substringBefore('('))
    if (base.isEmpty()) return null

    val qualifiedKind = equipmentKindOf(qualifier)
    byName["$qualifier $base"]
        ?.firstOrNull { qualifiedKind == null || it.kind == qualifiedKind }
        ?.let { return it }

    if (qualifiedKind == null) return null
    return byName[base]?.firstOrNull { it.kind == qualifiedKind }
}

private fun normalizeTokens(name: String): String = name.lowercase().replace(NonWord, " ").trim()

private fun equipmentKindOf(text: String): EquipmentKind? {
    val tokens = normalizeTokens(text).split(' ').toSet()
    return when {
        "dumbbell" in tokens || "dumbbells" in tokens || "db" in tokens -> EquipmentKind.Dumbbell
        "barbell" in tokens || "bb" in tokens -> EquipmentKind.Barbell
        "cable" in tokens || "machine" in tokens -> EquipmentKind.Stack
        "bodyweight" in tokens || ("body" in tokens && "weight" in tokens) -> EquipmentKind.BodyWeight
        else -> null
    }
}

private fun inferredExercise(rawName: String): Exercise {
    val normalized = normalizeTokens(rawName)
    val tokens = normalized.split(' ').toSet()
    val kind = equipmentKindOf(normalized) ?: when {
        "pushdown" in tokens || "pulldown" in tokens -> EquipmentKind.Stack
        BodyWeightPhrases.any { it in normalized } || "dip" in tokens || "dips" in tokens -> EquipmentKind.BodyWeight
        else -> EquipmentKind.Barbell
    }
    return Exercise(
        id = stableId("csv-exercise:$normalized"),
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
