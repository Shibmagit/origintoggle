package com.shibmagit.origintoggle

import com.shibmagit.origintoggle.core.catalog.JsonPatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonPatcherTest {

    private val realLockJson = """{"info_widget":{"info_type":"com.vivo.systemuiplugin/none","slogan":""},"style_id":22,"time_view":{"clock_font":{"font_id":"7","font_weight":600},"front_type":0,"glass":0,"style_id":"s7-4x4"},"version":3}"""

    @Test
    fun extractsAndPatchesGlassRoundTrip() {
        assertEquals(0, JsonPatcher.extractGlassValue(realLockJson))

        val enabled = JsonPatcher.patchGlass(realLockJson, enable = true).getOrThrow()
        assertEquals(0, enabled.previousGlass)
        assertEquals(1, enabled.nextGlass)
        assertEquals(1, JsonPatcher.extractGlassValue(enabled.patchedJson))
        assertTrue(enabled.patchedJson.contains("\"style_id\":\"s7-4x4\""))

        val reverted = JsonPatcher.patchGlass(enabled.patchedJson, enable = false).getOrThrow()
        assertEquals(0, JsonPatcher.extractGlassValue(reverted.patchedJson))
    }

    @Test
    fun refusesMalformedJson() {
        assertTrue(JsonPatcher.patchGlass("{bad json", true).isFailure)
        assertTrue(JsonPatcher.patchGlass("null", true).isFailure)
    }
}
