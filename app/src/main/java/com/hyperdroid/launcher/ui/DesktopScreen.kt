package com.hyperdroid.launcher.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hyperdroid.launcher.data.OpenFluentWindow
import com.hyperdroid.launcher.ui.components.ActionCenterOverlay
import com.hyperdroid.launcher.ui.components.ContextMenuTarget
import com.hyperdroid.launcher.ui.components.DesktopContextMenuOverlay
import com.hyperdroid.launcher.ui.components.DesktopIconGrid
import com.hyperdroid.launcher.ui.components.FluentWindowHost
import com.hyperdroid.launcher.ui.components.StartMenuOverlay
import com.hyperdroid.launcher.ui.components.Win11Taskbar
import com.hyperdroid.launcher.ui.components.Win11Wallpaper
import com.hyperdroid.launcher.ui.layout.TabletLayoutSpec

@Composable
fun DesktopScreen(
    viewModel: DesktopViewModel,
    contextMenuTarget: ContextMenuTarget?,
    onContextMenuChange: (ContextMenuTarget?) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val layoutSpec = remember(maxWidth, maxHeight, state.iconSize) {
            TabletLayoutSpec.calculate(
                availableWidth = maxWidth,
                availableHeight = maxHeight,
                iconSizeMode = state.iconSize
            )
        }

        val desktopHeight = (maxHeight - layoutSpec.taskbarHeight).coerceAtLeast(240.dp)

        LaunchedEffect(layoutSpec.columns, layoutSpec.rows, maxWidth, desktopHeight) {
            viewModel.updateDesktopBounds(maxWidth.value, desktopHeight.value)
            viewModel.updateGridCapacity(layoutSpec.columns, layoutSpec.rows)
        }

        // 1. Native-resolution Fluent Wallpaper
        Win11Wallpaper(preset = state.wallpaper)

        // 2. Draggable Desktop App Icons Grid
        DesktopIconGrid(
            items = state.desktopItems,
            selectedItemId = state.selectedDesktopItemId,
            layoutSpec = layoutSpec,
            onSelectItem = { id ->
                onContextMenuChange(null)
                viewModel.selectDesktopItem(id)
            },
            onLaunchItem = { item ->
                onContextMenuChange(null)
                viewModel.launchDesktopItem(item)
            },
            onMoveItem = { itemId, col, row ->
                viewModel.moveDesktopItem(itemId, col, row)
            },
            onEmptyDesktopContextMenu = { pos ->
                viewModel.closeStartMenu()
                viewModel.closeActionCenter()
                viewModel.selectDesktopItem(null)
                onContextMenuChange(ContextMenuTarget.Desktop(pos))
            },
            onItemContextMenu = { item, pos ->
                viewModel.closeStartMenu()
                viewModel.closeActionCenter()
                onContextMenuChange(ContextMenuTarget.Item(item, pos))
            },
            onEmptyDesktopTap = {
                onContextMenuChange(null)
                viewModel.closeStartMenu()
                viewModel.closeActionCenter()
                viewModel.selectDesktopItem(null)
            }
        )

        // 3. Multi-Window Floating Fluent Window Manager (Calculator, This PC, Personalize)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = layoutSpec.taskbarHeight)
        ) {
            FluentWindowHost(
                openWindows = state.openWindows,
                activeWindow = state.activeWindow,
                desktopWidth = maxWidth,
                desktopHeight = desktopHeight,
                allApps = state.installedApps,
                currentWallpaper = state.wallpaper,
                currentIconSize = state.iconSize,
                isDefaultLauncher = state.isDefaultLauncher,
                calculatorState = state.calculatorState,
                fileManagerState = state.fileManagerState,
                notepadState = state.notepadState,
                onFocusWindow = viewModel::focusWindow,
                onMoveWindow = viewModel::moveWindow,
                onResizeWindow = viewModel::resizeWindow,
                onMinimizeWindow = viewModel::minimizeWindow,
                onToggleMaximizeWindow = viewModel::toggleMaximizeWindow,
                onCloseWindow = viewModel::closeFluentWindow,
                onSelectWallpaper = viewModel::setWallpaper,
                onSelectIconSize = viewModel::setIconSize,
                onLaunchApp = viewModel::launchInstalledApp,
                onRefreshApps = viewModel::refreshApps,
                onOpenDefaultLauncherSettings = viewModel::openDefaultLauncherSettings,
                onCalcSetMode = viewModel::calcSetMode,
                onCalcDigit = viewModel::calcInputDigit,
                onCalcDecimal = viewModel::calcInputDecimal,
                onCalcBackspace = viewModel::calcBackspace,
                onCalcClearEntry = viewModel::calcClearEntry,
                onCalcClearAll = viewModel::calcClearAll,
                onCalcToggleSign = viewModel::calcToggleSign,
                onCalcPercent = viewModel::calcPercent,
                onCalcUnary = viewModel::calcUnary,
                onCalcBinary = viewModel::calcBinary,
                onCalcEvaluate = viewModel::calcEvaluate,
                onCalcConstant = viewModel::calcConstant,
                onCalcLeftParen = viewModel::calcLeftParen,
                onCalcRightParen = viewModel::calcRightParen,
                onCalcCycleAngleUnit = viewModel::calcCycleAngleUnit,
                onCalcToggleSecond = viewModel::calcToggleSecond,
                onCalcToggleSciNotation = viewModel::calcToggleScientificNotation,
                onCalcMemoryClear = viewModel::calcMemoryClear,
                onCalcMemoryRecall = viewModel::calcMemoryRecall,
                onCalcMemoryStore = viewModel::calcMemoryStore,
                onCalcMemoryAdd = viewModel::calcMemoryAdd,
                onCalcMemorySubtract = viewModel::calcMemorySubtract,
                onCalcRecallHistory = viewModel::calcRecallHistory,
                onCalcClearHistory = viewModel::calcClearHistory,
                onFmNavigateSection = viewModel::fmNavigateToSection,
                onFmNavigatePath = viewModel::fmNavigateToPath,
                onFmGoBack = viewModel::fmGoBack,
                onFmGoForward = viewModel::fmGoForward,
                onFmGoUp = viewModel::fmGoUp,
                onFmRefresh = viewModel::fmRefresh,
                onFmSearchChange = viewModel::fmSetSearchQuery,
                onFmToggleViewMode = viewModel::fmToggleViewMode,
                onFmOpenEntry = viewModel::fmOpenEntry,
                onFmOpenInNotepad = viewModel::fmOpenInNotepad,
                onFmCreateFolder = viewModel::fmCreateFolder,
                onFmRenameEntry = viewModel::fmRenameEntry,
                onFmCopyEntry = viewModel::fmCopyEntry,
                onFmCutEntry = viewModel::fmCutEntry,
                onFmPaste = viewModel::fmPaste,
                onFmDeleteEntry = viewModel::fmDeleteEntry,
                onFmOpenStorageSettings = viewModel::fmOpenStoragePermissionSettings,
                onFmStoragePermissionResult = viewModel::refreshSystemPermissions,
                onFmClearStatus = viewModel::fmClearStatus,
                onNotepadValueChange = viewModel::notepadOnValueChange,
                onNotepadNew = viewModel::notepadNewFile,
                onNotepadOpenFile = viewModel::notepadOpenFile,
                onNotepadSaveIfPossible = viewModel::notepadSaveIfPossible,
                onNotepadSaveAs = viewModel::notepadSaveAs,
                onNotepadUndo = viewModel::notepadUndo,
                onNotepadCut = viewModel::notepadCut,
                onNotepadCopy = viewModel::notepadCopy,
                onNotepadPaste = viewModel::notepadPaste,
                onNotepadSelectAll = viewModel::notepadSelectAll,
                onNotepadGetQuickAccessPath = viewModel::fmGetQuickAccessPath,
                onNotepadListDir = viewModel::fmListDirectoryForPicker,
                onNotepadClearStatus = viewModel::notepadClearStatus
            )
        }

        // 4. Scrim to dismiss Start Menu or Action Center when tapping outside
        if (state.isStartMenuOpen || state.isActionCenterOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = layoutSpec.taskbarHeight)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            viewModel.closeStartMenu()
                            viewModel.closeActionCenter()
                        })
                    }
            )
        }

        // 5. Centered Windows 11 Start Menu Overlay
        StartMenuOverlay(
            visible = state.isStartMenuOpen,
            layoutSpec = layoutSpec,
            allApps = state.installedApps,
            pinnedApps = state.pinnedTaskbarApps,
            searchQuery = state.startSearchQuery,
            focusSearch = state.focusStartSearch,
            isDefaultLauncher = state.isDefaultLauncher,
            onSearchQueryChange = viewModel::updateStartSearchQuery,
            onLaunchApp = viewModel::launchInstalledApp,
            onOpenCalculator = { viewModel.openFluentWindow(OpenFluentWindow.CALCULATOR) },
            onOpenNotepad = { viewModel.openFluentWindow(OpenFluentWindow.NOTEPAD) },
            onTogglePinTaskbar = viewModel::togglePinTaskbar,
            onOpenPersonalize = { viewModel.openFluentWindow(OpenFluentWindow.PERSONALIZE) },
            onOpenAndroidSettings = viewModel::openAndroidSettings,
            onOpenDefaultLauncherSettings = viewModel::openDefaultLauncherSettings,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = layoutSpec.taskbarHeight + 12.dp)
        )

        // 5b. Bottom-Right Windows 11 Action Center & Notification Center Drawer
        ActionCenterOverlay(
            visible = state.isActionCenterOpen,
            trayState = state.systemTray,
            notifications = state.notifications,
            isNotificationAccessGranted = state.isNotificationAccessGranted,
            onWifiClick = viewModel::openWifiTogglePanel,
            onBluetoothClick = viewModel::openBluetoothSettings,
            onAirplaneModeClick = viewModel::openAirplaneModeSettings,
            onFlashlightClick = viewModel::toggleFlashlight,
            onAutoRotateClick = viewModel::toggleAutoRotate,
            onOpenSettingsClick = viewModel::openAndroidSettings,
            onBrightnessChange = viewModel::setScreenBrightness,
            onVolumeChange = viewModel::setMediaVolume,
            onToggleMute = viewModel::toggleMediaMute,
            onGrantWriteSettings = viewModel::openWriteSettingsPermission,
            onGrantNotificationAccess = viewModel::openNotificationListenerSettings,
            onOpenNotification = viewModel::openNotification,
            onDismissNotification = viewModel::dismissNotification,
            onClearAllNotifications = viewModel::clearAllNotifications,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = layoutSpec.taskbarHeight + 12.dp)
        )

        // 6. Bottom Windows 11 Taskbar
        Win11Taskbar(
            layoutSpec = layoutSpec,
            isStartMenuOpen = state.isStartMenuOpen,
            openWindows = state.openWindows,
            activeWindow = state.activeWindow,
            pinnedApps = state.pinnedTaskbarApps,
            recentAppIds = state.recentTaskbarAppIds,
            activeAppId = state.activeTaskbarAppId,
            allApps = state.installedApps,
            trayState = state.systemTray,
            isActionCenterOpen = state.isActionCenterOpen,
            notificationCount = state.notifications.size,
            onStartClick = {
                onContextMenuChange(null)
                viewModel.toggleStartMenu(focusSearch = false)
            },
            onSearchClick = {
                onContextMenuChange(null)
                viewModel.toggleStartMenu(focusSearch = true)
            },
            onOpenThisPc = {
                onContextMenuChange(null)
                viewModel.toggleTaskbarWindow(OpenFluentWindow.THIS_PC)
            },
            onOpenCalculator = {
                onContextMenuChange(null)
                viewModel.toggleTaskbarWindow(OpenFluentWindow.CALCULATOR)
            },
            onOpenNotepad = {
                onContextMenuChange(null)
                viewModel.toggleTaskbarWindow(OpenFluentWindow.NOTEPAD)
            },
            onOpenPersonalize = {
                onContextMenuChange(null)
                viewModel.toggleTaskbarWindow(OpenFluentWindow.PERSONALIZE)
            },
            onAppClick = { app ->
                onContextMenuChange(null)
                viewModel.launchInstalledApp(app)
            },
            onSystemTrayClick = {
                onContextMenuChange(null)
                viewModel.toggleActionCenter()
            },
            onShowDesktopClick = {
                onContextMenuChange(null)
                viewModel.showDesktop()
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // 7. Floating Desktop / Item Context Menu
        if (contextMenuTarget != null) {
            val pinnedIds = remember(state.pinnedTaskbarApps) {
                state.pinnedTaskbarApps.map { it.id }.toSet()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onContextMenuChange(null) })
                    }
            )
            DesktopContextMenuOverlay(
                target = contextMenuTarget,
                containerWidth = maxWidth,
                containerHeight = maxHeight - layoutSpec.taskbarHeight,
                menuWidth = layoutSpec.contextMenuWidth,
                currentIconSize = state.iconSize,
                isItemPinned = (contextMenuTarget as? ContextMenuTarget.Item)?.item?.id in pinnedIds,
                onSetIconSize = viewModel::setIconSize,
                onSortBy = viewModel::sortDesktop,
                onRefresh = viewModel::refreshApps,
                onNewFolder = viewModel::createNewFolder,
                onPersonalize = { viewModel.openFluentWindow(OpenFluentWindow.PERSONALIZE) },
                onLaunchItem = viewModel::launchDesktopItem,
                onTogglePinTaskbar = viewModel::togglePinTaskbar,
                onAppInfo = viewModel::openAppInfo,
                onRemoveFromDesktop = viewModel::removeFromDesktop,
                onDismiss = { onContextMenuChange(null) }
            )
        }
    }
}
