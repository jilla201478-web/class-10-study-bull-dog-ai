package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WarmPaperColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = CrispSheet,
    primaryContainer = InkWash,
    onPrimaryContainer = MidnightInk,
    secondary = BrassAmber,
    onSecondary = CrispSheet,
    secondaryContainer = HighlighterCream,
    onSecondaryContainer = DeepBronze,
    tertiary = SageMastery,
    onTertiary = CrispSheet,
    tertiaryContainer = SageWash,
    onTertiaryContainer = DeepPine,
    error = GradingCrimson,
    onError = CrispSheet,
    errorContainer = CrimsonWash,
    onErrorContainer = DeepBurgundy,
    background = ParchmentCanvas,
    onBackground = CharcoalInk,
    surface = CrispSheet,
    onSurface = CharcoalInk,
    surfaceVariant = CreamMargin,
    onSurfaceVariant = GraphiteMuted,
    surfaceContainerLowest = CrispSheet,
    surfaceContainerLow = CreamMargin,
    surfaceContainer = IndexCard,
    surfaceContainerHigh = RuledCardDeep,
    surfaceContainerHighest = RuledCardDeep,
    outline = RuledLine,
    outlineVariant = RuledLineSubtle
)

private val MidnightDeskColorScheme = darkColorScheme(
    primary = NightNavyPrimary,
    onPrimary = MidnightInk,
    primaryContainer = NightNavyContainer,
    onPrimaryContainer = WarmIvoryInk,
    secondary = SoftBrass,
    onSecondary = DeepBronze,
    secondaryContainer = SoftBrassContainer,
    onSecondaryContainer = HighlighterCream,
    tertiary = NightSage,
    onTertiary = DeepPine,
    tertiaryContainer = NightSageContainer,
    onTertiaryContainer = SageWash,
    error = NightCrimson,
    onError = DeepBurgundy,
    errorContainer = NightCrimsonContainer,
    onErrorContainer = CrimsonWash,
    background = DeskNavyBg,
    onBackground = WarmIvoryInk,
    surface = DeskSurface,
    onSurface = WarmIvoryInk,
    surfaceVariant = DeskSurfaceLow,
    onSurfaceVariant = DeskMutedText,
    surfaceContainerLowest = DeskSurfaceLowest,
    surfaceContainerLow = DeskSurface,
    surfaceContainer = DeskSurfaceLow,
    surfaceContainerHigh = DeskSurfaceHigh,
    surfaceContainerHighest = DeskSurfaceHighest,
    outline = DeskOutline,
    outlineVariant = DeskOutlineSubtle
)

val BulldogShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun BulldogAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MidnightDeskColorScheme else WarmPaperColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BulldogTypography,
        shapes = BulldogShapes,
        content = content
    )
}
