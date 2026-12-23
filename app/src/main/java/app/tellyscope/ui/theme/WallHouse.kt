// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

// WallHouse's look, shared with its other apps: pure black, white and greys, thin lines, square corners,
// a condensed face with air between the letters, and one red kept for details.
private val Black = Color(0xFF000000)
private val White = Color(0xFFFFFFFF)
private val Soft = Color(0xFF9A9A9A)
private val Red = Color(0xFFD71921)

// White at 6, 8, 12 and 16 % over black: the fills that tell one surface from the next.
private val Fill = Color(0xFF0F0F0F)
private val FillMid = Color(0xFF141414)
private val FillStrong = Color(0xFF1F1F1F)
private val FillBright = Color(0xFF2A2A2A)

// White at 22 and 60 % over black.
private val Line = Color(0xFF383838)
private val LineStrong = Color(0xFF999999)

/** One scheme, and it is dark: there is no light WallHouse. What is on or chosen is white; red is for accents and errors. */
internal val WallHouseColors = darkColorScheme(
    primary = White,
    onPrimary = Black,
    primaryContainer = White,
    onPrimaryContainer = Black,
    inversePrimary = Red,
    secondary = Soft,
    onSecondary = Black,
    secondaryContainer = FillStrong,
    onSecondaryContainer = White,
    tertiary = Red,
    onTertiary = White,
    tertiaryContainer = FillStrong,
    onTertiaryContainer = White,
    background = Black,
    onBackground = White,
    surface = Black,
    onSurface = White,
    surfaceVariant = FillStrong,
    onSurfaceVariant = Soft,
    // Raised surfaces stay black instead of greying with height.
    surfaceTint = Black,
    inverseSurface = White,
    inverseOnSurface = Black,
    error = Red,
    onError = White,
    errorContainer = Red,
    onErrorContainer = White,
    outline = LineStrong,
    outlineVariant = Line,
    scrim = Black,
    surfaceBright = FillBright,
    surfaceDim = Black,
    surfaceContainerLowest = Black,
    surfaceContainerLow = Fill,
    surfaceContainer = FillMid,
    surfaceContainerHigh = FillStrong,
    surfaceContainerHighest = FillBright,
    primaryFixed = White,
    primaryFixedDim = Soft,
    onPrimaryFixed = Black,
    onPrimaryFixedVariant = Black,
    secondaryFixed = FillStrong,
    secondaryFixedDim = FillStrong,
    onSecondaryFixed = White,
    onSecondaryFixedVariant = Soft,
    tertiaryFixed = Red,
    tertiaryFixedDim = Red,
    onTertiaryFixed = White,
    onTertiaryFixedVariant = White,
)

private val Square = RoundedCornerShape(0.dp)

/** Square corners wherever a component asks the theme for its shape. */
internal val WallHouseShapes = Shapes(extraSmall = Square, small = Square, medium = Square, large = Square, extraLarge = Square)

/** The phone's own condensed face (Roboto Condensed on stock Android), so the app ships no font. */
private val Condensed = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Normal),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Medium),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Bold),
)

private fun TextStyle.condensed(spacing: Double, weight: FontWeight? = null) =
    copy(fontFamily = Condensed, letterSpacing = spacing.em, fontWeight = weight ?: fontWeight)

/** Titles and labels are bold with air between the letters; running text keeps close to read easily. */
internal val WallHouseTypography = Typography().run {
    copy(
        displayLarge = displayLarge.condensed(0.04, FontWeight.Bold),
        displayMedium = displayMedium.condensed(0.04, FontWeight.Bold),
        displaySmall = displaySmall.condensed(0.04, FontWeight.Bold),
        headlineLarge = headlineLarge.condensed(0.06, FontWeight.Bold),
        headlineMedium = headlineMedium.condensed(0.06, FontWeight.Bold),
        headlineSmall = headlineSmall.condensed(0.06, FontWeight.Bold),
        titleLarge = titleLarge.condensed(0.08, FontWeight.Bold),
        titleMedium = titleMedium.condensed(0.1, FontWeight.Bold),
        titleSmall = titleSmall.condensed(0.1, FontWeight.Bold),
        bodyLarge = bodyLarge.condensed(0.02),
        bodyMedium = bodyMedium.condensed(0.02),
        bodySmall = bodySmall.condensed(0.03),
        labelLarge = labelLarge.condensed(0.12, FontWeight.Bold),
        labelMedium = labelMedium.condensed(0.12, FontWeight.Bold),
        labelSmall = labelSmall.condensed(0.12, FontWeight.Bold),
    )
}
