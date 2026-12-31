package com.shibmagit.origintoggle.core.catalog

import android.content.Context
import android.os.Build
import com.shibmagit.origintoggle.core.model.CapabilityStatus
import com.shibmagit.origintoggle.core.model.DeviceProfile
import com.shibmagit.origintoggle.core.model.FeatureCategory
import com.shibmagit.origintoggle.core.model.FeatureDefinition
import com.shibmagit.origintoggle.core.model.FeatureKind
import com.shibmagit.origintoggle.core.model.FeatureState
import com.shibmagit.origintoggle.core.model.RiskLevel
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
private data class CatalogFile(
    val version: Int = 1,
    val features: List<FeatureDefinition> = emptyList()
)

data class ProbeSnapshot(
    val props: Map<String, String> = emptyMap(),
    val systemSettings: Map<String, String> = emptyMap(),
    val secureSettings: Map<String, String> = emptyMap(),
    val globalSettings: Map<String, String> = emptyMap(),
    val enabledPackages: Set<String> = emptySet(),
    val displayDump: String = ""
) {
    fun valueOf(namespace: String, key: String): String? = when (namespace) {
        "system" -> systemSettings[key]?.takeUnless { it == "null" }
        "secure" -> secureSettings[key]?.takeUnless { it == "null" }
        "global" -> globalSettings[key]?.takeUnless { it == "null" }
        "prop" -> props[key]
        else -> null
    }

    fun hasKey(namespace: String, key: String): Boolean = when (namespace) {
        "system" -> systemSettings.containsKey(key)
        "secure" -> secureSettings.containsKey(key)
        "global" -> globalSettings.containsKey(key)
        "prop" -> props.containsKey(key)
        else -> false
    }
}

object CatalogScorer {

    fun parseRmsReason(raw: String?): Pair<String, String> {
        if (raw.isNullOrBlank()) return "" to ""
        // Example: reqFps:in.sunilpaulmathew.ashell/...Activity|60
        val afterPrefix = raw.substringAfter("reqFps:", raw)
        val appPart = afterPrefix.substringBefore("/").substringBefore("|")
        val fpsPart = afterPrefix.substringAfter("|", "")
        return appPart to fpsPart
    }

    fun parseSupportedHz(displayDump: String): List<Int> {
        val m = Regex("supportedRefreshRates\\s*\\[([^\\]]+)]").find(displayDump)
        if (m != null) {
            return m.groupValues[1]
                .split(',')
                .mapNotNull { it.trim().toFloatOrNull()?.roundToInt() }
                .distinct()
                .sorted()
        }
        val fpsMatches = Regex("fps=([0-9]+\\.[0-9]+)").findAll(displayDump)
            .mapNotNull { it.groupValues[1].toFloatOrNull()?.roundToInt() }
            .distinct()
            .sorted()
            .toList()
        return fpsMatches
    }

    fun buildDeviceProfile(snapshot: ProbeSnapshot): DeviceProfile {
        val p = snapshot.props
        val brand = p["ro.product.brand"].orEmpty().ifBlank { Build.BRAND.orEmpty().ifBlank { "Android" } }
        val model = p["ro.vivo.product.release.name"]
            ?: p["ro.product.model"]
            ?: Build.MODEL.orEmpty().ifBlank { "Unknown Device" }
        val deviceName = p["ro.product.model.bbk"] ?: p["ro.product.device"] ?: Build.DEVICE.orEmpty()
        val buildDisplay = p["ro.build.display.id"] ?: Build.DISPLAY.orEmpty()
        val androidVer = p["ro.build.version.release"] ?: Build.VERSION.RELEASE.orEmpty()
        val securityPatch = p["ro.build.version.security_patch"] ?: Build.VERSION.SECURITY_PATCH.orEmpty()
        val osDisplay = p["ro.iqoo.os.build.display.id"]
            ?: p["ro.vivo.os.build.display.id"]
            ?: "Android $androidVer".trim()
        val isOriginOs = osDisplay.contains("OriginOS", ignoreCase = true) ||
            p.keys.any { it.startsWith("ro.vivo.os") }
        val panelType = p["persist.vivo.phone.panel_type"].orEmpty().ifBlank { "Unknown" }
        val isLcd = panelType.equals("tft", true) ||
            panelType.contains("lcd", true) ||
            p["persist.vivo.phone.super_lcd"].equals("true", true)
        val tier = p["ro.system.vivo.tierlevel"] ?: (if (isOriginOs) "Unknown" else "N/A")
        val sfBlur = p["ro.surface_flinger.supports_background_blur"] == "1" ||
            p["ro.surface_flinger.supports_background_blur"].equals("true", true)
        val bypassCharge = p["persist.vivo.game_bypass_charge_support"] == "1"
        val game4d = p["ro.vivo.vivo4dgamevib.enable"] == "1"
        val aiPq = p["ro.vendor.pq.mtk_ai_scence_pq_support"] == "1" ||
            p["ro.vendor.pq.mtk_ai_hdr_model_dq"] == "1"
        val rmsRaw = snapshot.secureSettings["vivo_rms_active_request_reason"].orEmpty()
        val (rmsApp, rmsFps) = parseRmsReason(rmsRaw)

        return DeviceProfile(
            brand = brand,
            model = model,
            deviceName = deviceName,
            buildDisplay = buildDisplay,
            osDisplay = osDisplay,
            androidVersion = androidVer,
            securityPatch = securityPatch,
            isOriginOs = isOriginOs,
            tierLevel = tier,
            panelType = panelType.uppercase(),
            isLcd = isLcd,
            lowRamTrim = p["persist.vivo.opsz.lowram"].equals("true", true),
            sfSupportsBlur = sfBlur,
            bypassChargeSupported = bypassCharge,
            game4dVibSupported = game4d,
            aiPqSupported = aiPq,
            peakRefreshRateSetting = snapshot.systemSettings["peak_refresh_rate"] ?: "—",
            minRefreshRateSetting = snapshot.systemSettings["min_refresh_rate"] ?: "—",
            rmsThrottleReason = rmsRaw,
            rmsThrottledApp = rmsApp,
            rmsThrottledFps = rmsFps,
            supportedHzModes = parseSupportedHz(snapshot.displayDump),
            animationScale = snapshot.globalSettings["window_animation_scale"] ?: "1.0"
        )
    }

    fun discoverDynamicSuperX(
        baseDefinitions: List<FeatureDefinition>,
        snapshot: ProbeSnapshot
    ): List<FeatureDefinition> {
        val knownKeys = baseDefinitions.map { it.key }.toSet()
        return snapshot.secureSettings.keys
            .filter { it.startsWith("superx_notification_") && it !in knownKeys }
            .sorted()
            .map { fullKey ->
                val rawPkg = fullKey.removePrefix("superx_notification_")
                val friendly = rawPkg
                    .substringAfterLast('.')
                    .substringAfterLast('_')
                    .replaceFirstChar { it.uppercase() }
                FeatureDefinition(
                    id = "dyn_$fullKey",
                    title = "SuperX Capsule: $friendly",
                    description = "Auto-discovered Origin Island / SuperX notification switch for $rawPkg.",
                    category = FeatureCategory.ISLAND,
                    namespace = "secure",
                    key = fullKey,
                    onValue = "1",
                    offValue = "0",
                    originOnly = true,
                    experimental = false,
                    rebootRequired = false,
                    risk = RiskLevel.LOW,
                    requireKeyExists = true,
                    note = "Dynamically detected in secure settings on your build.",
                    dynamic = true
                )
            }
    }

    fun evaluate(
        definition: FeatureDefinition,
        snapshot: ProbeSnapshot,
        profile: DeviceProfile,
        backedUpIds: Set<String>
    ): FeatureState {
        val currentRaw = snapshot.valueOf(definition.namespace, definition.key)
        val hasBackup = definition.id in backedUpIds

        if (definition.readOnlyProp) {
            return FeatureState(
                definition = definition,
                currentValue = currentRaw,
                isEnabled = false,
                status = CapabilityStatus.LOCKED,
                statusReason = "Read-only ro.* property (requires root / unlocked bootloader).",
                hasBackup = hasBackup
            )
        }

        if (definition.lcdBlocked && profile.isLcd) {
            return FeatureState(
                definition = definition,
                currentValue = currentRaw,
                isEnabled = false,
                status = CapabilityStatus.LOCKED,
                statusReason = "Hardware locked: ${profile.panelType} LCD cannot light individual pixels.",
                hasBackup = hasBackup
            )
        }

        if (definition.originOnly && !profile.isOriginOs) {
            return FeatureState(
                definition = definition,
                currentValue = currentRaw,
                isEnabled = false,
                status = CapabilityStatus.UNAVAILABLE,
                statusReason = "OriginOS / Vivo firmware not detected.",
                hasBackup = hasBackup
            )
        }

        if (definition.requireSfBlur && !profile.sfSupportsBlur) {
            return FeatureState(
                definition = definition,
                currentValue = currentRaw,
                isEnabled = false,
                status = CapabilityStatus.LOCKED,
                statusReason = "SurfaceFlinger reports no background blur support.",
                hasBackup = hasBackup
            )
        }

        if (definition.requirePackage != null && snapshot.enabledPackages.isNotEmpty() &&
            definition.requirePackage !in snapshot.enabledPackages
        ) {
            return FeatureState(
                definition = definition,
                currentValue = currentRaw,
                isEnabled = false,
                status = CapabilityStatus.UNAVAILABLE,
                statusReason = "Required package ${definition.requirePackage} not installed.",
                hasBackup = hasBackup
            )
        }

        if (definition.requireKeyExists && snapshot.systemSettings.isNotEmpty() &&
            !snapshot.hasKey(definition.namespace, definition.key)
        ) {
            return FeatureState(
                definition = definition,
                currentValue = null,
                isEnabled = false,
                status = CapabilityStatus.UNAVAILABLE,
                statusReason = "Key not present in ${definition.namespace} table on this ROM.",
                hasBackup = hasBackup
            )
        }

        val (effectiveCurrent, isEnabled) = if (definition.kind == FeatureKind.JSON_GLASS_PATCH) {
            val glass = JsonPatcher.extractGlassValue(currentRaw)
            (glass?.toString() ?: "?") to (glass == 1)
        } else {
            val enabled = currentRaw == definition.onValue ||
                (definition.onValue == "120.0" && currentRaw?.toFloatOrNull()?.let { it >= 119f } == true)
            currentRaw to enabled
        }

        val status = when {
            isEnabled -> CapabilityStatus.ACTIVE
            definition.experimental -> CapabilityStatus.EXPERIMENTAL
            else -> CapabilityStatus.READY
        }

        val reason = when (status) {
            CapabilityStatus.ACTIVE -> "Enabled on your device."
            CapabilityStatus.EXPERIMENTAL -> if (profile.tierLevel == "3") {
                "Flag present; Tier 3 SystemUI may override — check after reboot."
            } else {
                "Safe to test — verify effect after reboot."
            }
            CapabilityStatus.READY -> "Supported flag currently disabled."
            CapabilityStatus.LOCKED -> "Locked by hardware or read-only ROM property."
            CapabilityStatus.UNAVAILABLE -> "Not available on this device/ROM."
        }

        return FeatureState(
            definition = definition,
            currentValue = effectiveCurrent,
            isEnabled = isEnabled,
            status = status,
            statusReason = reason,
            hasBackup = hasBackup
        )
    }
}

class CatalogRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    fun loadDefinitions(): List<FeatureDefinition> {
        val text = context.assets.open("catalog/features.json")
            .bufferedReader()
            .use { it.readText() }
        return json.decodeFromString<CatalogFile>(text).features
    }
}
