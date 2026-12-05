package com.hyperdroid.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HyperDroidColorScheme = darkColorScheme(
    primary = Win11Colors.AccentBlue,
    onPrimary = Win11Colors.WindowTitleBar,
    secondary = Win11Colors.AccentBlueDark,
    background = Win11Colors.WindowTitleBar,
    surface = Win11Colors.WindowSurface,
    surfaceVariant = Win11Colors.FlyoutSubSurface,
    onBackground = Win11Colors.TextPrimary,
    onSurface = Win11Colors.TextPrimary,
    onSurfaceVariant = Win11Colors.TextSecondary,
    outline = Win11Colors.FlyoutBorder
)

@Composable
fun HyperDroidTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HyperDroidColorScheme,
        typography = Win11Typography,
        content = content
    )
}
