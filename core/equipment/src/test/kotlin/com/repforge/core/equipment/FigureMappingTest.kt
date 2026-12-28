package com.repforge.core.equipment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FigureMappingTest {
    private val allBuiltInIds = listOf(
        // 10 starter lifts
        "bench", "ohp", "incline", "raise", "push", "dead", "pullup", "curl", "squat", "legcurl",
        // 62 catalogue lifts
        "front-squat", "rdl", "sumo-dead", "hip-thrust", "bb-row", "pendlay-row", "close-bench", "incline-bench",
        "push-press", "bb-curl", "reverse-curl", "skull-crusher", "good-morning", "bb-shrug", "bb-lunge", "tbar-row",
        "db-bench", "db-press", "arnold-press", "db-row", "chest-row", "goblet-squat", "db-lunge", "split-squat",
        "step-up", "db-rdl", "db-fly", "db-pullover", "db-raise", "front-raise", "rear-fly", "hammer-curl",
        "incline-curl", "concentration-curl", "db-extension", "wrist-curl", "db-shrug", "pulldown", "straight-pulldown",
        "cable-row", "face-pull", "cable-fly", "chest-press", "pec-deck", "machine-press", "leg-press", "leg-extension",
        "seated-leg-curl", "calf-raise", "hip-abduction", "pull-through", "glute-kickback", "cable-curl",
        "preacher-curl", "cable-extension", "chin-up", "dip", "push-up", "inverted-row", "back-extension",
        "glute-bridge", "nordic-curl",
    )

    @Test
    fun `every built-in lift maps to a figure`() {
        assertEquals(72, allBuiltInIds.toSet().size)
        val unmapped = allBuiltInIds.filter { figureFor(it) == null }
        assertEquals("Unmapped lift IDs: $unmapped", emptyList<String>(), unmapped)
    }

    @Test
    fun `squat includes a start pose for two-pose animation`() {
        val squat = figureFor("squat")
        assertNotNull(squat)
        assertNotNull(squat?.startPose)
    }

    @Test
    fun `custom exercise IDs fall back to null`() {
        assertNull(figureFor("custom-00000000-0000-0000-0000-000000000000"))
    }
}
