
package com.jackai.assistant

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jackSettingsDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "jack_ai_settings")

data class JackSettings(
    val darkTheme: Boolean = true,
    val language: String = "Auto",
    val personality: String = "Friendly",
    val femaleMode: Boolean = false
)

class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.jackSettingsDataStore

    val settings: Flow<JackSettings> = dataStore.data.map { preferences ->
        JackSettings(
            darkTheme = preferences[DARK_THEME] ?: true,
            language = preferences[LANGUAGE] ?: "Auto",
            personality = preferences[PERSONALITY] ?: "Friendly",
            femaleMode = preferences[FEMALE_MODE] ?: false
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DARK_THEME] = enabled
        }
    }

    suspend fun setLanguage(language: String) {
        dataStore.edit { preferences ->
            preferences[LANGUAGE] = language
        }
    }

    suspend fun setPersonality(personality: String) {
        dataStore.edit { preferences ->
            preferences[PERSONALITY] = personality
        }
    }

    suspend fun setFemaleMode(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[FEMALE_MODE] = enabled
        }
    }

    companion object {
        private val DARK_THEME = booleanPreferencesKey("dark_theme")
        private val LANGUAGE = stringPreferencesKey("language")
        private val PERSONALITY = stringPreferencesKey("personality")
        private val FEMALE_MODE = booleanPreferencesKey("female_mode")
    }
}
