package com.repforge.core.model

/** What the weight hangs on. It decides the drawing, the weight steps and the sound. */
enum class EquipmentKind { Barbell, Dumbbell, Stack, BodyWeight }

/** How an entered weight relates to total load moved. */
enum class LoadType { PerSide, Pair, Single, Stack, Added, Assisted, Band, None }

/** What a set records. */
enum class MeasureKind { Reps, Time, Distance }

/** Shared movement family used for tiered exercise illustrations. */
enum class MovementPattern {
    Squat,
    Hinge,
    HorizontalPush,
    VerticalPush,
    HorizontalPull,
    VerticalPull,
    Isolation,
    Core,
    Locomotion,
}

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
    val loadType: LoadType = kind.defaultLoadType(),
    val measure: MeasureKind = MeasureKind.Reps,
    val isUnilateral: Boolean = false,
    val pattern: MovementPattern = MovementPattern.Isolation,
) {
    /** One dumbbell for the whole rep, so its weight is neither doubled nor called "each". */
    val isOneDumbbell: Boolean get() = kind == EquipmentKind.Dumbbell && loadType == LoadType.Single
}

private fun EquipmentKind.defaultLoadType(): LoadType = when (this) {
    EquipmentKind.Barbell -> LoadType.PerSide
    EquipmentKind.Dumbbell -> LoadType.Pair
    EquipmentKind.Stack -> LoadType.Stack
    EquipmentKind.BodyWeight -> LoadType.Added
}
