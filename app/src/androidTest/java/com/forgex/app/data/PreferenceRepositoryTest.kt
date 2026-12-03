package com.forgex.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.forgex.app.ui.ThemePreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PreferenceRepositoryTest {
    @Test
    fun themePreferenceIsPersisted() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = PreferenceRepository(context)

        repository.setTheme(ThemePreference.DARK)

        assertEquals(ThemePreference.DARK, repository.theme.first())
        repository.setTheme(ThemePreference.SYSTEM)
    }

    @Test
    fun providerModelAndEncryptedKeyArePersisted() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = PreferenceRepository(context)
        val secret = "test-openrouter-key"

        repository.setOpenRouterApiKey(secret)
        repository.setOpenRouterModel("provider/model:free")

        assertEquals(secret, repository.openRouterApiKey())
        assertEquals("provider/model:free", repository.providerSettings.first().selectedModel)
        assertEquals(true, repository.providerSettings.first().hasOpenRouterKey)

        repository.clearOpenRouterApiKey()
        assertEquals(null, repository.openRouterApiKey())
        assertEquals(false, repository.providerSettings.first().hasOpenRouterKey)
    }
}
