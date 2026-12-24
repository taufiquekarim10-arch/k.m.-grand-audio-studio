package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioColorScheme = darkColorScheme(
    primary = AccentAmber,
    onPrimary = ChassisDeep,
    primaryContainer = ModuleRaised,
    onPrimaryContainer = AccentGoldBright,
    secondary = AccentGreen,
    onSecondary = ChassisDeep,
    secondaryContainer = ModuleSurface,
    onSecondaryContainer = AccentGreen,
    tertiary = AccentCyan,
    onTertiary = ChassisDeep,
    background = ChassisDeep,
    onBackground = TextPrimary,
    surface = ConsoleBase,
    onSurface = TextPrimary,
    surfaceVariant = StripSurface,
    onSurfaceVariant = TextSecondary,
    outline = BevelBorder,
    outlineVariant = GridLineMajor,
    error = AccentRed,
    onError = TextPrimary
)

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
