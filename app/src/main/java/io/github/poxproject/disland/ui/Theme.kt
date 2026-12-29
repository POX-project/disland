/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui

import io.github.poxproject.disland.R
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Ink on paper, like the island itself. Colour is left to the activities the island shows. */
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0B0B0C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E6EA),
    onPrimaryContainer = Color(0xFF0B0B0C),
    secondary = Color(0xFF0B0B0C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6E6EA),
    onSecondaryContainer = Color(0xFF0B0B0C),
    tertiary = Color(0xFF0B0B0C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE6E6EA),
    onTertiaryContainer = Color(0xFF0B0B0C),
    background = Color(0xFFF1F1F3),
    onBackground = Color(0xFF0B0B0C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B0B0C),
    surfaceVariant = Color(0xFFF1F1F3),
    onSurfaceVariant = Color(0xFF5E5E66),
    surfaceTint = Color(0xFFFFFFFF),
    outline = Color(0xFF8E8E96),
    outlineVariant = Color(0xFFE2E2E6),
    error = Color(0xFFC62828),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFF1F1F3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE2E2E6)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5F5F7),
    onPrimary = Color(0xFF0B0B0C),
    primaryContainer = Color(0xFF2C2C31),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = Color(0xFFF5F5F7),
    onSecondary = Color(0xFF0B0B0C),
    secondaryContainer = Color(0xFF2C2C31),
    onSecondaryContainer = Color(0xFFF5F5F7),
    tertiary = Color(0xFFF5F5F7),
    onTertiary = Color(0xFF0B0B0C),
    tertiaryContainer = Color(0xFF2C2C31),
    onTertiaryContainer = Color(0xFFF5F5F7),
    background = Color(0xFF0B0B0C),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF18181B),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF242428),
    onSurfaceVariant = Color(0xFFA3A3AD),
    surfaceTint = Color(0xFF18181B),
    outline = Color(0xFF6E6E78),
    outlineVariant = Color(0xFF2C2C31),
    error = Color(0xFFFF8A80),
    surfaceBright = Color(0xFF18181B),
    surfaceDim = Color(0xFF242428),
    surfaceContainerLowest = Color(0xFF18181B),
    surfaceContainerLow = Color(0xFF18181B),
    surfaceContainer = Color(0xFF18181B),
    surfaceContainerHigh = Color(0xFF18181B),
    surfaceContainerHighest = Color(0xFF2C2C31)
)

/** Text-safe state colours for the current theme. */
object StatusColors {
    val positive: Color
        @Composable get() = if (isDarkScheme()) Color(0xFF5FD38D) else Color(0xFF12733F)
    val warning: Color
        @Composable get() = if (isDarkScheme()) Color(0xFFFFB45C) else Color(0xFFA04A00)
}

@Composable
internal fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@OptIn(ExperimentalTextApi::class)
private fun figtree(weight: FontWeight) = Font(
    R.font.figtree,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

private val Figtree = FontFamily(
    figtree(FontWeight.Normal),
    figtree(FontWeight.Medium),
    figtree(FontWeight.SemiBold),
    figtree(FontWeight.Bold),
    figtree(FontWeight.ExtraBold)
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) = TextStyle(
    fontFamily = Figtree,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em
)

private val DislandTypography = Typography(
    displayLarge = style(48, 52, FontWeight.Bold, -0.025f),
    displayMedium = style(40, 44, FontWeight.Bold, -0.025f),
    displaySmall = style(34, 38, FontWeight.Bold, -0.02f),
    headlineLarge = style(30, 36, FontWeight.Bold, -0.02f),
    headlineMedium = style(26, 32, FontWeight.Bold, -0.015f),
    headlineSmall = style(22, 28, FontWeight.Bold, -0.01f),
    titleLarge = style(20, 26, FontWeight.SemiBold, -0.01f),
    titleMedium = style(17, 22, FontWeight.SemiBold),
    titleSmall = style(15, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 23),
    bodyMedium = style(15, 21),
    bodySmall = style(14, 19),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(13, 17, FontWeight.Medium),
    labelSmall = style(12, 16, FontWeight.Medium)
)

@Composable
fun DislandTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Use the ink palette by default
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DislandTypography,
        content = content
    )
}

