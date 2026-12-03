package com.forgex.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.forgex.app.BuildConfig
import com.forgex.app.ai.ProviderModel
import com.forgex.app.data.ProviderSettings
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable
fun SettingsScreen(
    theme: ThemePreference,
    providerSettings: ProviderSettings,
    models: List<ProviderModel>,
    isLoadingModels: Boolean,
    onThemeChange: (ThemePreference) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onRemoveApiKey: () -> Unit,
    onRefreshModels: () -> Unit,
    onModelChange: (String) -> Unit,
    onClearChats: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var apiKey by remember { mutableStateOf("") }
    var showModelPicker by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chat")
            }
            Text("Settings", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Appearance",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp),
        )
        ThemePreference.entries.forEach { option ->
            Row(
                Modifier.fillMaxWidth().clickable { onThemeChange(option) }
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = theme == option, onClick = { onThemeChange(option) })
                Column(Modifier.padding(start = 8.dp)) {
                    Text(option.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        option.description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        Text(
            "AI provider",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 8.dp),
        )
        Text(
            "OpenRouter · choose from models currently listed by OpenRouter. Free models are labeled.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        if (providerSettings.hasOpenRouterKey) {
            Text(
                "API key encrypted using Android Keystore",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            label = { Text("OpenRouter API key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    onSaveApiKey(apiKey)
                    apiKey = ""
                },
                enabled = apiKey.isNotBlank(),
            ) {
                Text("Save key")
            }
            if (providerSettings.hasOpenRouterKey) {
                TextButton(onClick = onRemoveApiKey) { Text("Remove key") }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { showModelPicker = true },
                enabled = models.isNotEmpty(),
            ) {
                val selected = models.firstOrNull { it.id == providerSettings.selectedModel }
                Text(
                    selected?.let { "${it.name} · ${if (it.isFree) "Free" else "Paid"}" }
                        ?: providerSettings.selectedModel.ifBlank { "Select a model" },
                )
            }
            if (isLoadingModels) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(start = 12.dp),
                    strokeWidth = 2.dp,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            TextButton(onClick = onRefreshModels, enabled = !isLoadingModels) {
                Text(if (models.isEmpty()) "Load available models" else "Refresh model list")
            }
        }
        Text(
            if (providerSettings.selectedModel.isNotBlank()) {
                "Selected model: ${providerSettings.selectedModel}"
            } else {
                "Models are fetched live; selecting one saves it on this device."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Text(
            "Storage",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 8.dp),
        )
        Button(
            onClick = onClearChats,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) {
            Text("Clear all local conversations")
        }
        Text(
            "Conversation history is stored on this device. Prompts are sent to OpenRouter when you request AI responses.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        Text(
            "Forge X  ·  ${BuildConfig.VERSION_NAME}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
        )
    }
    if (showModelPicker) {
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            title = { Text("Choose a model") },
            text = {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(models, key = ProviderModel::id) { model ->
                        TextButton(
                            onClick = {
                                onModelChange(model.id)
                                showModelPicker = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "${model.name} · ${if (model.isFree) "Free" else "Paid"}",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelPicker = false }) { Text("Close") }
            },
        )
    }
}

private val ThemePreference.label: String
    get() = when (this) {
        ThemePreference.SYSTEM -> "System"
        ThemePreference.DARK -> "Dark"
        ThemePreference.LIGHT -> "Light"
    }

private val ThemePreference.description: String
    get() = when (this) {
        ThemePreference.SYSTEM -> "Follow your device appearance"
        ThemePreference.DARK -> "Always use dark appearance"
        ThemePreference.LIGHT -> "Always use light appearance"
    }
