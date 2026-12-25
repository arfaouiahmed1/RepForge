package com.repforge.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.SettingsRepository
import com.repforge.core.model.Look
import com.repforge.core.model.Settings
import com.repforge.core.model.ThemeChoice
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LookViewModel(private val repository: SettingsRepository) : ViewModel() {
    /** Null while loading. */
    val settings: StateFlow<Settings?> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setTheme(theme: ThemeChoice) {
        viewModelScope.launch { repository.update { it.copy(theme = theme) } }
    }

    fun change(transform: (Look) -> Look) {
        viewModelScope.launch { repository.update { it.copy(look = transform(it.look)) } }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(settings: SettingsRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { LookViewModel(settings) } }
    }
}
