package com.hyperdroid.launcher.ui.components

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.data.ActiveNotificationItem
import com.hyperdroid.launcher.data.SystemTrayState
import com.hyperdroid.launcher.ui.theme.Win11Colors
import kotlin.math.roundToInt

/**
 * Windows 11 Action Center anchored above the bottom-right System Tray:
 * - Top: Notification Center drawer backed by NotificationListenerService
 * - Bottom: Quick Settings panel (Wi-Fi, Bluetooth, Airplane Mode, Flashlight, Auto-Rotate,
 *   plus real-time Screen Brightness and Media Volume sliders)
 */
@Composable
fun ActionCenterOverlay(
    visible: Boolean,
    trayState: SystemTrayState,
    notifications: List<ActiveNotificationItem>,
    isNotificationAccessGranted: Boolean,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onAirplaneModeClick: () -> Unit,
    onFlashlightClick: () -> Unit,
    onAutoRotateClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onGrantWriteSettings: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onOpenNotification: (ActiveNotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 6 },
        exit = fadeOut(tween(130)) + slideOutVertically(tween(130)) { it / 6 },
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.width(384.dp)
        ) {
            // 1. Notification Center Drawer (above Quick Settings)
            NotificationCenterDrawer(
                fullDateText = trayState.fullDateText,
                notifications = notifications,
                isAccessGranted = isNotificationAccessGranted,
                onGrantAccess = onGrantNotificationAccess,
                onOpenNotification = onOpenNotification,
                onDismissNotification = onDismissNotification,
                onClearAll = onClearAllNotifications
            )

            // 2. Quick Settings Panel
            QuickSettingsPanel(
                trayState = trayState,
                onWifiClick = onWifiClick,
                onBluetoothClick = onBluetoothClick,
                onAirplaneModeClick = onAirplaneModeClick,
                onFlashlightClick = onFlashlightClick,
                onAutoRotateClick = onAutoRotateClick,
                onOpenSettingsClick = onOpenSettingsClick,
                onBrightnessChange = onBrightnessChange,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                onGrantWriteSettings = onGrantWriteSettings
            )
        }
    }
}

@Composable
private fun NotificationCenterDrawer(
    fullDateText: String,
    notifications: List<ActiveNotificationItem>,
    isAccessGranted: Boolean,
    onGrantAccess: () -> Unit,
    onOpenNotification: (ActiveNotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Win11Colors.FlyoutSurface)
            .border(1.dp, Win11Colors.FlyoutBorder, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = "Notifications",
                    color = Win11Colors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = fullDateText,
                    color = Win11Colors.TextSecondary,
                    fontSize = 11.sp
                )
            }

            if (isAccessGranted && notifications.any { it.isClearable }) {
                Text(
                    text = "Clear all",
                    color = Win11Colors.AccentBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Win11Colors.FlyoutSubSurface)
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            !isAccessGranted -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Win11Colors.FlyoutSubSurface)
                        .border(1.dp, Win11Colors.DividerSubtle, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Notification access is required to display live Android notifications here.",
                        color = Win11Colors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Win11Colors.AccentBlueDark)
                            .clickable(onClick = onGrantAccess)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Grant Notification Access",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            notifications.isEmpty() -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = Win11Colors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "No new notifications",
                        color = Win11Colors.TextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 228.dp)
                ) {
                    items(notifications, key = { it.key }) { item ->
                        NotificationCard(
                            item = item,
                            onOpen = { onOpenNotification(item) },
                            onDismiss = { onDismissNotification(item.key) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: ActiveNotificationItem,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val timeAgo = remember(item.postTime) {
        DateUtils.getRelativeTimeSpanString(
            item.postTime,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Win11Colors.FlyoutSubSurface)
            .border(1.dp, Win11Colors.DividerSubtle, RoundedCornerShape(10.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (item.appIcon != null) {
                    Image(
                        bitmap = item.appIcon,
                        contentDescription = item.appName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Android,
                        contentDescription = null,
                        tint = Win11Colors.AccentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = item.appName,
                    color = Win11Colors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "• $timeAgo",
                    color = Win11Colors.TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }

            if (item.isClearable) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss notification",
                        tint = Win11Colors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = item.title,
            color = Win11Colors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (item.text.isNotEmpty()) {
            Text(
                text = item.text,
                color = Win11Colors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickSettingsPanel(
    trayState: SystemTrayState,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onAirplaneModeClick: () -> Unit,
    onFlashlightClick: () -> Unit,
    onAutoRotateClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onGrantWriteSettings: () -> Unit
) {
    // Keep local slider values responsive while dragging, synced with system state
    var sliderBrightness by remember(trayState.brightnessFraction) {
        mutableFloatStateOf(trayState.brightnessFraction)
    }
    val systemVolumeFraction = remember(trayState.volumeLevel, trayState.maxVolumeLevel) {
        if (trayState.maxVolumeLevel > 0) {
            trayState.volumeLevel.toFloat() / trayState.maxVolumeLevel.toFloat()
        } else {
            0f
        }
    }
    var sliderVolume by remember(systemVolumeFraction) {
        mutableFloatStateOf(systemVolumeFraction)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Win11Colors.FlyoutSurface)
            .border(1.dp, Win11Colors.FlyoutBorder, RoundedCornerShape(12.dp))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            // Row 1: Wi-Fi, Bluetooth, Airplane Mode
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickSettingTile(
                    icon = if (trayState.isWifiEnabled || trayState.isWifiConnected) {
                        Icons.Rounded.Wifi
                    } else {
                        Icons.Rounded.WifiOff
                    },
                    label = "Wi-Fi",
                    active = trayState.isWifiEnabled || trayState.isWifiConnected,
                    onClick = onWifiClick,
                    modifier = Modifier.weight(1f)
                )
                QuickSettingTile(
                    icon = if (trayState.isBluetoothEnabled) {
                        Icons.Rounded.Bluetooth
                    } else {
                        Icons.Rounded.BluetoothDisabled
                    },
                    label = "Bluetooth",
                    active = trayState.isBluetoothEnabled,
                    onClick = onBluetoothClick,
                    modifier = Modifier.weight(1f)
                )
                QuickSettingTile(
                    icon = if (trayState.isAirplaneModeOn) {
                        Icons.Rounded.AirplanemodeActive
                    } else {
                        Icons.Rounded.AirplanemodeInactive
                    },
                    label = "Airplane mode",
                    active = trayState.isAirplaneModeOn,
                    onClick = onAirplaneModeClick,
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 2: Flashlight, Auto-Rotate, All Settings
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickSettingTile(
                    icon = if (trayState.isFlashlightOn) {
                        Icons.Rounded.FlashlightOn
                    } else {
                        Icons.Rounded.FlashlightOff
                    },
                    label = if (trayState.isFlashlightAvailable) "Flashlight" else "No Flash",
                    active = trayState.isFlashlightOn,
                    enabled = trayState.isFlashlightAvailable,
                    onClick = onFlashlightClick,
                    modifier = Modifier.weight(1f)
                )
                QuickSettingTile(
                    icon = if (trayState.isAutoRotateOn) {
                        Icons.Rounded.ScreenRotation
                    } else {
                        Icons.Rounded.ScreenLockRotation
                    },
                    label = "Auto-rotate",
                    active = trayState.isAutoRotateOn,
                    onClick = onAutoRotateClick,
                    modifier = Modifier.weight(1f)
                )
                QuickSettingTile(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    active = false,
                    onClick = onOpenSettingsClick,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Screen Brightness Slider
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Brightness6,
                        contentDescription = "Brightness",
                        tint = Win11Colors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Slider(
                        value = sliderBrightness,
                        onValueChange = { next ->
                            sliderBrightness = next
                            onBrightnessChange(next)
                        },
                        valueRange = 0.04f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Win11Colors.AccentBlue,
                            activeTrackColor = Win11Colors.AccentBlue,
                            inactiveTrackColor = Color(0x40FFFFFF)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                    )
                    Text(
                        text = "${(sliderBrightness * 100).roundToInt()}%",
                        color = Win11Colors.TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.width(34.dp)
                    )
                }

                if (!trayState.canWriteSystemSettings) {
                    Text(
                        text = "Tap to allow system brightness & auto-rotate control",
                        color = Win11Colors.AccentBlue,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .padding(start = 26.dp, top = 2.dp)
                            .clickable(onClick = onGrantWriteSettings)
                    )
                }
            }

            // Media Volume Slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = if (trayState.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = "Media Volume",
                        tint = Win11Colors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Slider(
                    value = sliderVolume,
                    onValueChange = { next ->
                        sliderVolume = next
                        onVolumeChange(next)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Win11Colors.AccentBlue,
                        activeTrackColor = Win11Colors.AccentBlue,
                        inactiveTrackColor = Color(0x40FFFFFF)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                )
                Text(
                    text = "${(sliderVolume * 100).roundToInt()}%",
                    color = Win11Colors.TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.width(34.dp)
                )
            }
        }

        // Bottom Footer Bar (Battery status + Settings shortcut)
        HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF171B25))
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    contentDescription = null,
                    tint = batteryTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (trayState.isCharging) {
                        "${trayState.batteryPercent}% • Charging"
                    } else {
                        "${trayState.batteryPercent}%"
                    },
                    color = Win11Colors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            IconButton(
                onClick = onOpenSettingsClick,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Android Settings",
                    tint = Win11Colors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickSettingTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        !enabled -> Color(0x402C3344)
        active -> Win11Colors.AccentBlue
        else -> Win11Colors.FlyoutSubSurface
    }
    val contentColor = when {
        !enabled -> Win11Colors.TextMuted
        active -> Color(0xFF0A1424)
        else -> Win11Colors.TextPrimary
    }
    val borderColor = if (active) Win11Colors.AccentBlue else Win11Colors.DividerSubtle

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                .clickable(enabled = enabled, onClick = onClick)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            color = if (enabled) Win11Colors.TextPrimary else Win11Colors.TextMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
