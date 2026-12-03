package com.forgex.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.forgex.app.ui.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class PreferenceRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")

    val theme: Flow<ThemePreference> = context.settingsDataStore.data.map { preferences ->
        ThemePreference.entries.firstOrNull { it.name == preferences[themeKey] }
            ?: ThemePreference.SYSTEM
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.settingsDataStore.edit { preferences ->
            preferences[themeKey] = theme.name
        }
    }
}
