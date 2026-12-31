package com.shibmagit.origintoggle.feature.tweaks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibmagit.origintoggle.core.catalog.JsonPatcher
import com.shibmagit.origintoggle.core.designsystem.LocalStyleTokens
import com.shibmagit.origintoggle.core.designsystem.MiniPillDivider
import com.shibmagit.origintoggle.core.designsystem.PrimaryButton
import com.shibmagit.origintoggle.core.designsystem.StyledBadge
import com.shibmagit.origintoggle.core.designsystem.StyledChip
import com.shibmagit.origintoggle.core.model.ClockLayoutPreset
import com.shibmagit.origintoggle.core.model.ClockStudioConfig
import kotlin.math.roundToInt

private data class ClockSwatch(val name: String, val hex: String, val color: Color)

private val clockSwatches = listOf(
    ClockSwatch("Glass White", "FFFFFF", Color(0xFFFFFFFF)),
    ClockSwatch("Warm Gold", "FFDCB8", Color(0xFFFFDCB8)),
    ClockSwatch("Ice Blue", "A8D8FF", Color(0xFFA8D8FF)),
    ClockSwatch("Rose Mist", "FFC8DC", Color(0xFFFFC8DC)),
    ClockSwatch("Mint Dew", "A8F0D0", Color(0xFFA8F0D0)),
    ClockSwatch("Sunset", "FFB088", Color(0xFFFFB088)),
    ClockSwatch("Obsidian", "111111", Color(0xFF111111))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockClockStudioSheet(
    canWrite: Boolean,
    hasClockBackup: Boolean,
    onApply: (ClockStudioConfig) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val t = LocalStyleTokens.current
    var layout by remember { mutableStateOf(ClockLayoutPreset.S8_STACKED) }
    var opacity by remember { mutableIntStateOf(53) }
    var mainHex by remember { mutableStateOf("FFFFFF") }
    var subHex by remember { mutableStateOf("FFDCB8") }

    val mainArgb = remember(opacity, mainHex) { JsonPatcher.formatArgbHex(opacity, mainHex) }
    val subArgb = remember(opacity, subHex) { JsonPatcher.formatArgbHex(opacity, subHex) }
    val mainPreviewColor = remember(opacity, mainHex) {
        val base = clockSwatches.firstOrNull { it.hex == mainHex }?.color ?: Color.White
        base.copy(alpha = (opacity / 100f).coerceIn(0.1f, 1f))
    }
    val subPreviewColor = remember(opacity, subHex) {
        val base = clockSwatches.firstOrNull { it.hex == subHex }?.color ?: Color.White
        base.copy(alpha = (opacity / 100f).coerceIn(0.1f, 1f))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Liquid-Glass Clock Studio",
                        color = t.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = t.displayFont
                    )
                    Text(
                        text = "Verified on iQOO Z10x (PD2445F_EX)",
                        color = t.textSecondary,
                        fontSize = 11.sp,
                        fontFamily = t.monoFont
                    )
                }
                StyledBadge(text = "Verified", color = t.success)
            }

            // Live miniature Lock Screen Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF0E0C10),
                                Color(0xFF3E2914),
                                Color(0xFF9C6928)
                            )
                        )
                    )
                    .border(1.dp, t.border, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                contentAlignment = if (layout.stacked) Alignment.CenterStart else Alignment.Center
            ) {
                if (layout.stacked) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "Wed, Dec 31",
                            color = Color(0xCCFFFFFF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "11",
                            color = mainPreviewColor,
                            fontSize = 46.sp,
                            lineHeight = 46.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif
                        )
                        Text(
                            text = "22",
                            color = subPreviewColor,
                            fontSize = 46.sp,
                            lineHeight = 46.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Wed, Dec 31",
                            color = Color(0xCCFFFFFF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row {
                            Text(
                                text = "11:",
                                color = mainPreviewColor,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif
                            )
                            Text(
                                text = "22",
                                color = subPreviewColor,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif
                            )
                        }
                    }
                }
                StyledBadge(
                    text = "${layout.styleId} · ${opacity}%",
                    color = Color(0xFFFFFFFF),
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }

            // Layout selector
            Text(
                text = "Layout & Font Preset",
                color = t.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClockLayoutPreset.entries.forEach { preset ->
                    StyledChip(
                        text = preset.label,
                        selected = layout == preset,
                        onClick = { layout = preset },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Opacity Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Glass Opacity",
                        color = t.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$opacity% ($mainArgb)",
                        color = t.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = t.monoFont
                    )
                }
                Slider(
                    value = opacity.toFloat(),
                    onValueChange = { opacity = it.roundToInt().coerceIn(20, 100) },
                    valueRange = 20f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = t.primary,
                        activeTrackColor = t.primary,
                        inactiveTrackColor = t.surface
                    )
                )
            }

            // Color swatches
            SwatchRow(label = "Hour (Main)", selectedHex = mainHex) { mainHex = it }
            SwatchRow(label = "Minute (Sub)", selectedHex = subHex) { subHex = it }

            Text(
                text = "Preserves front_type & wallpaper_apply_info_lock so your AI Depth Effect stays untouched. Full stock JSON backup is saved automatically.",
                color = t.textMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasClockBackup && canWrite) {
                    PrimaryButton(
                        text = "Restore",
                        outlined = true,
                        tint = t.warning,
                        onClick = {
                            onRestore()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                PrimaryButton(
                    text = if (canWrite) "Apply Clock" else "Shizuku Required",
                    onClick = {
                        if (canWrite) {
                            onApply(
                                ClockStudioConfig(
                                    layout = layout,
                                    opacityPercent = opacity,
                                    mainColorHex = mainHex,
                                    subColorHex = subHex
                                )
                            )
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SwatchRow(
    label: String,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    val t = LocalStyleTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, color = t.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(clockSwatches) { swatch ->
                val active = swatch.hex == selectedHex
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(swatch.color)
                        .border(
                            width = if (active) 2.5.dp else 1.dp,
                            color = if (active) t.primary else t.border,
                            shape = CircleShape
                        )
                        .clickable { onSelect(swatch.hex) }
                )
            }
        }
    }
}
