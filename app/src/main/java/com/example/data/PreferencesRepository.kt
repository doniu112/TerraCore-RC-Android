package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppPreferences
import com.example.domain.GamepadType
import com.example.domain.UnitSystem
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "terracore_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val SHOW_JOYSTICKS = booleanPreferencesKey("show_joysticks")
        val SIMPLIFIED_MODE = booleanPreferencesKey("simplified_mode")
        val GAMEPAD_TYPE = stringPreferencesKey("gamepad_type")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val ACTIVE_VEHICLE_ID = longPreferencesKey("active_vehicle_id")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: "en"),
            unitSystem = UnitSystem.fromId(prefs[Keys.UNIT_SYSTEM] ?: "METRIC"),
            showOnScreenJoysticks = prefs[Keys.SHOW_JOYSTICKS] ?: true,
            simplifiedMode = prefs[Keys.SIMPLIFIED_MODE] ?: false,
            gamepadType = GamepadType.fromId(prefs[Keys.GAMEPAD_TYPE] ?: GamepadType.PS5.id),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            activeVehicleId = prefs[Keys.ACTIVE_VEHICLE_ID] ?: 1L,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        context.dataStore.edit { it[Keys.UNIT_SYSTEM] = unitSystem.id }
    }

    suspend fun setShowOnScreenJoysticks(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_JOYSTICKS] = show }
    }

    suspend fun setSimplifiedMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SIMPLIFIED_MODE] = enabled }
    }

    suspend fun setGamepadType(type: GamepadType) {
        context.dataStore.edit { it[Keys.GAMEPAD_TYPE] = type.id }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setActiveVehicleId(id: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_VEHICLE_ID] = id }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
