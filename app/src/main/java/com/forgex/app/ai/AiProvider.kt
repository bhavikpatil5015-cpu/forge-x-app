package com.forgex.app.ai

import kotlinx.coroutines.flow.Flow

data class ProviderModel(
    val id: String,
    val name: String,
    val isFree: Boolean,
)

data class ChatTurn(val role: String, val content: String)

interface AiProvider {
    val id: String

    suspend fun discoverModels(): List<ProviderModel>

    fun stream(
        apiKey: String,
        model: String,
        conversation: List<ChatTurn>,
    ): Flow<String>
}
