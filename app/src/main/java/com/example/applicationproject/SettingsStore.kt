package com.example.applicationproject

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings_prefs")

class SettingsStore(private val context: Context) {
    private val gson = Gson()

    companion object {
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
        val AUTO_CAPTURE_ENABLED = booleanPreferencesKey("auto_capture_enabled")
        val KEYWORDS = stringPreferencesKey("keywords_list")
    }

    val notificationsEnabledFlow: Flow<Boolean> = context.settingsDataStore.data
        .map { preferences -> preferences[NOTIFICATIONS_ENABLED] ?: true }

    val darkModeEnabledFlow: Flow<Boolean> = context.settingsDataStore.data
        .map { preferences -> preferences[DARK_MODE_ENABLED] ?: true }

    val autoCaptureEnabledFlow: Flow<Boolean> = context.settingsDataStore.data
        .map { preferences -> preferences[AUTO_CAPTURE_ENABLED] ?: true }

    val keywordsFlow: Flow<List<String>> = context.settingsDataStore.data
        .map { preferences ->
            val json = preferences[KEYWORDS] ?: "[\"Fruit\", \"Vegetable\", \"Drink\", \"Dairy\"]"
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson(json, type)
        }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setDarkModeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[DARK_MODE_ENABLED] = enabled
        }
    }

    suspend fun setAutoCaptureEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[AUTO_CAPTURE_ENABLED] = enabled
        }
    }

    suspend fun saveKeywords(keywords: List<String>) {
        context.settingsDataStore.edit { preferences ->
            preferences[KEYWORDS] = gson.toJson(keywords)
        }
    }

    suspend fun resetToDefaults() {
        context.settingsDataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
