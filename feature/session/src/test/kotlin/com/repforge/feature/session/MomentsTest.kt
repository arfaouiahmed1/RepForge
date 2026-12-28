package com.repforge.feature.session

import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MomentsTest {
    private val lifting = SessionUiState.Lifting(
        exerciseName = BENCH.name,
        kind = EquipmentKind.Barbell,
        type = SetType.Working,
        weight = Weight.kg(80.0),
        reps = 5,
        setNumber = 2,
        setsPlanned = 4,
        unit = WeightUnit.Kilograms,
        keepScreenOn = true,
    )

    private val load = SessionUiState.Load(
        lift = lift(BENCH, plannedSets = 4),
        type = SetType.Working,
        weight = Weight.kg(80.0),
        reps = 5,
        perSide = listOf(Weight.kg(20.0), Weight.kg(10.0)),
        lighter = emptyList(),
        heavier = emptyList(),
        lastTime = null,
        reason = null,
        swapOptions = emptyList(),
        nextExercise = null,
        exercises = emptyList(),
        gym = GYM,
        unit = WeightUnit.Kilograms,
        soundOn = true,
        keepScreenOn = true,
        undo = null,
    )

    private fun resting(endsAtSeconds: Long = 90) = SessionUiState.Resting(
        endsAt = START.plusSeconds(endsAtSeconds),
        total = Duration.ofSeconds(90),
        readyAt = null,
        next = UpNext(exerciseName = null, weight = Weight.kg(80.0), reps = 5),
        doneLift = lift(
            BENCH,
            plannedSets = 2,
            sets = listOf(set("s1", 80.0, 5), set("s2", 80.0, 4), set("s3", 80.0, 6)),
        ),
        repsLeft = null,
        unit = WeightUnit.Kilograms,
        keepScreenOn = true,
        showsNotification = false,
        undo = null,
    )

    @Test
    fun `lifting to resting slams the last logged set with max of planned and done`() {
        val result = momentBetween(lifting, resting(), START)

        assertEquals(Moment.SetDone(reps = 6, sets = 3, done = 3), result)
    }

    @Test
    fun `lifting to last set slams the final set as complete`() {
        val lastSet = SessionUiState.LastSet(
            exerciseName = BENCH.name,
            set = PastSet(Weight.kg(80.0), reps = 7),
            repsLeft = null,
            unit = WeightUnit.Kilograms,
        )

        val result = momentBetween(lifting.copy(setNumber = 4, setsPlanned = 3), lastSet, START)

        assertEquals(Moment.SetDone(reps = 7, sets = 4, done = 4), result)
    }

    @Test
    fun `resting to load shows rest over only once the rest clock has reached endsAt`() {
        val state = resting(endsAtSeconds = 90)

        assertNull(momentBetween(state, load, START.plusSeconds(89)))
        assertEquals(Moment.RestOver, momentBetween(state, load, START.plusSeconds(90)))
        assertEquals(Moment.RestOver, momentBetween(state, load, START.plusSeconds(95)))
    }

    @Test
    fun `load to lifting has no overlay moment`() {
        assertNull(momentBetween(load, lifting, START))
    }
}
