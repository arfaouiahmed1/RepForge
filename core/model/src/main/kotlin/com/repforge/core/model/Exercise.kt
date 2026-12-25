package com.repforge.core.model

/** What the weight hangs on. It decides the drawing, the weight steps and the sound. */
enum class EquipmentKind { Barbell, Dumbbell, Stack, BodyWeight }

enum class Muscle {
    Chest,
    UpperChest,
    Shoulders,
    SideDelts,
    Triceps,
    Biceps,
    Forearms,
    Back,
    UpperBack,
    Lats,
    LowerBack,
    Glutes,
    Quads,
    Hamstrings,
    Calves,
}

data class Exercise(
    val id: String,
    val name: String,
    val kind: EquipmentKind,
    val muscle: Muscle,
    val helpers: Set<Muscle>,
    val restSeconds: Int,
    val cues: List<String>,
    /** Made by the lifter, so it can be edited and deleted. */
    val isOwn: Boolean = false,
)
