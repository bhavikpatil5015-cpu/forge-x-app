package com.forgex.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ForgeDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
}
