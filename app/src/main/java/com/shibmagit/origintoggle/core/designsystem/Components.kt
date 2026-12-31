package com.shibmagit.origintoggle.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibmagit.origintoggle.core.model.NavTab
import com.shibmagit.origintoggle.core.model.UiStyle

@Composable
fun OriginBackground(content: @Composable () -> Unit) {
    val t = LocalStyleTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                when (t.style) {
                    UiStyle.ORIGIN_OS -> Brush.verticalGradient(
                        if (t.isDark) {
                            listOf(Color(0xFF0E1B36), t.background, Color(0xFF0B1220))
                        } else {
                            listOf(Color(0xFFDCE8FF), t.background, Color(0xFFF3F6FB))
                        }
                    )
                    else -> Brush.verticalGradient(listOf(t.background, t.background))
                }
            )
    ) {
        if (t.style == UiStyle.NOTHING_OS) {
            val dotColor = if (t.isDark) Color(0x18FFFFFF) else Color(0x14000000)
            Canvas(modifier = Modifier.matchParentSize()) {
                val step = 28.dp.toPx()
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(color = dotColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
        content()
    }
}

@Composable
fun StyledCard(
    modifier: Modifier = Modifier,
    tinted: Boolean = false,
    onClick: (() -> Unit)? = null,
    padding: Dp? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalStyleTokens.current
    val shape = RoundedCornerShape(t.cardRadius)
    val baseColor = if (tinted) t.surfaceTinted else t.surface
    val borderMod = when {
        t.useGlassHighlight -> Modifier.border(
            width = t.borderWidth,
            brush = Brush.verticalGradient(listOf(t.borderHighlight, t.border)),
            shape = shape
        )
        t.borderWidth > 0.dp -> Modifier.border(t.borderWidth, t.border, shape)
        else -> Modifier
    }
    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(baseColor)
            .then(borderMod)
            .then(clickMod)
            .padding(padding ?: t.cardPadding),
        content = content
    )
}

@Composable
fun StyledSwitch(
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val t = LocalStyleTokens.current
    val trackW = if (t.style == UiStyle.PIXEL_OS) 54.dp else 50.dp
    val trackH = if (t.style == UiStyle.NOTHING_OS) 28.dp else 30.dp
    val thumbSize = if (t.style == UiStyle.NOTHING_OS) 18.dp else 22.dp
    val pad = (trackH - thumbSize) / 2

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> t.surfaceElevated.copy(alpha = 0.5f)
            checked -> t.primary
            t.style == UiStyle.NOTHING_OS -> Color.Transparent
            else -> t.surfaceElevated
        },
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.88f),
        label = "trackColor"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            !enabled -> t.textMuted
            checked && t.style == UiStyle.NOTHING_OS -> Color.White
            checked -> t.onPrimary
            t.style == UiStyle.NOTHING_OS -> t.textPrimary
            else -> t.textSecondary
        },
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.88f),
        label = "thumbColor"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackW - thumbSize - pad else pad,
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.84f),
        label = "thumbOffset"
    )
    val borderColor = if (t.style == UiStyle.NOTHING_OS) {
        if (checked && enabled) t.primary else t.border
    } else {
        if (checked) Color.Transparent else t.border.copy(alpha = 0.7f)
    }

    Box(
        modifier = Modifier
            .size(width = trackW, height = trackH)
            .clip(CircleShape)
            .background(trackColor)
            .border(if (t.style == UiStyle.NOTHING_OS || !checked) 1.dp else 0.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
fun StyledBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val t = LocalStyleTokens.current
    val shape = RoundedCornerShape(t.chipRadius)
    Row(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = if (t.style == UiStyle.NOTHING_OS) 0.14f else 0.16f))
            .then(
                if (t.style == UiStyle.NOTHING_OS) {
                    Modifier.border(0.75.dp, color.copy(alpha = 0.6f), shape)
                } else Modifier
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (t.useDotIndicator) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = if (t.useUppercaseLabels) text.uppercase() else text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont,
            letterSpacing = if (t.useUppercaseLabels) 0.8.sp else 0.sp,
            maxLines = 1
        )
    }
}

@Composable
fun StyledChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalStyleTokens.current
    val shape = RoundedCornerShape(t.chipRadius)
    val bg by animateColorAsState(
        targetValue = if (selected) t.primary else t.surface,
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) t.onPrimary else t.textSecondary,
        label = "chipFg"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(
                width = if (t.style == UiStyle.NOTHING_OS || !selected) 1.dp else 0.dp,
                color = if (selected) t.primary else t.border.copy(alpha = 0.7f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (t.useUppercaseLabels) text.uppercase() else text,
            color = fg,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont,
            letterSpacing = if (t.useUppercaseLabels) 0.6.sp else 0.sp,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    trailing: String? = null
) {
    val t = LocalStyleTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (t.useDotIndicator) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(t.primary)
                )
            }
            Text(
                text = if (t.useUppercaseLabels) title.uppercase() else title,
                color = t.textPrimary,
                fontSize = if (t.useUppercaseLabels) 12.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = t.displayFont,
                letterSpacing = if (t.useUppercaseLabels) 1.2.sp else 0.sp
            )
        }
        if (trailing != null) {
            Text(
                text = if (t.useUppercaseLabels) trailing.uppercase() else trailing,
                color = t.textMuted,
                fontSize = 11.sp,
                fontFamily = t.monoFont
            )
        }
    }
}

@Composable
fun ScreenTitleHeader(
    title: String,
    subtitle: String,
    badge: String? = null
) {
    val t = LocalStyleTokens.current
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (t.useUppercaseLabels) title.uppercase() else title,
                    color = t.textPrimary,
                    fontSize = if (t.style == UiStyle.NOTHING_OS) 24.sp else 28.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = t.displayFont,
                    letterSpacing = if (t.useUppercaseLabels) 1.5.sp else (-0.5).sp
                )
                if (t.useDotIndicator) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(t.primary)
                    )
                }
            }
            if (badge != null) {
                StyledBadge(text = badge, color = t.primary)
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = t.textSecondary,
            fontSize = 13.sp,
            fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont
        )
    }
}

private fun tabIcons(tab: NavTab): Pair<ImageVector, ImageVector> = when (tab) {
    NavTab.HOME -> Icons.Rounded.Home to Icons.Outlined.Home
    NavTab.TWEAKS -> Icons.Rounded.Tune to Icons.Outlined.Tune
    NavTab.INSPECTOR -> Icons.Rounded.Memory to Icons.Outlined.Memory
    NavTab.VAULT -> Icons.Rounded.Shield to Icons.Outlined.Shield
    NavTab.STYLES -> Icons.Rounded.Palette to Icons.Outlined.Palette
}

@Composable
fun StyledBottomBar(
    selectedTab: NavTab,
    onSelect: (NavTab) -> Unit
) {
    val t = LocalStyleTokens.current
    val shape = RoundedCornerShape(t.navRadius)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, t.background.copy(alpha = 0.92f), t.background)
                )
            )
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    when (t.style) {
                        UiStyle.NOTHING_OS -> t.surface
                        UiStyle.ORIGIN_OS -> t.surfaceElevated.copy(alpha = 0.97f)
                        else -> t.surfaceElevated
                    }
                )
                .border(
                    width = if (t.borderWidth > 0.dp) t.borderWidth else 1.dp,
                    color = if (t.useGlassHighlight) t.borderHighlight.copy(alpha = 0.55f) else t.border.copy(alpha = 0.85f),
                    shape = shape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTab.entries.forEach { tab ->
                val active = tab == selectedTab
                val (activeIcon, idleIcon) = tabIcons(tab)
                val pillColor by animateColorAsState(
                    targetValue = when {
                        !active -> Color.Transparent
                        t.style == UiStyle.NOTHING_OS -> t.primary.copy(alpha = 0.16f)
                        else -> t.primary.copy(alpha = 0.16f)
                    },
                    label = "navPill"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (active) t.primary else t.textMuted,
                    label = "navTint"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(t.navRadius))
                        .background(pillColor)
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (active) activeIcon else idleIcon,
                        contentDescription = tab.label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = if (t.useUppercaseLabels) tab.label.uppercase() else tab.label,
                        color = if (active) t.textPrimary else t.textMuted,
                        fontSize = if (t.useUppercaseLabels) 9.sp else 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    tint: Color? = null
) {
    val t = LocalStyleTokens.current
    val color = tint ?: t.primary
    val shape = RoundedCornerShape(t.chipRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (outlined) Color.Transparent else color)
            .border(
                width = if (outlined) 1.dp else 0.dp,
                color = if (outlined) color.copy(alpha = 0.7f) else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (t.useUppercaseLabels) text.uppercase() else text,
            color = if (outlined) color else t.onPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont,
            letterSpacing = if (t.useUppercaseLabels) 0.8.sp else 0.sp,
            maxLines = 1
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val t = LocalStyleTokens.current
    StyledCard(modifier = modifier, padding = 14.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = if (t.useUppercaseLabels) label.uppercase() else label,
                color = t.textSecondary,
                fontSize = 11.sp,
                fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = t.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = t.displayFont
        )
    }
}

@Composable
fun MiniPillDivider() {
    val t = LocalStyleTokens.current
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(t.border)
    )
}

@Composable
fun FloatingToastPill(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalStyleTokens.current
    val accent = if (isError) t.danger else t.success
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(t.surfaceElevated)
            .border(1.dp, accent.copy(alpha = 0.55f), shape)
            .clickable(onClick = onDismiss)
            .padding(start = 14.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            text = text,
            color = t.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (t.style == UiStyle.NOTHING_OS) t.monoFont else t.displayFont,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Dismiss",
            tint = t.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}
