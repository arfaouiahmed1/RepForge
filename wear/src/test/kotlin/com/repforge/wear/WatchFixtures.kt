package com.repforge.wear

import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Gym
import com.repforge.core.model.Muscle
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.watchlink.PhoneLink
import com.repforge.core.watchlink.SetStart
import com.repforge.core.watchlink.WatchPlan
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow

/** A Friday. */
internal val Start: Instant = Instant.parse("2026-01-09T18:42:00Z")

private fun exercise(id: String, name: String, kind: EquipmentKind, muscle: Muscle) =
    Exercise(id, name, kind, muscle, emptySet(), restSeconds = 120, cues = emptyList())

private val Bench = exercise("bench", "Bench press", EquipmentKind.Barbell, Muscle.Chest)
private val PullUp = exercise("pullup", "Pull-up", EquipmentKind.BodyWeight, Muscle.Lats)

internal val Push = PlanDay(
    id = "push",
    name = "Push",
    weekday = DayOfWeek.FRIDAY,
    exercises = listOf(
        PlannedExercise("p1", Bench, sets = 2, reps = 4..6, restSeconds = 120, targetRepsLeft = 1..2),
        PlannedExercise("p2", PullUp, sets = 1, reps = 5..8, restSeconds = 90, targetRepsLeft = 1..2),
    ),
)

internal val Pull = PlanDay(
    id = "pull",
    name = "Pull",
    weekday = DayOfWeek.MONDAY,
    exercises = listOf(PlannedExercise("p3", PullUp, sets = 3, reps = 5..8, restSeconds = 90, targetRepsLeft = 1..2)),
)

internal val Plan = WatchPlan(
    days = listOf(Push, Pull),
    trained = emptyMap(),
    starts = mapOf("bench" to SetStart(Weight.kg(82.5), 6)),
    gym = Gym(
        bar = Weight.kg(20.0),
        plates = listOf(25.0, 20.0, 10.0, 5.0, 2.5, 1.25).map { PlatePair(Weight.kg(it), 2) },
        dumbbells = emptyList(),
        stackStep = Weight.kg(5.0),
        stackMax = Weight.kg(100.0),
        stackAddOn = null,
    ),
    unit = WeightUnit.Kilograms,
)

internal class FakeClock(var now: Instant = Start) : Clock() {
    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}

internal class FakePhone(plan: WatchPlan? = Plan) : PhoneLink {
    override val plan = MutableStateFlow(plan)
    val received = mutableListOf<Workout>()
    var isInReach = true

    override suspend fun send(workout: Workout) {
        if (!isInReach) throw ApiException(Status.RESULT_INTERNAL_ERROR)
        received += workout
    }
}

internal class FakeSignal : RestSignal {
    val events = mutableListOf<String>()

    override fun start(endsAt: Instant, next: String) {
        events += "start $next"
    }

    override fun over(next: String) {
        events += "over"
    }

    override fun cancel() {
        events += "cancel"
    }
}
