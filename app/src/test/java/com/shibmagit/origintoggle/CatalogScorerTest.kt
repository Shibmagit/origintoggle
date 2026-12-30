package com.shibmagit.origintoggle

import com.shibmagit.origintoggle.core.catalog.CatalogScorer
import com.shibmagit.origintoggle.core.catalog.ProbeSnapshot
import com.shibmagit.origintoggle.core.model.CapabilityStatus
import com.shibmagit.origintoggle.core.model.FeatureCategory
import com.shibmagit.origintoggle.core.model.FeatureDefinition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogScorerTest {

    private val z10xSnapshot = ProbeSnapshot(
        props = mapOf(
            "ro.product.brand" to "iQOO",
            "ro.vivo.product.release.name" to "iQOO Z10x 5G",
            "ro.product.model.bbk" to "PD2445F_EX",
            "ro.build.display.id" to "PD2445F_EX_A_16.1.20.1.W30",
            "ro.iqoo.os.build.display.id" to "OriginOS 6",
            "ro.build.version.release" to "16",
            "ro.system.vivo.tierlevel" to "3",
            "ro.surface_flinger.supports_background_blur" to "1",
            "persist.vivo.phone.panel_type" to "tft",
            "persist.vivo.game_bypass_charge_support" to "1",
            "ro.vivo.vivo4dgamevib.enable" to "1"
        ),
        systemSettings = mapOf(
            "peak_refresh_rate" to "120.0",
            "min_refresh_rate" to "120.0",
            "island_music_card_show" to "0",
            "realtime_blur_state" to "null"
        ),
        secureSettings = mapOf(
            "vivo_rms_active_request_reason" to "reqFps:in.sunilpaulmathew.ashell/in.sunilpaulmathew.ashell.activities.aShellActivity|60",
            "superx_notification_com_vivo_smartshot" to "0",
            "superx_notification_com_vivo_share" to "1",
            "superx_notification_com_android_BBKClock" to "1"
        ),
        globalSettings = mapOf(
            "disable_window_blurs" to "0",
            "window_animation_scale" to "1.0"
        ),
        displayDump = "supportedRefreshRates [120.00001, 90.0, 60.0]"
    )

    @Test
    fun buildsRealZ10xProfileAndParsesRmsThrottle() {
        val profile = CatalogScorer.buildDeviceProfile(z10xSnapshot)
        assertEquals("iQOO Z10x 5G", profile.model)
        assertTrue(profile.isOriginOs)
        assertTrue(profile.isLcd)
        assertTrue(profile.sfSupportsBlur)
        assertTrue(profile.bypassChargeSupported)
        assertEquals("3", profile.tierLevel)
        assertEquals("in.sunilpaulmathew.ashell", profile.rmsThrottledApp)
        assertEquals("60", profile.rmsThrottledFps)
        assertEquals(listOf(60, 90, 120), profile.supportedHzModes)
    }

    @Test
    fun locksAmoledAodOnLcdAndReadOnlyTierProp() {
        val profile = CatalogScorer.buildDeviceProfile(z10xSnapshot)
        val aod = FeatureDefinition(
            id = "aod", title = "AOD", description = "", category = FeatureCategory.DISPLAY_GAMING,
            namespace = "secure", key = "doze_always_on", onValue = "1", offValue = "0", lcdBlocked = true
        )
        val tier = FeatureDefinition(
            id = "tier", title = "Tier", description = "", category = FeatureCategory.BLUR_GLASS,
            namespace = "prop", key = "ro.system.vivo.tierlevel", onValue = "1", offValue = "3", readOnlyProp = true
        )
        assertEquals(CapabilityStatus.LOCKED, CatalogScorer.evaluate(aod, z10xSnapshot, profile, emptySet()).status)
        assertEquals(CapabilityStatus.LOCKED, CatalogScorer.evaluate(tier, z10xSnapshot, profile, emptySet()).status)
    }

    @Test
    fun discoversDynamicSuperXKeys() {
        val known = listOf(
            FeatureDefinition(
                id = "ss", title = "Smartshot", description = "", category = FeatureCategory.ISLAND,
                namespace = "secure", key = "superx_notification_com_vivo_smartshot", onValue = "1", offValue = "0"
            )
        )
        val discovered = CatalogScorer.discoverDynamicSuperX(known, z10xSnapshot)
        assertEquals(2, discovered.size)
        assertTrue(discovered.all { it.dynamic })
    }
}
