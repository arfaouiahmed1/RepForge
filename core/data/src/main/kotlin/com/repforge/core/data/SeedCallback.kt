package com.repforge.core.data

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import com.repforge.core.database.ExerciseMuscleRow
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Muscle
import com.repforge.core.model.Weight
import java.time.Clock
import java.time.DayOfWeek
import java.util.UUID

private val TARGET_REPS_LEFT = 1..2

private class SeedExercise(
    /** Fixed, so that every device knows the same exercise by the same id. */
    val id: String,
    val name: String,
    val kind: EquipmentKind,
    val muscle: Muscle,
    val helpers: List<Muscle>,
    val sets: Int,
    val reps: IntRange,
    val restSeconds: Int,
    val cues: List<String>,
)

private class SeedDay(val name: String, val weekday: DayOfWeek, val exercises: List<SeedExercise>)

private val STARTER_PLAN = listOf(
    SeedDay(
        name = "Push",
        weekday = DayOfWeek.FRIDAY,
        exercises = listOf(
            SeedExercise(
                id = "bench",
                name = "Bench press",
                kind = EquipmentKind.Barbell,
                muscle = Muscle.Chest,
                helpers = listOf(Muscle.Shoulders, Muscle.Triceps),
                sets = 4,
                reps = 4..6,
                restSeconds = 150,
                cues = listOf(
                    "Pinch your shoulder blades and plant both feet.",
                    "Lower to mid-chest with elbows at about 45 degrees.",
                    "Press up and slightly back, over your shoulders.",
                ),
            ),
            SeedExercise(
                id = "ohp",
                name = "Overhead press",
                kind = EquipmentKind.Barbell,
                muscle = Muscle.Shoulders,
                helpers = listOf(Muscle.Triceps, Muscle.UpperChest),
                sets = 3,
                reps = 8..10,
                restSeconds = 120,
                cues = listOf(
                    "Squeeze your glutes before the bar moves.",
                    "Move your head back, then through, as the bar passes.",
                    "Finish with the bar over mid-foot.",
                ),
            ),
            SeedExercise(
                id = "incline",
                name = "Incline dumbbell press",
                kind = EquipmentKind.Dumbbell,
                muscle = Muscle.UpperChest,
                helpers = listOf(Muscle.Shoulders, Muscle.Triceps),
                sets = 3,
                reps = 8..10,
                restSeconds = 90,
                cues = listOf(
                    "Set the bench to about 30 degrees.",
                    "Lower until your elbows are just below the bench.",
                    "Press up without banging the dumbbells together.",
                ),
            ),
            SeedExercise(
                id = "raise",
                name = "Cable lateral raise",
                kind = EquipmentKind.Stack,
                muscle = Muscle.SideDelts,
                helpers = listOf(Muscle.UpperBack),
                sets = 3,
                reps = 12..15,
                restSeconds = 60,
                cues = listOf(
                    "Stand side-on with the cable at its lowest setting.",
                    "Lead with the elbow, not the hand.",
                    "Stop at shoulder height and lower slowly.",
                ),
            ),
            SeedExercise(
                id = "push",
                name = "Triceps pushdown",
                kind = EquipmentKind.Stack,
                muscle = Muscle.Triceps,
                helpers = emptyList(),
                sets = 3,
                reps = 10..12,
                restSeconds = 60,
                cues = listOf(
                    "Keep your elbows pinned to your sides.",
                    "Straighten your arms fully at the bottom.",
                    "Let the rope rise only to chest height.",
                ),
            ),
        ),
    ),
    SeedDay(
        name = "Pull",
        weekday = DayOfWeek.WEDNESDAY,
        exercises = listOf(
            SeedExercise(
                id = "dead",
                name = "Deadlift",
                kind = EquipmentKind.Barbell,
                muscle = Muscle.Back,
                helpers = listOf(Muscle.Glutes, Muscle.Hamstrings),
                sets = 3,
                reps = 4..6,
                restSeconds = 180,
                cues = listOf(
                    "Bar over mid-foot, shins close.",
                    "Push the floor away with a flat back.",
                    "Stand tall, then lower the bar under control.",
                ),
            ),
            SeedExercise(
                id = "pullup",
                name = "Pull-up",
                kind = EquipmentKind.BodyWeight,
                muscle = Muscle.Lats,
                helpers = listOf(Muscle.Biceps),
                sets = 4,
                reps = 4..6,
                restSeconds = 120,
                cues = listOf(
                    "Start from a dead hang.",
                    "Drive your elbows down to your ribs.",
                    "Chin over the bar, then lower fully.",
                ),
            ),
            SeedExercise(
                id = "curl",
                name = "Dumbbell curl",
                kind = EquipmentKind.Dumbbell,
                muscle = Muscle.Biceps,
                helpers = listOf(Muscle.Forearms),
                sets = 3,
                reps = 10..12,
                restSeconds = 60,
                cues = listOf(
                    "Keep your upper arms still.",
                    "Turn your palms up as you lift.",
                    "Lower for about two seconds.",
                ),
            ),
        ),
    ),
    SeedDay(
        name = "Legs",
        weekday = DayOfWeek.MONDAY,
        exercises = listOf(
            SeedExercise(
                id = "squat",
                name = "Back squat",
                kind = EquipmentKind.Barbell,
                muscle = Muscle.Quads,
                helpers = listOf(Muscle.Glutes, Muscle.LowerBack),
                sets = 4,
                reps = 4..6,
                restSeconds = 180,
                cues = listOf(
                    "Brace before you unrack and before each rep.",
                    "Sit between your hips, knees over toes.",
                    "Drive up with chest and hips together.",
                ),
            ),
            SeedExercise(
                id = "legcurl",
                name = "Leg curl",
                kind = EquipmentKind.Stack,
                muscle = Muscle.Hamstrings,
                helpers = listOf(Muscle.Calves),
                sets = 3,
                reps = 10..12,
                restSeconds = 90,
                cues = listOf(
                    "Line your knees up with the pivot.",
                    "Curl all the way without lifting your hips.",
                    "Return slowly to a full stretch.",
                ),
            ),
        ),
    ),
)

private val PLATE_PAIRS = listOf(25.0 to 2, 20.0 to 2, 15.0 to 1, 10.0 to 1, 5.0 to 1, 2.5 to 1, 1.25 to 1)

private val DUMBBELL_KILOGRAMS = 2..50 step 2

/** One row of the starter content. Columns left out, such as `deleted_at`, stay null. */
internal class StarterRow(private val table: String, private val values: Array<out Pair<String, Any>>) {
    val sql: String
        get() = "INSERT INTO $table (${values.joinToString { it.first }}) VALUES (${values.joinToString { "?" }})"

    fun bind(statement: SQLiteStatement) {
        values.forEachIndexed { index, (column, value) ->
            when (value) {
                is String -> statement.bindText(index + 1, value)
                is Int -> statement.bindLong(index + 1, value.toLong())
                is Long -> statement.bindLong(index + 1, value)
                else -> error("Unsupported value for $table.$column")
            }
        }
    }
}

/**
 * The exercise list, a starter plan and a common gym, parents before children. No workouts or body
 * weights: those only ever come from the lifter.
 */
internal fun starterRows(now: Long): List<StarterRow> = buildList {
    addPlan(now)
    addGym(now)
}

internal class SeedCallback(private val clock: Clock) : RoomDatabase.Callback() {
    override suspend fun onCreate(connection: SQLiteConnection) {
        starterRows(clock.millis()).forEach { row ->
            connection.prepare(row.sql).use { statement ->
                row.bind(statement)
                statement.step()
            }
        }
    }
}

private fun MutableList<StarterRow>.addPlan(now: Long) {
    STARTER_PLAN.forEachIndexed { dayPosition, day ->
        val dayId = UUID.randomUUID().toString()
        insert(
            "plan_day",
            "id" to dayId,
            "name" to day.name,
            "weekday" to day.weekday.value,
            "position" to dayPosition,
            "updated_at" to now,
        )
        day.exercises.forEachIndexed { position, exercise ->
            addExercise(exercise, now)
            insert(
                "plan_exercise",
                "id" to UUID.randomUUID().toString(),
                "day_id" to dayId,
                "exercise_id" to exercise.id,
                "position" to position,
                "sets" to exercise.sets,
                "rep_min" to exercise.reps.first,
                "rep_max" to exercise.reps.last,
                "target_reps_left" to TARGET_REPS_LEFT.first,
                "target_reps_left_max" to TARGET_REPS_LEFT.last,
                "rest_seconds" to exercise.restSeconds,
                "updated_at" to now,
            )
        }
    }
}

private fun MutableList<StarterRow>.addExercise(exercise: SeedExercise, now: Long) {
    insert(
        "exercise",
        "id" to exercise.id,
        "name" to exercise.name,
        "kind" to exercise.kind.name,
        "rest_seconds" to exercise.restSeconds,
        "cues" to exercise.cues.joinToString("\n"),
        "custom" to 0,
        "updated_at" to now,
    )
    val muscles = listOf(exercise.muscle to ExerciseMuscleRow.MAIN) +
        exercise.helpers.map { it to ExerciseMuscleRow.HELPER }
    muscles.forEach { (muscle, role) ->
        insert(
            "exercise_muscle",
            "exercise_id" to exercise.id,
            "muscle" to muscle.name,
            "role" to role,
            "updated_at" to now,
        )
    }
}

private fun MutableList<StarterRow>.addGym(now: Long) {
    val gymId = UUID.randomUUID().toString()
    insert(
        "gym",
        "id" to gymId,
        "name" to "My gym",
        "active" to 1,
        "bar_grams" to Weight.kg(20.0).grams,
        "stack_step_grams" to Weight.kg(5.0).grams,
        "stack_max_grams" to Weight.kg(100.0).grams,
        "stack_add_on_grams" to Weight.kg(2.5).grams,
        "updated_at" to now,
    )
    PLATE_PAIRS.forEach { (kilograms, pairs) ->
        insert(
            "gym_plate",
            "gym_id" to gymId,
            "grams" to Weight.kg(kilograms).grams,
            "pairs" to pairs,
            "updated_at" to now,
        )
    }
    DUMBBELL_KILOGRAMS.forEach { kilograms ->
        insert(
            "gym_dumbbell",
            "gym_id" to gymId,
            "grams" to Weight.kg(kilograms.toDouble()).grams,
            "updated_at" to now,
        )
    }
}

private fun MutableList<StarterRow>.insert(table: String, vararg values: Pair<String, Any>) {
    add(StarterRow(table, values))
}
