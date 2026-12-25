package com.repforge.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.repforge.core.model.Look
import com.repforge.core.model.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val ONBOARDED = booleanPreferencesKey("onboarded")
private val GOAL = stringPreferencesKey("goal")
private val DAYS_PER_WEEK = intPreferencesKey("days_per_week")
private val UNIT = stringPreferencesKey("unit")
private val THEME = stringPreferencesKey("theme")
private val COLORS = stringPreferencesKey("colors")
private val BACKGROUND = stringPreferencesKey("background")
private val TYPE_WIDTH = stringPreferencesKey("type_width")
private val APP_ICON = stringPreferencesKey("app_icon")
private val METAL_SOUNDS = booleanPreferencesKey("metal_sounds")
private val VIBRATION = booleanPreferencesKey("vibration")
private val SUGGEST_WEIGHTS = booleanPreferencesKey("suggest_weights")
private val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
private val REST_NOTIFICATION = booleanPreferencesKey("rest_notification")
private val HEALTH_CONNECT = booleanPreferencesKey("health_connect")

internal class DataStoreSettingsRepository(private val store: DataStore<Preferences>) : SettingsRepository {
    override val settings: Flow<Settings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    override suspend fun update(transform: (Settings) -> Settings) {
        store.edit { preferences ->
            val next = transform(preferences.toSettings())
            preferences[ONBOARDED] = next.onboarded
            preferences[GOAL] = next.goal.name
            preferences[DAYS_PER_WEEK] = next.daysPerWeek
            preferences[UNIT] = next.unit.name
            preferences[THEME] = next.theme.name
            preferences[COLORS] = next.look.colors.name
            preferences[BACKGROUND] = next.look.background.name
            preferences[TYPE_WIDTH] = next.look.typeWidth.name
            preferences[APP_ICON] = next.look.icon.name
            preferences[METAL_SOUNDS] = next.metalSounds
            preferences[VIBRATION] = next.vibration
            preferences[SUGGEST_WEIGHTS] = next.suggestWeights
            preferences[KEEP_SCREEN_ON] = next.keepScreenOn
            preferences[REST_NOTIFICATION] = next.restNotification
            preferences[HEALTH_CONNECT] = next.healthConnect
        }
    }

    private fun Preferences.toSettings(): Settings {
        val defaults = Settings()
        return Settings(
            onboarded = this[ONBOARDED] ?: defaults.onboarded,
            goal = enumOr(this[GOAL], defaults.goal),
            daysPerWeek = this[DAYS_PER_WEEK] ?: defaults.daysPerWeek,
            unit = enumOr(this[UNIT], defaults.unit),
            theme = enumOr(this[THEME], defaults.theme),
            look = Look(
                colors = enumOr(this[COLORS], defaults.look.colors),
                background = enumOr(this[BACKGROUND], defaults.look.background),
                typeWidth = enumOr(this[TYPE_WIDTH], defaults.look.typeWidth),
                icon = enumOr(this[APP_ICON], defaults.look.icon),
            ),
            metalSounds = this[METAL_SOUNDS] ?: defaults.metalSounds,
            vibration = this[VIBRATION] ?: defaults.vibration,
            suggestWeights = this[SUGGEST_WEIGHTS] ?: defaults.suggestWeights,
            keepScreenOn = this[KEEP_SCREEN_ON] ?: defaults.keepScreenOn,
            restNotification = this[REST_NOTIFICATION] ?: defaults.restNotification,
            healthConnect = this[HEALTH_CONNECT] ?: defaults.healthConnect,
        )
    }

    private inline fun <reified T : Enum<T>> enumOr(stored: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == stored } ?: default
}
