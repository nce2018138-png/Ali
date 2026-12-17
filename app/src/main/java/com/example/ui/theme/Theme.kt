package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StadiumDarkColorScheme = darkColorScheme(
    primary = PitchEmerald,
    onPrimary = OnPitchEmerald,
    primaryContainer = PitchEmeraldContainer,
    onPrimaryContainer = OnPitchEmeraldContainer,
    secondary = FloodlightCyan,
    onSecondary = OnFloodlightCyan,
    secondaryContainer = FloodlightContainer,
    onSecondaryContainer = OnFloodlightContainer,
    tertiary = TrophyGold,
    onTertiary = OnTrophyGold,
    tertiaryContainer = TrophyGoldContainer,
    onTertiaryContainer = OnTrophyGoldContainer,
    error = LiveCrimson,
    onError = OnLiveCrimson,
    errorContainer = LiveCrimsonContainer,
    onErrorContainer = OnLiveCrimsonContainer,
    background = StadiumBg,
    onBackground = TextPrimary,
    surface = StadiumSurface,
    onSurface = TextPrimary,
    surfaceVariant = StadiumSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = StadiumSurfaceElevated,
    outline = StadiumOutline,
    outlineVariant = StadiumOutlineSubtle,
)

val KoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun KoraLiveTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StadiumDarkColorScheme,
        typography = KoraTypography,
        shapes = KoraShapes,
        content = content,
    )
}
