package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val IncursionDarkScheme = darkColorScheme(
    primary = SpiderCrimson,
    onPrimary = SilverWeb,
    primaryContainer = SpiderCrimsonDark,
    onPrimaryContainer = SilverWeb,
    secondary = IncursionEmerald,
    onSecondary = ObsidianVoid,
    secondaryContainer = IncursionEmeraldDark,
    onSecondaryContainer = SilverWeb,
    tertiary = MoltenGold,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = SilverWeb,
    surface = DeepSlate,
    onSurface = SilverWeb,
    surfaceVariant = CardGlass,
    onSurfaceVariant = MutedAsh,
    outline = SoftBorder,
    error = WarningCoral
)

@Composable
fun IncursionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IncursionDarkScheme,
        typography = Typography,
        content = content
    )
}
