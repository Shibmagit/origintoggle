package com.shibmagit.origintoggle.feature.inspector

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibmagit.origintoggle.core.designsystem.LocalStyleTokens
import com.shibmagit.origintoggle.core.designsystem.PrimaryButton
import com.shibmagit.origintoggle.core.designsystem.ScreenTitleHeader
import com.shibmagit.origintoggle.core.designsystem.SectionHeader
import com.shibmagit.origintoggle.core.designsystem.StyledBadge
import com.shibmagit.origintoggle.core.designsystem.StyledCard
import com.shibmagit.origintoggle.core.model.DeviceProfile
import com.shibmagit.origintoggle.core.model.FeatureState

@Composable
fun InspectorScreen(
    profile: DeviceProfile,
    superXFeatures: List<FeatureState>,
    onRefresh: () -> Unit
) {
    val t = LocalStyleTokens.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(t.sectionSpacing)
    ) {
        item {
            ScreenTitleHeader(
                title = "Inspector",
                subtitle = "Live hardware, refresh rate & OriginOS diagnostics",
                badge = if (profile.isOriginOs) "ORIGINOS" else "ANDROID"
            )
        }

        // Refresh Rate & RMS Throttle Card
        item {
            SectionHeader(title = "Refresh Rate & RMS")
        }
        item {
            StyledCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Configured Range",
                            color = t.textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "${profile.minRefreshRateSetting} – ${profile.peakRefreshRateSetting} Hz",
                            color = t.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = t.displayFont
                        )
                    }
                    PrimaryButton(text = "Refresh", onClick = onRefresh, outlined = true)
                }
                if (profile.supportedHzModes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        profile.supportedHzModes.forEach { hz ->
                            StyledBadge(text = "$hz Hz", color = t.primary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (profile.rmsThrottleReason.isNotBlank()) {
                        "Last RMS request: ${profile.rmsThrottledApp.ifBlank { "unknown" }} @ ${profile.rmsThrottledFps.ifBlank { "?" }} Hz"
                    } else {
                        "No active Vivo RMS frame-rate clamp reported."
                    },
                    color = if (profile.rmsThrottledFps == "60") t.warning else t.textSecondary,
                    fontSize = 12.sp,
                    fontFamily = t.monoFont
                )
            }
        }

        // Hardware Capabilities Matrix
        item {
            SectionHeader(title = "Hardware & Firmware Matrix")
        }
        item {
            StyledCard {
                CapabilityRow("SurfaceFlinger Blur", if (profile.sfSupportsBlur) "Supported" else "Disabled", profile.sfSupportsBlur)
                Spacer(Modifier.height(10.dp))
                CapabilityRow("Bypass Charging", if (profile.bypassChargeSupported) "Supported" else "Unknown / Off", profile.bypassChargeSupported)
                Spacer(Modifier.height(10.dp))
                CapabilityRow("4D Game Vibration", if (profile.game4dVibSupported) "Supported" else "No", profile.game4dVibSupported)
                Spacer(Modifier.height(10.dp))
                CapabilityRow("AI PQ / HDR Hardware", if (profile.aiPqSupported) "Supported" else "Disabled in vendor", profile.aiPqSupported)
                Spacer(Modifier.height(10.dp))
                CapabilityRow("Display Panel", profile.panelType + if (profile.isLcd) " (LCD)" else "", !profile.isLcd)
                Spacer(Modifier.height(10.dp))
                CapabilityRow("Low-RAM Trim Flag", if (profile.lowRamTrim) "Active" else "Off", !profile.lowRamTrim)
                Spacer(Modifier.height(10.dp))
                CapabilityRow("OriginOS Tier Level", "Tier ${profile.tierLevel} (ro.*)", profile.tierLevel == "1")
            }
        }

        // Build Info
        item {
            SectionHeader(title = "Build Details")
        }
        item {
            StyledCard {
                InfoRow("Model", "${profile.brand} ${profile.model}")
                Spacer(Modifier.height(6.dp))
                InfoRow("Device Code", profile.deviceName.ifBlank { "—" })
                Spacer(Modifier.height(6.dp))
                InfoRow("Build", profile.buildDisplay.ifBlank { "—" })
                Spacer(Modifier.height(6.dp))
                InfoRow("Security Patch", profile.securityPatch.ifBlank { "—" })
            }
        }

        // Discovered SuperX Capsules
        item {
            SectionHeader(title = "Discovered SuperX Capsules", trailing = "${superXFeatures.size}")
        }
        item {
            StyledCard {
                if (superXFeatures.isEmpty()) {
                    Text(
                        text = "Connect Shizuku and tap Refresh to auto-discover superx_notification_* capsules on your build.",
                        color = t.textSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        superXFeatures.forEach { f ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = f.definition.key.removePrefix("superx_notification_"),
                                    color = t.textPrimary,
                                    fontSize = 12.sp,
                                    fontFamily = t.monoFont,
                                    modifier = Modifier.weight(1f)
                                )
                                StyledBadge(
                                    text = if (f.isEnabled) "ON" else "OFF",
                                    color = if (f.isEnabled) t.success else t.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CapabilityRow(label: String, value: String, positive: Boolean) {
    val t = LocalStyleTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = t.textSecondary, fontSize = 13.sp, fontFamily = t.displayFont)
        StyledBadge(text = value, color = if (positive) t.success else t.warning)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val t = LocalStyleTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = t.textMuted, fontSize = 12.sp, fontFamily = t.monoFont)
        Text(text = value, color = t.textPrimary, fontSize = 12.sp, fontFamily = t.monoFont, fontWeight = FontWeight.Medium)
    }
}
