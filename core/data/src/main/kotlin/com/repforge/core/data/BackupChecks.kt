package com.repforge.core.data

import com.repforge.core.database.BodyMeasureRow
import com.repforge.core.database.ExerciseMuscleRow
import com.repforge.core.model.AppIcon
import com.repforge.core.model.BackgroundChoice
import com.repforge.core.model.ColorChoice
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.FoodSource
import com.repforge.core.model.Goal
import com.repforge.core.model.Look
import com.repforge.core.model.Meal
import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Settings
import com.repforge.core.model.ThemeChoice
import com.repforge.core.model.TypeWidth
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.WorkoutCondition
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

/** Health Connect stays off after a restore, because another phone has not been asked for permission. */
internal fun BackupSettings.toModel() = Settings(
    onboarded = onboarded,
    goal = Goal.valueOf(goal),
    daysPerWeek = daysPerWeek,
    unit = WeightUnit.valueOf(unit),
    theme = ThemeChoice.valueOf(theme),
    look = look?.toModel() ?: Look(),
    metalSounds = metalSounds,
    vibration = vibration,
    suggestWeights = suggestWeights,
    keepScreenOn = keepScreenOn,
    restNotification = restNotification,
)

private fun BackupLook.toModel() = Look(
    colors = ColorChoice.valueOf(colors),
    background = BackgroundChoice.valueOf(background),
    typeWidth = TypeWidth.valueOf(typeWidth),
    icon = AppIcon.valueOf(icon),
)

internal fun Settings.toBackup() = BackupSettings(
    onboarded = onboarded,
    goal = goal.name,
    daysPerWeek = daysPerWeek,
    unit = unit.name,
    theme = theme.name,
    look = BackupLook(look.colors.name, look.background.name, look.typeWidth.name, look.icon.name),
    metalSounds = metalSounds,
    vibration = vibration,
    suggestWeights = suggestWeights,
    keepScreenOn = keepScreenOn,
    restNotification = restNotification,
)

/** Throws [IllegalArgumentException] for anything the database would refuse or the app could not show. */
internal fun BackupData.validate() {
    try {
        requireUniqueKeys()
        requireReferences()
        requireKnownValues()
        requireNoNegatives()
    } catch (e: DateTimeException) {
        throw IllegalArgumentException("A date or offset is out of range", e)
    }
}

private fun BackupData.requireUniqueKeys() {
    requireUnique(exercises.map { it.id })
    requireUnique(muscles.map { it.exerciseId to it.muscle })
    requireUnique(gyms.map { it.id })
    requireUnique(plates.map { it.gymId to it.grams })
    requireUnique(dumbbells.map { it.gymId to it.grams })
    requireUnique(planDays.map { it.id })
    requireUnique(planExercises.map { it.id })
    requireUnique(workouts.map { it.id })
    requireUnique(lifts.map { it.id })
    requireUnique(sets.map { it.id })
    requireUnique(bodyMeasures.map { it.id })
    requireUnique(ownFoods.map { it.id })
    requireUnique(mealEntries.map { it.id })
    requireUnique(targets.map { it.id })
    requireUnique(targets.map { it.validFrom })
    requireUnique(foodDays.map { it.date })
}

private fun requireUnique(keys: List<Any>) {
    require(keys.size == keys.toSet().size) { "An id is used twice" }
}

private fun BackupData.requireReferences() {
    val exerciseIds = exercises.map { it.id }.toSet()
    val gymIds = gyms.map { it.id }.toSet()
    val dayIds = planDays.map { it.id }.toSet()
    val workoutIds = workouts.map { it.id }.toSet()
    val liftIds = lifts.map { it.id }.toSet()
    require(muscles.all { it.exerciseId in exerciseIds })
    require(plates.all { it.gymId in gymIds })
    require(dumbbells.all { it.gymId in gymIds })
    require(planExercises.all { it.dayId in dayIds && it.exerciseId in exerciseIds })
    require(workouts.all { it.planDayId == null || it.planDayId in dayIds })
    require(lifts.all { it.workoutId in workoutIds && it.exerciseId in exerciseIds })
    require(lifts.all { it.swappedFromId == null || it.swappedFromId in exerciseIds })
    require(sets.all { it.workoutExerciseId in liftIds })

    val withMainMuscle = muscles
        .filter { it.role == ExerciseMuscleRow.MAIN && it.deletedAt == null }
        .map { it.exerciseId }
        .toSet()
    require(withMainMuscle.containsAll(exerciseIds)) { "An exercise has no main muscle" }
    require(gyms.any { it.active && it.deletedAt == null }) { "There is no active gym" }
    require(workouts.count { it.endedAt == null && it.deletedAt == null } <= 1) { "Two workouts are running" }
}

private fun BackupData.requireKnownValues() {
    val roles = setOf(ExerciseMuscleRow.MAIN, ExerciseMuscleRow.HELPER)
    exercises.forEach { EquipmentKind.valueOf(it.kind) }
    muscles.forEach {
        Muscle.valueOf(it.muscle)
        require(it.role in roles)
    }
    planDays.forEach { day -> day.weekday?.let { DayOfWeek.of(it) } }
    workouts.forEach { workout ->
        ZoneOffset.ofTotalSeconds(workout.utcOffsetSeconds)
        workout.condition?.let { WorkoutCondition.valueOf(it) }
    }
    sets.forEach { SetType.valueOf(it.type) }
    require(sets.all { (it.suggestedGrams == null) == (it.suggestedReps == null) }) { "Half a suggestion" }
    require(bodyMeasures.all { it.type == BodyMeasureRow.WEIGHT })
    mealEntries.forEach {
        LocalDate.parse(it.date)
        Meal.valueOf(it.meal)
        FoodSource.valueOf(it.source)
    }
    targets.forEach { LocalDate.parse(it.validFrom) }
    val repsLeft = planExercises.map { it.targetRepsLeft to it.targetRepsLeftMax } +
        lifts.map { it.targetRepsLeft to it.targetRepsLeftMax }
    require(repsLeft.all { (least, most) -> most == null || most >= least }) { "A range runs backwards" }
    foodDays.forEach { LocalDate.parse(it.date) }
    settings.toModel()
    require(settings.daysPerWeek in 1..DayOfWeek.SUNDAY.value)
}

private fun BackupData.requireNoNegatives() {
    val counts = buildList<Int?> {
        exercises.forEach { add(it.restSeconds) }
        gyms.forEach { addAll(listOf(it.barGrams, it.stackStepGrams, it.stackMaxGrams, it.stackAddOnGrams)) }
        plates.forEach { addAll(listOf(it.grams, it.pairs)) }
        dumbbells.forEach { add(it.grams) }
        planExercises.forEach {
            addAll(listOf(it.sets, it.repMin, it.repMax, it.targetRepsLeft, it.restSeconds, it.restMinSeconds))
        }
        workouts.forEach { add(it.bodyWeightGrams) }
        lifts.forEach {
            addAll(listOf(it.plannedSets, it.repMin, it.repMax, it.targetRepsLeft, it.restSeconds, it.restMinSeconds))
        }
        sets.forEach { addAll(listOf(it.grams, it.reps, it.repsLeft, it.suggestedGrams, it.suggestedReps)) }
        bodyMeasures.forEach { add(it.value) }
        ownFoods.forEach { add(it.servingGrams) }
        mealEntries.forEach { addAll(listOf(it.grams, it.servingGrams)) }
        targets.forEach { addAll(listOf(it.kcal, it.protein, it.carbs, it.fat, it.bandPercent)) }
    }
    require(counts.all { it == null || it >= 0 }) { "A number is negative" }

    val nutrients = buildList<Double?> {
        ownFoods.forEach { addAll(listOf(it.kcal, it.protein, it.carbs, it.fat)) }
        mealEntries.forEach {
            addAll(listOf(it.kcalPer100g, it.proteinPer100g, it.carbsPer100g, it.fatPer100g))
        }
    }
    require(nutrients.all { it == null || (it.isFinite() && it >= 0) }) { "A nutrient is not a valid number" }
}
