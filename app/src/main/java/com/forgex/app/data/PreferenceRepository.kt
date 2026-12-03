package com.forgex.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.forgex.app.ui.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

data class ProviderSettings(
    val selectedModel: String,
    val hasOpenRouterKey: Boolean,
)

class PreferenceRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val openRouterModelKey = stringPreferencesKey("openrouter_model")
    private val openRouterConfiguredKey = booleanPreferencesKey("openrouter_configured")
    private val secretStore = SecretStore(context)

    val theme: Flow<ThemePreference> = context.settingsDataStore.data.map { preferences ->
        ThemePreference.entries.firstOrNull { it.name == preferences[themeKey] }
            ?: ThemePreference.SYSTEM
    }

    val providerSettings: Flow<ProviderSettings> = context.settingsDataStore.data.map { preferences ->
        ProviderSettings(
            selectedModel = preferences[openRouterModelKey].orEmpty(),
            hasOpenRouterKey = preferences[openRouterConfiguredKey] == true,
        )
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.settingsDataStore.edit { preferences ->
            preferences[themeKey] = theme.name
        }
    }

    suspend fun openRouterApiKey(): String? =
        withContext(Dispatchers.IO) { secretStore.get(OPENROUTER_KEY) }

    suspend fun setOpenRouterApiKey(apiKey: String) {
        val normalized = apiKey.trim()
        require(normalized.isNotEmpty()) { "API key cannot be empty." }
        withContext(Dispatchers.IO) { secretStore.put(OPENROUTER_KEY, normalized) }
        context.settingsDataStore.edit { preferences ->
            preferences[openRouterConfiguredKey] = true
        }
    }

    suspend fun clearOpenRouterApiKey() {
        withContext(Dispatchers.IO) { secretStore.remove(OPENROUTER_KEY) }
        context.settingsDataStore.edit { preferences ->
            preferences[openRouterConfiguredKey] = false
        }
    }

    suspend fun setOpenRouterModel(modelId: String) {
        require(modelId.isNotBlank()) { "Select a model." }
        context.settingsDataStore.edit { preferences ->
            preferences[openRouterModelKey] = modelId
        }
    }

    private companion object {
        const val OPENROUTER_KEY = "openrouter_api_key"
    }
}
