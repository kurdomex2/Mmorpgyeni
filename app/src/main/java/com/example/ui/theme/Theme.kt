package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AethermoorDarkScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = ObsidianBg,
    primaryContainer = DeepBronze,
    onPrimaryContainer = WarmGoldBright,
    secondary = AetherCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = AetherCyan,
    tertiary = LunariViolet,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianPanel,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = HpCrimson,
    onError = TextPrimary
)

@Composable
fun AethermoorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AethermoorDarkScheme,
        typography = Typography,
        content = content
    )
}
