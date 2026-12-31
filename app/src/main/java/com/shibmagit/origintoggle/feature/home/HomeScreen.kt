package com.shibmagit.origintoggle.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibmagit.origintoggle.R
import com.shibmagit.origintoggle.core.designsystem.LocalStyleTokens
import com.shibmagit.origintoggle.core.designsystem.SectionHeader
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
    val connected = shizukuState is ShizukuState.Connected

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand Header + integrated Shizuku Status Pill
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .border(0.75.dp, t.border, RoundedCornerShape(11.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_art),
                            contentDescription = "OriginToggle",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(scaleX = 1.24f, scaleY = 1.24f)
                        )
                    }
                    Column {
                        Text(
                            text = if (t.useUppercaseLabels) "ORIGINTOGGLE" else "OriginToggle",
                            color = t.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = t.displayFont
                        )
                        Text(
                            text = "${t.style.displayName} theme",
                            color = t.textMuted,
                            fontSize = 11.sp,
                            fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont
                        )
                    }
                }

                // Compact interactive Shizuku Pill
                val pillColor = if (connected) t.success else t.warning
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillColor.copy(alpha = 0.16f))
                        .border(1.dp, pillColor.copy(alpha = 0.45f), CircleShape)
                        .clickable {
                            when (shizukuState) {
                                ShizukuState.PermissionRequired -> onRequestShizuku()
                                else -> onRefreshProbe()
                            }
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(pillColor)
                    )
                    Text(
                        text = when (shizukuState) {
                            is ShizukuState.Connected -> if (isProbing) "PROBING" else "SHIZUKU"
                            ShizukuState.PermissionRequired -> "GRANT"
                            ShizukuState.NotRunning -> "START"
                            ShizukuState.NotInstalled -> "MISSING"
                            else -> "WAIT"
                        },
                        color = pillColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = t.monoFont
                    )
                }
            }
        }

        // Combined Device Hero Card (clean & compact!)
        item {
            StyledCard(tinted = connected, padding = 15.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(t.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = t.primary, modifier = Modifier.size(21.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.model,
                                color = t.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = t.displayFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile.osDisplay} · Android ${profile.androidVersion}",
                                color = t.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = t.displayFont,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(t.surface)
                            .border(1.dp, t.border, CircleShape)
                            .clickable(onClick = onRefreshProbe),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Re-probe device",
                            tint = t.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(11.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StyledBadge(
                        text = "Tier ${profile.tierLevel}",
                        color = if (profile.tierLevel == "3") t.warning else t.primary
                    )
                    StyledBadge(text = profile.panelType, color = t.accentSecondary)
                    StyledBadge(
                        text = if (profile.sfSupportsBlur) "SF Blur" else "No Blur",
                        color = if (profile.sfSupportsBlur) t.success else t.textMuted
                    )
                }
                if (profile.buildDisplay.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = profile.buildDisplay,
                        color = t.textMuted,
                        fontSize = 10.sp,
                        fontFamily = t.monoFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Single Clean 4-Column Stat Strip (all visible above the fold!)
        item {
            StyledCard(padding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CompactMetric("Active", activeCount.toString(), t.success, Modifier.weight(1f))
                    CompactMetric("Ready", readyCount.toString(), t.primary, Modifier.weight(1f))
                    CompactMetric("Pending", pendingRebootCount.toString(), t.warning, Modifier.weight(1f))
                    CompactMetric(
                        label = if (resetCount > 0) "Reset" else "Locked",
                        value = (if (resetCount > 0) resetCount else lockedCount).toString(),
                        accent = if (resetCount > 0) t.danger else t.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Presets (now fully visible above the fold!)
        item {
            SectionHeader(title = "Quick Presets", trailing = "Silent · Backed up")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                PresetCard("Visual", "1.0x Fluid", Icons.Rounded.AutoAwesome, { onApplyPreset("visual") }, Modifier.weight(1f))
                PresetCard("Snappy", "0.5x Fast", Icons.Rounded.Bolt, { onApplyPreset("snappy") }, Modifier.weight(1f))
                PresetCard("Stock", "Revert all", Icons.Rounded.Restore, { onApplyPreset("stock") }, Modifier.weight(1f))
            }
        }

        // Featured Verified Shortcut
        item {
            StyledCard(onClick = { onOpenTab(NavTab.TWEAKS) }, padding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(t.success.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = t.success, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Liquid-Glass Clock Studio",
                            color = t.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = t.displayFont
                        )
                        Text(
                            text = "Verified s7 / s8 / s9 translucent lock clocks",
                            color = t.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = t.textMuted)
                }
            }
        }

        // Conditional RMS Throttle Warning
        if (profile.rmsThrottledFps == "60" && profile.minRefreshRateSetting.startsWith("120")) {
            item {
                StyledCard(onClick = { onOpenTab(NavTab.INSPECTOR) }, padding = 13.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = t.warning, modifier = Modifier.size(18.dp))
                        Text(
                            text = "RMS clamped ${profile.rmsThrottledApp.substringAfterLast('.').ifBlank { "app" }} to 60 Hz",
                            color = t.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = t.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetric(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val t = LocalStyleTokens.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = value,
            color = t.textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = t.displayFont
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = if (t.useUppercaseLabels) label.uppercase() else label,
                color = t.textMuted,
                fontSize = 10.sp,
                fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont,
                maxLines = 1
            )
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
        Icon(icon, contentDescription = title, tint = t.primary, modifier = Modifier.size(19.dp))
        Spacer(Modifier.height(7.dp))
        Text(
            text = if (t.useUppercaseLabels) title.uppercase() else title,
            color = t.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = t.displayFont,
            maxLines = 1
        )
        Text(
            text = subtitle,
            color = t.textMuted,
            fontSize = 10.sp,
            fontFamily = t.monoFont,
            maxLines = 1
        )
    }
}
