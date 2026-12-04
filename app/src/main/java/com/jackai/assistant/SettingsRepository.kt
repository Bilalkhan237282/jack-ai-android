package com.jackai.assistant

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jackDataStore by preferencesDataStore(
    name = "jack_ai_settings"
)

data class JackSettings(
    val darkTheme: Boolean = true,
    val language: String = "Auto",
    val personality: String = "Friendly"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE = stringPreferencesKey("language")
        val PERSONALITY = stringPreferencesKey("personality")
    }

    val settings: Flow<JackSettings> =
        context.jackDataStore.data.map { preferences ->
            JackSettings(
                darkTheme = preferences[Keys.DARK_THEME] ?: true,
                language = preferences[Keys.LANGUAGE] ?: "Auto",
                personality = preferences[Keys.PERSONALITY] ?: "Friendly"
            )
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.jackDataStore.edit {
            it[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setLanguage(language: String) {
        context.jackDataStore.edit {
            it[Keys.LANGUAGE] = language
        }
    }

    suspend fun setPersonality(personality: String) {
        context.jackDataStore.edit {
            it[Keys.PERSONALITY] = personality
        }
    }
}
