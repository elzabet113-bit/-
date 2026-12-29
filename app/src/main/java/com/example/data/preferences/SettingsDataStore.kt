package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.GlucoseUnit
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.sehatySettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sehaty_app_settings"
)

class SettingsDataStore(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.sehatySettingsDataStore)

    val settingsFlow: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppSettings(
                preferredGlucoseUnit = GlucoseUnit.fromCode(prefs[KEY_GLUCOSE_UNIT]),
                language = AppLanguage.fromCode(prefs[KEY_LANGUAGE]),
                theme = AppThemeMode.fromCode(prefs[KEY_THEME])
            )
        }

    suspend fun setPreferredGlucoseUnit(unit: GlucoseUnit) {
        dataStore.edit { prefs ->
            prefs[KEY_GLUCOSE_UNIT] = unit.code
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.code
        }
    }

    suspend fun setTheme(theme: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME] = theme.code
        }
    }

    companion object {
        val KEY_GLUCOSE_UNIT = stringPreferencesKey("preferred_glucose_unit")
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_THEME = stringPreferencesKey("app_theme")
    }
}
