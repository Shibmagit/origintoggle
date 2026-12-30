package com.shibmagit.origintoggle.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibmagit.origintoggle.core.designsystem.LocalStyleTokens
import com.shibmagit.origintoggle.core.designsystem.PrimaryButton
import com.shibmagit.origintoggle.core.designsystem.ScreenTitleHeader
import com.shibmagit.origintoggle.core.designsystem.SectionHeader
import com.shibmagit.origintoggle.core.designsystem.StatTile
import com.shibmagit.origintoggle.core.designsystem.StyledBadge
import com.shibmagit.origintoggle.core.designsystem.StyledCard
import com.shibmagit.origintoggle.core.model.CapabilityStatus
import com.shibmagit.origintoggle.core.model.DeviceProfile
import com.shibmagit.origintoggle.core.model.FeatureState
import com.shibmagit.origintoggle.core.model.NavTab
import com.shibmagit.origintoggle.core.model.PersistenceStatus
import com.shibmagit.origintoggle.core.model.ShizukuState
import com.shibmagit.origintoggle.core.model.UiStyle
import com.shibmagit.origintoggle.core.model.VaultItem

@Composable
fun HomeScreen(
    shizukuState: ShizukuState,
    profile: DeviceProfile,
    features: List<FeatureState>,
    vaultItems: List<VaultItem>,
    isProbing: Boolean,
    onRequestShizuku: () -> Unit,
    onRefreshProbe: () -> Unit,
    onApplyPreset: (String) -> Unit,
    onOpenTab: (NavTab) -> Unit
) {
    val t = LocalStyleTokens.current
    val readyCount = features.count { it.status == CapabilityStatus.READY || it.status == CapabilityStatus.EXPERIMENTAL }
    val activeCount = features.count { it.status == CapabilityStatus.ACTIVE }
    val lockedCount = features.count { it.status == CapabilityStatus.LOCKED }
    val pendingRebootCount = vaultItems.count { it.persistence == PersistenceStatus.PENDING_REBOOT }
    val resetCount = vaultItems.count { it.persistence == PersistenceStatus.RESET_BY_OS }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(t.sectionSpacing)
    ) {
        item {
            ScreenTitleHeader(
                title = "OriginToggle",
                subtitle = "Probe-first feature lab · ${t.style.displayName}",
                badge = when (shizukuState) {
                    is ShizukuState.Connected -> "SHIZUKU OK"
                    else -> "READ ONLY"
                }
            )
        }

        // Shizuku Connection Card
        item {
            val connected = shizukuState is ShizukuState.Connected
            StyledCard(tinted = connected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (connected) t.success else t.warning)
                        )
                        Column {
                            Text(
                                text = when (shizukuState) {
                                    is ShizukuState.Connected -> "Shizuku Shell Connected"
                                    ShizukuState.NotInstalled -> "Shizuku Not Installed"
                                    ShizukuState.NotRunning -> "Shizuku Not Running"
                                    ShizukuState.PermissionRequired -> "Permission Needed"
                                    ShizukuState.Binding -> "Binding Shell Service…"
                                    ShizukuState.Checking -> "Checking Shizuku…"
                                    is ShizukuState.Error -> "Connection Issue"
                                },
                                color = t.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                fontFamily = t.displayFont
                            )
                            Text(
                                text = when (shizukuState) {
                                    is ShizukuState.Connected -> "UID ${shizukuState.shellUid} · Safe backups enabled"
                                    ShizukuState.NotInstalled -> "Install Shizuku to unlock live toggles"
                                    ShizukuState.NotRunning -> "Start via Wireless Debugging, then refresh"
                                    ShizukuState.PermissionRequired -> "Grant shell access to read & toggle flags"
                                    is ShizukuState.Error -> shizukuState.message
                                    else -> "Probing privilege bridge…"
                                },
                                color = t.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont
                            )
                        }
                    }
                    when (shizukuState) {
                        is ShizukuState.Connected -> PrimaryButton(
                            text = if (isProbing) "…" else "Probe",
                            onClick = onRefreshProbe,
                            outlined = true
                        )
                        ShizukuState.PermissionRequired -> PrimaryButton(
                            text = "Grant",
                            onClick = onRequestShizuku
                        )
                        else -> PrimaryButton(
                            text = "Retry",
                            onClick = onRefreshProbe,
                            outlined = true
                        )
                    }
                }
            }
        }

        // Device Identity Card
        item {
            StyledCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(t.surfaceTinted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = t.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.model,
                            color = t.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = t.displayFont
                        )
                        Text(
                            text = "${profile.osDisplay} · Android ${profile.androidVersion}" +
                                if (profile.deviceName.isNotBlank()) " · ${profile.deviceName}" else "",
                            color = t.textSecondary,
                            fontSize = 12.sp,
                            fontFamily = t.monoFont
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StyledBadge(text = "Tier ${profile.tierLevel}", color = if (profile.tierLevel == "3") t.warning else t.primary)
                    StyledBadge(text = profile.panelType, color = t.accentSecondary)
                    StyledBadge(
                        text = if (profile.sfSupportsBlur) "SF Blur ON" else "No SF Blur",
                        color = if (profile.sfSupportsBlur) t.success else t.textMuted
                    )
                }
                if (profile.buildDisplay.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = profile.buildDisplay,
                        color = t.textMuted,
                        fontSize = 11.sp,
                        fontFamily = t.monoFont
                    )
                }
            }
        }

        // Status Counters
        item {
            SectionHeader(title = "Capability Summary", trailing = "${features.size} rules")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(label = "Active", value = activeCount.toString(), accent = t.success, modifier = Modifier.weight(1f))
                    StatTile(label = "Available", value = readyCount.toString(), accent = t.primary, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(label = "Pending Reboot", value = pendingRebootCount.toString(), accent = t.warning, modifier = Modifier.weight(1f))
                    StatTile(
                        label = if (resetCount > 0) "Reset by OS" else "Locked",
                        value = (if (resetCount > 0) resetCount else lockedCount).toString(),
                        accent = if (resetCount > 0) t.danger else t.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Presets
        item {
            SectionHeader(title = "Quick Presets", trailing = "Backed up first")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PresetCard(
                    title = "Visual",
                    subtitle = "Blur + 1.0x",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = { onApplyPreset("visual") },
                    modifier = Modifier.weight(1f)
                )
                PresetCard(
                    title = "Snappy",
                    subtitle = "Blur + 0.5x",
                    icon = Icons.Rounded.Bolt,
                    onClick = { onApplyPreset("snappy") },
                    modifier = Modifier.weight(1f)
                )
                PresetCard(
                    title = "Stock",
                    subtitle = "Revert all",
                    icon = Icons.Rounded.Restore,
                    onClick = { onApplyPreset("stock") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // RMS Warning Banner if throttled
        if (profile.rmsThrottledFps == "60" && profile.minRefreshRateSetting.startsWith("120")) {
            item {
                StyledCard(onClick = { onOpenTab(NavTab.INSPECTOR) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = t.warning)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "60 Hz App Throttle Detected",
                                color = t.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                fontFamily = t.displayFont
                            )
                            Text(
                                text = "Vivo RMS clamped ${profile.rmsThrottledApp.ifBlank { "last app" }} to 60 Hz even though 120 Hz is enabled.",
                                color = t.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Tier Note
        if (profile.isOriginOs && profile.tierLevel == "3") {
            item {
                StyledCard {
                    Text(
                        text = if (t.useUppercaseLabels) "TIER 3 REALITY CHECK" else "Tier 3 Reality Check",
                        color = t.warning,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = t.monoFont
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your firmware marks ro.system.vivo.tierlevel=3 (read-only without root). " +
                            "OriginToggle safely unlocks every database flag your ROM still honors and flags any that reset after reboot in Vault.",
                        color = t.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalStyleTokens.current
    StyledCard(modifier = modifier, onClick = onClick, padding = 12.dp) {
        Icon(icon, contentDescription = title, tint = t.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (t.useUppercaseLabels) title.uppercase() else title,
            color = t.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = t.displayFont
        )
        Text(
            text = subtitle,
            color = t.textMuted,
            fontSize = 11.sp,
            fontFamily = t.monoFont
        )
    }
}
