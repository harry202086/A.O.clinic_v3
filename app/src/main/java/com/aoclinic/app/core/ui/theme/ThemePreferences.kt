package com.aoclinic.app.core.ui.theme

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aoclinic.app.domain.model.ToothNotation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK
}

private val Context.dataStore by preferencesDataStore(name = "aoclinic_prefs")

class ThemePreferences(context: Context) {
    private val dataStore = context.dataStore
    private val themeKey = stringPreferencesKey("theme_mode")
    private val notationKey = stringPreferencesKey("tooth_notation")

    val themeMode: Flow<AppThemeMode> = dataStore.data.map { prefs ->
        when (prefs[themeKey]) {
            "LIGHT" -> AppThemeMode.LIGHT
            "DARK" -> AppThemeMode.DARK
            else -> AppThemeMode.SYSTEM
        }
    }

    val toothNotation: Flow<ToothNotation> = dataStore.data.map { prefs ->
        when (prefs[notationKey]) {
            "FDI" -> ToothNotation.FDI
            "UNIVERSAL" -> ToothNotation.UNIVERSAL
            else -> ToothNotation.PALMER
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setToothNotation(notation: ToothNotation) {
        dataStore.edit { prefs ->
            prefs[notationKey] = notation.name
        }
    }
}
