package com.repforge.feature.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.GymRepository
import com.repforge.core.data.Repositories
import com.repforge.core.data.SettingsRepository
import com.repforge.core.designsystem.component.parseAmount
import com.repforge.core.model.Gym
import com.repforge.core.model.PlatePair
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** An unsaved copy of the gym. [bodyWeight] is what is typed, in [unit]. */
data class GymUiState(val gym: Gym, val unit: WeightUnit, val bodyWeight: String, val isSaving: Boolean = false) {
    /** Null when the field is empty or is not a believable weight. */
    val parsedBodyWeight: Weight?
        get() = parseAmount(bodyWeight)
            ?.takeIf { it > 0 && it < MAX_BODY_WEIGHT }
            ?.let { Weight.of(it, unit) }

    val isBodyWeightWrong: Boolean get() = bodyWeight.isNotBlank() && parsedBodyWeight == null

    private companion object {
        const val MAX_BODY_WEIGHT = 1000.0
    }
}

class GymViewModel(
    private val gyms: GymRepository,
    private val settings: SettingsRepository,
    private val bodyWeights: BodyWeightRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow<GymUiState?>(null)

    /** Null while loading. */
    val state: StateFlow<GymUiState?> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            mutableState.value = GymUiState(gyms.gym.first(), settings.settings.first().unit, bodyWeight = "")
        }
    }

    /** Plates come in kilograms or pounds, so a new unit starts from that unit's usual gym. */
    fun setUnit(unit: WeightUnit) = edit {
        if (unit == it.unit) it else it.copy(gym = GymPreset.of(unit).gym(), unit = unit, bodyWeight = "")
    }

    fun setBar(bar: Weight) = edit { it.copy(gym = it.gym.copy(bar = bar)) }

    fun setPairs(plate: Weight, pairs: Int) = edit { state ->
        val others = state.gym.plates.filter { it.weight != plate }
        val changed = if (pairs > 0) others + PlatePair(plate, pairs.coerceAtMost(MAX_PAIRS)) else others
        state.copy(gym = state.gym.copy(plates = changed.sortedByDescending { it.weight }))
    }

    fun setHeaviestDumbbell(weight: Weight) = edit {
        it.copy(gym = it.gym.copy(dumbbells = GymPreset.of(it.unit).dumbbellsUpTo(weight)))
    }

    fun setStackMax(weight: Weight) = edit {
        it.copy(gym = it.gym.copy(stackMax = maxOf(weight, it.gym.stackStep)))
    }

    fun setAddOn(present: Boolean) = edit {
        it.copy(gym = it.gym.copy(stackAddOn = if (present) GymPreset.of(it.unit).addOn else null))
    }

    fun setBodyWeight(text: String) = edit { it.copy(bodyWeight = text) }

    fun save(onSaved: () -> Unit) {
        val current = mutableState.value ?: return
        if (current.isSaving || current.isBodyWeightWrong) return
        edit { it.copy(isSaving = true) }
        viewModelScope.launch {
            gyms.save(current.gym)
            current.parsedBodyWeight?.let { bodyWeights.log(it) }
            settings.update { it.copy(unit = current.unit, onboarded = true) }
            onSaved()
        }
    }

    private fun edit(change: (GymUiState) -> GymUiState) = mutableState.update { it?.let(change) }

    companion object {
        internal const val MAX_PAIRS = 8

        fun factory(repositories: Repositories): ViewModelProvider.Factory = viewModelFactory {
            initializer { GymViewModel(repositories.gym, repositories.settings, repositories.bodyWeight) }
        }
    }
}
