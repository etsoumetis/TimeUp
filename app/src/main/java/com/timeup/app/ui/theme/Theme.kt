@file:OptIn(ExperimentalTextApi::class)

package com.timeup.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.timeup.app.R

enum class ThemeMode { LIGHT, DARK, SYSTEM }

@Immutable
data class TColors(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val activeBlue: Color,
    val success: Color,
    val danger: Color,
    val isDark: Boolean
)

/**
 * Clean, standard modern app palette:
 * - Pure white #FFFFFF canvas, cool neutral cards #F7F8FA
 * - Blue (#2563EB) when in progress
 * - Green (#16A34A) when completed (Success)
 * - Red (#DC2626) ONLY when a period/deadline has passed without completion (Failure)
 */
private val LightPalette = TColors(
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFF7F8FA),
    surfaceAlt = Color(0xFFEDF0F4),
    ink = Color(0xFF0F1419),
    inkSoft = Color(0xFF536471),
    muted = Color(0xFF8B98A5),
    line = Color(0xFFE6ECF0),
    accent = Color(0xFF2563EB),
    onAccent = Color(0xFFFFFFFF),
    activeBlue = Color(0xFF2563EB),
    success = Color(0xFF16A34A),
    danger = Color(0xFFDC2626),
    isDark = false
)

private val DarkPalette = TColors(
    bg = Color(0xFF000000),
    surface = Color(0xFF121417),
    surfaceAlt = Color(0xFF1E2227),
    ink = Color(0xFFF7F9F9),
    inkSoft = Color(0xFF8B98A5),
    muted = Color(0xFF6E767D),
    line = Color(0xFF262A2E),
    accent = Color(0xFF3B82F6),
    onAccent = Color(0xFFFFFFFF),
    activeBlue = Color(0xFF3B82F6),
    success = Color(0xFF22C55E),
    danger = Color(0xFFEF4444),
    isDark = true
)

val SubjectPalette = listOf(
    0xFF0F1419L,
    0xFF2563EBL,
    0xFF16A34AL,
    0xFFDC2626L
)

/* ------------------------------------------------------------------ */
/*  Typography — Manrope variable font (clean geometric sans-serif)    */
/* ------------------------------------------------------------------ */

private fun manrope(weight: Int) = Font(
    resId = R.font.manrope,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight)
    )
)

val ManropeFamily = FontFamily(
    manrope(400),
    manrope(500),
    manrope(600),
    manrope(700),
    manrope(800)
)

@Immutable
data class TType(
    val display: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val overline: TextStyle
)

private const val TNUM = "tnum"

val TimeUpType = TType(
    display = TextStyle(fontFamily = ManropeFamily, fontWeight = FontWeight(700), fontSize = 42.sp, lineHeight = 48.sp, letterSpacing = (-1.0).sp, fontFeatureSettings = TNUM),
    headline = TextStyle(fontFamily = ManropeFamily, fontWeight = FontWeight(700), fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp),
    title = TextStyle(fontFamily = ManropeFamily, fontWeight = FontWeight(600), fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.1).sp),
    body = TextStyle(fontFamily = ManropeFamily, fontWeight = FontWeight(500), fontSize = 15.sp, lineHeight = 21.sp),
    bodyStrong = TextStyle(fontFamily = ManropeFamily, fontWeight = FontWeight(700), fontSize = 15.sp, lineHeight = 21.sp, fontFeatureSettings = TNUM),
    label = TextStyle(fontFamily = ManropeFamily, fontWeight = FontWeight(600), fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = TNUM),
    caption = TextStyle(fontFamily = ManropeFamily, fontWeight = FontWeight(500), fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = TNUM),
    overline = TextStyle(fontFamily = ManropeFamily, fontWeight = FontWeight(600), fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp)
)

private val LocalTColors = staticCompositionLocalOf { LightPalette }
private val LocalTType = staticCompositionLocalOf { TimeUpType }

object T {
    val colors: TColors
        @Composable get() = LocalTColors.current
    val type: TType
        @Composable get() = LocalTType.current
}

@Composable
fun TimeUpTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val c = if (darkTheme) DarkPalette else LightPalette

    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = c.ink, onPrimary = c.bg, primaryContainer = c.surfaceAlt, onPrimaryContainer = c.ink,
            secondary = c.ink, onSecondary = c.bg, secondaryContainer = c.surfaceAlt, onSecondaryContainer = c.ink,
            background = c.bg, onBackground = c.ink, surface = c.surface, onSurface = c.ink,
            surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.inkSoft, outline = c.line, outlineVariant = c.line,
            surfaceContainer = c.surface, surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surfaceAlt,
            surfaceContainerLow = c.surface, surfaceContainerLowest = c.bg
        )
    } else {
        lightColorScheme(
            primary = c.ink, onPrimary = c.bg, primaryContainer = c.surfaceAlt, onPrimaryContainer = c.ink,
            secondary = c.ink, onSecondary = c.bg, secondaryContainer = c.surfaceAlt, onSecondaryContainer = c.ink,
            background = c.bg, onBackground = c.ink, surface = c.surface, onSurface = c.ink,
            surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.inkSoft, outline = c.line, outlineVariant = c.line,
            surfaceContainer = c.surface, surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surfaceAlt,
            surfaceContainerLow = c.surface, surfaceContainerLowest = c.bg
        )
    }

    val base = MaterialTheme.typography
    val typography = base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = ManropeFamily),
        displayMedium = base.displayMedium.copy(fontFamily = ManropeFamily),
        displaySmall = base.displaySmall.copy(fontFamily = ManropeFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = ManropeFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = ManropeFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = ManropeFamily),
        titleLarge = base.titleLarge.copy(fontFamily = ManropeFamily),
        titleMedium = base.titleMedium.copy(fontFamily = ManropeFamily),
        titleSmall = base.titleSmall.copy(fontFamily = ManropeFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = ManropeFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = ManropeFamily),
        bodySmall = base.bodySmall.copy(fontFamily = ManropeFamily),
        labelLarge = base.labelLarge.copy(fontFamily = ManropeFamily),
        labelMedium = base.labelMedium.copy(fontFamily = ManropeFamily),
        labelSmall = base.labelSmall.copy(fontFamily = ManropeFamily)
    )

    CompositionLocalProvider(LocalTColors provides c, LocalTType provides TimeUpType) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
