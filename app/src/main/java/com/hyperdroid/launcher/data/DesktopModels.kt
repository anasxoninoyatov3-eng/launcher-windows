package com.hyperdroid.launcher.data

import android.app.PendingIntent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

enum class DesktopIconSize(val label: String) {
    SMALL("Small icons"),
    MEDIUM("Medium icons"),
    LARGE("Large icons")
}

enum class DesktopSortOrder(val label: String) {
    NAME("Name"),
    SYSTEM_FIRST("Item type")
}

enum class WallpaperPreset(val title: String) {
    WIN11_BLOOM_DARK("Windows 11 Bloom (Dark)"),
    WIN11_BLOOM_TWILIGHT("Twilight Aurora"),
    FLUENT_EMERALD("Fluent Emerald"),
    CARBON_MINIMAL("Carbon Slate")
}

enum class DesktopItemKind {
    SYSTEM_THIS_PC,
    SYSTEM_SETTINGS,
    SYSTEM_CALCULATOR,
    SYSTEM_NOTEPAD,
    SYSTEM_RECYCLE_BIN,
    FOLDER,
    APP
}

@Immutable
data class InstalledApp(
    val id: String,
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isSystemApp: Boolean
)

@Immutable
data class DesktopItem(
    val id: String,
    val label: String,
    val kind: DesktopItemKind,
    val packageName: String? = null,
    val activityName: String? = null,
    val icon: ImageBitmap? = null,
    val col: Int = 0,
    val row: Int = 0
)

@Immutable
data class FolderRecord(
    val id: String,
    val name: String
)

@Immutable
data class ActiveNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val appIcon: ImageBitmap?,
    val title: String,
    val text: String,
    val postTime: Long,
    val isClearable: Boolean,
    val contentIntent: PendingIntent?
)

@Immutable
data class SystemTrayState(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isWifiConnected: Boolean = false,
    val isWifiEnabled: Boolean = false,
    val isNetworkConnected: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val isAirplaneModeOn: Boolean = false,
    val isFlashlightOn: Boolean = false,
    val isFlashlightAvailable: Boolean = false,
    val isAutoRotateOn: Boolean = false,
    val canWriteSystemSettings: Boolean = false,
    val brightnessFraction: Float = 0.5f,
    val volumeLevel: Int = 8,
    val maxVolumeLevel: Int = 15,
    val volumePercent: Int = 53,
    val isMuted: Boolean = false,
    val timeText: String = "12:00",
    val dateText: String = "01.01.2026",
    val fullDateText: String = "Saturday, December 5"
)

enum class OpenFluentWindow {
    THIS_PC,
    PERSONALIZE,
    CALCULATOR,
    NOTEPAD
}

@Immutable
data class FloatingWindowState(
    val window: OpenFluentWindow,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val minWidthDp: Float,
    val minHeightDp: Float,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zOrder: Int = 1
)
