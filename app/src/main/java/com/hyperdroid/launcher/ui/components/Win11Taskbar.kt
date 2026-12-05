package com.hyperdroid.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.data.FloatingWindowState
import com.hyperdroid.launcher.data.InstalledApp
import com.hyperdroid.launcher.data.OpenFluentWindow
import com.hyperdroid.launcher.data.SystemTrayState
import com.hyperdroid.launcher.ui.layout.TabletLayoutSpec
import com.hyperdroid.launcher.ui.theme.Win11Colors

/**
 * Windows 11 Fluent Taskbar calibrated for 11-inch 2560x1600 landscape displays:
 * - Centered Start button, Search pill, built-in Explorer/Personalize, and pinned/active Android apps
 * - Active/running indicator pills underneath app icons
 * - Right-aligned System Tray (Wi-Fi, Bluetooth, Volume, Battery %, 2-line Time/Date, Show Desktop)
 */
@Composable
fun Win11Taskbar(
    layoutSpec: TabletLayoutSpec,
    isStartMenuOpen: Boolean,
    openWindows: Map<OpenFluentWindow, FloatingWindowState>,
    activeWindow: OpenFluentWindow?,
    pinnedApps: List<InstalledApp>,
    recentAppIds: List<String>,
    activeAppId: String?,
    allApps: List<InstalledApp>,
    trayState: SystemTrayState,
    isActionCenterOpen: Boolean,
    notificationCount: Int,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onOpenThisPc: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenNotepad: () -> Unit,
    onOpenPersonalize: () -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onSystemTrayClick: () -> Unit,
    onShowDesktopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Combine pinned apps + recently launched non-pinned apps (Windows 11 dynamic taskbar behavior)
    val pinnedIds = remember(pinnedApps) { pinnedApps.map { it.id }.toSet() }
    val appById = remember(allApps) { allApps.associateBy { it.id } }
    val extraRecentApps = remember(recentAppIds, pinnedIds, appById) {
        recentAppIds.filterNot { it in pinnedIds }.mapNotNull { appById[it] }.take(5)
    }
    val taskbarApps = pinnedApps + extraRecentApps

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(layoutSpec.taskbarHeight)
            .background(Win11Colors.TaskbarSurface)
    ) {
        HorizontalDivider(thickness = 1.dp, color = Win11Colors.TaskbarBorderTop)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            // Center: Start, Search, Explorer, Calculator, Notepad, Personalize, Pinned & Active Freeform Apps
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                StartButton(
                    isActive = isStartMenuOpen,
                    boxSize = layoutSpec.taskbarIconBoxSize,
                    onClick = onStartClick
                )

                TaskbarSearchPill(
                    width = layoutSpec.taskbarSearchWidth,
                    height = 32.dp,
                    onClick = onSearchClick
                )

                // Built-in This PC / Explorer icon
                val thisPcWin = openWindows[OpenFluentWindow.THIS_PC]
                TaskbarSystemIconSlot(
                    boxSize = layoutSpec.taskbarIconBoxSize,
                    isActive = activeWindow == OpenFluentWindow.THIS_PC && thisPcWin?.isMinimized == false,
                    isOpen = thisPcWin != null,
                    onClick = onOpenThisPc
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Computer,
                        contentDescription = "This PC",
                        tint = Color(0xFF4CC2FF),
                        modifier = Modifier.size(layoutSpec.taskbarIconSize)
                    )
                }

                // Built-in Windows 11 Calculator icon (pinned or open)
                val calcWin = openWindows[OpenFluentWindow.CALCULATOR]
                TaskbarSystemIconSlot(
                    boxSize = layoutSpec.taskbarIconBoxSize,
                    isActive = activeWindow == OpenFluentWindow.CALCULATOR && calcWin?.isMinimized == false,
                    isOpen = calcWin != null,
                    onClick = onOpenCalculator
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = "Calculator",
                        tint = Color(0xFF60CDFF),
                        modifier = Modifier.size(layoutSpec.taskbarIconSize)
                    )
                }

                // Built-in Windows 11 Notepad icon
                val notepadWin = openWindows[OpenFluentWindow.NOTEPAD]
                TaskbarSystemIconSlot(
                    boxSize = layoutSpec.taskbarIconBoxSize,
                    isActive = activeWindow == OpenFluentWindow.NOTEPAD && notepadWin?.isMinimized == false,
                    isOpen = notepadWin != null,
                    onClick = onOpenNotepad
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = "Notepad",
                        tint = Color(0xFF7DD3FC),
                        modifier = Modifier.size(layoutSpec.taskbarIconSize)
                    )
                }

                // Built-in Personalize icon
                val personalizeWin = openWindows[OpenFluentWindow.PERSONALIZE]
                TaskbarSystemIconSlot(
                    boxSize = layoutSpec.taskbarIconBoxSize,
                    isActive = activeWindow == OpenFluentWindow.PERSONALIZE && personalizeWin?.isMinimized == false,
                    isOpen = personalizeWin != null,
                    onClick = onOpenPersonalize
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Personalize",
                        tint = Color(0xFFD0DAE8),
                        modifier = Modifier.size(layoutSpec.taskbarIconSize)
                    )
                }

                // Pinned & Recent Android Apps
                taskbarApps.forEach { app ->
                    val isActive = activeAppId == app.id
                    val isRecent = app.id in recentAppIds
                    TaskbarSystemIconSlot(
                        boxSize = layoutSpec.taskbarIconBoxSize,
                        isActive = isActive,
                        isOpen = isRecent,
                        onClick = { onAppClick(app) }
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(layoutSpec.taskbarIconSize)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Android,
                                contentDescription = app.label,
                                tint = Win11Colors.AccentBlue,
                                modifier = Modifier.size(layoutSpec.taskbarIconSize)
                            )
                        }
                    }
                }
            }

            // Right: System Tray (Wi-Fi, Bluetooth, Volume, Battery %, 2-line Time/Date, Notification badge, Show Desktop)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                val trayBg = if (isActionCenterOpen) Win11Colors.ItemSelected else Color.Transparent
                val trayBorder = if (isActionCenterOpen) Win11Colors.ItemSelectedBorder else Color.Transparent

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(trayBg)
                        .border(1.dp, trayBorder, RoundedCornerShape(6.dp))
                        .clickable(onClick = onSystemTrayClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (trayState.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = "Wi-Fi",
                            tint = if (trayState.isWifiConnected) Win11Colors.TextPrimary else Win11Colors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )

                        Icon(
                            imageVector = if (trayState.isBluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                            contentDescription = "Bluetooth",
                            tint = if (trayState.isBluetoothEnabled) Win11Colors.AccentBlue else Win11Colors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )

                        Icon(
                            imageVector = if (trayState.isMuted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = "Volume",
                            tint = Win11Colors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val batteryTint = when {
                                trayState.isCharging -> Win11Colors.ChargingGreen
                                trayState.batteryPercent <= 15 -> Win11Colors.LowBatteryAmber
                                else -> Win11Colors.TextPrimary
                            }
                            Icon(
                                imageVector = if (trayState.isCharging) {
                                    Icons.Rounded.BatteryChargingFull
                                } else {
                                    Icons.Rounded.BatteryFull
                                },
                                contentDescription = "Battery",
                                tint = batteryTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${trayState.batteryPercent}%",
                                color = Win11Colors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // 2-line Time & Date
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = trayState.timeText,
                            color = Win11Colors.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 13.sp,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = trayState.dateText,
                            color = Win11Colors.TextSecondary,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            textAlign = TextAlign.End
                        )
                    }

                    if (notificationCount > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Win11Colors.AccentBlue)
                        ) {
                            Text(
                                text = if (notificationCount > 9) "9+" else notificationCount.toString(),
                                color = Color(0xFF0A1424),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))

                // Windows 11 Show Desktop sliver
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0x28FFFFFF))
                        .clickable(onClick = onShowDesktopClick)
                )
            }
        }
    }
}

@Composable
private fun StartButton(
    isActive: Boolean,
    boxSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bgColor by animateColorAsState(
        targetValue = when {
            isActive -> Win11Colors.ItemSelected
            hovered -> Win11Colors.ItemHover
            else -> Color.Transparent
        },
        label = "startBg"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(boxSize)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Canvas(modifier = Modifier.size(21.dp)) {
            val gap = 1.8.dp.toPx()
            val pane = (size.width - gap) / 2f
            val radius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
            drawRoundRect(
                color = Color(0xFF4CC2FF),
                topLeft = Offset.Zero,
                size = Size(pane, pane),
                cornerRadius = radius
            )
            drawRoundRect(
                color = Color(0xFF4CC2FF),
                topLeft = Offset(pane + gap, 0f),
                size = Size(pane, pane),
                cornerRadius = radius
            )
            drawRoundRect(
                color = Color(0xFF0078D4),
                topLeft = Offset(0f, pane + gap),
                size = Size(pane, pane),
                cornerRadius = radius
            )
            drawRoundRect(
                color = Color(0xFF0078D4),
                topLeft = Offset(pane + gap, pane + gap),
                size = Size(pane, pane),
                cornerRadius = radius
            )
        }
    }
}

@Composable
private fun TaskbarSearchPill(
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bgColor by animateColorAsState(
        targetValue = if (hovered) Color(0x33FFFFFF) else Win11Colors.SearchFill,
        label = "searchBg"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, Win11Colors.SearchBorder, CircleShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search",
            tint = Win11Colors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Search",
            color = Win11Colors.TextSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun TaskbarSystemIconSlot(
    boxSize: androidx.compose.ui.unit.Dp,
    isActive: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bgColor by animateColorAsState(
        targetValue = when {
            isActive -> Color(0x2BFFFFFF)
            hovered -> Win11Colors.ItemHover
            else -> Color.Transparent
        },
        label = "slotBg"
    )
    val pillWidth by animateDpAsState(
        targetValue = when {
            isActive -> 16.dp
            isOpen -> 6.dp
            else -> 0.dp
        },
        label = "pillWidth"
    )

    Box(
        modifier = Modifier
            .size(boxSize)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Box(modifier = Modifier.align(Alignment.Center)) {
            content()
        }
        if (pillWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .width(pillWidth)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) Win11Colors.AccentBlue else Win11Colors.IndicatorInactive
                    )
            )
        }
    }
}
