package com.repforge.feature.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.ExerciseRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.PlanRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.data.WorkoutRepository
import com.repforge.core.designsystem.component.parseAmount
import com.repforge.core.model.Exercise
import com.repforge.core.model.Goal
import com.repforge.core.model.Gym
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.training.buildStarterPlan
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Steps of the first-run setup wizard. Re-opening Your gym from Settings skips straight to equipment. */
enum class SetupStep { Goal, Gym, Plan }

/** An unsaved copy of the gym and first-run setup. [bodyWeight] is what is typed, in [unit]. */
data class GymUiState(
    val gym: Gym,
    val unit: WeightUnit,
    val bodyWeight: String,
    val isSaving: Boolean = false,
    val goal: Goal = Goal.Strength,
    val daysPerWeek: Int = DEFAULT_DAYS_PER_WEEK,
    val isFirstRun: Boolean = false,
    val step: SetupStep = SetupStep.Goal,
    val profile: GymProfile = GymPreset.inferProfile(gym),
    val starterPlan: List<PlanDay> = emptyList(),
    /** Workouts are already logged, for example after an import, so the current plan stays. */
    val keepsPlan: Boolean = false,
) {
    /** Null when the field is empty or is not a believable weight. */
    val parsedBodyWeight: Weight?
        get() = parseAmount(bodyWeight)
            ?.takeIf { it > 0 && it < MAX_BODY_WEIGHT }
            ?.let { Weight.of(it, unit) }

    val isBodyWeightWrong: Boolean get() = bodyWeight.isNotBlank() && parsedBodyWeight == null

    private companion object {
        const val MAX_BODY_WEIGHT = 1000.0
        const val DEFAULT_DAYS_PER_WEEK = 3
    }
}

class WelcomeViewModel(private val settings: SettingsRepository) : ViewModel() {
    /** Marks onboarding complete with the seeded standard gym and starter plan. */
    fun quickStart(onStarted: () -> Unit) {
        viewModelScope.launch {
            settings.update { it.copy(onboarded = true) }
            onStarted()
        }
    }

    companion object {
        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer { WelcomeViewModel(repositories.settings) }
        }
    }
}

class GymViewModel(
    private val gyms: GymRepository,
    private val settings: SettingsRepository,
    private val bodyWeights: BodyWeightRepository,
    private val plan: PlanRepository,
    private val exercises: ExerciseRepository,
    private val workouts: WorkoutRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow<GymUiState?>(null)
    private var catalog: List<Exercise> = emptyList()

    /** Null while loading. */
    val state: StateFlow<GymUiState?> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val current = settings.settings.first()
            val loadedGym = gyms.gym.first()
            catalog = exercises.exercises.first()
            val initial = GymUiState(
                gym = loadedGym,
                unit = current.unit,
                bodyWeight = "",
                goal = current.goal,
                daysPerWeek = current.daysPerWeek,
                isFirstRun = !current.onboarded,
                step = SetupStep.Goal,
                profile = GymPreset.inferProfile(loadedGym),
                keepsPlan = workouts.active.first() != null || workouts.history.first().isNotEmpty(),
            )
            mutableState.value = initial.withStarterPlan()
        }
    }

    /** Plates come in kilograms or pounds, so a new unit starts from that unit's usual gym for the chosen profile. */
    fun setUnit(unit: WeightUnit) = edit {
        if (unit == it.unit) {
            it
        } else {
            it.copy(gym = GymPreset.of(unit).gym(it.profile), unit = unit, bodyWeight = "").withStarterPlan()
        }
    }

    /** Starts from the usual equipment of [profile]; the one already chosen keeps its fine-tuning. */
    fun setProfile(profile: GymProfile) = edit {
        if (profile == it.profile) {
            it
        } else {
            it.copy(gym = GymPreset.of(it.unit).gym(profile), profile = profile).withStarterPlan()
        }
    }

    fun setBar(bar: Weight) = edit {
        val next = it.gym.copy(bar = bar)
        it.copy(gym = next, profile = GymPreset.inferProfile(next)).withStarterPlan()
    }

    fun setPairs(plate: Weight, pairs: Int) = edit { state ->
        val others = state.gym.plates.filter { it.weight != plate }
        val changed = if (pairs > 0) others + PlatePair(plate, pairs.coerceAtMost(MAX_PAIRS)) else others
        val bar = if (changed.isNotEmpty() && state.gym.bar <= Weight.Zero) {
            GymPreset.of(state.unit).barWeights.first()
        } else {
            state.gym.bar
        }
        val next = state.gym.copy(bar = bar, plates = changed.sortedByDescending { it.weight })
        state.copy(gym = next, profile = GymPreset.inferProfile(next)).withStarterPlan()
    }

    fun setHeaviestDumbbell(weight: Weight) = edit {
        val dumbbells = if (weight <= Weight.Zero) emptyList() else GymPreset.of(it.unit).dumbbellsUpTo(weight)
        val next = it.gym.copy(dumbbells = dumbbells)
        it.copy(gym = next, profile = GymPreset.inferProfile(next)).withStarterPlan()
    }

    fun setStackMax(weight: Weight) = edit {
        val clamped = if (weight <= Weight.Zero) Weight.Zero else weight
        val step = if (clamped > Weight.Zero && it.gym.stackStep <= Weight.Zero) {
            GymPreset.of(it.unit).stackSpacing
        } else {
            it.gym.stackStep
        }
        val addOn = if (clamped <= Weight.Zero) null else it.gym.stackAddOn
        val next = it.gym.copy(stackStep = step, stackMax = clamped, stackAddOn = addOn)
        it.copy(gym = next, profile = GymPreset.inferProfile(next)).withStarterPlan()
    }

    fun setAddOn(present: Boolean) = edit {
        it.copy(gym = it.gym.copy(stackAddOn = if (present) GymPreset.of(it.unit).addOn else null))
    }

    fun setBodyWeight(text: String) = edit { it.copy(bodyWeight = text) }

    fun setGoal(goal: Goal) = edit { it.copy(goal = goal).withStarterPlan() }

    fun setDaysPerWeek(days: Int) = edit {
        it.copy(daysPerWeek = days.coerceIn(MIN_DAYS_PER_WEEK, MAX_DAYS_PER_WEEK)).withStarterPlan()
    }

    /** Does nothing when [from] is no longer on screen, so a double tap does not skip a step. */
    fun nextStep(from: SetupStep) = edit { state ->
        val next = when (from) {
            SetupStep.Goal -> SetupStep.Gym
            SetupStep.Gym -> SetupStep.Plan
            SetupStep.Plan -> SetupStep.Plan
        }
        if (state.step == from) state.copy(step = next) else state
    }

    /** Moves back one step inside the first-run wizard. Returns false when the screen itself should close. */
    fun previousStep(): Boolean {
        val current = mutableState.value ?: return false
        if (!current.isFirstRun || current.step == SetupStep.Goal) return false
        val previous = when (current.step) {
            SetupStep.Goal -> SetupStep.Goal
            SetupStep.Gym -> SetupStep.Goal
            SetupStep.Plan -> SetupStep.Gym
        }
        edit { it.copy(step = previous) }
        return true
    }

    fun save(onSaved: () -> Unit) {
        val current = mutableState.value ?: return
        if (current.isSaving || current.isBodyWeightWrong) return
        edit { it.copy(isSaving = true) }
        viewModelScope.launch {
            // Leaving the screen now must not keep half a plan.
            withContext(NonCancellable) {
                gyms.save(current.gym)
                current.parsedBodyWeight?.let { bodyWeights.log(it) }
                if (current.isFirstRun && !current.keepsPlan) applyStarterPlan(current.starterPlan)
                settings.update {
                    it.copy(
                        unit = current.unit,
                        onboarded = true,
                        goal = current.goal,
                        daysPerWeek = current.daysPerWeek,
                    )
                }
            }
            onSaved()
        }
    }

    private suspend fun applyStarterPlan(days: List<PlanDay>) {
        if (days.isEmpty()) return
        plan.days.first().forEach { plan.removeDay(it.id) }
        days.forEach { day ->
            val dayId = plan.addDay(day.name, day.weekday)
            day.exercises.forEach { plan.save(dayId, it) }
        }
    }

    private fun GymUiState.withStarterPlan(): GymUiState =
        if (keepsPlan) this else copy(starterPlan = buildStarterPlan(goal, daysPerWeek, gym, catalog))

    private fun edit(change: (GymUiState) -> GymUiState) = mutableState.update { it?.let(change) }

    companion object {
        internal const val MAX_PAIRS = 8
        internal const val MIN_DAYS_PER_WEEK = 1
        internal const val MAX_DAYS_PER_WEEK = 7

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GymViewModel(
                    gyms = repositories.gym,
                    settings = repositories.settings,
                    bodyWeights = repositories.bodyWeight,
                    plan = repositories.plan,
                    exercises = repositories.exercises,
                    workouts = repositories.workouts,
                )
            }
        }
    }
}
