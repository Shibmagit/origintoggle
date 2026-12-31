package com.shibmagit.origintoggle

import com.shibmagit.origintoggle.core.catalog.JsonPatcher
import com.shibmagit.origintoggle.core.model.ClockLayoutPreset
import com.shibmagit.origintoggle.core.model.ClockStudioConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonPatcherTest {

    private val realLockJson = """{"info_widget":{"info_type":"com.vivo.systemuiplugin/none","slogan":""},"style_id":22,"time_view":{"clock_font":{"font_id":"7","font_weight":600},"front_type":1,"glass":0,"style_id":"s7-4x4"},"version":3}"""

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
    fun formatsArgbHexAccurately() {
        assertEquals("#87ffffff", JsonPatcher.formatArgbHex(53, "FFFFFF"))
        assertEquals("#66ffdcb8", JsonPatcher.formatArgbHex(40, "#FFDCB8"))
        assertEquals("#ff000000", JsonPatcher.formatArgbHex(100, "000000"))
    }

    @Test
    fun appliesClockStudioAndPreservesFrontType() {
        val patched = JsonPatcher.applyClockStudioConfig(
            rawJson = realLockJson,
            config = ClockStudioConfig(
                layout = ClockLayoutPreset.S8_STACKED,
                opacityPercent = 53,
                mainColorHex = "FFFFFF",
                subColorHex = "FFDCB8"
            )
        ).getOrThrow()

        assertEquals("s8-2x5", JsonPatcher.extractStyleId(patched))
        assertTrue(patched.contains("\"front_type\":1"))
        assertTrue(patched.contains("\"font_id\":\"6\""))
        assertTrue(patched.contains("vivoSansClockHAVF.ttf"))
        assertTrue(patched.contains("#87ffffff"))
        assertTrue(patched.contains("#87ffdcb8"))
        assertTrue(patched.contains("\"type_id\":-4"))
    }

    @Test
    fun refusesMalformedJson() {
        assertTrue(JsonPatcher.patchGlass("{bad json", true).isFailure)
        assertTrue(JsonPatcher.patchGlass("null", true).isFailure)
    }
}
