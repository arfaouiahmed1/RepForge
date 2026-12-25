package com.repforge.core.model

enum class ThemeChoice { System, Light, Dark }

enum class Goal { Strength, Muscle, Fitness }

data class Settings(
    val onboarded: Boolean = false,
    val goal: Goal = Goal.Strength,
    val daysPerWeek: Int = 3,
    val unit: WeightUnit = WeightUnit.Kilograms,
    val theme: ThemeChoice = ThemeChoice.System,
    val look: Look = Look(),
    val metalSounds: Boolean = true,
    val vibration: Boolean = true,
    val suggestWeights: Boolean = true,
    val keepScreenOn: Boolean = true,
    /** The rest countdown as a notification, and an alert when it ends outside the app. */
    val restNotification: Boolean = true,
    val healthConnect: Boolean = false,
)
