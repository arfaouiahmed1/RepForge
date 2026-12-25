package com.repforge.core.training

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.SetType
import com.repforge.core.model.WorkoutLift
import org.junit.Assert.assertEquals
import org.junit.Test

class NextWeightTest {
    private fun suggest(vararg sessions: WorkoutLift, kind: EquipmentKind = EquipmentKind.Barbell) =
        suggestNext(sessions.toList(), 5..8, targetRepsLeft = 2, plannedSets = 3, kind = kind, gym = gym())

    private fun session(weight: Double, vararg reps: Int) = lift(*reps.map { set(weight, it) }.toTypedArray())

    @Test
    fun suggestsNoWeightWithoutHistory() {
        val expected = Suggestion(null, 5, SuggestionReason.NoHistory)

        assertEquals(expected, suggest())
        assertEquals(expected, suggest(lift(set(60.0, 8, type = SetType.WarmUp))))
    }

    @Test
    fun goesUpAfterEverySetReachedTheTop() {
        val last =
            lift(
                set(60.0, 3, type = SetType.WarmUp),
                set(100.0, 8, repsLeft = 2),
                set(100.0, 8),
                set(100.0, 8, repsLeft = 3),
            )

        assertEquals(Suggestion(kg(102.5), 5, SuggestionReason.ReachedTop), suggest(last))
    }

    @Test
    fun staysWhenTheTopSetsWereTooHard() {
        val last = lift(set(100.0, 8, 2), set(100.0, 8, 2), set(100.0, 8, 1))

        assertEquals(Suggestion(kg(100.0), 8, SuggestionReason.InsideRange), suggest(last))
    }

    @Test
    fun staysWhenSetsAreMissingFromThePlan() {
        assertEquals(Suggestion(kg(100.0), 8, SuggestionReason.InsideRange), suggest(session(100.0, 8, 8)))
    }

    @Test
    fun asksForOneMoreRepThanTheWeakestSet() {
        assertEquals(Suggestion(kg(100.0), 7, SuggestionReason.InsideRange), suggest(session(100.0, 7, 6, 6)))
    }

    @Test
    fun repeatsTheWeightAfterOneMiss() {
        val result = suggest(session(100.0, 5, 4, 4), session(97.5, 8, 8, 8))

        assertEquals(Suggestion(kg(100.0), 5, SuggestionReason.MissedOnce), result)
    }

    @Test
    fun dropsAboutTenPercentAfterTwoMisses() {
        val result = suggest(session(100.0, 5, 4, 4), session(100.0, 4, 4, 3))

        assertEquals(Suggestion(kg(90.0), 5, SuggestionReason.MissedTwice), result)
    }

    @Test
    fun holdsAtTheTopOfTheRack() {
        val result = suggest(session(14.0, 8, 8, 8), kind = EquipmentKind.Dumbbell)

        assertEquals(Suggestion(kg(14.0), 8, SuggestionReason.AtEquipmentLimit), result)
    }

    @Test
    fun holdsAtTheLightestDumbbell() {
        val missed = session(10.0, 4, 4, 4)

        val result = suggest(missed, missed, kind = EquipmentKind.Dumbbell)

        assertEquals(Suggestion(kg(10.0), 5, SuggestionReason.AtEquipmentLimit), result)
    }
}
