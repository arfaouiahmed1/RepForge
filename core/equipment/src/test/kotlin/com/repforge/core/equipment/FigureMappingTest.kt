package com.repforge.core.equipment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FigureMappingTest {
    private val expectedFigures: Map<String, FigureArt> = mapOf(
        "squat" to FigureArt(R.drawable.figure_back_squat, startPose = R.drawable.figure_back_squat_start),
        "bb-lunge" to FigureArt(R.drawable.figure_lunge),
        "db-lunge" to FigureArt(R.drawable.figure_lunge),
        "split-squat" to FigureArt(R.drawable.figure_lunge),
        "step-up" to FigureArt(R.drawable.figure_lunge),
        "dead" to FigureArt(R.drawable.figure_deadlift),
        "rdl" to FigureArt(R.drawable.figure_deadlift),
        "sumo-dead" to FigureArt(R.drawable.figure_deadlift),
        "db-rdl" to FigureArt(R.drawable.figure_deadlift),
        "good-morning" to FigureArt(R.drawable.figure_deadlift),
        "hip-thrust" to FigureArt(R.drawable.figure_hip_thrust),
        "glute-bridge" to FigureArt(R.drawable.figure_hip_thrust),
        "bench" to FigureArt(R.drawable.figure_bench_press),
        "close-bench" to FigureArt(R.drawable.figure_bench_press),
        "db-bench" to FigureArt(R.drawable.figure_bench_press),
        "chest-press" to FigureArt(R.drawable.figure_bench_press),
        "incline" to FigureArt(R.drawable.figure_incline_press),
        "incline-bench" to FigureArt(R.drawable.figure_incline_press),
        "dip" to FigureArt(R.drawable.figure_dip),
        "ohp" to FigureArt(R.drawable.figure_overhead_press),
        "push-press" to FigureArt(R.drawable.figure_overhead_press),
        "db-press" to FigureArt(R.drawable.figure_overhead_press),
        "arnold-press" to FigureArt(R.drawable.figure_overhead_press),
        "machine-press" to FigureArt(R.drawable.figure_overhead_press),
        "raise" to FigureArt(R.drawable.figure_lateral_raise),
        "db-raise" to FigureArt(R.drawable.figure_lateral_raise),
        "front-raise" to FigureArt(R.drawable.figure_lateral_raise),
        "rear-fly" to FigureArt(R.drawable.figure_lateral_raise),
        "push" to FigureArt(R.drawable.figure_triceps_pushdown),
        "db-extension" to FigureArt(R.drawable.figure_triceps_pushdown),
        "cable-extension" to FigureArt(R.drawable.figure_triceps_pushdown),
        "skull-crusher" to FigureArt(R.drawable.figure_triceps_pushdown),
        "pullup" to FigureArt(R.drawable.figure_pull_up),
        "chin-up" to FigureArt(R.drawable.figure_pull_up),
        "pulldown" to FigureArt(R.drawable.figure_pull_up),
        "straight-pulldown" to FigureArt(R.drawable.figure_pull_up),
        "bb-row" to FigureArt(R.drawable.figure_barbell_row),
        "pendlay-row" to FigureArt(R.drawable.figure_barbell_row),
        "tbar-row" to FigureArt(R.drawable.figure_barbell_row),
        "db-row" to FigureArt(R.drawable.figure_barbell_row),
        "chest-row" to FigureArt(R.drawable.figure_barbell_row),
        "inverted-row" to FigureArt(R.drawable.figure_barbell_row),
        "cable-row" to FigureArt(R.drawable.figure_cable_row),
        "face-pull" to FigureArt(R.drawable.figure_cable_row),
        "curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "bb-curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "reverse-curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "hammer-curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "incline-curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "concentration-curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "cable-curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "preacher-curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "wrist-curl" to FigureArt(R.drawable.figure_dumbbell_curl),
        "legcurl" to FigureArt(R.drawable.figure_leg_curl),
        "seated-leg-curl" to FigureArt(R.drawable.figure_leg_curl),
        "nordic-curl" to FigureArt(R.drawable.figure_leg_curl),
    )

    /** Built-in lifts without a matching movement figure fall back to their equipment drawing. */
    private val equipmentFallbackIds = setOf(
        "front-squat",
        "goblet-squat",
        "pull-through",
        "bb-shrug",
        "db-shrug",
        "back-extension",
        "db-fly",
        "cable-fly",
        "pec-deck",
        "db-pullover",
        "push-up",
        "leg-extension",
        "leg-press",
        "calf-raise",
        "hip-abduction",
        "glute-kickback",
    )

    @Test
    fun `every built-in lift either maps to its exact movement figure or falls back to equipment`() {
        assertEquals(72, expectedFigures.size + equipmentFallbackIds.size)
        assertEquals(emptySet<String>(), expectedFigures.keys.intersect(equipmentFallbackIds))
        expectedFigures.forEach { (id, expected) ->
            assertEquals("Wrong figure for $id", expected, figureFor(id))
        }
        equipmentFallbackIds.forEach { id ->
            assertNull("Expected equipment fallback for $id", figureFor(id))
        }
    }

    @Test
    fun `custom exercise IDs fall back to null`() {
        assertNull(figureFor("custom-00000000-0000-0000-0000-000000000000"))
    }
}
