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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ForgeViewModel(
    private val conversationsRepository: ConversationRepository,
    private val preferenceRepository: PreferenceRepository,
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

    fun selectConversation(id: String) {
        savedStateHandle[selectedConversationIdKey] = id
    }

    fun newConversation() {
        savedStateHandle[selectedConversationIdKey] = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun sendMessage(content: String, onSaved: () -> Unit) {
        val message = content.trim()
        if (message.isEmpty() || _isSavingMessage.value) return
        val conversationId = selectedConversationId.value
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
            }
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            try {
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
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ForgeViewModel::class.java))
            return ForgeViewModel(conversationsRepository, preferenceRepository, SavedStateHandle()) as T
        }

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            require(modelClass.isAssignableFrom(ForgeViewModel::class.java))
            return ForgeViewModel(
                conversationsRepository,
                preferenceRepository,
                extras.createSavedStateHandle(),
            ) as T
        }
    }
}
