package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AdaptifySemanticColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val glassCardBackground: Color,
    val glassBorder: Color,
    val deepNavy: Color,
    val darkBlue: Color,
    val primaryBlue: Color,
    val mutedBlue: Color,
    val lightBlue: Color,
    val coachGlow: Color
)

val LocalAdaptifyColors = staticCompositionLocalOf {
    AdaptifySemanticColors(
        success = SuccessGreen,
        successContainer = SuccessContainerGreen,
        warning = WarningAmber,
        warningContainer = WarningContainerAmber,
        heroStart = DarkBlue,
        heroEnd = DeepNavy,
        glassCardBackground = CardSurfaceDark,
        glassBorder = CardBorderStroke,
        deepNavy = DeepNavy,
        darkBlue = DarkBlue,
        primaryBlue = PrimaryBlue,
        mutedBlue = MutedBlue,
        lightBlue = LightBlue,
        coachGlow = CoachPurpleGlow
    )
}

// Deep Navy Cinematic Theme is the primary visual style
private val DarkThemeColors = darkColorScheme(
    primary = Color(0xFF5CB8FF),
    onPrimary = DeepNavy,
    primaryContainer = DarkBlue,
    onPrimaryContainer = LightBlue,
    secondary = Color(0xFF7CC4FA),
    onSecondary = DeepNavy,
    secondaryContainer = CardSurfaceElevated,
    onSecondaryContainer = LightBlue,
    tertiary = CoachPurpleGlow,
    onTertiary = TextWhite,
    tertiaryContainer = CoachPurpleContainer,
    onTertiaryContainer = LightBlue,
    background = DeepNavy,
    onBackground = TextWhite,
    surface = CardSurfaceDark,
    onSurface = TextWhite,
    surfaceVariant = DarkBlue,
    onSurfaceVariant = TextLightBlue,
    outline = MutedBlue,
    outlineVariant = CardBorderStroke,
    error = ErrorRed,
    errorContainer = ErrorContainerRed
)

// Exact Light Mode Palette from Uploaded Screenshot
private val LightThemeColors = lightColorScheme(
    primary = OceanBluePrimary,
    onPrimary = TextWhite,
    primaryContainer = PillSurfaceLight,
    onPrimaryContainer = NavyHeadingText,
    secondary = OceanBluePressed,
    onSecondary = TextWhite,
    secondaryContainer = ButtonSecondaryBg,
    onSecondaryContainer = NavyHeadingText,
    tertiary = CompletedTileBlue,
    onTertiary = TextWhite,
    tertiaryContainer = Color(0xFFE3EFFA),
    onTertiaryContainer = NavyHeadingText,
    background = IceBgMid,
    onBackground = NavyHeadingText,
    surface = CardSurfaceLight,
    onSurface = NavyHeadingText,
    surfaceVariant = PillSurfaceLight,
    onSurfaceVariant = SlateMutedText,
    outline = BorderChipBlue,
    outlineVariant = BorderIceBlue,
    error = Color(0xFFDC2626),
    onError = TextWhite,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val AdaptifyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AdaptifyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkThemeColors else LightThemeColors
    val semanticColors = AdaptifySemanticColors(
        success = if (darkTheme) SuccessGreen else OceanBluePrimary,
        successContainer = if (darkTheme) SuccessContainerGreen else Color(0xFFE1EFFA),
        warning = if (darkTheme) WarningAmber else Color(0xFFB45309),
        warningContainer = if (darkTheme) WarningContainerAmber else Color(0xFFFEF3C7),
        heroStart = if (darkTheme) DarkBlue else CardSurfaceLight,
        heroEnd = if (darkTheme) DeepNavy else SurfaceFrostedWhite,
        glassCardBackground = if (darkTheme) CardSurfaceDark else CardSurfaceLight,
        glassBorder = if (darkTheme) CardBorderStroke else BorderIceBlue,
        deepNavy = if (darkTheme) DeepNavy else NavyHeadingText,
        darkBlue = if (darkTheme) DarkBlue else OceanBluePressed,
        primaryBlue = if (darkTheme) Color(0xFF5CB8FF) else OceanBluePrimary,
        mutedBlue = if (darkTheme) MutedBlue else SlateMutedText,
        lightBlue = if (darkTheme) LightBlue else PillSurfaceLight,
        coachGlow = if (darkTheme) CoachPurpleGlow else OceanBluePrimary
    )

    CompositionLocalProvider(LocalAdaptifyColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AdaptifyTypography,
            shapes = AdaptifyShapes,
            content = content
        )
    }
}
