package com.forgex.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch

private enum class Destination {
    CHAT,
    SEARCH,
    SETTINGS,
    ABOUT,
}

@Composable
fun ForgeApp(viewModel: ForgeViewModel) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val conversations by viewModel.conversations.collectAsState()
    val theme by viewModel.theme.collectAsState()
    val selectedId by viewModel.selectedConversationId.collectAsState()
    val title by viewModel.selectedTitle.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isSavingMessage by viewModel.isSavingMessage.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val streamingResponse by viewModel.streamingResponse.collectAsState()
    val providerSettings by viewModel.providerSettings.collectAsState()
    val models by viewModel.models.collectAsState()
    val isLoadingModels by viewModel.isLoadingModels.collectAsState()
    val canRetryResponse by viewModel.canRetryResponse.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val error by viewModel.error.collectAsState()
    var destination by rememberSaveable { mutableStateOf(Destination.CHAT.name) }
    var showClearConfirmation by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(enabled = drawerState.isOpen || destination != Destination.CHAT.name) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            destination = Destination.CHAT.name
        }
    }

    LaunchedEffect(error) {
        if (error != null) {
            snackbarHostState.showSnackbar(error!!)
            viewModel.dismissError()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ForgeDrawer(
                conversations = conversations,
                selectedConversationId = selectedId,
                onNewChat = {
                    viewModel.newConversation()
                    destination = Destination.CHAT.name
                    scope.launch { drawerState.close() }
                },
                onSearch = {
                    destination = Destination.SEARCH.name
                    viewModel.updateSearchQuery("")
                    scope.launch { drawerState.close() }
                },
                onSelectConversation = { id ->
                    viewModel.selectConversation(id)
                    destination = Destination.CHAT.name
                    scope.launch { drawerState.close() }
                },
                onDeleteConversation = viewModel::deleteConversation,
                onSettings = {
                    destination = Destination.SETTINGS.name
                    scope.launch { drawerState.close() }
                },
                onAbout = {
                    destination = Destination.ABOUT.name
                    scope.launch { drawerState.close() }
                },
            )
        },
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxSize().padding(padding).imePadding(),
            ) {
                when (Destination.valueOf(destination)) {
                    Destination.CHAT -> ChatScreen(
                        title = title,
                        messages = messages,
                        isSavingMessage = isSavingMessage,
                        isGenerating = isGenerating,
                        streamingResponse = streamingResponse,
                        selectedModel = providerSettings.selectedModel,
                        hasProviderKey = providerSettings.hasOpenRouterKey,
                        canRetry = canRetryResponse && !isGenerating,
                        onMenu = { scope.launch { drawerState.open() } },
                        onNewChat = viewModel::newConversation,
                        onSend = { message, onSaved -> viewModel.sendMessage(message, onSaved) },
                        onModelStatus = { destination = Destination.SETTINGS.name },
                        onCancelGeneration = viewModel::cancelResponse,
                        onRetry = viewModel::retryResponse,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Destination.SEARCH -> SearchScreen(
                        query = query,
                        results = results,
                        onQueryChange = viewModel::updateSearchQuery,
                        onBack = { destination = Destination.CHAT.name },
                        onSelect = { id ->
                            viewModel.selectConversation(id)
                            destination = Destination.CHAT.name
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Destination.SETTINGS -> SettingsScreen(
                        theme = theme,
                        providerSettings = providerSettings,
                        models = models,
                        isLoadingModels = isLoadingModels,
                        onThemeChange = viewModel::setTheme,
                        onSaveApiKey = viewModel::setOpenRouterApiKey,
                        onRemoveApiKey = viewModel::clearOpenRouterApiKey,
                        onRefreshModels = viewModel::refreshModels,
                        onModelChange = viewModel::selectModel,
                        onClearChats = { showClearConfirmation = true },
                        onBack = { destination = Destination.CHAT.name },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Destination.ABOUT -> AboutScreen(
                        onBack = { destination = Destination.CHAT.name },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear local chats?") },
            text = { Text("This permanently deletes all conversations stored on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllConversations()
                    showClearConfirmation = false
                }) { Text("Clear chats") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) { Text("Cancel") }
            },
        )
    }
}
