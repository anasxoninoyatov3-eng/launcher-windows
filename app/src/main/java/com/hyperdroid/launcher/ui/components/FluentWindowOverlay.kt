package com.hyperdroid.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.hyperdroid.launcher.calculator.BinaryOp
import com.hyperdroid.launcher.calculator.CalculationHistoryEntry
import com.hyperdroid.launcher.calculator.CalculatorMode
import com.hyperdroid.launcher.calculator.CalculatorState
import com.hyperdroid.launcher.data.DesktopIconSize
import com.hyperdroid.launcher.data.FileEntryItem
import com.hyperdroid.launcher.data.FloatingWindowState
import com.hyperdroid.launcher.data.InstalledApp
import com.hyperdroid.launcher.data.OpenFluentWindow
import com.hyperdroid.launcher.data.QuickAccessSection
import com.hyperdroid.launcher.data.WallpaperPreset
import com.hyperdroid.launcher.notepad.NotepadState
import com.hyperdroid.launcher.ui.FileManagerUiState
import com.hyperdroid.launcher.ui.theme.Win11Colors

/**
 * Multi-window Windows 11 Fluent Desktop Window Manager supporting:
 * - Z-order focus layering
 * - Title bar dragging + double-tap maximize/restore
 * - Minimize to taskbar, Maximize/Restore, and Close caption buttons
 * - 8-way edge and corner resizing
 * - 12dp rounded corners, subtle specular borders, and smooth open/minimize/close animations
 */
@Composable
fun FluentWindowHost(
    openWindows: Map<OpenFluentWindow, FloatingWindowState>,
    activeWindow: OpenFluentWindow?,
    desktopWidth: Dp,
    desktopHeight: Dp,
    allApps: List<InstalledApp>,
    currentWallpaper: WallpaperPreset,
    currentIconSize: DesktopIconSize,
    isDefaultLauncher: Boolean,
    calculatorState: CalculatorState,
    fileManagerState: FileManagerUiState,
    notepadState: NotepadState,
    onFocusWindow: (OpenFluentWindow) -> Unit,
    onMoveWindow: (OpenFluentWindow, Float, Float) -> Unit,
    onResizeWindow: (OpenFluentWindow, Float, Float, Float, Float) -> Unit,
    onMinimizeWindow: (OpenFluentWindow) -> Unit,
    onToggleMaximizeWindow: (OpenFluentWindow) -> Unit,
    onCloseWindow: (OpenFluentWindow) -> Unit,
    onSelectWallpaper: (WallpaperPreset) -> Unit,
    onSelectIconSize: (DesktopIconSize) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRefreshApps: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onCalcSetMode: (CalculatorMode) -> Unit,
    onCalcDigit: (Char) -> Unit,
    onCalcDecimal: () -> Unit,
    onCalcBackspace: () -> Unit,
    onCalcClearEntry: () -> Unit,
    onCalcClearAll: () -> Unit,
    onCalcToggleSign: () -> Unit,
    onCalcPercent: () -> Unit,
    onCalcUnary: (String) -> Unit,
    onCalcBinary: (BinaryOp) -> Unit,
    onCalcEvaluate: () -> Unit,
    onCalcConstant: (String) -> Unit,
    onCalcLeftParen: () -> Unit,
    onCalcRightParen: () -> Unit,
    onCalcCycleAngleUnit: () -> Unit,
    onCalcToggleSecond: () -> Unit,
    onCalcToggleSciNotation: () -> Unit,
    onCalcMemoryClear: () -> Unit,
    onCalcMemoryRecall: () -> Unit,
    onCalcMemoryStore: () -> Unit,
    onCalcMemoryAdd: () -> Unit,
    onCalcMemorySubtract: () -> Unit,
    onCalcRecallHistory: (CalculationHistoryEntry) -> Unit,
    onCalcClearHistory: () -> Unit,
    onFmNavigateSection: (QuickAccessSection) -> Unit,
    onFmNavigatePath: (String) -> Unit,
    onFmGoBack: () -> Unit,
    onFmGoForward: () -> Unit,
    onFmGoUp: () -> Unit,
    onFmRefresh: () -> Unit,
    onFmSearchChange: (String) -> Unit,
    onFmToggleViewMode: () -> Unit,
    onFmOpenEntry: (FileEntryItem) -> Unit,
    onFmOpenInNotepad: (FileEntryItem) -> Unit,
    onFmCreateFolder: (String) -> Unit,
    onFmRenameEntry: (FileEntryItem, String) -> Unit,
    onFmCopyEntry: (FileEntryItem) -> Unit,
    onFmCutEntry: (FileEntryItem) -> Unit,
    onFmPaste: () -> Unit,
    onFmDeleteEntry: (FileEntryItem) -> Unit,
    onFmOpenStorageSettings: () -> Unit,
    onFmStoragePermissionResult: () -> Unit,
    onFmClearStatus: () -> Unit,
    onNotepadValueChange: (TextFieldValue) -> Unit,
    onNotepadNew: () -> Unit,
    onNotepadOpenFile: (String) -> Unit,
    onNotepadSaveIfPossible: () -> Boolean,
    onNotepadSaveAs: (String, String) -> Unit,
    onNotepadUndo: () -> Unit,
    onNotepadCut: () -> Unit,
    onNotepadCopy: () -> Unit,
    onNotepadPaste: () -> Unit,
    onNotepadSelectAll: () -> Unit,
    onNotepadGetQuickAccessPath: (QuickAccessSection) -> String,
    onNotepadListDir: suspend (String) -> List<FileEntryItem>,
    onNotepadClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sortedWindows = remember(openWindows) {
        openWindows.values.sortedBy { it.zOrder }
    }

    Box(modifier = modifier.fillMaxSize()) {
        sortedWindows.forEach { winState ->
            key(winState.window) {
                val isFocused = activeWindow == winState.window
                AnimatedVisibility(
                    visible = !winState.isMinimized,
                    enter = fadeIn(tween(150)) + scaleIn(tween(160), initialScale = 0.94f),
                    exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.94f),
                    modifier = Modifier.zIndex(winState.zOrder.toFloat())
                ) {
                    FloatingFluentWindowFrame(
                        winState = winState,
                        isFocused = isFocused,
                        desktopWidth = desktopWidth,
                        desktopHeight = desktopHeight,
                        onFocus = { onFocusWindow(winState.window) },
                        onMove = { dx, dy -> onMoveWindow(winState.window, dx, dy) },
                        onResize = { nx, ny, nw, nh ->
                            onResizeWindow(winState.window, nx, ny, nw, nh)
                        },
                        onMinimize = { onMinimizeWindow(winState.window) },
                        onToggleMaximize = { onToggleMaximizeWindow(winState.window) },
                        onClose = { onCloseWindow(winState.window) },
                        onRefreshApps = onRefreshApps
                    ) {
                        when (winState.window) {
                            OpenFluentWindow.CALCULATOR -> {
                                Win11CalculatorApp(
                                    state = calculatorState,
                                    isWindowFocused = isFocused,
                                    onSetMode = onCalcSetMode,
                                    onDigit = onCalcDigit,
                                    onDecimal = onCalcDecimal,
                                    onBackspace = onCalcBackspace,
                                    onClearEntry = onCalcClearEntry,
                                    onClearAll = onCalcClearAll,
                                    onToggleSign = onCalcToggleSign,
                                    onPercent = onCalcPercent,
                                    onUnary = onCalcUnary,
                                    onBinary = onCalcBinary,
                                    onEvaluate = onCalcEvaluate,
                                    onConstant = onCalcConstant,
                                    onLeftParen = onCalcLeftParen,
                                    onRightParen = onCalcRightParen,
                                    onCycleAngleUnit = onCalcCycleAngleUnit,
                                    onToggleSecond = onCalcToggleSecond,
                                    onToggleScientificNotation = onCalcToggleSciNotation,
                                    onMemoryClear = onCalcMemoryClear,
                                    onMemoryRecall = onCalcMemoryRecall,
                                    onMemoryStore = onCalcMemoryStore,
                                    onMemoryAdd = onCalcMemoryAdd,
                                    onMemorySubtract = onCalcMemorySubtract,
                                    onRecallHistory = onCalcRecallHistory,
                                    onClearHistory = onCalcClearHistory
                                )
                            }

                            OpenFluentWindow.THIS_PC -> {
                                Win11FileManagerApp(
                                    state = fileManagerState,
                                    allApps = allApps,
                                    onNavigateToSection = onFmNavigateSection,
                                    onNavigateToPath = onFmNavigatePath,
                                    onGoBack = onFmGoBack,
                                    onGoForward = onFmGoForward,
                                    onGoUp = onFmGoUp,
                                    onRefresh = onFmRefresh,
                                    onSearchQueryChange = onFmSearchChange,
                                    onToggleViewMode = onFmToggleViewMode,
                                    onOpenEntry = onFmOpenEntry,
                                    onOpenInNotepad = onFmOpenInNotepad,
                                    onCreateFolder = onFmCreateFolder,
                                    onRenameEntry = onFmRenameEntry,
                                    onCopyEntry = onFmCopyEntry,
                                    onCutEntry = onFmCutEntry,
                                    onPaste = onFmPaste,
                                    onDeleteEntry = onFmDeleteEntry,
                                    onOpenStorageSettings = onFmOpenStorageSettings,
                                    onStoragePermissionsResult = onFmStoragePermissionResult,
                                    onLaunchApp = onLaunchApp,
                                    onClearStatus = onFmClearStatus
                                )
                            }

                            OpenFluentWindow.NOTEPAD -> {
                                Win11NotepadApp(
                                    state = notepadState,
                                    hasStoragePermission = fileManagerState.hasStoragePermission,
                                    onValueChange = onNotepadValueChange,
                                    onNewFile = onNotepadNew,
                                    onOpenFile = onNotepadOpenFile,
                                    onSaveIfPossible = onNotepadSaveIfPossible,
                                    onSaveAs = onNotepadSaveAs,
                                    onUndo = onNotepadUndo,
                                    onCut = onNotepadCut,
                                    onCopy = onNotepadCopy,
                                    onPaste = onNotepadPaste,
                                    onSelectAll = onNotepadSelectAll,
                                    onGetQuickAccessPath = onNotepadGetQuickAccessPath,
                                    onListDirectory = onNotepadListDir,
                                    onOpenStorageSettings = onFmOpenStorageSettings,
                                    onClearStatus = onNotepadClearStatus
                                )
                            }

                            OpenFluentWindow.PERSONALIZE -> {
                                PersonalizeContent(
                                    currentWallpaper = currentWallpaper,
                                    currentIconSize = currentIconSize,
                                    isDefaultLauncher = isDefaultLauncher,
                                    onSelectWallpaper = onSelectWallpaper,
                                    onSelectIconSize = onSelectIconSize,
                                    onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingFluentWindowFrame(
    winState: FloatingWindowState,
    isFocused: Boolean,
    desktopWidth: Dp,
    desktopHeight: Dp,
    onFocus: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float, Float, Float) -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onRefreshApps: () -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val latestWinState by rememberUpdatedState(winState)

    val cornerRadius = if (winState.isMaximized) 0.dp else 12.dp
    val xPos = if (winState.isMaximized) 0.dp else winState.xDp.dp
    val yPos = if (winState.isMaximized) 0.dp else winState.yDp.dp
    val frameWidth = if (winState.isMaximized) desktopWidth else winState.widthDp.dp
    val frameHeight = if (winState.isMaximized) desktopHeight else winState.heightDp.dp
    val borderColor = if (isFocused) Color(0x4DFFFFFF) else Win11Colors.WindowBorder

    val titleIcon = when (winState.window) {
        OpenFluentWindow.CALCULATOR -> Icons.Rounded.Calculate
        OpenFluentWindow.THIS_PC -> Icons.Rounded.Computer
        OpenFluentWindow.PERSONALIZE -> Icons.Rounded.Palette
        OpenFluentWindow.NOTEPAD -> Icons.Rounded.EditNote
    }
    val titleText = when (winState.window) {
        OpenFluentWindow.CALCULATOR -> "Calculator"
        OpenFluentWindow.THIS_PC -> "This PC — File Explorer"
        OpenFluentWindow.PERSONALIZE -> "Personalization & Tablet Display"
        OpenFluentWindow.NOTEPAD -> "Notepad"
    }

    Box(
        modifier = Modifier
            .offset(x = xPos, y = yPos)
            .size(width = frameWidth, height = frameHeight)
            .shadow(
                elevation = if (winState.isMaximized) 0.dp else if (isFocused) 18.dp else 8.dp,
                shape = RoundedCornerShape(cornerRadius),
                clip = false
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(Win11Colors.WindowSurface)
            .border(1.dp, borderColor, RoundedCornerShape(cornerRadius))
            .pointerInput(winState.window) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press) {
                            onFocus()
                        }
                    }
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Windows 11 Title Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(Win11Colors.WindowTitleBar)
                    .pointerInput(winState.window) {
                        detectTapGestures(
                            onDoubleTap = { onToggleMaximize() },
                            onPress = { onFocus() }
                        )
                    }
                    .pointerInput(winState.window) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxDp = with(density) { dragAmount.x.toDp().value }
                                val dyDp = with(density) { dragAmount.y.toDp().value }
                                onMove(dxDp, dyDp)
                            }
                        )
                    }
                    .padding(start = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = titleIcon,
                        contentDescription = null,
                        tint = Win11Colors.AccentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = titleText,
                        color = Win11Colors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Windows 11 Caption Buttons (Refresh for This PC + Minimize, Maximize/Restore, Close)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (winState.window == OpenFluentWindow.THIS_PC) {
                        IconButton(onClick = onRefreshApps, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh",
                                tint = Win11Colors.TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    WindowCaptionButton(
                        icon = Icons.Rounded.Minimize,
                        description = "Minimize",
                        isClose = false,
                        onClick = onMinimize
                    )
                    WindowCaptionButton(
                        icon = if (winState.isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                        description = if (winState.isMaximized) "Restore" else "Maximize",
                        isClose = false,
                        onClick = onToggleMaximize
                    )
                    WindowCaptionButton(
                        icon = Icons.Rounded.Close,
                        description = "Close",
                        isClose = true,
                        onClick = onClose
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                content()
            }
        }

        // Edge & Corner Resize Handles (when floating)
        if (!winState.isMaximized) {
            val edgeThickness = 8.dp
            val cornerSize = 14.dp

            // Left edge
            ResizeHandleStrip(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(edgeThickness)
                    .fillMaxHeight()
                    .padding(vertical = cornerSize),
                resizeLeft = true,
                latestWinState = { latestWinState },
                onFocus = onFocus,
                onResize = onResize
            )
            // Right edge
            ResizeHandleStrip(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(edgeThickness)
                    .fillMaxHeight()
                    .padding(vertical = cornerSize),
                resizeRight = true,
                latestWinState = { latestWinState },
                onFocus = onFocus,
                onResize = onResize
            )
            // Top edge
            ResizeHandleStrip(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(edgeThickness)
                    .padding(horizontal = cornerSize),
                resizeTop = true,
                latestWinState = { latestWinState },
                onFocus = onFocus,
                onResize = onResize
            )
            // Bottom edge
            ResizeHandleStrip(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(edgeThickness)
                    .padding(horizontal = cornerSize),
                resizeBottom = true,
                latestWinState = { latestWinState },
                onFocus = onFocus,
                onResize = onResize
            )

            // Corners
            ResizeHandleStrip(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(cornerSize),
                resizeLeft = true,
                resizeTop = true,
                latestWinState = { latestWinState },
                onFocus = onFocus,
                onResize = onResize
            )
            ResizeHandleStrip(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(cornerSize),
                resizeRight = true,
                resizeTop = true,
                latestWinState = { latestWinState },
                onFocus = onFocus,
                onResize = onResize
            )
            ResizeHandleStrip(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(cornerSize),
                resizeLeft = true,
                resizeBottom = true,
                latestWinState = { latestWinState },
                onFocus = onFocus,
                onResize = onResize
            )
            ResizeHandleStrip(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(cornerSize),
                resizeRight = true,
                resizeBottom = true,
                latestWinState = { latestWinState },
                onFocus = onFocus,
                onResize = onResize
            )
        }
    }
}

@Composable
private fun ResizeHandleStrip(
    modifier: Modifier,
    resizeLeft: Boolean = false,
    resizeRight: Boolean = false,
    resizeTop: Boolean = false,
    resizeBottom: Boolean = false,
    latestWinState: () -> FloatingWindowState,
    onFocus: () -> Unit,
    onResize: (Float, Float, Float, Float) -> Unit
) {
    val density = LocalDensity.current
    Box(
        modifier = modifier.pointerInput(resizeLeft, resizeRight, resizeTop, resizeBottom) {
            detectDragGestures(
                onDragStart = { onFocus() },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val dxDp = with(density) { dragAmount.x.toDp().value }
                    val dyDp = with(density) { dragAmount.y.toDp().value }
                    val cur = latestWinState()

                    var nextX = cur.xDp
                    var nextY = cur.yDp
                    var nextW = cur.widthDp
                    var nextH = cur.heightDp

                    if (resizeRight) {
                        nextW = (cur.widthDp + dxDp).coerceAtLeast(cur.minWidthDp)
                    }
                    if (resizeBottom) {
                        nextH = (cur.heightDp + dyDp).coerceAtLeast(cur.minHeightDp)
                    }
                    if (resizeLeft) {
                        val candidateW = (cur.widthDp - dxDp).coerceAtLeast(cur.minWidthDp)
                        val appliedDelta = cur.widthDp - candidateW
                        nextX = cur.xDp + appliedDelta
                        nextW = candidateW
                    }
                    if (resizeTop) {
                        val candidateH = (cur.heightDp - dyDp).coerceAtLeast(cur.minHeightDp)
                        val appliedDelta = cur.heightDp - candidateH
                        nextY = cur.yDp + appliedDelta
                        nextH = candidateH
                    }

                    onResize(nextX, nextY, nextW, nextH)
                }
            )
        }
    )
}

@Composable
private fun WindowCaptionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    isClose: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bgColor = when {
        hovered && isClose -> Win11Colors.CloseRedHover
        hovered -> Win11Colors.ItemHover
        else -> Color.Transparent
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(42.dp)
            .height(38.dp)
            .background(bgColor)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Win11Colors.TextPrimary,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun PersonalizeContent(
    currentWallpaper: WallpaperPreset,
    currentIconSize: DesktopIconSize,
    isDefaultLauncher: Boolean,
    onSelectWallpaper: (WallpaperPreset) -> Unit,
    onSelectIconSize: (DesktopIconSize) -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(22.dp)
    ) {
        Text(
            text = "Background Wallpaper",
            color = Win11Colors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            WallpaperPreset.entries.forEach { preset ->
                val selected = preset == currentWallpaper
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Win11Colors.AccentBlue else Win11Colors.FlyoutBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectWallpaper(preset) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                    ) {
                        Win11Wallpaper(preset = preset)
                    }
                    Text(
                        text = preset.title,
                        color = Win11Colors.TextPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }

        Text(
            text = "Desktop Icon Scaling (2560×1600 Landscape)",
            color = Win11Colors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DesktopIconSize.entries.forEach { sizeOption ->
                val selected = sizeOption == currentIconSize
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (selected) Win11Colors.ItemSelected else Win11Colors.FlyoutSubSurface
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) Win11Colors.AccentBlue else Win11Colors.FlyoutBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectIconSize(sizeOption) }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = sizeOption.label,
                        color = Win11Colors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Win11Colors.FlyoutSubSurface)
                .border(1.dp, Win11Colors.FlyoutBorder, RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = "Default Home Launcher",
                    color = Win11Colors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (isDefaultLauncher) {
                        "HyperDroid is active as your default Android launcher."
                    } else {
                        "Set HyperDroid as the default Home app for full desktop mode."
                    },
                    color = Win11Colors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isDefaultLauncher) Color(0xFF1E3A2F) else Win11Colors.AccentBlueDark
                    )
                    .clickable(onClick = onOpenDefaultLauncherSettings)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (isDefaultLauncher) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isDefaultLauncher) "Default Active" else "Set as Default",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
