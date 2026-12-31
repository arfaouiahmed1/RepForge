package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Goal
import com.repforge.core.model.Gym
import com.repforge.core.model.PlanDay
import com.repforge.core.model.Weight
import com.repforge.core.model.toPlanned
import java.time.DayOfWeek
import java.util.UUID

/** Body-weight lifts that need a pull-up bar, dip bars or a foot anchor. A gym with cables has those. */
private val NEEDS_A_STATION = setOf("pullup", "chin-up", "dip", "nordic-curl", "back-extension")

/** Hangs under a bar in a rack. */
private const val INVERTED_ROW = "inverted-row"

/** Equipment kinds the lifter can actually load in [gym]. Body-weight movements are always available. */
fun availableEquipment(gym: Gym): Set<EquipmentKind> = buildSet {
    add(EquipmentKind.BodyWeight)
    if (gym.bar > Weight.Zero && gym.plates.any { it.pairs > 0 }) add(EquipmentKind.Barbell)
    if (gym.dumbbells.isNotEmpty()) add(EquipmentKind.Dumbbell)
    if (gym.stackStep > Weight.Zero && gym.stackMax >= gym.stackStep) add(EquipmentKind.Stack)
}

/**
 * Builds a balanced, deterministic starter plan matched to [goal], [daysPerWeek] and the equipment
 * actually owned in [gym]. A movement that equipment has no lift for is left out.
 */
fun buildStarterPlan(
    goal: Goal,
    daysPerWeek: Int,
    gym: Gym,
    exercises: List<Exercise>,
): List<PlanDay> {
    val allowed = availableEquipment(gym)
    val byId = exercises
        .filter { it.kind in allowed }
        .filter { EquipmentKind.Stack in allowed || it.id !in NEEDS_A_STATION }
        .filter { EquipmentKind.Barbell in allowed || it.id != INVERTED_ROW }
        .associateBy { it.id }
    val templates = dayTemplates(daysPerWeek.coerceIn(1, DayOfWeek.entries.size))
    return templates.mapIndexed { dayIndex, template ->
        val used = mutableSetOf<String>()
        val lifts = template.slots.mapNotNull { slot ->
            val picked = slot.candidates.firstNotNullOfOrNull { id -> byId[id]?.takeIf { it.id !in used } }
            picked?.also { used += it.id }
        }.mapIndexed { liftIndex, exercise ->
            exercise.toPlanned(
                id = starterId("lift:$dayIndex:${template.name}:$liftIndex:${exercise.id}"),
                goal = goal,
            )
        }
        PlanDay(
            id = starterId("day:$dayIndex:${template.name}:${template.weekday.value}"),
            name = template.name,
            weekday = template.weekday,
            exercises = lifts,
        )
    }.filter { it.exercises.isNotEmpty() }
}

private enum class MovementSlot(val candidates: List<String>) {
    HorizontalPush(listOf("bench", "db-bench", "chest-press", "push-up", "incline")),
    InclinePush(listOf("incline", "incline-bench", "db-fly", "cable-fly", "push-up")),
    VerticalPush(listOf("ohp", "db-press", "machine-press", "arnold-press", "push-up")),
    VerticalPull(listOf("pullup", "pulldown", "chin-up", "db-row", "inverted-row")),
    HorizontalPull(listOf("bb-row", "cable-row", "db-row", "chest-row", "inverted-row")),
    Squat(listOf("squat", "goblet-squat", "leg-press", "db-lunge", "split-squat")),
    Hinge(listOf("dead", "rdl", "db-rdl", "hip-thrust", "glute-bridge", "back-extension")),
    Hamstring(listOf("legcurl", "seated-leg-curl", "db-rdl", "rdl", "glute-bridge", "nordic-curl")),
    SingleLeg(listOf("db-lunge", "split-squat", "bb-lunge", "leg-extension", "step-up")),
    SideDelts(listOf("raise", "db-raise", "front-raise", "face-pull")),
    Triceps(listOf("push", "db-extension", "skull-crusher", "dip", "close-bench")),
    Biceps(listOf("curl", "bb-curl", "hammer-curl", "cable-curl", "chin-up")),
    CalvesOrGlutes(listOf("calf-raise", "hip-thrust", "glute-bridge", "step-up")),
}

private data class DayTemplate(val name: String, val weekday: DayOfWeek, val slots: List<MovementSlot>)

private fun dayTemplates(days: Int): List<DayTemplate> = when (days) {
    1 -> listOf(
        DayTemplate(
            "Full body",
            DayOfWeek.MONDAY,
            listOf(
                MovementSlot.Squat,
                MovementSlot.HorizontalPush,
                MovementSlot.HorizontalPull,
                MovementSlot.Hinge,
                MovementSlot.VerticalPush,
            ),
        ),
    )

    2 -> listOf(
        DayTemplate(
            "Full body A",
            DayOfWeek.MONDAY,
            listOf(
                MovementSlot.Squat,
                MovementSlot.HorizontalPush,
                MovementSlot.HorizontalPull,
                MovementSlot.SideDelts,
                MovementSlot.Biceps,
            ),
        ),
        DayTemplate(
            "Full body B",
            DayOfWeek.THURSDAY,
            listOf(
                MovementSlot.Hinge,
                MovementSlot.VerticalPush,
                MovementSlot.VerticalPull,
                MovementSlot.SingleLeg,
                MovementSlot.Triceps,
            ),
        ),
    )

    3 -> listOf(
        DayTemplate(
            "Push",
            DayOfWeek.MONDAY,
            listOf(
                MovementSlot.HorizontalPush,
                MovementSlot.VerticalPush,
                MovementSlot.InclinePush,
                MovementSlot.SideDelts,
                MovementSlot.Triceps,
            ),
        ),
        DayTemplate(
            "Pull",
            DayOfWeek.WEDNESDAY,
            listOf(
                MovementSlot.Hinge,
                MovementSlot.VerticalPull,
                MovementSlot.HorizontalPull,
                MovementSlot.Biceps,
            ),
        ),
        DayTemplate(
            "Legs",
            DayOfWeek.FRIDAY,
            listOf(
                MovementSlot.Squat,
                MovementSlot.Hamstring,
                MovementSlot.SingleLeg,
                MovementSlot.CalvesOrGlutes,
            ),
        ),
    )

    4 -> listOf(
        DayTemplate(
            "Upper A",
            DayOfWeek.MONDAY,
            listOf(
                MovementSlot.HorizontalPush,
                MovementSlot.HorizontalPull,
                MovementSlot.VerticalPush,
                MovementSlot.Biceps,
            ),
        ),
        DayTemplate(
            "Lower A",
            DayOfWeek.TUESDAY,
            listOf(
                MovementSlot.Squat,
                MovementSlot.Hinge,
                MovementSlot.SingleLeg,
                MovementSlot.CalvesOrGlutes,
            ),
        ),
        DayTemplate(
            "Upper B",
            DayOfWeek.THURSDAY,
            listOf(
                MovementSlot.InclinePush,
                MovementSlot.VerticalPull,
                MovementSlot.SideDelts,
                MovementSlot.Triceps,
            ),
        ),
        DayTemplate(
            "Lower B",
            DayOfWeek.FRIDAY,
            listOf(
                MovementSlot.Hinge,
                MovementSlot.Squat,
                MovementSlot.Hamstring,
                MovementSlot.SingleLeg,
            ),
        ),
    )

    5 -> listOf(
        DayTemplate(
            "Upper A",
            DayOfWeek.MONDAY,
            listOf(
                MovementSlot.HorizontalPush,
                MovementSlot.HorizontalPull,
                MovementSlot.VerticalPush,
                MovementSlot.Biceps,
            ),
        ),
        DayTemplate(
            "Lower A",
            DayOfWeek.TUESDAY,
            listOf(
                MovementSlot.Squat,
                MovementSlot.Hinge,
                MovementSlot.SingleLeg,
                MovementSlot.CalvesOrGlutes,
            ),
        ),
        DayTemplate(
            "Push",
            DayOfWeek.THURSDAY,
            listOf(
                MovementSlot.InclinePush,
                MovementSlot.VerticalPush,
                MovementSlot.SideDelts,
                MovementSlot.Triceps,
            ),
        ),
        DayTemplate(
            "Pull",
            DayOfWeek.FRIDAY,
            listOf(
                MovementSlot.VerticalPull,
                MovementSlot.HorizontalPull,
                MovementSlot.Biceps,
            ),
        ),
        DayTemplate(
            "Legs",
            DayOfWeek.SATURDAY,
            listOf(
                MovementSlot.Squat,
                MovementSlot.Hamstring,
                MovementSlot.SingleLeg,
                MovementSlot.CalvesOrGlutes,
            ),
        ),
    )

    6 -> listOf(
        DayTemplate(
            "Push A",
            DayOfWeek.MONDAY,
            listOf(MovementSlot.HorizontalPush, MovementSlot.VerticalPush, MovementSlot.Triceps),
        ),
        DayTemplate(
            "Pull A",
            DayOfWeek.TUESDAY,
            listOf(MovementSlot.Hinge, MovementSlot.VerticalPull, MovementSlot.Biceps),
        ),
        DayTemplate(
            "Legs A",
            DayOfWeek.WEDNESDAY,
            listOf(MovementSlot.Squat, MovementSlot.Hamstring, MovementSlot.CalvesOrGlutes),
        ),
        DayTemplate(
            "Push B",
            DayOfWeek.THURSDAY,
            listOf(MovementSlot.InclinePush, MovementSlot.SideDelts, MovementSlot.Triceps),
        ),
        DayTemplate(
            "Pull B",
            DayOfWeek.FRIDAY,
            listOf(MovementSlot.HorizontalPull, MovementSlot.VerticalPull, MovementSlot.Biceps),
        ),
        DayTemplate(
            "Legs B",
            DayOfWeek.SATURDAY,
            listOf(MovementSlot.SingleLeg, MovementSlot.Hinge, MovementSlot.CalvesOrGlutes),
        ),
    )

    else -> dayTemplates(6) + DayTemplate(
        "Full body",
        DayOfWeek.SUNDAY,
        listOf(MovementSlot.Squat, MovementSlot.HorizontalPush, MovementSlot.HorizontalPull),
    )
}

private fun starterId(seed: String): String = UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()
