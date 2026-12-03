package com.forgex.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ConversationDao {
    @Query(
        """
        SELECT c.id, c.title, c.createdAt, c.updatedAt,
               (SELECT COUNT(*) FROM messages m WHERE m.conversationId = c.id) AS messageCount
        FROM conversations c
        ORDER BY c.updatedAt DESC
        """,
    )
    abstract fun observeConversations(): Flow<List<ConversationSummary>>

    @Query(
        """
        SELECT c.id, c.title, c.createdAt, c.updatedAt,
               (SELECT COUNT(*) FROM messages m WHERE m.conversationId = c.id) AS messageCount
        FROM conversations c
        WHERE lower(c.title) LIKE '%' || lower(:term) || '%' ESCAPE '\'
           OR c.id IN (
               SELECT m.conversationId FROM messages m
               WHERE lower(m.content) LIKE '%' || lower(:term) || '%' ESCAPE '\'
           )
        ORDER BY c.updatedAt DESC
        """,
    )
    abstract fun searchConversations(term: String): Flow<List<ConversationSummary>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY rowId")
    abstract fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertConversation(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertMessage(message: MessageEntity)

    @Query("UPDATE conversations SET updatedAt = :updatedAt WHERE id = :id")
    protected abstract suspend fun updateTimestamp(id: String, updatedAt: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    abstract suspend fun deleteConversation(id: String)

    @Query("DELETE FROM conversations")
    abstract suspend fun deleteAllConversations()

    @Transaction
    open suspend fun addMessage(
        conversationId: String?,
        content: String,
        now: Long,
        newConversationId: String,
        newMessageId: String,
        role: String = "user",
    ): String {
        val id = conversationId ?: newConversationId
        if (conversationId == null) {
            val title = if (role == "user") {
                content.lineSequence().first().trim().take(48).ifBlank { "New chat" }
            } else {
                "New chat"
            }
            insertConversation(ConversationEntity(id, title, now, now))
        } else {
            updateTimestamp(id, now)
        }
        insertMessage(
            MessageEntity(
                id = newMessageId,
                conversationId = id,
                content = content,
                createdAt = now,
                role = role,
            ),
        )
        return id
    }

    @Query("UPDATE messages SET content = :content WHERE id = :messageId")
    abstract suspend fun updateMessage(messageId: String, content: String)
}
