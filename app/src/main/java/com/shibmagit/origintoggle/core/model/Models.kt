package com.shibmagit.origintoggle.core.model

import kotlinx.serialization.Serializable

enum class UiStyle(val displayName: String, val tagline: String) {
    MATERIAL3("Material 3", "Expressive tonal depth & dynamic color"),
    ORIGIN_OS("OriginOS", "Layered frosted glass & specular highlights"),
    PIXEL_OS("Pixel OS", "Clean pastel rhythm & spacious pills"),
    NOTHING_OS("Nothing OS", "Stark monochrome, dot-matrix & thin borders")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class NavTab(val label: String) {
    HOME("Home"),
    TWEAKS("Tweaks"),
    INSPECTOR("Inspector"),
    VAULT("Vault"),
    STYLES("Styles")
}

@Serializable
enum class FeatureCategory(val label: String) {
    BLUR_GLASS("Blur & Glass"),
    MOTION("Motion & Animations"),
    ISLAND("Origin Island & SuperX"),
    SMART_MULTIWINDOW("Smart & Multi-Window"),
    DISPLAY_GAMING("Display & Gaming"),
    UNIVERSAL("Universal Android")
}

@Serializable
enum class RiskLevel(val label: String) {
    LOW("Low risk"),
    MEDIUM("Medium"),
    HIGH("Locked / Caution")
}

@Serializable
enum class FeatureKind {
    SETTING,
    JSON_GLASS_PATCH
}

enum class CapabilityStatus(val label: String) {
    READY("Ready"),
    EXPERIMENTAL("Experimental"),
    ACTIVE("Active"),
    LOCKED("Locked"),
    UNAVAILABLE("Not Found")
}

enum class PersistenceStatus(val label: String) {
    PENDING_REBOOT("Pending reboot"),
    VERIFIED("Stuck"),
    RESET_BY_OS("Reset by OS"),
    MODIFIED_EXTERNALLY("Changed")
}

@Serializable
data class FeatureDefinition(
    val id: String,
    val title: String,
    val description: String,
    val category: FeatureCategory,
    val namespace: String,
    val key: String,
    val onValue: String,
    val offValue: String,
    val kind: FeatureKind = FeatureKind.SETTING,
    val originOnly: Boolean = false,
    val experimental: Boolean = false,
    val rebootRequired: Boolean = false,
    val risk: RiskLevel = RiskLevel.LOW,
    val requireKeyExists: Boolean = false,
    val requirePackage: String? = null,
    val requireSfBlur: Boolean = false,
    val lcdBlocked: Boolean = false,
    val readOnlyProp: Boolean = false,
    val note: String = "",
    val dynamic: Boolean = false,
    val valueType: String = "string",
    val reloadPackage: String? = null,
    val verifiedOnZ10x: Boolean = false
)

enum class ClockLayoutPreset(
    val styleId: String,
    val label: String,
    val fontId: String,
    val fontPath: String,
    val align: Int,
    val colCount: Int,
    val rowCount: Int,
    val unfoldStartCol: Int,
    val stacked: Boolean
) {
    S7_WIDE(
        styleId = "s7-4x4",
        label = "Wide Serif",
        fontId = "7",
        fontPath = "/system/fonts/vivoSansClockHASerifVF.ttf",
        align = 2,
        colCount = 4,
        rowCount = 4,
        unfoldStartCol = 2,
        stacked = false
    ),
    S8_STACKED(
        styleId = "s8-2x5",
        label = "Stacked Sans",
        fontId = "6",
        fontPath = "/system/fonts/vivoSansClockHAVF.ttf",
        align = 0,
        colCount = 2,
        rowCount = 5,
        unfoldStartCol = 0,
        stacked = true
    ),
    S9_STACKED(
        styleId = "s9-2x5",
        label = "Stacked Alt",
        fontId = "6",
        fontPath = "/system/fonts/vivoSansClockHAVF.ttf",
        align = 0,
        colCount = 2,
        rowCount = 5,
        unfoldStartCol = 0,
        stacked = true
    )
}

data class ClockStudioConfig(
    val layout: ClockLayoutPreset = ClockLayoutPreset.S8_STACKED,
    val opacityPercent: Int = 53,
    val mainColorHex: String = "FFFFFF",
    val subColorHex: String = "FFDCB8"
)

data class FeatureState(
    val definition: FeatureDefinition,
    val currentValue: String?,
    val isEnabled: Boolean,
    val status: CapabilityStatus,
    val statusReason: String,
    val hasBackup: Boolean = false,
    val persistenceStatus: PersistenceStatus? = null
)

data class DeviceProfile(
    val brand: String = "Android",
    val model: String = "Probing…",
    val deviceName: String = "",
    val buildDisplay: String = "",
    val osDisplay: String = "",
    val androidVersion: String = "",
    val securityPatch: String = "",
    val isOriginOs: Boolean = false,
    val tierLevel: String = "Unknown",
    val panelType: String = "Unknown",
    val isLcd: Boolean = false,
    val lowRamTrim: Boolean = false,
    val sfSupportsBlur: Boolean = false,
    val bypassChargeSupported: Boolean = false,
    val game4dVibSupported: Boolean = false,
    val aiPqSupported: Boolean = false,
    val peakRefreshRateSetting: String = "—",
    val minRefreshRateSetting: String = "—",
    val rmsThrottleReason: String = "",
    val rmsThrottledApp: String = "",
    val rmsThrottledFps: String = "",
    val supportedHzModes: List<Int> = emptyList(),
    val animationScale: String = "1.0"
)

@Serializable
data class BackupEntry(
    val featureId: String,
    val title: String,
    val namespace: String,
    val key: String,
    val previousValue: String?,
    val targetValue: String,
    val timestampMs: Long,
    val rebootRequired: Boolean,
    val kind: FeatureKind = FeatureKind.SETTING
)

data class VaultItem(
    val entry: BackupEntry,
    val liveValue: String?,
    val persistence: PersistenceStatus
)

enum class AnimationPreset(val label: String, val scale: String, val subtitle: String) {
    FLUID("Fluid", "1.0", "Stock elastic motion"),
    SNAPPY("Snappy", "0.5", "Faster transitions"),
    INSTANT("Instant", "0.0", "No transition delay")
}

sealed interface ShizukuState {
    data object Checking : ShizukuState
    data object NotInstalled : ShizukuState
    data object NotRunning : ShizukuState
    data object PermissionRequired : ShizukuState
    data object Binding : ShizukuState
    data class Connected(val shellUid: Int) : ShizukuState
    data class Error(val message: String) : ShizukuState
}
