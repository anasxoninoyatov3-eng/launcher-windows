package com.hyperdroid.launcher.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hyperdroid.launcher.calculator.BinaryOp
import com.hyperdroid.launcher.calculator.CalculationHistoryEntry
import com.hyperdroid.launcher.calculator.CalculatorEngine
import com.hyperdroid.launcher.calculator.CalculatorMode
import com.hyperdroid.launcher.calculator.CalculatorState
import com.hyperdroid.launcher.data.ActiveNotificationItem
import com.hyperdroid.launcher.data.AppRepository
import com.hyperdroid.launcher.data.DesktopIconSize
import com.hyperdroid.launcher.data.DesktopItem
import com.hyperdroid.launcher.data.DesktopItemKind
import com.hyperdroid.launcher.data.DesktopPreferences
import com.hyperdroid.launcher.data.DesktopSortOrder
import com.hyperdroid.launcher.data.FileClipboard
import com.hyperdroid.launcher.data.FileEntryItem
import com.hyperdroid.launcher.data.FileManagerRepository
import com.hyperdroid.launcher.data.FileViewMode
import com.hyperdroid.launcher.data.FloatingWindowState
import com.hyperdroid.launcher.data.FolderRecord
import com.hyperdroid.launcher.data.InstalledApp
import com.hyperdroid.launcher.data.OpenFluentWindow
import com.hyperdroid.launcher.data.QuickAccessSection
import com.hyperdroid.launcher.data.SystemControlManager
import com.hyperdroid.launcher.data.SystemStatusMonitor
import com.hyperdroid.launcher.data.SystemTrayState
import com.hyperdroid.launcher.data.WallpaperPreset
import com.hyperdroid.launcher.notepad.NotepadState
import com.hyperdroid.launcher.notepad.applyTextInsertionAtSelection
import com.hyperdroid.launcher.service.HyperDroidNotificationListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Immutable
data class FileManagerUiState(
    val hasStoragePermission: Boolean = false,
    val currentSection: QuickAccessSection = QuickAccessSection.INTERNAL_STORAGE,
    val currentPath: String = "",
    val entries: List<FileEntryItem> = emptyList(),
    val searchQuery: String = "",
    val viewMode: FileViewMode = FileViewMode.GRID,
    val backStack: List<String> = emptyList(),
    val forwardStack: List<String> = emptyList(),
    val clipboard: FileClipboard? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

@Immutable
data class DesktopUiState(
    val isLoadingApps: Boolean = true,
    val installedApps: List<InstalledApp> = emptyList(),
    val desktopItems: List<DesktopItem> = emptyList(),
    val pinnedTaskbarApps: List<InstalledApp> = emptyList(),
    val activeTaskbarAppId: String? = null,
    val recentTaskbarAppIds: List<String> = emptyList(),
    val selectedDesktopItemId: String? = null,
    val isStartMenuOpen: Boolean = false,
    val isActionCenterOpen: Boolean = false,
    val startSearchQuery: String = "",
    val focusStartSearch: Boolean = false,
    val openWindows: Map<OpenFluentWindow, FloatingWindowState> = emptyMap(),
    val activeWindow: OpenFluentWindow? = null,
    val calculatorState: CalculatorState = CalculatorState(),
    val fileManagerState: FileManagerUiState = FileManagerUiState(),
    val notepadState: NotepadState = NotepadState(),
    val iconSize: DesktopIconSize = DesktopIconSize.MEDIUM,
    val wallpaper: WallpaperPreset = WallpaperPreset.WIN11_BLOOM_DARK,
    val systemTray: SystemTrayState = SystemTrayState(),
    val notifications: List<ActiveNotificationItem> = emptyList(),
    val isNotificationAccessGranted: Boolean = false,
    val windowBrightnessOverride: Float? = null,
    val isDefaultLauncher: Boolean = false
)

class DesktopViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val prefs = DesktopPreferences(application)
    private val statusMonitor = SystemStatusMonitor(application)
    private val controlManager = SystemControlManager(application)
    private val fileRepo = FileManagerRepository(application)
    private val calculatorEngine = CalculatorEngine()

    private var currentGridCols: Int = 12
    private var currentGridRows: Int = 7
    private var topZOrder: Int = 1
    private var desktopAreaWidthDp: Float = 1280f
    private var desktopAreaHeightDp: Float = 752f

    private val _uiState = MutableStateFlow(
        DesktopUiState(
            iconSize = prefs.loadIconSize(),
            wallpaper = prefs.loadWallpaper(),
            fileManagerState = FileManagerUiState(
                hasStoragePermission = fileRepo.hasStoragePermission(),
                currentPath = fileRepo.getInternalStorageRoot().absolutePath
            ),
            isNotificationAccessGranted = HyperDroidNotificationListener.isAccessGranted(application),
            isDefaultLauncher = repository.isDefaultLauncher()
        )
    )
    val uiState: StateFlow<DesktopUiState> = _uiState.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    init {
        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            application,
            packageReceiver,
            pkgFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        viewModelScope.launch {
            statusMonitor.observeStatus().collect { tray ->
                _uiState.update { it.copy(systemTray = tray) }
            }
        }

        viewModelScope.launch {
            HyperDroidNotificationListener.notifications.collect { items ->
                _uiState.update { it.copy(notifications = items) }
            }
        }

        viewModelScope.launch {
            HyperDroidNotificationListener.isConnected.collect { connected ->
                val granted = connected ||
                    HyperDroidNotificationListener.isAccessGranted(getApplication())
                _uiState.update { it.copy(isNotificationAccessGranted = granted) }
            }
        }

        refreshApps()
        fmRefresh()
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
        super.onCleared()
    }

    fun updateGridCapacity(cols: Int, rows: Int) {
        if (cols <= 0 || rows <= 0) return
        if (cols == currentGridCols && rows == currentGridRows) return
        currentGridCols = cols
        currentGridRows = rows
        rebuildDesktopGrid(_uiState.value.installedApps)
    }

    fun updateDesktopBounds(widthDp: Float, heightDp: Float) {
        desktopAreaWidthDp = widthDp.coerceAtLeast(360f)
        desktopAreaHeightDp = heightDp.coerceAtLeast(300f)
    }

    fun refreshSystemPermissions() {
        val ctx = getApplication<Application>()
        val accessGranted = HyperDroidNotificationListener.isAccessGranted(ctx)
        val storageGranted = fileRepo.hasStoragePermission()
        if (accessGranted) {
            HyperDroidNotificationListener.refreshFromService()
        }
        _uiState.update { state ->
            state.copy(
                isDefaultLauncher = repository.isDefaultLauncher(),
                isNotificationAccessGranted = accessGranted,
                fileManagerState = state.fileManagerState.copy(hasStoragePermission = storageGranted),
                systemTray = state.systemTray.copy(
                    canWriteSystemSettings = controlManager.canWriteSystemSettings()
                )
            )
        }
        if (storageGranted) {
            fmRefresh()
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = repository.loadInstalledApps()
            rebuildDesktopGrid(apps)
        }
    }

    private fun rebuildDesktopGrid(apps: List<InstalledApp>) {
        val savedPositions = prefs.loadGridPositions().toMutableMap()
        val folders = prefs.loadFolders()
        val hiddenIds = prefs.loadHiddenDesktopIds()

        val systemItems = listOf(
            DesktopItem(
                id = ID_THIS_PC,
                label = "This PC",
                kind = DesktopItemKind.SYSTEM_THIS_PC
            ),
            DesktopItem(
                id = ID_CALCULATOR,
                label = "Calculator",
                kind = DesktopItemKind.SYSTEM_CALCULATOR
            ),
            DesktopItem(
                id = ID_NOTEPAD,
                label = "Notepad",
                kind = DesktopItemKind.SYSTEM_NOTEPAD
            ),
            DesktopItem(
                id = ID_SETTINGS,
                label = "Personalize",
                kind = DesktopItemKind.SYSTEM_SETTINGS
            ),
            DesktopItem(
                id = ID_RECYCLE_BIN,
                label = "Recycle Bin",
                kind = DesktopItemKind.SYSTEM_RECYCLE_BIN
            )
        )

        val folderItems = folders.map { folder ->
            DesktopItem(
                id = folder.id,
                label = folder.name,
                kind = DesktopItemKind.FOLDER
            )
        }

        // Place initial batch of user apps on the desktop (rest live in Start Menu -> All Apps)
        val userFacingApps = apps.filter { !it.isSystemApp }
            .ifEmpty { apps }
            .take(MAX_AUTO_DESKTOP_APPS)

        val appItems = userFacingApps.map { app ->
            DesktopItem(
                id = app.id,
                label = app.label,
                kind = DesktopItemKind.APP,
                packageName = app.packageName,
                activityName = app.activityName,
                icon = app.icon
            )
        }

        val allCandidates = (systemItems + folderItems + appItems)
            .filterNot { it.id in hiddenIds }

        val occupied = mutableSetOf<Pair<Int, Int>>()
        val placed = mutableListOf<DesktopItem>()
        val unplaced = mutableListOf<DesktopItem>()

        // 1) Restore saved positions that fit inside current grid
        allCandidates.forEach { item ->
            val saved = savedPositions[item.id]
            if (saved != null &&
                saved.first in 0 until currentGridCols &&
                saved.second in 0 until currentGridRows &&
                saved !in occupied
            ) {
                occupied += saved
                placed += item.copy(col = saved.first, row = saved.second)
            } else {
                unplaced += item
            }
        }

        // 2) Auto-place remaining icons column-by-column like Windows desktop
        var col = 0
        var row = 0
        unplaced.forEach { item ->
            while (col < currentGridCols && (col to row) in occupied) {
                row++
                if (row >= currentGridRows) {
                    row = 0
                    col++
                }
            }
            if (col < currentGridCols) {
                val cell = col to row
                occupied += cell
                savedPositions[item.id] = cell
                placed += item.copy(col = col, row = row)
            }
        }

        prefs.saveGridPositions(savedPositions)

        // Resolve pinned taskbar apps (auto-seed first 5 popular apps on fresh launch)
        var pinnedIds = prefs.loadPinnedAppIds()
        if (pinnedIds.isEmpty() && apps.isNotEmpty()) {
            pinnedIds = apps.take(5).map { it.id }
            prefs.savePinnedAppIds(pinnedIds)
        }
        val appById = apps.associateBy { it.id }
        val pinnedApps = pinnedIds.mapNotNull { appById[it] }

        _uiState.update { state ->
            state.copy(
                isLoadingApps = false,
                installedApps = apps,
                desktopItems = placed,
                pinnedTaskbarApps = pinnedApps,
                isDefaultLauncher = repository.isDefaultLauncher()
            )
        }
    }

    fun selectDesktopItem(id: String?) {
        _uiState.update { it.copy(selectedDesktopItemId = id) }
    }

    fun moveDesktopItem(itemId: String, targetCol: Int, targetRow: Int) {
        val clampedCol = targetCol.coerceIn(0, (currentGridCols - 1).coerceAtLeast(0))
        val clampedRow = targetRow.coerceIn(0, (currentGridRows - 1).coerceAtLeast(0))
        val currentItems = _uiState.value.desktopItems
        val moving = currentItems.find { it.id == itemId } ?: return
        if (moving.col == clampedCol && moving.row == clampedRow) return

        val occupant = currentItems.find { it.col == clampedCol && it.row == clampedRow && it.id != itemId }
        val updated = currentItems.map { item ->
            when (item.id) {
                itemId -> item.copy(col = clampedCol, row = clampedRow)
                occupant?.id -> item.copy(col = moving.col, row = moving.row)
                else -> item
            }
        }

        val positions = prefs.loadGridPositions().toMutableMap()
        updated.forEach { positions[it.id] = it.col to it.row }
        prefs.saveGridPositions(positions)

        _uiState.update { it.copy(desktopItems = updated, selectedDesktopItemId = itemId) }
    }

    fun createNewFolder() {
        val currentFolders = prefs.loadFolders()
        val index = currentFolders.size + 1
        val folderName = if (index == 1) "New folder" else "New folder ($index)"
        val newFolder = FolderRecord(id = "folder:${UUID.randomUUID()}", name = folderName)
        prefs.saveFolders(currentFolders + newFolder)
        rebuildDesktopGrid(_uiState.value.installedApps)
    }

    fun removeFromDesktop(itemId: String) {
        if (itemId.startsWith("folder:")) {
            val updatedFolders = prefs.loadFolders().filterNot { it.id == itemId }
            prefs.saveFolders(updatedFolders)
        } else {
            val hidden = prefs.loadHiddenDesktopIds() + itemId
            prefs.saveHiddenDesktopIds(hidden)
        }
        rebuildDesktopGrid(_uiState.value.installedApps)
    }

    fun sortDesktop(order: DesktopSortOrder) {
        val items = _uiState.value.desktopItems
        val sorted = when (order) {
            DesktopSortOrder.NAME -> items.sortedBy { it.label.lowercase() }
            DesktopSortOrder.SYSTEM_FIRST -> items.sortedWith(
                compareBy<DesktopItem> { it.kind == DesktopItemKind.APP }
                    .thenBy { it.kind == DesktopItemKind.FOLDER }
                    .thenBy { it.label.lowercase() }
            )
        }
        val positions = prefs.loadGridPositions().toMutableMap()
        val placed = mutableListOf<DesktopItem>()
        var col = 0
        var row = 0
        sorted.forEach { item ->
            if (col < currentGridCols) {
                positions[item.id] = col to row
                placed += item.copy(col = col, row = row)
                row++
                if (row >= currentGridRows) {
                    row = 0
                    col++
                }
            }
        }
        prefs.saveGridPositions(positions)
        _uiState.update { it.copy(desktopItems = placed) }
    }

    fun setIconSize(size: DesktopIconSize) {
        prefs.saveIconSize(size)
        _uiState.update { it.copy(iconSize = size) }
    }

    fun setWallpaper(preset: WallpaperPreset) {
        prefs.saveWallpaper(preset)
        _uiState.update { it.copy(wallpaper = preset) }
    }

    fun togglePinTaskbar(appId: String) {
        val current = prefs.loadPinnedAppIds().toMutableList()
        if (appId in current) {
            current.remove(appId)
        } else {
            current.add(appId)
        }
        prefs.savePinnedAppIds(current)
        val appById = _uiState.value.installedApps.associateBy { it.id }
        _uiState.update { it.copy(pinnedTaskbarApps = current.mapNotNull { id -> appById[id] }) }
    }

    fun launchDesktopItem(item: DesktopItem) {
        when (item.kind) {
            DesktopItemKind.SYSTEM_THIS_PC -> openFluentWindow(OpenFluentWindow.THIS_PC)
            DesktopItemKind.SYSTEM_CALCULATOR -> openFluentWindow(OpenFluentWindow.CALCULATOR)
            DesktopItemKind.SYSTEM_NOTEPAD -> openFluentWindow(OpenFluentWindow.NOTEPAD)
            DesktopItemKind.SYSTEM_SETTINGS -> openFluentWindow(OpenFluentWindow.PERSONALIZE)
            DesktopItemKind.SYSTEM_RECYCLE_BIN -> openFluentWindow(OpenFluentWindow.THIS_PC)
            DesktopItemKind.FOLDER -> openFluentWindow(OpenFluentWindow.THIS_PC)
            DesktopItemKind.APP -> {
                val pkg = item.packageName ?: return
                launchAppById(item.id, pkg, item.activityName)
            }
        }
    }

    fun launchInstalledApp(app: InstalledApp) {
        launchAppById(app.id, app.packageName, app.activityName)
    }

    private fun launchAppById(appId: String, packageName: String, activityName: String?) {
        val launched = repository.launchApp(packageName, activityName)
        if (launched) {
            _uiState.update { state ->
                val updatedRecent = (listOf(appId) + state.recentTaskbarAppIds.filterNot { it == appId })
                    .take(8)
                state.copy(
                    isStartMenuOpen = false,
                    startSearchQuery = "",
                    activeTaskbarAppId = appId,
                    recentTaskbarAppIds = updatedRecent
                )
            }
        }
    }

    fun toggleStartMenu(focusSearch: Boolean = false) {
        _uiState.update { state ->
            val opening = if (focusSearch && !state.isStartMenuOpen) {
                true
            } else if (focusSearch && state.isStartMenuOpen && !state.focusStartSearch) {
                true
            } else {
                !state.isStartMenuOpen
            }
            state.copy(
                isStartMenuOpen = opening,
                isActionCenterOpen = false,
                focusStartSearch = opening && focusSearch,
                startSearchQuery = if (!opening) "" else state.startSearchQuery
            )
        }
    }

    fun closeStartMenu() {
        _uiState.update {
            it.copy(isStartMenuOpen = false, focusStartSearch = false, startSearchQuery = "")
        }
    }

    fun toggleActionCenter() {
        _uiState.update { state ->
            val opening = !state.isActionCenterOpen
            if (opening) {
                HyperDroidNotificationListener.refreshFromService()
            }
            state.copy(
                isActionCenterOpen = opening,
                isStartMenuOpen = false,
                focusStartSearch = false
            )
        }
    }

    fun closeActionCenter() {
        _uiState.update { it.copy(isActionCenterOpen = false) }
    }

    fun updateStartSearchQuery(query: String) {
        _uiState.update { it.copy(startSearchQuery = query) }
    }

    fun openFluentWindow(window: OpenFluentWindow) {
        _uiState.update { state ->
            val existing = state.openWindows[window]
            val z = ++topZOrder
            val updatedMap = state.openWindows.toMutableMap()
            updatedMap[window] = if (existing != null) {
                existing.copy(isMinimized = false, zOrder = z)
            } else {
                createDefaultWindowState(window, z)
            }
            state.copy(
                openWindows = updatedMap,
                activeWindow = window,
                activeTaskbarAppId = null,
                isStartMenuOpen = false,
                isActionCenterOpen = false
            )
        }
    }

    fun toggleTaskbarWindow(window: OpenFluentWindow) {
        _uiState.update { state ->
            val existing = state.openWindows[window]
            when {
                existing == null -> {
                    val z = ++topZOrder
                    state.copy(
                        openWindows = state.openWindows + (window to createDefaultWindowState(window, z)),
                        activeWindow = window,
                        activeTaskbarAppId = null,
                        isStartMenuOpen = false,
                        isActionCenterOpen = false
                    )
                }
                !existing.isMinimized && state.activeWindow == window -> {
                    val updated = existing.copy(isMinimized = true)
                    val nextActive = state.openWindows.values
                        .filter { it.window != window && !it.isMinimized }
                        .maxByOrNull { it.zOrder }?.window
                    state.copy(
                        openWindows = state.openWindows + (window to updated),
                        activeWindow = nextActive,
                        isStartMenuOpen = false,
                        isActionCenterOpen = false
                    )
                }
                else -> {
                    val z = ++topZOrder
                    val updated = existing.copy(isMinimized = false, zOrder = z)
                    state.copy(
                        openWindows = state.openWindows + (window to updated),
                        activeWindow = window,
                        activeTaskbarAppId = null,
                        isStartMenuOpen = false,
                        isActionCenterOpen = false
                    )
                }
            }
        }
    }

    fun focusWindow(window: OpenFluentWindow) {
        _uiState.update { state ->
            val existing = state.openWindows[window] ?: return@update state
            if (state.activeWindow == window && !existing.isMinimized) return@update state
            val z = ++topZOrder
            state.copy(
                openWindows = state.openWindows + (window to existing.copy(isMinimized = false, zOrder = z)),
                activeWindow = window,
                activeTaskbarAppId = null
            )
        }
    }

    fun minimizeWindow(window: OpenFluentWindow) {
        _uiState.update { state ->
            val existing = state.openWindows[window] ?: return@update state
            val updated = state.openWindows + (window to existing.copy(isMinimized = true))
            val nextActive = updated.values
                .filter { !it.isMinimized }
                .maxByOrNull { it.zOrder }?.window
            state.copy(openWindows = updated, activeWindow = nextActive)
        }
    }

    fun toggleMaximizeWindow(window: OpenFluentWindow) {
        _uiState.update { state ->
            val existing = state.openWindows[window] ?: return@update state
            val z = ++topZOrder
            val updated = existing.copy(isMaximized = !existing.isMaximized, zOrder = z)
            state.copy(
                openWindows = state.openWindows + (window to updated),
                activeWindow = window
            )
        }
    }

    fun moveWindow(window: OpenFluentWindow, deltaXDp: Float, deltaYDp: Float) {
        _uiState.update { state ->
            val existing = state.openWindows[window] ?: return@update state
            if (existing.isMaximized) return@update state
            val maxX = (desktopAreaWidthDp - 120f).coerceAtLeast(0f)
            val maxY = (desktopAreaHeightDp - 44f).coerceAtLeast(0f)
            val nextX = (existing.xDp + deltaXDp).coerceIn(-(existing.widthDp - 120f), maxX)
            val nextY = (existing.yDp + deltaYDp).coerceIn(0f, maxY)
            state.copy(
                openWindows = state.openWindows + (window to existing.copy(xDp = nextX, yDp = nextY))
            )
        }
    }

    fun resizeWindow(
        window: OpenFluentWindow,
        newXDp: Float,
        newYDp: Float,
        newWidthDp: Float,
        newHeightDp: Float
    ) {
        _uiState.update { state ->
            val existing = state.openWindows[window] ?: return@update state
            if (existing.isMaximized) return@update state
            var adjX = newXDp
            var adjY = newYDp
            var adjW = newWidthDp
            var adjH = newHeightDp
            if (adjX < 0f) {
                adjW += adjX
                adjX = 0f
            }
            if (adjY < 0f) {
                adjH += adjY
                adjY = 0f
            }
            val maxW = (desktopAreaWidthDp - adjX).coerceAtLeast(existing.minWidthDp)
            val maxH = (desktopAreaHeightDp - adjY).coerceAtLeast(existing.minHeightDp)
            val clampedW = adjW.coerceIn(existing.minWidthDp, maxW)
            val clampedH = adjH.coerceIn(existing.minHeightDp, maxH)
            val clampedX = adjX.coerceIn(0f, (desktopAreaWidthDp - clampedW).coerceAtLeast(0f))
            val clampedY = adjY.coerceIn(0f, (desktopAreaHeightDp - clampedH).coerceAtLeast(0f))
            state.copy(
                openWindows = state.openWindows + (
                    window to existing.copy(
                        xDp = clampedX,
                        yDp = clampedY,
                        widthDp = clampedW,
                        heightDp = clampedH
                    )
                )
            )
        }
    }

    fun closeFluentWindow(window: OpenFluentWindow) {
        _uiState.update { state ->
            val updated = state.openWindows - window
            val nextActive = updated.values
                .filter { !it.isMinimized }
                .maxByOrNull { it.zOrder }?.window
            state.copy(openWindows = updated, activeWindow = nextActive)
        }
    }

    fun showDesktop() {
        _uiState.update { state ->
            val minimizedAll = state.openWindows.mapValues { (_, win) ->
                win.copy(isMinimized = true)
            }
            state.copy(
                isStartMenuOpen = false,
                isActionCenterOpen = false,
                openWindows = minimizedAll,
                activeWindow = null,
                activeTaskbarAppId = null,
                selectedDesktopItemId = null
            )
        }
    }

    private fun createDefaultWindowState(window: OpenFluentWindow, zOrder: Int): FloatingWindowState {
        val (w, h, minW, minH) = when (window) {
            OpenFluentWindow.CALCULATOR -> listOf(380f, 576f, 320f, 480f)
            OpenFluentWindow.THIS_PC -> listOf(880f, 560f, 540f, 380f)
            OpenFluentWindow.PERSONALIZE -> listOf(740f, 520f, 480f, 380f)
            OpenFluentWindow.NOTEPAD -> listOf(700f, 520f, 440f, 340f)
        }
        val clampedW = w.coerceAtMost((desktopAreaWidthDp - 24f).coerceAtLeast(minW))
        val clampedH = h.coerceAtMost((desktopAreaHeightDp - 24f).coerceAtLeast(minH))
        val offsetStep = (zOrder % 4) * 18f
        val x = ((desktopAreaWidthDp - clampedW) / 2f + offsetStep)
            .coerceIn(8f, (desktopAreaWidthDp - clampedW - 8f).coerceAtLeast(8f))
        val y = ((desktopAreaHeightDp - clampedH) / 2f + offsetStep)
            .coerceIn(8f, (desktopAreaHeightDp - clampedH - 8f).coerceAtLeast(8f))
        return FloatingWindowState(
            window = window,
            xDp = x,
            yDp = y,
            widthDp = clampedW,
            heightDp = clampedH,
            minWidthDp = minW,
            minHeightDp = minH,
            isMinimized = false,
            isMaximized = false,
            zOrder = zOrder
        )
    }

    // Calculator actions
    fun calcSetMode(mode: CalculatorMode) {
        val next = calculatorEngine.setMode(mode)
        _uiState.update { state ->
            val existingCalc = state.openWindows[OpenFluentWindow.CALCULATOR]
            val updatedWindows = if (existingCalc != null && !existingCalc.isMaximized) {
                val targetW = if (mode == CalculatorMode.SCIENTIFIC) {
                    maxOf(existingCalc.widthDp, 440f).coerceAtMost(desktopAreaWidthDp - 16f)
                } else {
                    existingCalc.widthDp
                }
                val clampedX = existingCalc.xDp.coerceIn(0f, (desktopAreaWidthDp - targetW).coerceAtLeast(0f))
                state.openWindows + (
                    OpenFluentWindow.CALCULATOR to existingCalc.copy(
                        widthDp = targetW,
                        xDp = clampedX
                    )
                )
            } else {
                state.openWindows
            }
            state.copy(calculatorState = next, openWindows = updatedWindows)
        }
    }

    fun calcInputDigit(digit: Char) = _uiState.update { it.copy(calculatorState = calculatorEngine.inputDigit(digit)) }
    fun calcInputDecimal() = _uiState.update { it.copy(calculatorState = calculatorEngine.inputDecimalPoint()) }
    fun calcBackspace() = _uiState.update { it.copy(calculatorState = calculatorEngine.backspace()) }
    fun calcClearEntry() = _uiState.update { it.copy(calculatorState = calculatorEngine.clearEntry()) }
    fun calcClearAll() = _uiState.update { it.copy(calculatorState = calculatorEngine.clearAll()) }
    fun calcToggleSign() = _uiState.update { it.copy(calculatorState = calculatorEngine.toggleSign()) }
    fun calcPercent() = _uiState.update { it.copy(calculatorState = calculatorEngine.inputPercent()) }
    fun calcUnary(opKey: String) = _uiState.update { it.copy(calculatorState = calculatorEngine.applyUnary(opKey)) }
    fun calcBinary(op: BinaryOp) = _uiState.update { it.copy(calculatorState = calculatorEngine.inputBinaryOp(op)) }
    fun calcEvaluate() = _uiState.update { it.copy(calculatorState = calculatorEngine.evaluate()) }
    fun calcConstant(name: String) = _uiState.update { it.copy(calculatorState = calculatorEngine.inputConstant(name)) }
    fun calcLeftParen() = _uiState.update { it.copy(calculatorState = calculatorEngine.inputLeftParen()) }
    fun calcRightParen() = _uiState.update { it.copy(calculatorState = calculatorEngine.inputRightParen()) }
    fun calcCycleAngleUnit() = _uiState.update { it.copy(calculatorState = calculatorEngine.cycleAngleUnit()) }
    fun calcToggleSecond() = _uiState.update { it.copy(calculatorState = calculatorEngine.toggleSecondFunction()) }
    fun calcToggleScientificNotation() = _uiState.update { it.copy(calculatorState = calculatorEngine.toggleScientificNotation()) }
    fun calcMemoryClear() = _uiState.update { it.copy(calculatorState = calculatorEngine.memoryClear()) }
    fun calcMemoryRecall() = _uiState.update { it.copy(calculatorState = calculatorEngine.memoryRecall()) }
    fun calcMemoryStore() = _uiState.update { it.copy(calculatorState = calculatorEngine.memoryStore()) }
    fun calcMemoryAdd() = _uiState.update { it.copy(calculatorState = calculatorEngine.memoryAdd()) }
    fun calcMemorySubtract() = _uiState.update { it.copy(calculatorState = calculatorEngine.memorySubtract()) }
    fun calcRecallHistory(entry: CalculationHistoryEntry) =
        _uiState.update { it.copy(calculatorState = calculatorEngine.recallHistory(entry)) }
    fun calcClearHistory() = _uiState.update { it.copy(calculatorState = calculatorEngine.clearHistory()) }

    // File Manager ("This PC") actions
    fun fmOpenStoragePermissionSettings() = fileRepo.openAllFilesAccessSettings()

    fun fmGetQuickAccessPath(section: QuickAccessSection): String =
        fileRepo.getQuickAccessDirectory(section).absolutePath

    suspend fun fmListDirectoryForPicker(path: String): List<FileEntryItem> =
        fileRepo.listDirectory(path).getOrDefault(emptyList())

    fun fmNavigateToSection(section: QuickAccessSection) {
        if (section == QuickAccessSection.INSTALLED_APPS) {
            _uiState.update { state ->
                state.copy(
                    fileManagerState = state.fileManagerState.copy(
                        currentSection = QuickAccessSection.INSTALLED_APPS,
                        searchQuery = ""
                    )
                )
            }
            return
        }
        val targetPath = fileRepo.getQuickAccessDirectory(section).absolutePath
        val cur = _uiState.value.fileManagerState
        val newBack = if (cur.currentSection != QuickAccessSection.INSTALLED_APPS && cur.currentPath != targetPath) {
            (cur.backStack + cur.currentPath).takeLast(30)
        } else {
            cur.backStack
        }
        _uiState.update { state ->
            state.copy(
                fileManagerState = state.fileManagerState.copy(
                    currentSection = section,
                    currentPath = targetPath,
                    backStack = newBack,
                    forwardStack = emptyList(),
                    searchQuery = ""
                )
            )
        }
        fmRefresh()
    }

    fun fmNavigateToPath(path: String) {
        val cur = _uiState.value.fileManagerState
        if (cur.currentPath == path && cur.currentSection != QuickAccessSection.INSTALLED_APPS) return
        val newBack = if (cur.currentSection != QuickAccessSection.INSTALLED_APPS) {
            (cur.backStack + cur.currentPath).takeLast(30)
        } else {
            cur.backStack
        }
        _uiState.update { state ->
            state.copy(
                fileManagerState = state.fileManagerState.copy(
                    currentSection = inferSectionForPath(path),
                    currentPath = path,
                    backStack = newBack,
                    forwardStack = emptyList(),
                    searchQuery = ""
                )
            )
        }
        fmRefresh()
    }

    fun fmGoBack() {
        val cur = _uiState.value.fileManagerState
        if (cur.backStack.isEmpty()) return
        val prev = cur.backStack.last()
        _uiState.update { state ->
            state.copy(
                fileManagerState = state.fileManagerState.copy(
                    currentSection = inferSectionForPath(prev),
                    currentPath = prev,
                    backStack = cur.backStack.dropLast(1),
                    forwardStack = listOf(cur.currentPath) + cur.forwardStack,
                    searchQuery = ""
                )
            )
        }
        fmRefresh()
    }

    fun fmGoForward() {
        val cur = _uiState.value.fileManagerState
        if (cur.forwardStack.isEmpty()) return
        val next = cur.forwardStack.first()
        _uiState.update { state ->
            state.copy(
                fileManagerState = state.fileManagerState.copy(
                    currentSection = inferSectionForPath(next),
                    currentPath = next,
                    backStack = cur.backStack + cur.currentPath,
                    forwardStack = cur.forwardStack.drop(1),
                    searchQuery = ""
                )
            )
        }
        fmRefresh()
    }

    fun fmGoUp() {
        val cur = _uiState.value.fileManagerState
        val rootPath = fileRepo.getInternalStorageRoot().absolutePath
        if (cur.currentPath == rootPath) return
        val parent = File(cur.currentPath).parentFile?.absolutePath ?: return
        if (parent.length < rootPath.length && !parent.startsWith(rootPath)) return
        fmNavigateToPath(parent)
    }

    fun fmRefresh() {
        val path = _uiState.value.fileManagerState.currentPath
        if (path.isBlank()) return
        viewModelScope.launch {
            val storageOk = fileRepo.hasStoragePermission()
            _uiState.update { state ->
                state.copy(
                    fileManagerState = state.fileManagerState.copy(
                        hasStoragePermission = storageOk,
                        isLoading = true
                    )
                )
            }
            val result = fileRepo.listDirectory(path)
            _uiState.update { state ->
                state.copy(
                    fileManagerState = state.fileManagerState.copy(
                        entries = result.getOrDefault(emptyList()),
                        isLoading = false,
                        statusMessage = result.exceptionOrNull()?.message
                    )
                )
            }
        }
    }

    fun fmSetSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(fileManagerState = state.fileManagerState.copy(searchQuery = query))
        }
    }

    fun fmToggleViewMode() {
        _uiState.update { state ->
            val next = if (state.fileManagerState.viewMode == FileViewMode.GRID) {
                FileViewMode.LIST
            } else {
                FileViewMode.GRID
            }
            state.copy(fileManagerState = state.fileManagerState.copy(viewMode = next))
        }
    }

    fun fmOpenEntry(entry: FileEntryItem) {
        if (entry.isDirectory) {
            fmNavigateToPath(entry.path)
        } else if (entry.isTextEditable) {
            notepadOpenFile(entry.path)
        } else {
            val res = fileRepo.openWithAndroidViewer(entry.path)
            if (res.isFailure) {
                _uiState.update { state ->
                    state.copy(
                        fileManagerState = state.fileManagerState.copy(
                            statusMessage = "No installed app found to open ${entry.name}"
                        )
                    )
                }
            }
        }
    }

    fun fmOpenInNotepad(entry: FileEntryItem) {
        if (!entry.isDirectory) {
            notepadOpenFile(entry.path)
        }
    }

    fun fmCreateFolder(name: String) {
        val dir = _uiState.value.fileManagerState.currentPath
        viewModelScope.launch {
            val res = fileRepo.createFolder(dir, name)
            _uiState.update { state ->
                state.copy(
                    fileManagerState = state.fileManagerState.copy(
                        statusMessage = res.fold(
                            onSuccess = { "Created folder '${it.name}'" },
                            onFailure = { it.message ?: "Could not create folder" }
                        )
                    )
                )
            }
            fmRefresh()
        }
    }

    fun fmRenameEntry(entry: FileEntryItem, newName: String) {
        viewModelScope.launch {
            val res = fileRepo.renameFile(entry.path, newName)
            _uiState.update { state ->
                state.copy(
                    fileManagerState = state.fileManagerState.copy(
                        statusMessage = res.fold(
                            onSuccess = { "Renamed to '${it.name}'" },
                            onFailure = { it.message ?: "Rename failed" }
                        )
                    )
                )
            }
            fmRefresh()
        }
    }

    fun fmCopyEntry(entry: FileEntryItem) {
        _uiState.update { state ->
            state.copy(
                fileManagerState = state.fileManagerState.copy(
                    clipboard = FileClipboard(entry.path, entry.name, isCut = false),
                    statusMessage = "Copied '${entry.name}'"
                )
            )
        }
    }

    fun fmCutEntry(entry: FileEntryItem) {
        _uiState.update { state ->
            state.copy(
                fileManagerState = state.fileManagerState.copy(
                    clipboard = FileClipboard(entry.path, entry.name, isCut = true),
                    statusMessage = "Cut '${entry.name}'"
                )
            )
        }
    }

    fun fmPaste() {
        val cur = _uiState.value.fileManagerState
        val clip = cur.clipboard ?: return
        viewModelScope.launch {
            val res = fileRepo.pasteFile(clip, cur.currentPath)
            _uiState.update { state ->
                state.copy(
                    fileManagerState = state.fileManagerState.copy(
                        clipboard = if (clip.isCut && res.isSuccess) null else clip,
                        statusMessage = res.fold(
                            onSuccess = { "Pasted '${it.name}'" },
                            onFailure = { it.message ?: "Paste failed" }
                        )
                    )
                )
            }
            fmRefresh()
        }
    }

    fun fmDeleteEntry(entry: FileEntryItem) {
        viewModelScope.launch {
            val res = fileRepo.deleteFile(entry.path)
            _uiState.update { state ->
                state.copy(
                    fileManagerState = state.fileManagerState.copy(
                        statusMessage = res.fold(
                            onSuccess = { "Deleted '${entry.name}'" },
                            onFailure = { it.message ?: "Delete failed" }
                        )
                    )
                )
            }
            fmRefresh()
        }
    }

    fun fmClearStatus() {
        _uiState.update { state ->
            state.copy(fileManagerState = state.fileManagerState.copy(statusMessage = null))
        }
    }

    private fun inferSectionForPath(path: String): QuickAccessSection {
        QuickAccessSection.entries.forEach { sec ->
            if (sec != QuickAccessSection.INSTALLED_APPS &&
                sec != QuickAccessSection.INTERNAL_STORAGE &&
                fileRepo.getQuickAccessDirectory(sec).absolutePath == path
            ) {
                return sec
            }
        }
        return QuickAccessSection.INTERNAL_STORAGE
    }

    // Notepad actions
    fun notepadNewFile() {
        _uiState.update {
            it.copy(
                notepadState = NotepadState(
                    filePath = null,
                    fileName = "Untitled.txt",
                    textFieldValue = TextFieldValue(""),
                    isDirty = false,
                    undoStack = emptyList(),
                    statusMessage = "New document"
                )
            )
        }
    }

    fun notepadOnValueChange(next: TextFieldValue) {
        _uiState.update { state ->
            val cur = state.notepadState
            val textChanged = next.text != cur.textFieldValue.text
            val nextUndo = if (textChanged) {
                (cur.undoStack + cur.textFieldValue).takeLast(60)
            } else {
                cur.undoStack
            }
            state.copy(
                notepadState = cur.copy(
                    textFieldValue = next,
                    isDirty = cur.isDirty || textChanged,
                    undoStack = nextUndo,
                    statusMessage = null
                )
            )
        }
    }

    fun notepadUndo() {
        _uiState.update { state ->
            val cur = state.notepadState
            if (cur.undoStack.isEmpty()) return@update state
            val prev = cur.undoStack.last()
            state.copy(
                notepadState = cur.copy(
                    textFieldValue = prev,
                    undoStack = cur.undoStack.dropLast(1),
                    isDirty = true,
                    statusMessage = "Undone"
                )
            )
        }
    }

    fun notepadCut() {
        val cur = _uiState.value.notepadState
        val tfv = cur.textFieldValue
        val min = minOf(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
        val max = maxOf(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
        val selected = if (min < max) tfv.text.substring(min, max) else tfv.text
        if (selected.isEmpty()) return

        copyToSystemClipboard(selected)
        val nextTfv = if (min < max) {
            TextFieldValue(
                text = tfv.text.removeRange(min, max),
                selection = TextRange(min, min)
            )
        } else {
            TextFieldValue("", TextRange(0, 0))
        }
        _uiState.update { state ->
            state.copy(
                notepadState = cur.copy(
                    textFieldValue = nextTfv,
                    undoStack = (cur.undoStack + tfv).takeLast(60),
                    isDirty = true,
                    statusMessage = "Cut to clipboard"
                )
            )
        }
    }

    fun notepadCopy() {
        val cur = _uiState.value.notepadState
        val tfv = cur.textFieldValue
        val min = minOf(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
        val max = maxOf(tfv.selection.start, tfv.selection.end).coerceIn(0, tfv.text.length)
        val textToCopy = if (min < max) tfv.text.substring(min, max) else tfv.text
        if (textToCopy.isEmpty()) return
        copyToSystemClipboard(textToCopy)
        _uiState.update { state ->
            state.copy(notepadState = cur.copy(statusMessage = "Copied to clipboard"))
        }
    }

    fun notepadPaste() {
        val clipboard = getApplication<Application>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clipText = clipboard.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(getApplication())
            ?.toString()
            ?: return

        _uiState.update { state ->
            val cur = state.notepadState
            val nextTfv = applyTextInsertionAtSelection(cur.textFieldValue, clipText)
            state.copy(
                notepadState = cur.copy(
                    textFieldValue = nextTfv,
                    undoStack = (cur.undoStack + cur.textFieldValue).takeLast(60),
                    isDirty = true,
                    statusMessage = "Pasted"
                )
            )
        }
    }

    fun notepadSelectAll() {
        _uiState.update { state ->
            val cur = state.notepadState
            val len = cur.textFieldValue.text.length
            state.copy(
                notepadState = cur.copy(
                    textFieldValue = cur.textFieldValue.copy(selection = TextRange(0, len))
                )
            )
        }
    }

    fun notepadOpenFile(path: String) {
        viewModelScope.launch {
            val res = fileRepo.readTextFile(path)
            res.onSuccess { content ->
                val name = File(path).name
                _uiState.update { state ->
                    state.copy(
                        notepadState = NotepadState(
                            filePath = path,
                            fileName = name,
                            textFieldValue = TextFieldValue(content, TextRange(0)),
                            isDirty = false,
                            undoStack = emptyList(),
                            statusMessage = "Opened $name"
                        )
                    )
                }
                openFluentWindow(OpenFluentWindow.NOTEPAD)
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(
                        notepadState = state.notepadState.copy(
                            statusMessage = err.message ?: "Unable to read file"
                        )
                    )
                }
            }
        }
    }

    fun notepadSaveIfPossible(): Boolean {
        val path = _uiState.value.notepadState.filePath ?: return false
        notepadSaveToPath(path)
        return true
    }

    fun notepadSaveAs(dirPath: String, rawFileName: String) {
        val cleanName = rawFileName.trim().ifEmpty { "Untitled.txt" }
        val finalName = if ('.' in cleanName) cleanName else "$cleanName.txt"
        val fullPath = File(dirPath, finalName).absolutePath
        notepadSaveToPath(fullPath)
    }

    private fun notepadSaveToPath(path: String) {
        val content = _uiState.value.notepadState.textFieldValue.text
        viewModelScope.launch {
            val res = fileRepo.writeTextFile(path, content)
            _uiState.update { state ->
                res.fold(
                    onSuccess = { savedFile ->
                        state.copy(
                            notepadState = state.notepadState.copy(
                                filePath = savedFile.absolutePath,
                                fileName = savedFile.name,
                                isDirty = false,
                                statusMessage = "Saved ${savedFile.name}"
                            )
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            notepadState = state.notepadState.copy(
                                statusMessage = err.message ?: "Save failed"
                            )
                        )
                    }
                )
            }
            if (res.isSuccess) {
                fmRefresh()
            }
        }
    }

    fun notepadClearStatus() {
        _uiState.update { state ->
            state.copy(notepadState = state.notepadState.copy(statusMessage = null))
        }
    }

    private fun copyToSystemClipboard(text: String) {
        val clipboard = getApplication<Application>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("HyperDroid Notepad", text))
    }

    fun openAppInfo(packageName: String) = repository.openAppInfo(packageName)
    fun openDefaultLauncherSettings() = repository.openDefaultLauncherSettings()
    fun openAndroidSettings() = repository.openSystemSettings()
    fun openWifiTogglePanel() = controlManager.openWifiTogglePanel()
    fun openBluetoothSettings() = controlManager.openBluetoothSettings()
    fun openAirplaneModeSettings() = controlManager.openAirplaneModeSettings()
    fun toggleFlashlight() =
        controlManager.setFlashlightEnabled(!_uiState.value.systemTray.isFlashlightOn)

    fun toggleAutoRotate() =
        controlManager.toggleAutoRotate(_uiState.value.systemTray.isAutoRotateOn)

    fun setScreenBrightness(fraction: Float) {
        val wroteSystem = controlManager.setSystemBrightness(fraction)
        _uiState.update { state ->
            state.copy(
                windowBrightnessOverride = if (wroteSystem) null else fraction.coerceIn(0.04f, 1f),
                systemTray = state.systemTray.copy(brightnessFraction = fraction.coerceIn(0.04f, 1f))
            )
        }
    }

    fun setMediaVolume(fraction: Float) = controlManager.setMediaVolume(fraction)
    fun toggleMediaMute() = controlManager.toggleMediaMute()
    fun openWriteSettingsPermission() = controlManager.openWriteSettingsPermission()
    fun openNotificationListenerSettings() = controlManager.openNotificationListenerSettings()

    fun openNotification(item: ActiveNotificationItem) {
        runCatching { item.contentIntent?.send() }
        closeActionCenter()
    }

    fun dismissNotification(key: String) {
        HyperDroidNotificationListener.dismissNotification(key)
    }

    fun clearAllNotifications() {
        HyperDroidNotificationListener.clearAllClearable()
    }

    companion object {
        const val ID_THIS_PC = "sys:this_pc"
        const val ID_CALCULATOR = "sys:calculator"
        const val ID_NOTEPAD = "sys:notepad"
        const val ID_SETTINGS = "sys:settings"
        const val ID_RECYCLE_BIN = "sys:recycle_bin"
        private const val MAX_AUTO_DESKTOP_APPS = 18
    }
}
