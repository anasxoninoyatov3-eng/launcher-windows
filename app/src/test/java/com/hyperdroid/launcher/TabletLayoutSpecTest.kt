package com.hyperdroid.launcher.ui.layout

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.data.DesktopIconSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabletLayoutSpecTest {

    @Test
    fun xiaomiPad5ProLandscapeMetrics_areCrispAndProportional() {
        // 2560x1600 px at xhdpi (320dpi / 2.0x) = 1280x800dp
        val spec = TabletLayoutSpec.calculate(
            availableWidth = 1280.dp,
            availableHeight = 800.dp,
            iconSizeMode = DesktopIconSize.MEDIUM
        )

        assertEquals(48.dp, spec.taskbarHeight)
        assertEquals(44.dp, spec.desktopIconSize)
        assertEquals(12.sp, spec.desktopLabelSize)
        assertEquals(12.dp, spec.windowCornerRadius)
        assertEquals(620.dp, spec.startMenuWidth)
        assertEquals(680.dp, spec.startMenuHeight)
        assertEquals(6, spec.startMenuColumns)
        assertTrue(spec.cellWidth >= 96.dp)
        assertTrue(spec.cellHeight >= 96.dp)
        assertTrue(spec.columns >= 12)
        assertTrue(spec.rows >= 7)
    }

    @Test
    fun iconSizeModes_scaleDesktopIconsAndLabels() {
        val small = TabletLayoutSpec.calculate(1280.dp, 800.dp, DesktopIconSize.SMALL)
        val medium = TabletLayoutSpec.calculate(1280.dp, 800.dp, DesktopIconSize.MEDIUM)
        val large = TabletLayoutSpec.calculate(1280.dp, 800.dp, DesktopIconSize.LARGE)

        assertTrue(small.columns > medium.columns)
        assertTrue(medium.columns > large.columns)
        assertTrue(small.desktopIconSize < medium.desktopIconSize)
        assertTrue(medium.desktopIconSize < large.desktopIconSize)
    }
}
