package com.forgex.app

import android.app.Application
import androidx.room.Room
import com.forgex.app.data.ConversationRepository
import com.forgex.app.data.ForgeDatabase
import com.forgex.app.data.PreferenceRepository

class ForgeXApplication : Application() {
    val database by lazy {
        Room.databaseBuilder(this, ForgeDatabase::class.java, "forge-x.db")
            .addMigrations(ForgeDatabase.MIGRATION_1_2)
            .build()
    }

    val conversations by lazy {
        ConversationRepository(database.conversationDao())
    }

    val preferences by lazy {
        PreferenceRepository(this)
    }

    val openRouter by lazy {
        com.forgex.app.ai.OpenRouterProvider()
    }
}
