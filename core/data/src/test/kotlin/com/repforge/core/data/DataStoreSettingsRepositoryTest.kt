package com.repforge.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.repforge.core.model.Goal
import com.repforge.core.model.Settings
import com.repforge.core.model.ThemeChoice
import com.repforge.core.model.WeightUnit
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun store(scope: CoroutineScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "settings.preferences_pb") }

    @Test
    fun savedSettingsAreReadBack() = runTest {
        val repository = DataStoreSettingsRepository(store(backgroundScope))
        assertEquals(Settings(), repository.settings.first())
        val changed = Settings(
            onboarded = true,
            goal = Goal.Muscle,
            daysPerWeek = 5,
            unit = WeightUnit.Pounds,
            theme = ThemeChoice.Dark,
            metalSounds = false,
            vibration = false,
            suggestWeights = false,
            keepScreenOn = false,
        )

        repository.update { changed }

        assertEquals(changed, repository.settings.first())
    }

    @Test
    fun unknownChoiceFallsBackToTheDefault() = runTest {
        val store = store(backgroundScope)
        store.edit { it[stringPreferencesKey("theme")] = "Sepia" }

        assertEquals(ThemeChoice.System, DataStoreSettingsRepository(store).settings.first().theme)
    }
}
