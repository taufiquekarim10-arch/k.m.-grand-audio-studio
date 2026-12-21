package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = ChassisDeep,
    primaryContainer = ModuleRaised,
    onPrimaryContainer = AccentCyan,
    secondary = AccentAmber,
    onSecondary = ChassisDeep,
    secondaryContainer = ModuleSurface,
    onSecondaryContainer = AccentAmber,
    tertiary = AccentGreen,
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
    onError = ChassisDeep
)

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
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
