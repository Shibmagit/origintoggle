package com.shibmagit.origintoggle.feature.styles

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibmagit.origintoggle.BuildConfig
import com.shibmagit.origintoggle.core.designsystem.LocalStyleTokens
import com.shibmagit.origintoggle.core.designsystem.ScreenTitleHeader
import com.shibmagit.origintoggle.core.designsystem.SectionHeader
import com.shibmagit.origintoggle.core.designsystem.StyleTokenFactory
import com.shibmagit.origintoggle.core.designsystem.StyledBadge
import com.shibmagit.origintoggle.core.designsystem.StyledCard
import com.shibmagit.origintoggle.core.designsystem.StyledChip
import com.shibmagit.origintoggle.core.designsystem.StyledSwitch
import com.shibmagit.origintoggle.core.model.ThemeMode
import com.shibmagit.origintoggle.core.model.UiStyle
import com.shibmagit.origintoggle.core.vault.UserPrefs

@Composable
fun StylesScreen(
    prefs: UserPrefs,
    onSelectStyle: (UiStyle) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit
) {
    val t = LocalStyleTokens.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(t.sectionSpacing)
    ) {
        item {
            ScreenTitleHeader(
                title = "Style Studio",
                subtitle = "Switch full UI design language live",
                badge = t.style.displayName
            )
        }

        item {
            SectionHeader(title = "UI Style")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UiStyle.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { style ->
                            StylePreviewCard(
                                style = style,
                                isDark = t.isDark,
                                selected = prefs.uiStyle == style,
                                onClick = { onSelectStyle(style) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Appearance")
        }
        item {
            StyledCard {
                Text(
                    text = "Theme Mode",
                    color = t.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = t.displayFont
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        StyledChip(
                            text = mode.label,
                            selected = prefs.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pure Black (AMOLED)",
                            color = t.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = t.displayFont
                        )
                        Text(text = "Uses #000000 canvas in Dark mode", color = t.textMuted, fontSize = 12.sp)
                    }
                    StyledSwitch(checked = prefs.amoledBlack, onCheckedChange = onToggleAmoled)
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Haptic Feedback",
                            color = t.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = t.displayFont
                        )
                        Text(text = "Crisp tick on switches & presets", color = t.textMuted, fontSize = 12.sp)
                    }
                    StyledSwitch(checked = prefs.hapticsEnabled, onCheckedChange = onToggleHaptics)
                }
            }
        }

        // Shizuku Wireless Debugging Guide
        item {
            SectionHeader(title = "No-PC Shizuku Setup")
        }
        item {
            StyledCard {
                GuideStep("1", "Connect to Wi-Fi and install Shizuku.")
                Spacer(Modifier.height(6.dp))
                GuideStep("2", "Developer options → enable USB & Wireless debugging.")
                Spacer(Modifier.height(6.dp))
                GuideStep("3", "In Shizuku → Pairing → enter the 6-digit code → Start.")
                Spacer(Modifier.height(6.dp))
                GuideStep("4", "Return to OriginToggle → tap Grant → Probe.")
            }
        }

        // About Card
        item {
            StyledCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "OriginToggle",
                        color = t.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = t.displayFont
                    )
                    StyledBadge(text = "v${BuildConfig.VERSION_NAME}", color = t.primary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Open-source · No root · Zero analytics · Offline-first.\nRepo: github.com/Shibmagit/origintoggle",
                    color = t.textSecondary,
                    fontSize = 12.sp,
                    fontFamily = t.monoFont,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun StylePreviewCard(
    style: UiStyle,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTokens = LocalStyleTokens.current
    val preview = StyleTokenFactory.create(style, isDark = isDark, amoledBlack = false)
    val shape = RoundedCornerShape(preview.cardRadius)

    Column(
        modifier = modifier
            .clip(shape)
            .background(preview.background)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) activeTokens.primary else activeTokens.border,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        // Mini mock card inside preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(preview.chipRadius))
                .background(preview.surface)
                .border(
                    width = if (preview.borderWidth > 0.dp) preview.borderWidth else 0.dp,
                    color = preview.border,
                    shape = RoundedCornerShape(preview.chipRadius)
                )
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(preview.primary)
                )
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(preview.textPrimary.copy(alpha = 0.7f))
                )
            }
            Box(
                modifier = Modifier
                    .size(width = 22.dp, height = 12.dp)
                    .clip(CircleShape)
                    .background(preview.primary),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(preview.onPrimary)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (preview.useUppercaseLabels) style.displayName.uppercase() else style.displayName,
            color = preview.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = preview.displayFont
        )
        Text(
            text = style.tagline,
            color = preview.textSecondary,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            maxLines = 2
        )
    }
}

@Composable
private fun GuideStep(num: String, text: String) {
    val t = LocalStyleTokens.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(t.primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = num, color = t.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = t.monoFont)
        }
        Text(text = text, color = t.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)
    }
}
