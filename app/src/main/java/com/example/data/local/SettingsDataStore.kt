package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import com.example.model.TemperatureUnit
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.WindSpeedUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lanka_weather_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_AUTO_LOCATION = booleanPreferencesKey("use_auto_location")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ALERT_HEAVY_RAIN = booleanPreferencesKey("alert_heavy_rain")
        val ALERT_THUNDERSTORM = booleanPreferencesKey("alert_thunderstorm")
        val ALERT_STRONG_WIND = booleanPreferencesKey("alert_strong_wind")
        val ALERT_CYCLONE = booleanPreferencesKey("alert_cyclone")
        val ACTIVE_LOCATION_ID = stringPreferencesKey("active_location_id")
        val NOTIFIED_FIRESTORE_IDS = stringSetPreferencesKey("notified_firestore_ids")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            temperatureUnit = prefs[Keys.TEMP_UNIT]?.let { name ->
                TemperatureUnit.entries.firstOrNull { it.name == name }
            } ?: TemperatureUnit.CELSIUS,
            windSpeedUnit = prefs[Keys.WIND_UNIT]?.let { name ->
                WindSpeedUnit.entries.firstOrNull { it.name == name }
            } ?: WindSpeedUnit.KMH,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.DARK,
            useAutoLocation = prefs[Keys.USE_AUTO_LOCATION] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            alertHeavyRain = prefs[Keys.ALERT_HEAVY_RAIN] ?: true,
            alertThunderstorm = prefs[Keys.ALERT_THUNDERSTORM] ?: true,
            alertStrongWind = prefs[Keys.ALERT_STRONG_WIND] ?: true,
            alertCyclone = prefs[Keys.ALERT_CYCLONE] ?: true
        )
    }

    val activeLocationIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_LOCATION_ID] ?: "colombo_lk"
    }

    val notifiedIdsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.NOTIFIED_FIRESTORE_IDS] ?: emptySet()
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.dataStore.edit { it[Keys.TEMP_UNIT] = unit.name }
    }

    suspend fun setWindSpeedUnit(unit: WindSpeedUnit) {
        context.dataStore.edit { it[Keys.WIND_UNIT] = unit.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseAutoLocation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_AUTO_LOCATION] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setAlertHeavyRain(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERT_HEAVY_RAIN] = enabled }
    }

    suspend fun setAlertThunderstorm(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERT_THUNDERSTORM] = enabled }
    }

    suspend fun setAlertStrongWind(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERT_STRONG_WIND] = enabled }
    }

    suspend fun setAlertCyclone(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERT_CYCLONE] = enabled }
    }

    suspend fun setActiveLocationId(locationId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_LOCATION_ID] = locationId }
    }

    suspend fun addNotifiedIds(newIds: Set<String>) {
        if (newIds.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_FIRESTORE_IDS] ?: emptySet()
            val merged = (current + newIds).toList().takeLast(200).toSet()
            prefs[Keys.NOTIFIED_FIRESTORE_IDS] = merged
        }
    }
}
