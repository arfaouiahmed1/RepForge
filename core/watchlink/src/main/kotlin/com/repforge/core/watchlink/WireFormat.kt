package com.repforge.core.watchlink

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.PlatePair
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Raise it when a field changes: an older build on the other side then ignores what it cannot read. A new field
 * needs a default, so that messages back to [OLDEST_VERSION] still arrive.
 */
private const val VERSION = 2
private const val OLDEST_VERSION = 1

private val HeaderJson = Json { ignoreUnknownKeys = true }

internal fun encodePlan(plan: WatchPlan): ByteArray = encode(PlanMessage(VERSION, plan.toWire()))

/** Null for damaged data and for a version this build does not know. */
internal fun decodePlan(bytes: ByteArray): WatchPlan? = decode(bytes) {
    Json.decodeFromString<PlanMessage>(it).plan.toModel()
}

internal fun encodeWorkout(workout: Workout): ByteArray {
    requireNotNull(workout.endedAt) { "Only a finished workout is sent" }
    return encode(WorkoutMessage(VERSION, workout.toWire()))
}

/** Null for damaged data, an unfinished workout and a version this build does not know. */
internal fun decodeWorkout(bytes: ByteArray): Workout? = decode(bytes) {
    Json.decodeFromString<WorkoutMessage>(it).workout.toModel().takeIf { workout -> workout.endedAt != null }
}

internal fun encodeLog(log: WatchLog): ByteArray = encode(
    LogMessage(
        version = VERSION,
        plan = log.plan?.toWire(),
        running = log.running?.toWire(),
        restEndsAt = log.restEndsAt?.toEpochMilli(),
        lastFinished = log.lastFinished?.toWire(),
        unsent = log.unsent.map { it.toWire() },
    ),
)

/** Null for damaged data and for a version this build does not know. */
internal fun decodeLog(bytes: ByteArray): WatchLog? = decode(bytes) {
    val message = Json.decodeFromString<LogMessage>(it)
    WatchLog(
        plan = message.plan?.toModel(),
        running = message.running?.toModel(),
        restEndsAt = message.restEndsAt?.let { millis -> Instant.ofEpochMilli(millis) },
        lastFinished = message.lastFinished?.toModel(),
        unsent = message.unsent.map { workout -> workout.toModel() },
    )
}

private inline fun <reified T> encode(message: T): ByteArray = Json.encodeToString(message).encodeToByteArray()

private fun <T> decode(bytes: ByteArray, read: (String) -> T): T? = try {
    val text = bytes.decodeToString()
    if (HeaderJson.decodeFromString<Header>(text).version in OLDEST_VERSION..VERSION) read(text) else null
} catch (_: IllegalArgumentException) {
    // Covers damaged JSON as well as content that fails a check.
    null
} catch (_: DateTimeException) {
    null
}

@Serializable
private class Header(val version: Int)

@Serializable
private class PlanMessage(val version: Int, val plan: WirePlan)

@Serializable
private class WorkoutMessage(val version: Int, val workout: WireWorkout)

@Serializable
private class LogMessage(
    val version: Int,
    val plan: WirePlan?,
    val running: WireWorkout?,
    val restEndsAt: Long?,
    val lastFinished: WireWorkout?,
    val unsent: List<WireWorkout>,
)

@Serializable
private class WirePlan(
    val days: List<WireDay>,
    val trained: Map<String, Long>,
    val starts: Map<String, WireStart>,
    val gym: WireGym,
    val unit: String,
)

@Serializable
private class WireDay(val id: String, val name: String, val weekday: Int?, val exercises: List<WirePlanned>)

@Serializable
private class WirePlanned(
    val id: String,
    val exercise: WireExercise,
    val sets: Int,
    val repMin: Int,
    val repMax: Int,
    val restSeconds: Int,
    val targetRepsLeft: Int,
    val targetRepsLeftMax: Int = targetRepsLeft,
    val minRestSeconds: Int? = null,
)

@Serializable
private class WireExercise(
    val id: String,
    val name: String,
    val kind: String,
    val muscle: String,
    val helpers: List<String>,
    val restSeconds: Int,
    val cues: List<String>,
    val isOwn: Boolean,
)

@Serializable
private class WireStart(val grams: Int, val reps: Int)

@Serializable
private class WireGym(
    val barGrams: Int,
    val plates: List<WirePlate>,
    val dumbbellGrams: List<Int>,
    val stackStepGrams: Int,
    val stackMaxGrams: Int,
    val stackAddOnGrams: Int?,
)

@Serializable
private class WirePlate(val grams: Int, val pairs: Int)

@Serializable
private class WireWorkout(
    val id: String,
    val name: String,
    val planDayId: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val bodyWeightGrams: Int?,
    val note: String,
    val lifts: List<WireLift>,
)

@Serializable
private class WireLift(
    val id: String,
    val exercise: WireExercise,
    val plannedSets: Int,
    val repMin: Int,
    val repMax: Int,
    val targetRepsLeft: Int,
    val restSeconds: Int,
    val note: String,
    val sets: List<WireSet>,
    val targetRepsLeftMax: Int = targetRepsLeft,
    val minRestSeconds: Int? = null,
)

@Serializable
private class WireSet(
    val id: String,
    val type: String,
    val grams: Int,
    val reps: Int,
    val repsLeft: Int?,
    val completedAt: Long,
)

private fun WatchPlan.toWire() = WirePlan(
    days = days.map { day ->
        WireDay(day.id, day.name, day.weekday?.value, day.exercises.map { it.toWire() })
    },
    trained = trained.mapValues { (_, date) -> date.toEpochDay() },
    starts = starts.mapValues { (_, start) -> WireStart(start.weight.grams, start.reps) },
    gym = WireGym(
        barGrams = gym.bar.grams,
        plates = gym.plates.map { WirePlate(it.weight.grams, it.pairs) },
        dumbbellGrams = gym.dumbbells.map { it.grams },
        stackStepGrams = gym.stackStep.grams,
        stackMaxGrams = gym.stackMax.grams,
        stackAddOnGrams = gym.stackAddOn?.grams,
    ),
    unit = unit.name,
)

private fun PlannedExercise.toWire() = WirePlanned(
    id = id,
    exercise = exercise.toWire(),
    sets = sets,
    repMin = reps.first,
    repMax = reps.last,
    restSeconds = restSeconds,
    targetRepsLeft = targetRepsLeft.first,
    targetRepsLeftMax = targetRepsLeft.last,
    minRestSeconds = minRestSeconds,
)

private fun Exercise.toWire() =
    WireExercise(id, name, kind.name, muscle.name, helpers.map { it.name }, restSeconds, cues, isOwn)

private fun Workout.toWire() = WireWorkout(
    id = id,
    name = name,
    planDayId = planDayId,
    startedAt = startedAt.toEpochMilli(),
    endedAt = endedAt?.toEpochMilli(),
    bodyWeightGrams = bodyWeight?.grams,
    note = note,
    lifts = lifts.map { lift ->
        WireLift(
            id = lift.id,
            exercise = lift.exercise.toWire(),
            plannedSets = lift.plannedSets,
            repMin = lift.reps.first,
            repMax = lift.reps.last,
            targetRepsLeft = lift.targetRepsLeft.first,
            targetRepsLeftMax = lift.targetRepsLeft.last,
            minRestSeconds = lift.minRestSeconds,
            restSeconds = lift.restSeconds,
            note = lift.note,
            sets = lift.sets.map {
                WireSet(it.id, it.type.name, it.weight.grams, it.reps, it.repsLeft, it.completedAt.toEpochMilli())
            },
        )
    },
)

private fun WirePlan.toModel() = WatchPlan(
    days = days.map { day ->
        PlanDay(day.id, day.name, day.weekday?.let { DayOfWeek.of(it) }, day.exercises.map { it.toModel() })
    },
    trained = trained.mapValues { (_, day) -> LocalDate.ofEpochDay(day) },
    starts = starts.mapValues { (_, start) -> SetStart(weight(start.grams), count(start.reps)) },
    gym = Gym(
        bar = weight(gym.barGrams),
        plates = gym.plates.map { PlatePair(weight(it.grams), count(it.pairs)) },
        dumbbells = gym.dumbbellGrams.map { weight(it) },
        stackStep = weight(gym.stackStepGrams),
        stackMax = weight(gym.stackMaxGrams),
        stackAddOn = gym.stackAddOnGrams?.let { weight(it) },
    ),
    unit = WeightUnit.valueOf(unit),
)

private fun WirePlanned.toModel() = PlannedExercise(
    id = id,
    exercise = exercise.toModel(),
    sets = count(sets),
    reps = range(repMin, repMax),
    restSeconds = count(restSeconds),
    targetRepsLeft = range(targetRepsLeft, targetRepsLeftMax),
    minRestSeconds = minRestSeconds?.let { count(it) },
)

private fun WireExercise.toModel() = Exercise(
    id = id,
    name = name,
    kind = EquipmentKind.valueOf(kind),
    muscle = Muscle.valueOf(muscle),
    helpers = helpers.map { Muscle.valueOf(it) }.toSet(),
    restSeconds = count(restSeconds),
    cues = cues,
    isOwn = isOwn,
)

private fun WireWorkout.toModel(): Workout {
    require(endedAt == null || endedAt >= startedAt) { "A workout cannot end before it starts" }
    // The phone stores lifts and sets by id, so a repeated one would overwrite its twin.
    requireUnique(lifts.map { it.id })
    requireUnique(lifts.flatMap { lift -> lift.sets.map { it.id } })
    return Workout(
        id = id.also { require(it.isNotEmpty() && '/' !in it) { "Not a workout id" } },
        name = name,
        planDayId = planDayId,
        startedAt = Instant.ofEpochMilli(startedAt),
        endedAt = endedAt?.let { Instant.ofEpochMilli(it) },
        bodyWeight = bodyWeightGrams?.let { weight(it) },
        note = note,
        lifts = lifts.map { it.toModel() },
    )
}

private fun WireLift.toModel() = WorkoutLift(
    id = id,
    exercise = exercise.toModel(),
    plannedSets = count(plannedSets),
    reps = range(repMin, repMax),
    targetRepsLeft = range(targetRepsLeft, targetRepsLeftMax),
    minRestSeconds = minRestSeconds?.let { count(it) },
    restSeconds = count(restSeconds),
    note = note,
    sets = sets.map {
        WorkoutSet(
            id = it.id,
            type = SetType.valueOf(it.type),
            weight = weight(it.grams),
            reps = count(it.reps),
            repsLeft = it.repsLeft?.let { left -> count(left) },
            completedAt = Instant.ofEpochMilli(it.completedAt),
        )
    },
)

private fun count(value: Int): Int {
    require(value >= 0) { "A number is negative" }
    return value
}

private fun weight(grams: Int) = Weight(count(grams))

private fun range(min: Int, max: Int): IntRange {
    require(min <= max) { "A range runs backwards" }
    return count(min)..max
}

private fun requireUnique(ids: List<String>) {
    require(ids.size == ids.toSet().size) { "An id is used twice" }
}
