package com.hyperdroid.launcher.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Windows 11 Fluent Design color tokens calibrated for dark-mode acrylic desktop surfaces.
 */
object Win11Colors {
    // Primary Fluent Accent
    val AccentBlue = Color(0xFF60CDFF)
    val AccentBlueDark = Color(0xFF0078D4)
    val AccentBluePressed = Color(0xFF4CC2FF)

    // Acrylic / Mica Surface Layers
    val TaskbarSurface = Color(0xD91C1F26)
    val TaskbarBorderTop = Color(0x38FFFFFF)
    val FlyoutSurface = Color(0xEB1C1F26)
    val FlyoutSubSurface = Color(0x992A2F3D)
    val FlyoutBorder = Color(0x30FFFFFF)
    val WindowSurface = Color(0xEB1E232E)
    val WindowTitleBar = Color(0xFF171B24)
    val WindowBorder = Color(0x30FFFFFF)

    // Interactive states
    val ItemHover = Color(0x1CFFFFFF)
    val ItemSelected = Color(0x3360CDFF)
    val ItemSelectedBorder = Color(0x8860CDFF)
    val DropTargetFill = Color(0x2960CDFF)
    val DropTargetBorder = Color(0xCC60CDFF)
    val CloseRedHover = Color(0xFFC42B1C)

    // Text hierarchy
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFFB8C0CC)
    val TextMuted = Color(0xFF838C9B)
    val DesktopLabelShadow = Color(0xE6000000)

    // Search & dividers
    val SearchFill = Color(0x24FFFFFF)
    val SearchBorder = Color(0x2BFFFFFF)
    val DividerSubtle = Color(0x1AFFFFFF)

    // Status indicators
    val IndicatorInactive = Color(0x80B8C0CC)
    val ChargingGreen = Color(0xFF6CCB5F)
    val LowBatteryAmber = Color(0xFFFCE100)
}
