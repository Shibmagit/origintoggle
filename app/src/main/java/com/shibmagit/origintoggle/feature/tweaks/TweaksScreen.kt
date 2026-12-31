package com.shibmagit.origintoggle.feature.tweaks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibmagit.origintoggle.core.designsystem.LocalStyleTokens
import com.shibmagit.origintoggle.core.designsystem.MiniPillDivider
import com.shibmagit.origintoggle.core.designsystem.PrimaryButton
import com.shibmagit.origintoggle.core.designsystem.ScreenTitleHeader
import com.shibmagit.origintoggle.core.designsystem.SectionHeader
import com.shibmagit.origintoggle.core.designsystem.StyledBadge
import com.shibmagit.origintoggle.core.designsystem.StyledCard
import com.shibmagit.origintoggle.core.designsystem.StyledChip
import com.shibmagit.origintoggle.core.designsystem.StyledSwitch
import com.shibmagit.origintoggle.core.model.AnimationPreset
import com.shibmagit.origintoggle.core.model.CapabilityStatus
import com.shibmagit.origintoggle.core.model.ClockStudioConfig
import com.shibmagit.origintoggle.core.model.FeatureKind
import com.shibmagit.origintoggle.core.model.FeatureState
import com.shibmagit.origintoggle.core.model.UiStyle

private enum class FilterOption(val label: String) {
    ALL("All"),
    READY("Ready"),
    EXPERIMENTAL("Experimental"),
    ACTIVE("Active"),
    LOCKED("Locked")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TweaksScreen(
    features: List<FeatureState>,
    canWrite: Boolean,
    hasClockBackup: Boolean,
    animationScale: String,
    onToggleFeature: (FeatureState, Boolean) -> Unit,
    onRevertFeature: (FeatureState) -> Unit,
    onApplyAnimationPreset: (AnimationPreset) -> Unit,
    onApplyClockStudio: (ClockStudioConfig) -> Unit,
    onRestoreClockStudio: () -> Unit
) {
    val t = LocalStyleTokens.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FilterOption.ALL) }
    var selectedFeature by remember { mutableStateOf<FeatureState?>(null) }
    var showClockStudio by remember { mutableStateOf(false) }

    val filtered = remember(features, query, filter) {
        features.filter { f ->
            val matchesFilter = when (filter) {
                FilterOption.ALL -> true
                FilterOption.READY -> f.status == CapabilityStatus.READY
                FilterOption.EXPERIMENTAL -> f.status == CapabilityStatus.EXPERIMENTAL
                FilterOption.ACTIVE -> f.status == CapabilityStatus.ACTIVE
                FilterOption.LOCKED -> f.status == CapabilityStatus.LOCKED || f.status == CapabilityStatus.UNAVAILABLE
            }
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                f.definition.title.contains(q, true) ||
                f.definition.description.contains(q, true) ||
                f.definition.key.contains(q, true)
            matchesFilter && matchesQuery
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { it.definition.category }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(t.sectionSpacing)
    ) {
        item {
            ScreenTitleHeader(
                title = "Tweaks",
                subtitle = if (canWrite) "Tap any row for key details & rollback" else "Connect Shizuku to enable toggles",
                badge = "${filtered.size}"
            )
        }

        // Search input
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search keys, blur, island, Hz…", color = t.textMuted, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = t.textMuted) },
                singleLine = true,
                shape = RoundedCornerShape(t.chipRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = t.primary,
                    unfocusedBorderColor = t.border,
                    focusedContainerColor = t.surface,
                    unfocusedContainerColor = t.surface,
                    focusedTextColor = t.textPrimary,
                    unfocusedTextColor = t.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FilterOption.entries) { opt ->
                    StyledChip(
                        text = opt.label,
                        selected = filter == opt,
                        onClick = { filter = opt }
                    )
                }
            }
        }

        // Featured Verified Lock Screen Liquid-Glass Clock Studio
        if (filter == FilterOption.ALL && query.isBlank()) {
            item {
                StyledCard(tinted = true, onClick = { showClockStudio = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Liquid-Glass Clock Studio",
                                color = t.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = t.displayFont
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Switch s7 / s8 / s9 layouts, opacity slider & dual glass colors — keeps Depth safe.",
                                color = t.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                        StyledBadge(text = "Verified", color = t.success)
                    }
                }
            }
            item {
                StyledCard {
                    SectionHeader(title = "Animation Scale", trailing = "${animationScale}x")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimationPreset.entries.forEach { preset ->
                            val selected = animationScale.toFloatOrNull() == preset.scale.toFloatOrNull()
                            StyledChip(
                                text = "${preset.label} ${preset.scale}x",
                                selected = selected,
                                onClick = { if (canWrite) onApplyAnimationPreset(preset) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        grouped.forEach { (category, list) ->
            item(key = "header_${category.name}") {
                SectionHeader(title = category.label, trailing = "${list.size}")
            }
            items(list, key = { it.definition.id }) { state ->
                FeatureRowCard(
                    state = state,
                    canWrite = canWrite,
                    onClick = { selectedFeature = state },
                    onToggle = { next -> onToggleFeature(state, next) }
                )
            }
        }
    }

    if (showClockStudio) {
        LockClockStudioSheet(
            canWrite = canWrite,
            hasClockBackup = hasClockBackup,
            onApply = onApplyClockStudio,
            onRestore = onRestoreClockStudio,
            onDismiss = { showClockStudio = false }
        )
    }

    selectedFeature?.let { feature ->
        val badgeColor = statusColor(feature.status)
        ModalBottomSheet(
            onDismissRequest = { selectedFeature = null },
            containerColor = t.surfaceElevated,
            dragHandle = {
                Column(
                    modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) { MiniPillDivider() }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = feature.definition.title,
                        color = t.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = t.displayFont,
                        modifier = Modifier.weight(1f)
                    )
                    StyledBadge(text = feature.status.label, color = badgeColor)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = feature.definition.description,
                    color = t.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(t.surface, RoundedCornerShape(t.chipRadius))
                        .border(1.dp, t.border, RoundedCornerShape(t.chipRadius))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DetailLine("Key", "${feature.definition.namespace}.${feature.definition.key}")
                    DetailLine("Current", feature.currentValue ?: "unset")
                    DetailLine(
                        "Target ON / OFF",
                        if (feature.definition.kind == FeatureKind.JSON_GLASS_PATCH) {
                            "time_view.glass: 1 / 0"
                        } else {
                            "${feature.definition.onValue} / ${feature.definition.offValue}"
                        }
                    )
                    DetailLine("Risk", feature.definition.risk.label)
                    DetailLine("Reboot needed", if (feature.definition.rebootRequired) "Yes" else "No")
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = feature.definition.note.ifBlank { feature.statusReason },
                    color = t.textMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(16.dp))
                val interactive = canWrite &&
                    feature.status != CapabilityStatus.LOCKED &&
                    feature.status != CapabilityStatus.UNAVAILABLE
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (feature.hasBackup && canWrite) {
                        PrimaryButton(
                            text = "Revert",
                            outlined = true,
                            tint = t.warning,
                            onClick = {
                                onRevertFeature(feature)
                                selectedFeature = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (interactive) {
                        PrimaryButton(
                            text = if (feature.isEnabled) "Turn Off" else "Enable",
                            onClick = {
                                onToggleFeature(feature, !feature.isEnabled)
                                selectedFeature = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun FeatureRowCard(
    state: FeatureState,
    canWrite: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val t = LocalStyleTokens.current
    val interactive = canWrite &&
        state.status != CapabilityStatus.LOCKED &&
        state.status != CapabilityStatus.UNAVAILABLE

    StyledCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.definition.title,
                    color = if (state.status == CapabilityStatus.LOCKED) t.textSecondary else t.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = t.displayFont
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = state.definition.description,
                    color = t.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StyledBadge(text = state.status.label, color = statusColor(state.status))
                    if (state.definition.verifiedOnZ10x) {
                        StyledBadge(text = "Verified", color = t.success)
                    }
                    if (state.definition.rebootRequired) {
                        StyledBadge(text = "Reboot", color = t.textMuted)
                    }
                    if (state.definition.dynamic) {
                        StyledBadge(text = "Auto", color = t.accentSecondary)
                    }
                }
            }
            StyledSwitch(
                checked = state.isEnabled,
                enabled = interactive,
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    val t = LocalStyleTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = t.textMuted, fontSize = 11.sp, fontFamily = t.monoFont)
        Text(
            text = value,
            color = t.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.monoFont
        )
    }
}

@Composable
private fun statusColor(status: CapabilityStatus) = when (status) {
    CapabilityStatus.ACTIVE -> LocalStyleTokens.current.success
    CapabilityStatus.READY -> LocalStyleTokens.current.primary
    CapabilityStatus.EXPERIMENTAL -> LocalStyleTokens.current.warning
    CapabilityStatus.LOCKED -> LocalStyleTokens.current.danger
    CapabilityStatus.UNAVAILABLE -> LocalStyleTokens.current.textMuted
}
