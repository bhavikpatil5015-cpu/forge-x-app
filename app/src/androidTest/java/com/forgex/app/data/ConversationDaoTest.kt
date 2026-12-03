package com.forgex.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConversationDaoTest {
    private lateinit var database: ForgeDatabase
    private lateinit var dao: ConversationDao

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            ForgeDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.conversationDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun messagesPersistAndSearchIncludesMessageContent() = runBlocking {
        val id = dao.addMessage(
            conversationId = null,
            content = "Discuss Compose architecture",
            now = 100L,
            newConversationId = "conversation-1",
            newMessageId = "message-1",
        )
        dao.addMessage(
            conversationId = id,
            content = "Searchable follow-up body",
            now = 100L,
            newConversationId = "unused-conversation",
            newMessageId = "message-0",
            role = "assistant",
        )

        assertEquals("conversation-1", id)
        assertEquals(2, dao.observeMessages(id).first().size)
        assertEquals(
            listOf("user", "assistant"),
            dao.observeMessages(id).first().map(MessageEntity::role),
        )
        assertEquals(
            listOf("message-1", "message-0"),
            dao.observeMessages(id).first().map(MessageEntity::id),
        )
        assertEquals(id, dao.searchConversations("COMPOSE").first().single().id)
        assertEquals(id, dao.searchConversations("body").first().single().id)
        assertTrue(ConversationRepository(dao).searchConversations("%").first().isEmpty())
    }

    @Test
    fun deletingConversationAlsoDeletesItsMessages() = runBlocking {
        val id = dao.addMessage(
            conversationId = null,
            content = "Remember this",
            now = 100L,
            newConversationId = "conversation-1",
            newMessageId = "message-1",
        )

        dao.deleteConversation(id)

        assertTrue(dao.observeConversations().first().isEmpty())
        assertTrue(dao.observeMessages(id).first().isEmpty())
    }
}
