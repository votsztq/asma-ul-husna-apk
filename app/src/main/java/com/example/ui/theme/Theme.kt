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
import com.example.data.preferences.ThemePreference

@Immutable
data class AsmaExtendedColors(
    val recallGreen: Color,
    val recallGreenText: Color,
    val recallAmber: Color,
    val recallAmberText: Color,
    val recallGrey: Color,
    val recallGreyBorder: Color,
    val recallGreyText: Color,
    val goldAccent: Color,
    val goldSoftContainer: Color,
    val parchmentCard: Color
)

private val LightExtendedColors = AsmaExtendedColors(
    recallGreen = RecallGreenLight,
    recallGreenText = RecallGreenTextLight,
    recallAmber = RecallAmberLight,
    recallAmberText = RecallAmberTextLight,
    recallGrey = RecallGreyLight,
    recallGreyBorder = RecallGreyBorderLight,
    recallGreyText = RecallGreyTextLight,
    goldAccent = GoldSecondary,
    goldSoftContainer = GoldSecondaryContainer,
    parchmentCard = IvorySurface
)

private val DarkExtendedColors = AsmaExtendedColors(
    recallGreen = RecallGreenDark,
    recallGreenText = RecallGreenTextDark,
    recallAmber = RecallAmberDark,
    recallAmberText = RecallAmberTextDark,
    recallGrey = RecallGreyDark,
    recallGreyBorder = RecallGreyBorderDark,
    recallGreyText = RecallGreyTextDark,
    goldAccent = GoldDarkSecondary,
    goldSoftContainer = GoldDarkSecondaryContainer,
    parchmentCard = NightSurface
)

private val RosePinkExtendedColors = AsmaExtendedColors(
    recallGreen = RecallGreenRose,
    recallGreenText = RecallGreenTextLight,
    recallAmber = RecallAmberRose,
    recallAmberText = RecallAmberTextLight,
    recallGrey = RecallGreyRose,
    recallGreyBorder = RecallGreyBorderRose,
    recallGreyText = RecallGreyTextRose,
    goldAccent = RoseChampagneSecondary,
    goldSoftContainer = RoseChampagneContainer,
    parchmentCard = RosePinkSurface
)

private val RoyalGoldenExtendedColors = AsmaExtendedColors(
    recallGreen = RecallGreenRoyal,
    recallGreenText = RecallGreenTextLight,
    recallAmber = RecallAmberRoyal,
    recallAmberText = RecallAmberTextLight,
    recallGrey = RecallGreyRoyal,
    recallGreyBorder = RecallGreyBorderRoyal,
    recallGreyText = RecallGreyTextRoyal,
    goldAccent = RoyalGoldSecondary,
    goldSoftContainer = RoyalGoldSecondaryContainer,
    parchmentCard = RoyalGoldSurface
)

val LocalAsmaColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = GoldSecondary,
    onSecondary = GoldOnSecondary,
    secondaryContainer = GoldSecondaryContainer,
    onSecondaryContainer = GoldOnSecondaryContainer,
    tertiary = SlateTertiary,
    onTertiary = SlateOnTertiary,
    tertiaryContainer = SlateTertiaryContainer,
    onTertiaryContainer = SlateOnTertiaryContainer,
    background = IvoryBackground,
    onBackground = CharcoalOnBackground,
    surface = IvorySurface,
    onSurface = CharcoalOnBackground,
    surfaceVariant = IvorySurfaceContainer,
    onSurfaceVariant = CharcoalOnSurfaceVariant,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = IvoryBackground,
    surfaceContainer = IvorySurfaceContainer,
    surfaceContainerHigh = IvorySurfaceContainerHigh,
    outline = IvoryOutline,
    outlineVariant = IvoryOutlineVariant,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = EmeraldDarkOnPrimary,
    primaryContainer = EmeraldDarkPrimaryContainer,
    onPrimaryContainer = EmeraldDarkOnPrimaryContainer,
    secondary = GoldDarkSecondary,
    onSecondary = GoldDarkOnSecondary,
    secondaryContainer = GoldDarkSecondaryContainer,
    onSecondaryContainer = GoldDarkOnSecondaryContainer,
    tertiary = SlateTertiaryContainer,
    onTertiary = SlateOnTertiaryContainer,
    background = NightBackground,
    onBackground = NightOnBackground,
    surface = NightSurface,
    onSurface = NightOnBackground,
    surfaceVariant = NightSurfaceContainer,
    onSurfaceVariant = NightOnSurfaceVariant,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceContainerHigh,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

private val RosePinkColorScheme = lightColorScheme(
    primary = RosePinkPrimary,
    onPrimary = RosePinkOnPrimary,
    primaryContainer = RosePinkPrimaryContainer,
    onPrimaryContainer = RosePinkOnPrimaryContainer,
    secondary = RoseChampagneSecondary,
    onSecondary = RoseChampagneOnSecondary,
    secondaryContainer = RoseChampagneContainer,
    onSecondaryContainer = RoseChampagneOnContainer,
    tertiary = RosePinkPrimary,
    onTertiary = RosePinkOnPrimary,
    tertiaryContainer = RosePinkPrimaryContainer,
    onTertiaryContainer = RosePinkOnPrimaryContainer,
    background = RosePinkBackground,
    onBackground = RosePinkOnBackground,
    surface = RosePinkSurface,
    onSurface = RosePinkOnBackground,
    surfaceVariant = RosePinkSurfaceContainer,
    onSurfaceVariant = RosePinkOnSurfaceVariant,
    surfaceContainerLowest = RosePinkSurface,
    surfaceContainerLow = RosePinkBackground,
    surfaceContainer = RosePinkSurfaceContainer,
    surfaceContainerHigh = RosePinkSurfaceContainerHigh,
    outline = RosePinkOutline,
    outlineVariant = RosePinkOutlineVariant,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val RoyalGoldenColorScheme = lightColorScheme(
    primary = RoyalGoldPrimary,
    onPrimary = RoyalGoldOnPrimary,
    primaryContainer = RoyalGoldPrimaryContainer,
    onPrimaryContainer = RoyalGoldOnPrimaryContainer,
    secondary = RoyalGoldSecondary,
    onSecondary = RoyalGoldOnSecondary,
    secondaryContainer = RoyalGoldSecondaryContainer,
    onSecondaryContainer = RoyalGoldOnSecondaryContainer,
    tertiary = RoyalGoldSecondary,
    onTertiary = RoyalGoldOnSecondary,
    tertiaryContainer = RoyalGoldSecondaryContainer,
    onTertiaryContainer = RoyalGoldOnSecondaryContainer,
    background = RoyalGoldBackground,
    onBackground = RoyalGoldOnBackground,
    surface = RoyalGoldSurface,
    onSurface = RoyalGoldOnBackground,
    surfaceVariant = RoyalGoldSurfaceContainer,
    onSurfaceVariant = RoyalGoldOnSurfaceVariant,
    surfaceContainerLowest = RoyalGoldSurface,
    surfaceContainerLow = RoyalGoldBackground,
    surfaceContainer = RoyalGoldSurfaceContainer,
    surfaceContainerHigh = RoyalGoldSurfaceContainerHigh,
    outline = RoyalGoldOutline,
    outlineVariant = RoyalGoldOutlineVariant,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AsmaUlHusnaTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val (colorScheme, extendedColors) = when (themePreference) {
        ThemePreference.LIGHT -> LightColorScheme to LightExtendedColors
        ThemePreference.DARK -> DarkColorScheme to DarkExtendedColors
        ThemePreference.ROSE_PINK -> RosePinkColorScheme to RosePinkExtendedColors
        ThemePreference.ROYAL_GOLDEN -> RoyalGoldenColorScheme to RoyalGoldenExtendedColors
        ThemePreference.SYSTEM -> if (darkTheme) {
            DarkColorScheme to DarkExtendedColors
        } else {
            LightColorScheme to LightExtendedColors
        }
    }

    CompositionLocalProvider(LocalAsmaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
