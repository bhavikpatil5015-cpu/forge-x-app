package com.forgex.app.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewModelScope
import com.forgex.app.data.ConversationRepository
import com.forgex.app.data.ConversationSummary
import com.forgex.app.data.MessageEntity
import com.forgex.app.data.PreferenceRepository
import com.forgex.app.ai.AiProvider
import com.forgex.app.ai.ChatTurn
import com.forgex.app.data.ProviderSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

class ForgeViewModel(
    private val conversationsRepository: ConversationRepository,
    private val preferenceRepository: PreferenceRepository,
    private val aiProvider: AiProvider,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val selectedConversationIdKey = "selected_conversation_id"
    val selectedConversationId = savedStateHandle.getStateFlow<String?>(
        selectedConversationIdKey,
        null,
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _isSavingMessage = MutableStateFlow(false)
    val isSavingMessage = _isSavingMessage.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating = _isGenerating.asStateFlow()

    private val _streamingResponse = MutableStateFlow("")
    val streamingResponse = _streamingResponse.asStateFlow()

    private val _canRetryResponse = MutableStateFlow(false)
    val canRetryResponse = _canRetryResponse.asStateFlow()

    private val _models = MutableStateFlow<List<com.forgex.app.ai.ProviderModel>>(emptyList())
    val models = _models.asStateFlow()

    private val _isLoadingModels = MutableStateFlow(false)
    val isLoadingModels = _isLoadingModels.asStateFlow()

    val providerSettings: StateFlow<ProviderSettings> = preferenceRepository.providerSettings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ProviderSettings(selectedModel = "", hasOpenRouterKey = false),
    )

    val theme = preferenceRepository.theme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemePreference.SYSTEM,
    )

    val conversations: StateFlow<List<ConversationSummary>> =
        conversationsRepository.observeConversations().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList(),
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<ConversationSummary>> =
        _searchQuery.flatMapLatest(conversationsRepository::searchConversations).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList(),
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<MessageEntity>> =
        selectedConversationId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else conversationsRepository.observeMessages(id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedTitle: StateFlow<String> = combine(
        selectedConversationId,
        conversations,
    ) { id, items ->
        items.firstOrNull { it.id == id }?.title ?: "New chat"
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "New chat")

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private var responseJob: Job? = null
    private var lastRequest: Pair<String, List<ChatTurn>>? = null

    fun selectConversation(id: String) {
        if (selectedConversationId.value != id) {
            cancelResponse()
            lastRequest = null
            _canRetryResponse.value = false
        }
        savedStateHandle[selectedConversationIdKey] = id
    }

    fun newConversation() {
        cancelResponse()
        lastRequest = null
        _canRetryResponse.value = false
        savedStateHandle[selectedConversationIdKey] = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun sendMessage(content: String, onSaved: () -> Unit) {
        val message = content.trim()
        if (message.isEmpty() || _isSavingMessage.value || _isGenerating.value) return
        val conversationId = selectedConversationId.value
        lastRequest = null
        _canRetryResponse.value = false
        val context = messages.value
            .filter { it.content.isNotBlank() }
            .map { ChatTurn(it.role, it.content) } + ChatTurn("user", message)
        _isSavingMessage.value = true
        viewModelScope.launch {
            val id = try {
                conversationsRepository.addMessage(conversationId, message)
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "Unable to save message", exception)
                _error.value = "Your message could not be saved. Please try again."
                null
            } finally {
                _isSavingMessage.value = false
            }
            if (id != null) {
                if (selectedConversationId.value == conversationId) {
                    savedStateHandle[selectedConversationIdKey] = id
                }
                onSaved()
                lastRequest = id to context
                _canRetryResponse.value = true
                generateResponse(id, context)
            }
        }
    }

    fun retryResponse() {
        val request = lastRequest ?: return
        if (responseJob?.isActive != true) generateResponse(request.first, request.second)
    }

    fun cancelResponse() {
        responseJob?.cancel()
    }

    private fun generateResponse(conversationId: String, context: List<ChatTurn>) {
        if (responseJob?.isActive == true) return
        _isGenerating.value = true
        _streamingResponse.value = ""
        responseJob = viewModelScope.launch {
            val response = StringBuilder()
            try {
                val settings = preferenceRepository.providerSettings.first()
                val apiKey = preferenceRepository.openRouterApiKey()
                if (apiKey.isNullOrBlank()) {
                    throw IllegalStateException("Add an OpenRouter API key in Settings to get AI responses.")
                }
                if (settings.selectedModel.isBlank()) {
                    throw IllegalStateException("Choose an OpenRouter model in Settings before sending.")
                }
                aiProvider.stream(apiKey, settings.selectedModel, context).collect { chunk ->
                    response.append(chunk)
                    _streamingResponse.value = response.toString()
                }
                if (response.isEmpty()) throw IllegalStateException("The provider returned an empty response.")
                conversationsRepository.addMessage(
                    conversationId = conversationId,
                    content = response.toString(),
                    role = "assistant",
                )
                lastRequest = null
                _canRetryResponse.value = false
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "OpenRouter response failed", exception)
                _error.value = exception.message?.takeIf(String::isNotBlank)
                    ?: "The AI response failed. Check your connection and retry."
            } finally {
                _streamingResponse.value = ""
                _isGenerating.value = false
                responseJob = null
            }
        }
    }

    fun refreshModels() {
        if (_isLoadingModels.value) return
        viewModelScope.launch {
            _isLoadingModels.value = true
            try {
                _models.value = aiProvider.discoverModels()
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "Unable to discover OpenRouter models", exception)
                _error.value = exception.message?.takeIf(String::isNotBlank)
                    ?: "OpenRouter models could not be loaded."
            } finally {
                _isLoadingModels.value = false
            }
        }
    }

    fun setOpenRouterApiKey(apiKey: String) {
        viewModelScope.launch {
            try {
                preferenceRepository.setOpenRouterApiKey(apiKey)
                refreshModels()
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "Unable to save the OpenRouter API key", exception)
                _error.value = exception.message ?: "The API key could not be saved."
            }
        }
    }

    fun clearOpenRouterApiKey() {
        viewModelScope.launch {
            try {
                preferenceRepository.clearOpenRouterApiKey()
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "Unable to remove the OpenRouter API key", exception)
                _error.value = "The API key could not be removed."
            }
        }
    }

    fun selectModel(modelId: String) {
        viewModelScope.launch {
            try {
                preferenceRepository.setOpenRouterModel(modelId)
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "Unable to save the selected OpenRouter model", exception)
                _error.value = "The selected model could not be saved."
            }
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            try {
                if (selectedConversationId.value == id) {
                    cancelResponse()
                    lastRequest = null
                    _canRetryResponse.value = false
                }
                conversationsRepository.deleteConversation(id)
                if (selectedConversationId.value == id) newConversation()
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "Unable to delete conversation", exception)
                _error.value = "The conversation could not be deleted."
            }
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            try {
                cancelResponse()
                lastRequest = null
                _canRetryResponse.value = false
                conversationsRepository.clearAll()
                newConversation()
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "Unable to clear local conversations", exception)
                _error.value = "Local chat data could not be cleared."
            }
        }
    }

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch {
            try {
                preferenceRepository.setTheme(theme)
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                Log.e("ForgeX", "Unable to save appearance preference", exception)
                _error.value = "Your appearance preference could not be saved."
            }
        }
    }

    fun dismissError() {
        _error.value = null
    }

    class Factory(
        private val conversationsRepository: ConversationRepository,
        private val preferenceRepository: PreferenceRepository,
        private val aiProvider: AiProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ForgeViewModel::class.java))
            return ForgeViewModel(
                conversationsRepository,
                preferenceRepository,
                aiProvider,
                SavedStateHandle(),
            ) as T
        }

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            require(modelClass.isAssignableFrom(ForgeViewModel::class.java))
            return ForgeViewModel(
                conversationsRepository,
                preferenceRepository,
                aiProvider,
                extras.createSavedStateHandle(),
            ) as T
        }
    }
}
