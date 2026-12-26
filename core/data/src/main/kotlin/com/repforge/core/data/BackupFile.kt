package com.repforge.core.data

import com.repforge.core.database.BodyMeasureRow
import com.repforge.core.database.ExerciseMuscleRow
import com.repforge.core.database.ExerciseRow
import com.repforge.core.database.FoodCustomRow
import com.repforge.core.database.FoodDayRow
import com.repforge.core.database.FoodTargetRow
import com.repforge.core.database.GymDumbbellRow
import com.repforge.core.database.GymPlateRow
import com.repforge.core.database.GymRow
import com.repforge.core.database.MealEntryRow
import com.repforge.core.database.PlanDayRow
import com.repforge.core.database.PlanExerciseRow
import com.repforge.core.database.WorkoutExerciseRow
import com.repforge.core.database.WorkoutRow
import com.repforge.core.database.WorkoutSetRow
import com.repforge.core.model.FoodTarget
import kotlinx.serialization.Serializable

// The file format is kept apart from the database rows, so a change to a table cannot silently change it.

@Serializable
internal class BackupHeader(val format: String, val version: Int)

@Serializable
internal class BackupFile(val format: String, val version: Int, val exportedAt: String, val data: BackupData)

@Serializable
internal class BackupData(
    val exercises: List<BackupExercise>,
    val muscles: List<BackupMuscle>,
    val gyms: List<BackupGym>,
    val plates: List<BackupPlate>,
    val dumbbells: List<BackupDumbbell>,
    val planDays: List<BackupPlanDay>,
    val planExercises: List<BackupPlanExercise>,
    val workouts: List<BackupWorkout>,
    val lifts: List<BackupLift>,
    val sets: List<BackupSet>,
    val bodyMeasures: List<BackupBodyMeasure>,
    val ownFoods: List<BackupOwnFood>,
    val mealEntries: List<BackupMealEntry>,
    val targets: List<BackupTarget>,
    /** Absent before version 2. */
    val foodDays: List<BackupFoodDay> = emptyList(),
    val settings: BackupSettings,
)

@Serializable
internal class BackupLook(val colors: String, val background: String, val typeWidth: String, val icon: String)

@Serializable
internal class BackupSettings(
    val onboarded: Boolean,
    val goal: String,
    val daysPerWeek: Int,
    val unit: String,
    val theme: String,
    /** Absent in backups from before there was a choice. */
    val look: BackupLook? = null,
    val metalSounds: Boolean,
    val vibration: Boolean,
    val suggestWeights: Boolean,
    val keepScreenOn: Boolean,
    val restNotification: Boolean,
)

@Serializable
internal class BackupExercise(
    val id: String,
    val name: String,
    val kind: String,
    val restSeconds: Int,
    val cues: String,
    val custom: Boolean,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupMuscle(
    val exerciseId: String,
    val muscle: String,
    val role: String,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupGym(
    val id: String,
    val name: String,
    val active: Boolean,
    val barGrams: Int,
    val stackStepGrams: Int,
    val stackMaxGrams: Int,
    val stackAddOnGrams: Int?,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupPlate(val gymId: String, val grams: Int, val pairs: Int, val updatedAt: Long, val deletedAt: Long?)

@Serializable
internal class BackupDumbbell(val gymId: String, val grams: Int, val updatedAt: Long, val deletedAt: Long?)

@Serializable
internal class BackupPlanDay(
    val id: String,
    val name: String,
    val weekday: Int?,
    val position: Int,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupPlanExercise(
    val id: String,
    val dayId: String,
    val exerciseId: String,
    val position: Int,
    val sets: Int,
    val repMin: Int,
    val repMax: Int,
    val targetRepsLeft: Int,
    /** Absent before version 3. */
    val targetRepsLeftMax: Int? = null,
    val restSeconds: Int,
    /** Absent before version 3. */
    val restMinSeconds: Int? = null,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupWorkout(
    val id: String,
    val planDayId: String?,
    val name: String,
    val startedAt: Long,
    val endedAt: Long?,
    val utcOffsetSeconds: Int,
    val note: String,
    val bodyWeightGrams: Int?,
    /** Absent before version 2. */
    val condition: String? = null,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupLift(
    val id: String,
    val workoutId: String,
    val exerciseId: String,
    val position: Int,
    val plannedSets: Int,
    val repMin: Int,
    val repMax: Int,
    val targetRepsLeft: Int,
    /** Absent before version 3. */
    val targetRepsLeftMax: Int? = null,
    val restSeconds: Int,
    /** Absent before version 3. */
    val restMinSeconds: Int? = null,
    val note: String,
    val swappedFromId: String?,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupSet(
    val id: String,
    val workoutExerciseId: String,
    val position: Int,
    val type: String,
    val grams: Int,
    val reps: Int,
    val repsLeft: Int?,
    /** This and the next two are absent before version 2. */
    val suggestedGrams: Int? = null,
    val suggestedReps: Int? = null,
    val startedAt: Long? = null,
    val completedAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupBodyMeasure(
    val id: String,
    val measuredAt: Long,
    val type: String,
    val value: Int,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupOwnFood(
    val id: String,
    val name: String,
    val brand: String?,
    val kcal: Double?,
    val protein: Double?,
    val carbs: Double?,
    val fat: Double?,
    val servingGrams: Int?,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupMealEntry(
    val id: String,
    val date: String,
    val meal: String,
    val foodId: String,
    val source: String,
    val name: String,
    val brand: String?,
    val grams: Int,
    val kcalPer100g: Double?,
    val proteinPer100g: Double?,
    val carbsPer100g: Double?,
    val fatPer100g: Double?,
    val servingGrams: Int?,
    val loggedAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupTarget(
    val id: String,
    val validFrom: String,
    val kcal: Int,
    val protein: Int,
    val carbs: Int?,
    val fat: Int?,
    /** Absent before version 3. */
    val bandPercent: Int = FoodTarget.DEFAULT_BAND_PERCENT,
    val updatedAt: Long,
    val deletedAt: Long?,
)

@Serializable
internal class BackupFoodDay(val date: String, val updatedAt: Long, val deletedAt: Long?)

internal fun ExerciseRow.toBackup() = BackupExercise(
    id = id,
    name = name,
    kind = kind,
    restSeconds = restSeconds,
    cues = cues,
    custom = custom,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupExercise.toRow() = ExerciseRow(
    id = id,
    name = name,
    kind = kind,
    restSeconds = restSeconds,
    cues = cues,
    custom = custom,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun ExerciseMuscleRow.toBackup() = BackupMuscle(
    exerciseId = exerciseId,
    muscle = muscle,
    role = role,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupMuscle.toRow() = ExerciseMuscleRow(
    exerciseId = exerciseId,
    muscle = muscle,
    role = role,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun GymRow.toBackup() = BackupGym(
    id = id,
    name = name,
    active = active,
    barGrams = barGrams,
    stackStepGrams = stackStepGrams,
    stackMaxGrams = stackMaxGrams,
    stackAddOnGrams = stackAddOnGrams,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupGym.toRow() = GymRow(
    id = id,
    name = name,
    active = active,
    barGrams = barGrams,
    stackStepGrams = stackStepGrams,
    stackMaxGrams = stackMaxGrams,
    stackAddOnGrams = stackAddOnGrams,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun GymPlateRow.toBackup() = BackupPlate(
    gymId = gymId,
    grams = grams,
    pairs = pairs,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupPlate.toRow() = GymPlateRow(
    gymId = gymId,
    grams = grams,
    pairs = pairs,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun GymDumbbellRow.toBackup() = BackupDumbbell(
    gymId = gymId,
    grams = grams,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupDumbbell.toRow() = GymDumbbellRow(
    gymId = gymId,
    grams = grams,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun PlanDayRow.toBackup() = BackupPlanDay(
    id = id,
    name = name,
    weekday = weekday,
    position = position,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupPlanDay.toRow() = PlanDayRow(
    id = id,
    name = name,
    weekday = weekday,
    position = position,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun PlanExerciseRow.toBackup() = BackupPlanExercise(
    id = id,
    dayId = dayId,
    exerciseId = exerciseId,
    position = position,
    sets = sets,
    repMin = repMin,
    repMax = repMax,
    targetRepsLeft = targetRepsLeft,
    targetRepsLeftMax = targetRepsLeftMax,
    restSeconds = restSeconds,
    restMinSeconds = restMinSeconds,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupPlanExercise.toRow() = PlanExerciseRow(
    id = id,
    dayId = dayId,
    exerciseId = exerciseId,
    position = position,
    sets = sets,
    repMin = repMin,
    repMax = repMax,
    targetRepsLeft = targetRepsLeft,
    targetRepsLeftMax = targetRepsLeftMax,
    restSeconds = restSeconds,
    restMinSeconds = restMinSeconds,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun WorkoutRow.toBackup() = BackupWorkout(
    id = id,
    planDayId = planDayId,
    name = name,
    startedAt = startedAt,
    endedAt = endedAt,
    utcOffsetSeconds = utcOffsetSeconds,
    note = note,
    bodyWeightGrams = bodyWeightGrams,
    condition = condition,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupWorkout.toRow() = WorkoutRow(
    id = id,
    planDayId = planDayId,
    name = name,
    startedAt = startedAt,
    endedAt = endedAt,
    utcOffsetSeconds = utcOffsetSeconds,
    note = note,
    bodyWeightGrams = bodyWeightGrams,
    condition = condition,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun WorkoutExerciseRow.toBackup() = BackupLift(
    id = id,
    workoutId = workoutId,
    exerciseId = exerciseId,
    position = position,
    plannedSets = plannedSets,
    repMin = repMin,
    repMax = repMax,
    targetRepsLeft = targetRepsLeft,
    targetRepsLeftMax = targetRepsLeftMax,
    restSeconds = restSeconds,
    restMinSeconds = restMinSeconds,
    note = note,
    swappedFromId = swappedFromId,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupLift.toRow() = WorkoutExerciseRow(
    id = id,
    workoutId = workoutId,
    exerciseId = exerciseId,
    position = position,
    plannedSets = plannedSets,
    repMin = repMin,
    repMax = repMax,
    targetRepsLeft = targetRepsLeft,
    targetRepsLeftMax = targetRepsLeftMax,
    restSeconds = restSeconds,
    restMinSeconds = restMinSeconds,
    note = note,
    swappedFromId = swappedFromId,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun WorkoutSetRow.toBackup() = BackupSet(
    id = id,
    workoutExerciseId = workoutExerciseId,
    position = position,
    type = type,
    grams = grams,
    reps = reps,
    repsLeft = repsLeft,
    suggestedGrams = suggestedGrams,
    suggestedReps = suggestedReps,
    startedAt = startedAt,
    completedAt = completedAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupSet.toRow() = WorkoutSetRow(
    id = id,
    workoutExerciseId = workoutExerciseId,
    position = position,
    type = type,
    grams = grams,
    reps = reps,
    repsLeft = repsLeft,
    suggestedGrams = suggestedGrams,
    suggestedReps = suggestedReps,
    startedAt = startedAt,
    completedAt = completedAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BodyMeasureRow.toBackup() = BackupBodyMeasure(
    id = id,
    measuredAt = measuredAt,
    type = type,
    value = value,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupBodyMeasure.toRow() = BodyMeasureRow(
    id = id,
    measuredAt = measuredAt,
    type = type,
    value = value,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun FoodCustomRow.toBackup() = BackupOwnFood(
    id = id,
    name = name,
    brand = brand,
    kcal = kcal,
    protein = protein,
    carbs = carbs,
    fat = fat,
    servingGrams = servingGrams,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupOwnFood.toRow() = FoodCustomRow(
    id = id,
    name = name,
    brand = brand,
    kcal = kcal,
    protein = protein,
    carbs = carbs,
    fat = fat,
    servingGrams = servingGrams,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun MealEntryRow.toBackup() = BackupMealEntry(
    id = id,
    date = date,
    meal = meal,
    foodId = foodId,
    source = source,
    name = name,
    brand = brand,
    grams = grams,
    kcalPer100g = kcalPer100g,
    proteinPer100g = proteinPer100g,
    carbsPer100g = carbsPer100g,
    fatPer100g = fatPer100g,
    servingGrams = servingGrams,
    loggedAt = loggedAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupMealEntry.toRow() = MealEntryRow(
    id = id,
    date = date,
    meal = meal,
    foodId = foodId,
    source = source,
    name = name,
    brand = brand,
    grams = grams,
    kcalPer100g = kcalPer100g,
    proteinPer100g = proteinPer100g,
    carbsPer100g = carbsPer100g,
    fatPer100g = fatPer100g,
    servingGrams = servingGrams,
    loggedAt = loggedAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun FoodTargetRow.toBackup() = BackupTarget(
    id = id,
    validFrom = validFrom,
    kcal = kcal,
    protein = protein,
    carbs = carbs,
    fat = fat,
    bandPercent = bandPercent,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun BackupTarget.toRow() = FoodTargetRow(
    id = id,
    validFrom = validFrom,
    kcal = kcal,
    protein = protein,
    carbs = carbs,
    fat = fat,
    bandPercent = bandPercent,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
)

internal fun FoodDayRow.toBackup() = BackupFoodDay(date = date, updatedAt = updatedAt, deletedAt = deletedAt)

internal fun BackupFoodDay.toRow() = FoodDayRow(date = date, updatedAt = updatedAt, deletedAt = deletedAt)
