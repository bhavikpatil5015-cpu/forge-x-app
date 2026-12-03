package com.forgex.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenRouterProviderTest {
    @Test
    fun parsesOnlyServerSentEventDataLines() {
        assertEquals("""{"choices":[]}""", parseSseData("""data: {"choices":[]}"""))
        assertEquals("[DONE]", parseSseData("data: [DONE]"))
        assertNull(parseSseData(": keep-alive"))
        assertNull(parseSseData("event: message"))
    }

    @Test
    fun identifiesZeroCostAndExplicitFreeModels() {
        assertTrue(isFreeModel("provider/model:free", null, null))
        assertTrue(isFreeModel("provider/model", "0", "0.0"))
        assertFalse(isFreeModel("provider/model", "0.000001", "0"))
        assertFalse(isFreeModel("provider/model", null, null))
    }
}
