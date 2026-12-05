package com.hyperdroid.launcher.ui.layout

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.data.DesktopIconSize
import kotlin.math.floor

/**
 * Responsive layout specification tailored for an 11-inch 2560x1600 landscape tablet
 * (Xiaomi Pad 5 Pro, ~1280x800dp at xhdpi/320dpi), while adapting cleanly to other screens.
 */
@Immutable
data class TabletLayoutSpec(
    val columns: Int,
    val rows: Int,
    val cellWidth: Dp,
    val cellHeight: Dp,
    val gridHorizontalPadding: Dp,
    val gridTopPadding: Dp,
    val gridBottomPadding: Dp,
    val desktopIconSize: Dp,
    val desktopLabelSize: TextUnit,
    val taskbarHeight: Dp,
    val taskbarIconBoxSize: Dp,
    val taskbarIconSize: Dp,
    val taskbarSearchWidth: Dp,
    val windowCornerRadius: Dp,
    val startMenuWidth: Dp,
    val startMenuHeight: Dp,
    val startMenuColumns: Int,
    val contextMenuWidth: Dp
) {
    companion object {
        fun calculate(
            availableWidth: Dp,
            availableHeight: Dp,
            iconSizeMode: DesktopIconSize
        ): TabletLayoutSpec {
            val isLargeTablet = availableWidth >= 960.dp
            val taskbarHeight = 48.dp
            val horizontalPad = if (isLargeTablet) 16.dp else 10.dp
            val topPad = if (isLargeTablet) 14.dp else 10.dp
            val bottomPad = 10.dp

            val targetCellWidth = when (iconSizeMode) {
                DesktopIconSize.SMALL -> if (isLargeTablet) 82.dp else 72.dp
                DesktopIconSize.MEDIUM -> if (isLargeTablet) 96.dp else 84.dp
                DesktopIconSize.LARGE -> if (isLargeTablet) 114.dp else 98.dp
            }
            val targetCellHeight = when (iconSizeMode) {
                DesktopIconSize.SMALL -> if (isLargeTablet) 84.dp else 76.dp
                DesktopIconSize.MEDIUM -> if (isLargeTablet) 96.dp else 88.dp
                DesktopIconSize.LARGE -> if (isLargeTablet) 114.dp else 104.dp
            }

            val usableWidth = (availableWidth - horizontalPad * 2).coerceAtLeast(targetCellWidth)
            val usableHeight = (availableHeight - taskbarHeight - topPad - bottomPad).coerceAtLeast(targetCellHeight)

            val cols = floor((usableWidth / targetCellWidth).toDouble()).toInt().coerceAtLeast(4)
            val rows = floor((usableHeight / targetCellHeight).toDouble()).toInt().coerceAtLeast(3)

            // Distribute remaining horizontal/vertical slack evenly so 96dp+ cells never clip or overlap
            val exactCellWidth = usableWidth / cols
            val exactCellHeight = usableHeight / rows

            val iconDp = when (iconSizeMode) {
                DesktopIconSize.SMALL -> 36.dp
                DesktopIconSize.MEDIUM -> 44.dp
                DesktopIconSize.LARGE -> 54.dp
            }
            val labelSp = when (iconSizeMode) {
                DesktopIconSize.SMALL -> 11.sp
                DesktopIconSize.MEDIUM -> 12.sp
                DesktopIconSize.LARGE -> 13.sp
            }

            val startMenuWidth = (availableWidth - 48.dp).coerceIn(360.dp, 620.dp)
            val startMenuHeight = (availableHeight - taskbarHeight - 24.dp).coerceIn(380.dp, 680.dp)

            return TabletLayoutSpec(
                columns = cols,
                rows = rows,
                cellWidth = exactCellWidth,
                cellHeight = exactCellHeight,
                gridHorizontalPadding = horizontalPad,
                gridTopPadding = topPad,
                gridBottomPadding = bottomPad,
                desktopIconSize = iconDp,
                desktopLabelSize = labelSp,
                taskbarHeight = taskbarHeight,
                taskbarIconBoxSize = 40.dp,
                taskbarIconSize = 24.dp,
                taskbarSearchWidth = if (isLargeTablet) 176.dp else 120.dp,
                windowCornerRadius = 12.dp,
                startMenuWidth = startMenuWidth,
                startMenuHeight = startMenuHeight,
                startMenuColumns = if (startMenuWidth >= 560.dp) 6 else 4,
                contextMenuWidth = 228.dp
            )
        }
    }
}
