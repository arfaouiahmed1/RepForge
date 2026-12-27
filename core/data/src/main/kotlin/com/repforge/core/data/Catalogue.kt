package com.repforge.core.data

import androidx.room3.withWriteTransaction
import com.repforge.core.database.ExerciseMuscleRow
import com.repforge.core.database.ExerciseRow
import com.repforge.core.database.UserDatabase
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.EquipmentKind.Barbell
import com.repforge.core.model.EquipmentKind.BodyWeight
import com.repforge.core.model.EquipmentKind.Dumbbell
import com.repforge.core.model.EquipmentKind.Stack
import com.repforge.core.model.LoadType
import com.repforge.core.model.Muscle
import com.repforge.core.model.Muscle.Back
import com.repforge.core.model.Muscle.Biceps
import com.repforge.core.model.Muscle.Calves
import com.repforge.core.model.Muscle.Chest
import com.repforge.core.model.Muscle.Forearms
import com.repforge.core.model.Muscle.Glutes
import com.repforge.core.model.Muscle.Hamstrings
import com.repforge.core.model.Muscle.Lats
import com.repforge.core.model.Muscle.LowerBack
import com.repforge.core.model.Muscle.Quads
import com.repforge.core.model.Muscle.Shoulders
import com.repforge.core.model.Muscle.SideDelts
import com.repforge.core.model.Muscle.Triceps
import com.repforge.core.model.Muscle.UpperBack
import com.repforge.core.model.Muscle.UpperChest

private const val HEAVY = 150
private const val MEDIUM = 90
private const val LIGHT = 60

/**
 * A lift that ships with the app besides those of the starter plan. The id never changes, so that every
 * device knows the same lift by it. [loadType] is set where the equipment's usual one would count wrong.
 */
internal class CatalogueLift(
    val id: String,
    val name: String,
    val kind: EquipmentKind,
    val muscle: Muscle,
    val helpers: List<Muscle>,
    val restSeconds: Int,
    val cues: List<String>,
    val loadType: LoadType? = null,
)

private fun lift(
    id: String,
    name: String,
    kind: EquipmentKind,
    muscle: Muscle,
    helpers: List<Muscle>,
    restSeconds: Int,
    vararg cues: String,
    loadType: LoadType? = null,
) = CatalogueLift(id, name, kind, muscle, helpers, restSeconds, cues.toList(), loadType)

private val BARBELL_LIFTS = listOf(
    lift(
        "front-squat", "Front squat", Barbell, Quads, listOf(Glutes, UpperBack), HEAVY,
        "Rest the bar on the front of your shoulders, elbows high.",
        "Keep your chest up as you sit down.",
        "Drive up without letting your elbows drop.",
    ),
    lift(
        "rdl", "Romanian deadlift", Barbell, Hamstrings, listOf(Glutes, LowerBack), HEAVY,
        "Start standing, knees soft.",
        "Push your hips back and slide the bar down your thighs.",
        "Stop when your hamstrings are fully stretched, then stand.",
    ),
    lift(
        "sumo-dead", "Sumo deadlift", Barbell, Glutes, listOf(Quads, Back, Hamstrings), HEAVY,
        "Stand wide with your hands inside your knees.",
        "Spread the floor and keep your chest up.",
        "Stand tall, then lower under control.",
    ),
    lift(
        "hip-thrust", "Hip thrust", Barbell, Glutes, listOf(Hamstrings), MEDIUM,
        "Upper back on the bench, bar across your hips.",
        "Tuck your chin and ribs down.",
        "Lock your hips out and hold for a beat.",
    ),
    lift(
        "bb-row", "Barbell row", Barbell, Back, listOf(Lats, Biceps, UpperBack), MEDIUM,
        "Hinge until your torso is close to flat.",
        "Pull the bar to your lower ribs.",
        "Lower it until your arms are straight.",
    ),
    lift(
        "pendlay-row", "Pendlay row", Barbell, UpperBack, listOf(Lats, Biceps), MEDIUM,
        "Start every rep with the bar on the floor.",
        "Keep your back flat and still.",
        "Pull fast to your chest, then set it down.",
    ),
    lift(
        "close-bench", "Close-grip bench press", Barbell, Triceps, listOf(Chest, Shoulders), MEDIUM,
        "Grip at about shoulder width.",
        "Keep your elbows close to your sides.",
        "Touch the lower chest and press straight up.",
    ),
    lift(
        "incline-bench", "Incline bench press", Barbell, UpperChest, listOf(Shoulders, Triceps), HEAVY,
        "Set the bench to about 30 degrees.",
        "Lower to just below your collarbones.",
        "Press up over your shoulders.",
    ),
    lift(
        "push-press", "Push press", Barbell, Shoulders, listOf(Triceps, Quads), HEAVY,
        "Start with the bar on your shoulders.",
        "Dip a little at the knees, torso upright.",
        "Drive with your legs and press to lockout.",
    ),
    lift(
        "bb-curl", "Barbell curl", Barbell, Biceps, listOf(Forearms), LIGHT,
        "Stand with your elbows at your sides.",
        "Curl without swinging your back.",
        "Lower until your arms are straight.",
    ),
    lift(
        "reverse-curl", "Reverse curl", Barbell, Forearms, listOf(Biceps), LIGHT,
        "Hold the bar with your palms facing down.",
        "Keep your wrists straight.",
        "Curl up and lower slowly.",
    ),
    lift(
        "skull-crusher", "Lying triceps extension", Barbell, Triceps, emptyList(), LIGHT,
        "Lie back with your arms straight above you.",
        "Bend only at the elbows, lowering toward your forehead.",
        "Press back up without flaring your elbows.",
    ),
    lift(
        "good-morning", "Good morning", Barbell, LowerBack, listOf(Hamstrings, Glutes), MEDIUM,
        "Bar on your upper back, knees soft.",
        "Push your hips back with a flat back.",
        "Stand by driving your hips forward.",
    ),
    lift(
        "bb-shrug", "Barbell shrug", Barbell, UpperBack, listOf(Forearms), LIGHT,
        "Hold the bar with straight arms.",
        "Lift your shoulders straight up.",
        "Pause at the top, then lower fully.",
    ),
    lift(
        "bb-lunge", "Barbell lunge", Barbell, Quads, listOf(Glutes, Hamstrings), MEDIUM,
        "Step far enough that your front heel stays down.",
        "Lower your back knee toward the floor.",
        "Push through the front foot to stand. Reps are per leg.",
    ),
    lift(
        "tbar-row", "T-bar row", Barbell, Back, listOf(Lats, Biceps), MEDIUM,
        "Straddle the bar and hinge at the hips.",
        "Pull your elbows past your ribs.",
        "Lower to a full stretch without rounding.",
    ),
)

private val DUMBBELL_LIFTS = listOf(
    lift(
        "db-bench", "Dumbbell bench press", Dumbbell, Chest, listOf(Shoulders, Triceps), MEDIUM,
        "Plant your feet and pull your shoulder blades back.",
        "Lower to a comfortable stretch.",
        "Press up and slightly together.",
    ),
    lift(
        "db-press", "Dumbbell shoulder press", Dumbbell, Shoulders, listOf(Triceps, UpperChest), MEDIUM,
        "Sit or stand with the dumbbells at your ears.",
        "Keep your ribs down.",
        "Press overhead without arching.",
    ),
    lift(
        "arnold-press", "Arnold press", Dumbbell, Shoulders, listOf(SideDelts, Triceps), MEDIUM,
        "Start with your palms facing you.",
        "Turn them forward as you press.",
        "Reverse the turn on the way down.",
    ),
    lift(
        "db-row", "One-arm dumbbell row", Dumbbell, Lats, listOf(Back, Biceps), MEDIUM,
        "Brace a hand and knee on the bench.",
        "Pull the dumbbell to your hip.",
        "Let your arm hang fully. Reps are per arm.",
        loadType = LoadType.Single,
    ),
    lift(
        "chest-row", "Chest-supported row", Dumbbell, UpperBack, listOf(Lats, Biceps), MEDIUM,
        "Lie chest down on an incline bench.",
        "Pull your elbows back and squeeze.",
        "Lower until your arms are straight.",
    ),
    lift(
        "goblet-squat", "Goblet squat", Dumbbell, Quads, listOf(Glutes), MEDIUM,
        "Hold one dumbbell against your chest.",
        "Sit down between your knees.",
        "Stand with your chest up.",
        loadType = LoadType.Single,
    ),
    lift(
        "db-lunge", "Dumbbell lunge", Dumbbell, Quads, listOf(Glutes, Hamstrings), MEDIUM,
        "Take a long step with your torso upright.",
        "Lower your back knee toward the floor.",
        "Push through the front heel. Reps are per leg.",
    ),
    lift(
        "split-squat", "Bulgarian split squat", Dumbbell, Quads, listOf(Glutes), MEDIUM,
        "Rest your back foot on a bench.",
        "Drop straight down, front heel planted.",
        "Drive up through the front leg. Reps are per leg.",
    ),
    lift(
        "step-up", "Step-up", Dumbbell, Quads, listOf(Glutes, Calves), MEDIUM,
        "Put your whole foot on the box.",
        "Stand up without pushing off the back foot.",
        "Step down slowly. Reps are per leg.",
    ),
    lift(
        "db-rdl", "Dumbbell Romanian deadlift", Dumbbell, Hamstrings, listOf(Glutes, LowerBack), MEDIUM,
        "Hold the dumbbells in front of your thighs.",
        "Push your hips back, back flat.",
        "Stand when your hamstrings are stretched.",
    ),
    lift(
        "db-fly", "Dumbbell fly", Dumbbell, Chest, listOf(Shoulders), LIGHT,
        "Keep a slight bend in your elbows.",
        "Open wide until you feel your chest stretch.",
        "Bring the weights together above you.",
    ),
    lift(
        "db-pullover", "Dumbbell pullover", Dumbbell, Lats, listOf(Chest, Triceps), LIGHT,
        "Hold one dumbbell above your chest with both hands.",
        "Lower it behind your head with soft elbows.",
        "Pull it back over your chest.",
        loadType = LoadType.Single,
    ),
    lift(
        "db-raise", "Lateral raise", Dumbbell, SideDelts, listOf(UpperBack), LIGHT,
        "Start with the dumbbells at your sides.",
        "Lead with your elbows to shoulder height.",
        "Lower slowly.",
    ),
    lift(
        "front-raise", "Front raise", Dumbbell, Shoulders, listOf(UpperChest), LIGHT,
        "Keep your arms nearly straight.",
        "Raise to shoulder height without leaning back.",
        "Lower slowly.",
    ),
    lift(
        "rear-fly", "Rear delt fly", Dumbbell, UpperBack, listOf(Shoulders), LIGHT,
        "Hinge forward with a flat back.",
        "Open your arms out to the sides.",
        "Stop level with your back and lower slowly.",
    ),
    lift(
        "hammer-curl", "Hammer curl", Dumbbell, Biceps, listOf(Forearms), LIGHT,
        "Hold the dumbbells with your palms facing in.",
        "Keep your elbows still.",
        "Curl up and lower slowly.",
    ),
    lift(
        "incline-curl", "Incline dumbbell curl", Dumbbell, Biceps, listOf(Forearms), LIGHT,
        "Sit back on an incline bench, arms hanging.",
        "Curl without bringing your elbows forward.",
        "Lower to a full stretch.",
    ),
    lift(
        "concentration-curl", "Concentration curl", Dumbbell, Biceps, emptyList(), LIGHT,
        "Sit with your elbow against your inner thigh.",
        "Curl without moving your shoulder.",
        "Lower fully. Reps are per arm.",
        loadType = LoadType.Single,
    ),
    lift(
        "db-extension", "Overhead triceps extension", Dumbbell, Triceps, emptyList(), LIGHT,
        "Hold one dumbbell overhead with both hands.",
        "Lower it behind your head, elbows pointing up.",
        "Straighten your arms.",
        loadType = LoadType.Single,
    ),
    lift(
        "wrist-curl", "Wrist curl", Dumbbell, Forearms, emptyList(), LIGHT,
        "Rest your forearms on your thighs, palms up.",
        "Let the dumbbells roll toward your fingers.",
        "Curl your wrists up as far as they go.",
    ),
    lift(
        "db-shrug", "Dumbbell shrug", Dumbbell, UpperBack, listOf(Forearms), LIGHT,
        "Stand with the dumbbells at your sides.",
        "Lift your shoulders straight up.",
        "Pause, then lower fully.",
    ),
)

private val STACK_LIFTS = listOf(
    lift(
        "pulldown", "Lat pulldown", Stack, Lats, listOf(Biceps, UpperBack), MEDIUM,
        "Lock your thighs under the pads.",
        "Pull the bar to your upper chest.",
        "Let your arms straighten fully.",
    ),
    lift(
        "straight-pulldown", "Straight-arm pulldown", Stack, Lats, listOf(Triceps), LIGHT,
        "Stand back with soft elbows.",
        "Sweep the bar down to your thighs.",
        "Return until you feel your lats stretch.",
    ),
    lift(
        "cable-row", "Seated cable row", Stack, Back, listOf(Lats, Biceps), MEDIUM,
        "Sit tall with soft knees.",
        "Pull the handle to your stomach.",
        "Reach forward without rounding your back.",
    ),
    lift(
        "face-pull", "Face pull", Stack, UpperBack, listOf(Shoulders), LIGHT,
        "Set the rope at face height.",
        "Pull toward your forehead, elbows high.",
        "Turn your hands back at the end.",
    ),
    lift(
        "cable-fly", "Cable fly", Stack, Chest, listOf(Shoulders), LIGHT,
        "Step forward with a slight lean.",
        "Hug your hands together with soft elbows.",
        "Open until your chest stretches.",
    ),
    lift(
        "chest-press", "Machine chest press", Stack, Chest, listOf(Triceps, Shoulders), MEDIUM,
        "Set the handles level with your mid-chest.",
        "Press without lifting your back off the pad.",
        "Return until you feel a stretch.",
    ),
    lift(
        "pec-deck", "Pec deck", Stack, Chest, emptyList(), LIGHT,
        "Set the seat so your arms are at chest height.",
        "Bring the pads together and squeeze.",
        "Open slowly.",
    ),
    lift(
        "machine-press", "Machine shoulder press", Stack, Shoulders, listOf(Triceps), MEDIUM,
        "Set the handles at shoulder height.",
        "Keep your back on the pad.",
        "Press up without locking hard.",
    ),
    lift(
        "leg-press", "Leg press", Stack, Quads, listOf(Glutes, Hamstrings), HEAVY,
        "Feet about shoulder width on the platform.",
        "Lower until your hips are about to curl up.",
        "Press without locking your knees hard.",
    ),
    lift(
        "leg-extension", "Leg extension", Stack, Quads, emptyList(), LIGHT,
        "Line your knees up with the pivot.",
        "Straighten your legs and hold for a beat.",
        "Lower slowly.",
    ),
    lift(
        "seated-leg-curl", "Seated leg curl", Stack, Hamstrings, listOf(Calves), MEDIUM,
        "Set the pad just above your heels.",
        "Curl down and back as far as you can.",
        "Return slowly.",
    ),
    lift(
        "calf-raise", "Machine calf raise", Stack, Calves, emptyList(), LIGHT,
        "Balls of your feet on the step.",
        "Sink your heels for a full stretch.",
        "Rise as high as you can and pause.",
    ),
    lift(
        "hip-abduction", "Hip abduction", Stack, Glutes, emptyList(), LIGHT,
        "Sit with the pads outside your knees.",
        "Push your knees apart.",
        "Come back slowly without letting the stack rest.",
    ),
    lift(
        "pull-through", "Cable pull-through", Stack, Glutes, listOf(Hamstrings, LowerBack), LIGHT,
        "Face away with the rope between your legs.",
        "Push your hips back toward the cable.",
        "Stand by squeezing your glutes.",
    ),
    lift(
        "glute-kickback", "Cable glute kickback", Stack, Glutes, listOf(Hamstrings), LIGHT,
        "Attach the cuff to one ankle and hold the frame.",
        "Drive your leg back without arching.",
        "Return slowly. Reps are per leg.",
    ),
    lift(
        "cable-curl", "Cable curl", Stack, Biceps, listOf(Forearms), LIGHT,
        "Keep your elbows at your sides.",
        "Curl the bar to your chest.",
        "Lower until your arms are straight.",
    ),
    lift(
        "preacher-curl", "Machine preacher curl", Stack, Biceps, emptyList(), LIGHT,
        "Rest your upper arms flat on the pad.",
        "Curl without lifting your elbows.",
        "Lower to nearly straight.",
    ),
    lift(
        "cable-extension", "Cable overhead extension", Stack, Triceps, emptyList(), LIGHT,
        "Face away with the rope behind your head.",
        "Keep your elbows pointing forward.",
        "Straighten your arms fully.",
    ),
)

private val BODY_WEIGHT_LIFTS = listOf(
    lift(
        "chin-up", "Chin-up", BodyWeight, Lats, listOf(Biceps), HEAVY,
        "Hang with your palms facing you.",
        "Pull until your chin clears the bar.",
        "Lower to a full hang.",
    ),
    lift(
        "dip", "Dip", BodyWeight, Triceps, listOf(Chest, Shoulders), MEDIUM,
        "Start locked out with your shoulders down.",
        "Lower until your upper arms are about level.",
        "Press back to lockout.",
    ),
    lift(
        "push-up", "Push-up", BodyWeight, Chest, listOf(Triceps, Shoulders), LIGHT,
        "Hands a little wider than your shoulders.",
        "Keep a straight line from head to heels.",
        "Lower your chest, then press up.",
        loadType = LoadType.Single,
    ),
    lift(
        "inverted-row", "Inverted row", BodyWeight, UpperBack, listOf(Lats, Biceps), LIGHT,
        "Hang under a bar set at waist height.",
        "Pull your chest to it, body straight.",
        "Lower until your arms are straight.",
        loadType = LoadType.Single,
    ),
    lift(
        "back-extension", "Back extension", BodyWeight, LowerBack, listOf(Glutes, Hamstrings), LIGHT,
        "Set the pad just below your hips.",
        "Lower with a flat back.",
        "Rise until you are in line, not past it.",
        loadType = LoadType.Single,
    ),
    lift(
        "glute-bridge", "Glute bridge", BodyWeight, Glutes, listOf(Hamstrings), LIGHT,
        "Lie on your back, feet close to your hips.",
        "Lift until knees, hips and shoulders line up.",
        "Squeeze, then lower.",
        loadType = LoadType.Single,
    ),
    lift(
        "nordic-curl", "Nordic curl", BodyWeight, Hamstrings, emptyList(), MEDIUM,
        "Anchor your ankles and kneel tall.",
        "Lower forward as slowly as you can.",
        "Catch yourself and pull back up.",
        loadType = LoadType.Single,
    ),
)

internal val CATALOGUE: List<CatalogueLift> = BARBELL_LIFTS + DUMBBELL_LIFTS + STACK_LIFTS + BODY_WEIGHT_LIFTS

internal val CATALOGUE_LOAD_TYPES: Map<String, LoadType> =
    CATALOGUE.mapNotNull { lift -> lift.loadType?.let { lift.id to it } }.toMap()

/** Adds the lifts this database lacks, as after an update or a restored backup. Rows already there stay. */
internal suspend fun UserDatabase.addCatalogue(now: Long) {
    withWriteTransaction {
        val exercises = CATALOGUE.map {
            ExerciseRow(it.id, it.name, it.kind.name, it.restSeconds, it.cues.joinToString("\n"), false, now, null)
        }
        val muscles = CATALOGUE.flatMap { lift ->
            listOf(ExerciseMuscleRow(lift.id, lift.muscle.name, ExerciseMuscleRow.MAIN, now, null)) +
                lift.helpers.map { ExerciseMuscleRow(lift.id, it.name, ExerciseMuscleRow.HELPER, now, null) }
        }
        exerciseDao().insertMissing(exercises)
        exerciseDao().insertMissingMuscles(muscles)
    }
}
