package com.forgex.app.data

import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ConversationRepository(private val dao: ConversationDao) {
    fun observeConversations(): Flow<List<ConversationSummary>> = dao.observeConversations()

    fun searchConversations(query: String): Flow<List<ConversationSummary>> {
        val escapedQuery = query
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        return dao.searchConversations(escapedQuery)
    }

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun addMessage(
        conversationId: String?,
        content: String,
        role: String = "user",
    ): String =
        dao.addMessage(
            conversationId = conversationId,
            content = content.trim(),
            now = System.currentTimeMillis(),
            newConversationId = UUID.randomUUID().toString(),
            newMessageId = UUID.randomUUID().toString(),
            role = role,
        )

    suspend fun updateMessage(messageId: String, content: String) =
        dao.updateMessage(messageId, content)

    suspend fun deleteConversation(id: String) = dao.deleteConversation(id)

    suspend fun clearAll() = dao.deleteAllConversations()
}
