package com.shibmagit.origintoggle.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shibmagit.origintoggle.core.model.UiStyle

@Immutable
data class StyleTokens(
    val style: UiStyle,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceTinted: Color,
    val border: Color,
    val borderHighlight: Color,
    val primary: Color,
    val onPrimary: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val cardRadius: Dp,
    val chipRadius: Dp,
    val navRadius: Dp,
    val borderWidth: Dp,
    val cardPadding: Dp,
    val sectionSpacing: Dp,
    val useGlassHighlight: Boolean,
    val useUppercaseLabels: Boolean,
    val useDotIndicator: Boolean,
    val displayFont: FontFamily,
    val monoFont: FontFamily,
    val springStiffness: Float,
    val springDamping: Float
)

object StyleTokenFactory {

    fun create(
        style: UiStyle,
        isDark: Boolean,
        amoledBlack: Boolean,
        dynamicPrimary: Color? = null,
        dynamicBg: Color? = null,
        dynamicSurface: Color? = null
    ): StyleTokens {
        return when (style) {
            UiStyle.MATERIAL3 -> material3(isDark, amoledBlack, dynamicPrimary, dynamicBg, dynamicSurface)
            UiStyle.ORIGIN_OS -> originOs(isDark, amoledBlack)
            UiStyle.PIXEL_OS -> pixelOs(isDark, amoledBlack, dynamicPrimary)
            UiStyle.NOTHING_OS -> nothingOs(isDark, amoledBlack)
        }
    }

    private fun material3(
        isDark: Boolean,
        amoled: Boolean,
        dynPrimary: Color?,
        dynBg: Color?,
        dynSurface: Color?
    ) = StyleTokens(
        style = UiStyle.MATERIAL3,
        isDark = isDark,
        background = when {
            isDark && amoled -> Color(0xFF000000)
            isDark -> dynBg ?: Color(0xFF131318)
            else -> dynBg ?: Color(0xFFF6F5FA)
        },
        surface = when {
            isDark && amoled -> Color(0xFF0E0E12)
            isDark -> dynSurface ?: Color(0xFF1D1D24)
            else -> dynSurface ?: Color(0xFFFFFFFF)
        },
        surfaceElevated = if (isDark) Color(0xFF282833) else Color(0xFFECEAF5),
        surfaceTinted = if (isDark) Color(0xFF2A2640) else Color(0xFFE7E0FF),
        border = if (isDark) Color(0xFF333240) else Color(0xFFE0DCEB),
        borderHighlight = Color.Transparent,
        primary = dynPrimary ?: if (isDark) Color(0xFFBEAEFF) else Color(0xFF5A45B5),
        onPrimary = if (isDark) Color(0xFF23135A) else Color(0xFFFFFFFF),
        accentSecondary = if (isDark) Color(0xFF8CD5F7) else Color(0xFF006780),
        textPrimary = if (isDark) Color(0xFFF0EDF7) else Color(0xFF1B1A22),
        textSecondary = if (isDark) Color(0xFFB5B0C5) else Color(0xFF534F63),
        textMuted = if (isDark) Color(0xFF7D788D) else Color(0xFF7A758A),
        success = if (isDark) Color(0xFF7BE3A5) else Color(0xFF147A42),
        warning = if (isDark) Color(0xFFFFC978) else Color(0xFFA85E00),
        danger = if (isDark) Color(0xFFFF8F8A) else Color(0xFFBA1A1A),
        cardRadius = 24.dp,
        chipRadius = 16.dp,
        navRadius = 28.dp,
        borderWidth = 0.dp,
        cardPadding = 16.dp,
        sectionSpacing = 14.dp,
        useGlassHighlight = false,
        useUppercaseLabels = false,
        useDotIndicator = false,
        displayFont = FontFamily.SansSerif,
        monoFont = FontFamily.Monospace,
        springStiffness = 380f,
        springDamping = 0.78f
    )

    private fun originOs(isDark: Boolean, amoled: Boolean) = StyleTokens(
        style = UiStyle.ORIGIN_OS,
        isDark = isDark,
        background = when {
            isDark && amoled -> Color(0xFF000000)
            isDark -> Color(0xFF0A0F1A)
            else -> Color(0xFFEEF2F8)
        },
        surface = when {
            isDark && amoled -> Color(0xD90E1522)
            isDark -> Color(0xC7162033)
            else -> Color(0xD9FFFFFF)
        },
        surfaceElevated = if (isDark) Color(0xE0212E47) else Color(0xF0F6F9FF),
        surfaceTinted = if (isDark) Color(0x523B7BFF) else Color(0x283B7BFF),
        border = if (isDark) Color(0x33FFFFFF) else Color(0x1F0F2342),
        borderHighlight = if (isDark) Color(0x52B8D4FF) else Color(0xCCFFFFFF),
        primary = if (isDark) Color(0xFF5D9BFF) else Color(0xFF286EF0),
        onPrimary = Color(0xFFFFFFFF),
        accentSecondary = if (isDark) Color(0xFFFF8A5C) else Color(0xFFE05626),
        textPrimary = if (isDark) Color(0xFFF3F7FF) else Color(0xFF101B2E),
        textSecondary = if (isDark) Color(0xFFAAB8D2) else Color(0xFF475873),
        textMuted = if (isDark) Color(0xFF6F809F) else Color(0xFF7B8AA3),
        success = if (isDark) Color(0xFF5CE0B0) else Color(0xFF0B8A5C),
        warning = if (isDark) Color(0xFFFFBC6E) else Color(0xFFC26400),
        danger = if (isDark) Color(0xFFFF7A85) else Color(0xFFD03040),
        cardRadius = 26.dp,
        chipRadius = 20.dp,
        navRadius = 32.dp,
        borderWidth = 1.dp,
        cardPadding = 16.dp,
        sectionSpacing = 14.dp,
        useGlassHighlight = true,
        useUppercaseLabels = false,
        useDotIndicator = false,
        displayFont = FontFamily.SansSerif,
        monoFont = FontFamily.Monospace,
        springStiffness = 280f,
        springDamping = 0.70f
    )

    private fun pixelOs(isDark: Boolean, amoled: Boolean, dynPrimary: Color?) = StyleTokens(
        style = UiStyle.PIXEL_OS,
        isDark = isDark,
        background = when {
            isDark && amoled -> Color(0xFF000000)
            isDark -> Color(0xFF111413)
            else -> Color(0xFFF4F7F5)
        },
        surface = when {
            isDark && amoled -> Color(0xFF0F1211)
            isDark -> Color(0xFF1B1F1D)
            else -> Color(0xFFFFFFFF)
        },
        surfaceElevated = if (isDark) Color(0xFF242A27) else Color(0xFFE6EEEA),
        surfaceTinted = if (isDark) Color(0xFF1E372F) else Color(0xFFD5F0E4),
        border = if (isDark) Color(0xFF2B322E) else Color(0xFFDCE5E0),
        borderHighlight = Color.Transparent,
        primary = dynPrimary ?: if (isDark) Color(0xFF8CD9B9) else Color(0xFF1E6F50),
        onPrimary = if (isDark) Color(0xFF063826) else Color(0xFFFFFFFF),
        accentSecondary = if (isDark) Color(0xFFB3C9F7) else Color(0xFF2C5AA0),
        textPrimary = if (isDark) Color(0xFFEDF2EE) else Color(0xFF161C19),
        textSecondary = if (isDark) Color(0xFFAEBBB3) else Color(0xFF4F5D55),
        textMuted = if (isDark) Color(0xFF74827A) else Color(0xFF77857D),
        success = if (isDark) Color(0xFF8CE0A9) else Color(0xFF1B7B42),
        warning = if (isDark) Color(0xFFF6CB7B) else Color(0xFF9F6200),
        danger = if (isDark) Color(0xFFF5A39B) else Color(0xFFB3261E),
        cardRadius = 28.dp,
        chipRadius = 999.dp,
        navRadius = 999.dp,
        borderWidth = 0.dp,
        cardPadding = 18.dp,
        sectionSpacing = 16.dp,
        useGlassHighlight = false,
        useUppercaseLabels = false,
        useDotIndicator = false,
        displayFont = FontFamily.SansSerif,
        monoFont = FontFamily.Monospace,
        springStiffness = 420f,
        springDamping = 0.85f
    )

    private fun nothingOs(isDark: Boolean, amoled: Boolean) = StyleTokens(
        style = UiStyle.NOTHING_OS,
        isDark = isDark,
        background = if (isDark) Color(0xFF000000) else Color(0xFFF4F4F2),
        surface = if (isDark) {
            if (amoled) Color(0xFF000000) else Color(0xFF0C0C0C)
        } else {
            Color(0xFFFFFFFF)
        },
        surfaceElevated = if (isDark) Color(0xFF161616) else Color(0xFFEBEBE8),
        surfaceTinted = if (isDark) Color(0xFF1C1C1C) else Color(0xFFE8E8E4),
        border = if (isDark) Color(0xFF333333) else Color(0xFFCCCCCC),
        borderHighlight = Color.Transparent,
        primary = Color(0xFFD71921), // Signature red accent dot
        onPrimary = Color(0xFFFFFFFF),
        accentSecondary = if (isDark) Color(0xFFFFFFFF) else Color(0xFF111111),
        textPrimary = if (isDark) Color(0xFFF5F5F5) else Color(0xFF0E0E0E),
        textSecondary = if (isDark) Color(0xFFA0A0A0) else Color(0xFF555555),
        textMuted = if (isDark) Color(0xFF666666) else Color(0xFF888888),
        success = if (isDark) Color(0xFFF5F5F5) else Color(0xFF111111),
        warning = Color(0xFFD71921),
        danger = Color(0xFFD71921),
        cardRadius = 18.dp,
        chipRadius = 8.dp,
        navRadius = 20.dp,
        borderWidth = 1.dp,
        cardPadding = 16.dp,
        sectionSpacing = 12.dp,
        useGlassHighlight = false,
        useUppercaseLabels = true,
        useDotIndicator = true,
        displayFont = FontFamily.Monospace,
        monoFont = FontFamily.Monospace,
        springStiffness = 520f,
        springDamping = 0.92f
    )
}
