package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlatePair
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import java.time.Instant

internal fun kg(value: Double) = Weight.kg(value)

internal fun lb(value: Double) = Weight.of(value, WeightUnit.Pounds)

internal fun pairs(weight: Double, count: Int) = PlatePair(kg(weight), count)

internal fun gym(
    bar: Weight = kg(20.0),
    plates: List<PlatePair> =
        listOf(
            pairs(25.0, 4),
            pairs(20.0, 1),
            pairs(15.0, 1),
            pairs(10.0, 1),
            pairs(5.0, 1),
            pairs(2.5, 1),
            pairs(1.25, 1),
        ),
) = Gym(
    bar = bar,
    plates = plates,
    dumbbells = listOf(kg(10.0), kg(12.0), kg(14.0)),
    stackStep = kg(5.0),
    stackMax = kg(100.0),
    stackAddOn = kg(2.5),
)

internal fun set(weight: Double, reps: Int, repsLeft: Int? = null, type: SetType = SetType.Working) =
    WorkoutSet(
        id = "set",
        type = type,
        weight = kg(weight),
        reps = reps,
        repsLeft = repsLeft,
        completedAt = Instant.EPOCH,
    )

internal fun lift(vararg sets: WorkoutSet, kind: EquipmentKind = EquipmentKind.Barbell) =
    WorkoutLift(
        id = "lift",
        exercise =
            Exercise(
                id = "bench",
                name = "Bench press",
                kind = kind,
                muscle = Muscle.Chest,
                helpers = setOf(Muscle.Triceps),
                restSeconds = 120,
                cues = emptyList(),
            ),
        plannedSets = 3,
        reps = 5..8,
        targetRepsLeft = 2,
        restSeconds = 120,
        note = "",
        sets = sets.toList(),
    )

internal fun workout(vararg lifts: WorkoutLift, bodyWeight: Weight? = null) =
    Workout(
        id = "workout",
        name = "Push",
        planDayId = null,
        startedAt = Instant.EPOCH,
        endedAt = null,
        bodyWeight = bodyWeight,
        note = "",
        lifts = lifts.toList(),
    )
