package com.hyperdroid.launcher.ui.components

import android.Manifest
import android.os.Build
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.data.FileEntryItem
import com.hyperdroid.launcher.data.FileViewMode
import com.hyperdroid.launcher.data.InstalledApp
import com.hyperdroid.launcher.data.QuickAccessSection
import com.hyperdroid.launcher.ui.FileManagerUiState
import com.hyperdroid.launcher.ui.theme.Win11Colors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface FileManagerDialog {
    data object NewFolder : FileManagerDialog
    data class Rename(val entry: FileEntryItem) : FileManagerDialog
    data class ConfirmDelete(val entry: FileEntryItem) : FileManagerDialog
}

@Composable
fun Win11FileManagerApp(
    state: FileManagerUiState,
    allApps: List<InstalledApp>,
    onNavigateToSection: (QuickAccessSection) -> Unit,
    onNavigateToPath: (String) -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onGoUp: () -> Unit,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenEntry: (FileEntryItem) -> Unit,
    onOpenInNotepad: (FileEntryItem) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameEntry: (FileEntryItem, String) -> Unit,
    onCopyEntry: (FileEntryItem) -> Unit,
    onCutEntry: (FileEntryItem) -> Unit,
    onPaste: () -> Unit,
    onDeleteEntry: (FileEntryItem) -> Unit,
    onOpenStorageSettings: () -> Unit,
    onStoragePermissionsResult: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDialog by remember { mutableStateOf<FileManagerDialog?>(null) }
    var dialogTextInput by remember { mutableStateOf("") }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onStoragePermissionsResult()
    }

    val requestStorageGrant = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            onOpenStorageSettings()
        } else {
            legacyPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    val rootPath = remember { Environment.getExternalStorageDirectory().absolutePath }
    val filteredEntries = remember(state.entries, state.searchQuery) {
        if (state.searchQuery.isBlank()) {
            state.entries
        } else {
            val q = state.searchQuery.trim().lowercase()
            state.entries.filter { it.name.lowercase().contains(q) }
        }
    }
    val filteredApps = remember(allApps, state.searchQuery) {
        if (state.searchQuery.isBlank()) {
            allApps
        } else {
            val q = state.searchQuery.trim().lowercase()
            allApps.filter { it.label.lowercase().contains(q) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF191D26))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Explorer Command & Address Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .background(Color(0xFF1E232E))
                    .padding(horizontal = 10.dp)
            ) {
                val isFilesView = state.currentSection != QuickAccessSection.INSTALLED_APPS

                NavToolbarButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    desc = "Back",
                    enabled = isFilesView && state.backStack.isNotEmpty(),
                    onClick = onGoBack
                )
                NavToolbarButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    desc = "Forward",
                    enabled = isFilesView && state.forwardStack.isNotEmpty(),
                    onClick = onGoForward
                )
                NavToolbarButton(
                    icon = Icons.Rounded.ArrowUpward,
                    desc = "Up",
                    enabled = isFilesView && state.currentPath != rootPath,
                    onClick = onGoUp
                )
                NavToolbarButton(
                    icon = Icons.Rounded.Refresh,
                    desc = "Refresh",
                    enabled = true,
                    onClick = onRefresh
                )

                // Clickable Breadcrumb Address Bar
                BreadcrumbAddressBar(
                    isAppsSection = !isFilesView,
                    rootPath = rootPath,
                    currentPath = state.currentPath,
                    onNavigatePath = onNavigateToPath,
                    modifier = Modifier.weight(1f)
                )

                // Search Box
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .width(176.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF141820))
                        .border(1.dp, Win11Colors.DividerSubtle, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Win11Colors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                text = "Search",
                                color = Win11Colors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = Win11Colors.TextPrimary, fontSize = 11.sp),
                            cursorBrush = SolidColor(Win11Colors.AccentBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = Win11Colors.TextSecondary,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onSearchQueryChange("") }
                        )
                    }
                }

                if (isFilesView) {
                    NavToolbarButton(
                        icon = Icons.Rounded.CreateNewFolder,
                        desc = "New Folder",
                        enabled = state.hasStoragePermission,
                        onClick = {
                            dialogTextInput = "New folder"
                            activeDialog = FileManagerDialog.NewFolder
                        }
                    )
                    NavToolbarButton(
                        icon = Icons.Rounded.ContentPaste,
                        desc = "Paste",
                        enabled = state.hasStoragePermission && state.clipboard != null,
                        onClick = onPaste
                    )
                    NavToolbarButton(
                        icon = if (state.viewMode == FileViewMode.GRID) {
                            Icons.AutoMirrored.Rounded.ViewList
                        } else {
                            Icons.Rounded.GridView
                        },
                        desc = "Toggle Grid/List View",
                        enabled = true,
                        onClick = onToggleViewMode
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)

            // Main Split Body: Left Quick Access Sidebar + Right Explorer Content
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Left Navigation Sidebar
                Column(
                    modifier = Modifier
                        .width(196.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF161A22))
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = "Quick access",
                        color = Win11Colors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )

                    SidebarNavItem(
                        icon = Icons.Rounded.DesktopWindows,
                        label = "Desktop",
                        tint = Color(0xFF60CDFF),
                        selected = state.currentSection == QuickAccessSection.DESKTOP,
                        onClick = { onNavigateToSection(QuickAccessSection.DESKTOP) }
                    )
                    SidebarNavItem(
                        icon = Icons.Rounded.Download,
                        label = "Downloads",
                        tint = Color(0xFF4CC2FF),
                        selected = state.currentSection == QuickAccessSection.DOWNLOADS,
                        onClick = { onNavigateToSection(QuickAccessSection.DOWNLOADS) }
                    )
                    SidebarNavItem(
                        icon = Icons.Rounded.Description,
                        label = "Documents",
                        tint = Color(0xFFFCD34D),
                        selected = state.currentSection == QuickAccessSection.DOCUMENTS,
                        onClick = { onNavigateToSection(QuickAccessSection.DOCUMENTS) }
                    )
                    SidebarNavItem(
                        icon = Icons.Rounded.Image,
                        label = "Pictures",
                        tint = Color(0xFF34D399),
                        selected = state.currentSection == QuickAccessSection.PICTURES,
                        onClick = { onNavigateToSection(QuickAccessSection.PICTURES) }
                    )
                    SidebarNavItem(
                        icon = Icons.Rounded.MusicNote,
                        label = "Music",
                        tint = Color(0xFFF472B6),
                        selected = state.currentSection == QuickAccessSection.MUSIC,
                        onClick = { onNavigateToSection(QuickAccessSection.MUSIC) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "This PC",
                        color = Win11Colors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    SidebarNavItem(
                        icon = Icons.Rounded.Storage,
                        label = "Internal Storage",
                        tint = Color(0xFF93C5FD),
                        selected = state.currentSection == QuickAccessSection.INTERNAL_STORAGE,
                        onClick = { onNavigateToSection(QuickAccessSection.INTERNAL_STORAGE) }
                    )
                    SidebarNavItem(
                        icon = Icons.Rounded.Apps,
                        label = "Installed Apps",
                        tint = Color(0xFFA78BFA),
                        selected = state.currentSection == QuickAccessSection.INSTALLED_APPS,
                        onClick = { onNavigateToSection(QuickAccessSection.INSTALLED_APPS) }
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = Win11Colors.DividerSubtle,
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                )

                // Right Content Area
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Storage Permission Request Banner if not granted
                    if (!state.hasStoragePermission &&
                        state.currentSection != QuickAccessSection.INSTALLED_APPS
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF2B2416))
                                .border(1.dp, Color(0x55F59E0B))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "All Files Access is required to browse, create, copy, or edit files in Internal Storage.",
                                    color = Win11Colors.TextPrimary,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Grant Storage Access",
                                color = Color(0xFF0A1424),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFBBF24))
                                    .clickable(onClick = requestStorageGrant)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (state.currentSection == QuickAccessSection.INSTALLED_APPS) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredApps, key = { it.id }) { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x14FFFFFF))
                                        .clickable { onLaunchApp(app) }
                                        .padding(10.dp)
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Android,
                                            contentDescription = app.label,
                                            tint = Win11Colors.AccentBlue,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = app.label,
                                        color = Win11Colors.TextPrimary,
                                        fontSize = 11.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else if (filteredEntries.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            Text(
                                text = if (!state.hasStoragePermission) {
                                    "Grant storage permission above to view files"
                                } else if (state.searchQuery.isNotBlank()) {
                                    "No items match \"${state.searchQuery}\""
                                } else {
                                    "This folder is empty."
                                },
                                color = Win11Colors.TextMuted,
                                fontSize = 13.sp
                            )
                        }
                    } else if (state.viewMode == FileViewMode.GRID) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 114.dp),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredEntries, key = { it.path }) { entry ->
                                FileGridItem(
                                    entry = entry,
                                    onOpen = { onOpenEntry(entry) },
                                    onOpenInNotepad = { onOpenInNotepad(entry) },
                                    onCut = { onCutEntry(entry) },
                                    onCopy = { onCopyEntry(entry) },
                                    onRename = {
                                        dialogTextInput = entry.name
                                        activeDialog = FileManagerDialog.Rename(entry)
                                    },
                                    onDelete = {
                                        activeDialog = FileManagerDialog.ConfirmDelete(entry)
                                    }
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            // List Header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1D222D))
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text("Name", color = Win11Colors.TextSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Text("Date modified", color = Win11Colors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(120.dp))
                                Text("Type", color = Win11Colors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(74.dp))
                                Text("Size", color = Win11Colors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(68.dp), textAlign = TextAlign.End)
                                Spacer(modifier = Modifier.width(28.dp))
                            }
                            HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)

                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 4.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredEntries, key = { it.path }) { entry ->
                                    FileListRow(
                                        entry = entry,
                                        onOpen = { onOpenEntry(entry) },
                                        onOpenInNotepad = { onOpenInNotepad(entry) },
                                        onCut = { onCutEntry(entry) },
                                        onCopy = { onCopyEntry(entry) },
                                        onRename = {
                                            dialogTextInput = entry.name
                                            activeDialog = FileManagerDialog.Rename(entry)
                                        },
                                        onDelete = {
                                            activeDialog = FileManagerDialog.ConfirmDelete(entry)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Explorer Status Bar
                    HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .background(Color(0xFF161A22))
                            .padding(horizontal = 12.dp)
                    ) {
                        val countLabel = if (state.currentSection == QuickAccessSection.INSTALLED_APPS) {
                            "${filteredApps.size} apps"
                        } else {
                            "${filteredEntries.size} items"
                        }
                        Text(text = countLabel, color = Win11Colors.TextSecondary, fontSize = 11.sp)

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (state.clipboard != null) {
                                val modeTag = if (state.clipboard.isCut) "Cut" else "Copied"
                                Text(
                                    text = "$modeTag: ${state.clipboard.sourceName}",
                                    color = Win11Colors.AccentBlue,
                                    fontSize = 11.sp
                                )
                            }
                            if (!state.statusMessage.isNullOrBlank()) {
                                Text(
                                    text = state.statusMessage,
                                    color = Win11Colors.TextPrimary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.clickable(onClick = onClearStatus)
                                )
                            }
                        }
                    }
                }
            }
        }

        // In-window Fluent Dialogs (New Folder / Rename / Delete)
        activeDialog?.let { dlg ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000))
                    .clickable(onClick = { activeDialog = null })
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .width(340.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Win11Colors.FlyoutSurface)
                        .border(1.dp, Win11Colors.FlyoutBorder, RoundedCornerShape(10.dp))
                        .clickable(enabled = false, onClick = {})
                        .padding(18.dp)
                ) {
                    when (dlg) {
                        FileManagerDialog.NewFolder -> {
                            Text("New Folder", color = Win11Colors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = dialogTextInput,
                                onValueChange = { dialogTextInput = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            DialogButtonsRow(
                                confirmLabel = "Create",
                                isDestructive = false,
                                onCancel = { activeDialog = null },
                                onConfirm = {
                                    onCreateFolder(dialogTextInput)
                                    activeDialog = null
                                }
                            )
                        }

                        is FileManagerDialog.Rename -> {
                            Text("Rename Item", color = Win11Colors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = dialogTextInput,
                                onValueChange = { dialogTextInput = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            DialogButtonsRow(
                                confirmLabel = "Rename",
                                isDestructive = false,
                                onCancel = { activeDialog = null },
                                onConfirm = {
                                    onRenameEntry(dlg.entry, dialogTextInput)
                                    activeDialog = null
                                }
                            )
                        }

                        is FileManagerDialog.ConfirmDelete -> {
                            Text("Delete Item", color = Win11Colors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Permanently delete \"${dlg.entry.name}\"?",
                                color = Win11Colors.TextSecondary,
                                fontSize = 13.sp
                            )
                            DialogButtonsRow(
                                confirmLabel = "Delete",
                                isDestructive = true,
                                onCancel = { activeDialog = null },
                                onConfirm = {
                                    onDeleteEntry(dlg.entry)
                                    activeDialog = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavToolbarButton(
    icon: ImageVector,
    desc: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(30.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (enabled) Win11Colors.TextPrimary else Win11Colors.TextMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun BreadcrumbAddressBar(
    isAppsSection: Boolean,
    rootPath: String,
    currentPath: String,
    onNavigatePath: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val segments = remember(isAppsSection, rootPath, currentPath) {
        if (isAppsSection) {
            emptyList()
        } else {
            val list = mutableListOf("Internal Storage" to rootPath)
            val relative = currentPath.removePrefix(rootPath).trim('/')
            if (relative.isNotEmpty()) {
                var running = rootPath
                relative.split('/').forEach { part ->
                    running = "$running/$part"
                    list += part to running
                }
            }
            list
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF141820))
            .border(1.dp, Win11Colors.DividerSubtle, RoundedCornerShape(6.dp))
            .horizontalScroll(scrollState)
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Storage,
            contentDescription = null,
            tint = Win11Colors.AccentBlue,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))

        if (isAppsSection) {
            Text(
                text = "This PC › Installed Apps",
                color = Win11Colors.TextPrimary,
                fontSize = 11.sp
            )
        } else {
            segments.forEachIndexed { idx, (label, path) ->
                if (idx > 0) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Win11Colors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    color = if (idx == segments.lastIndex) Win11Colors.TextPrimary else Win11Colors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (idx == segments.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onNavigatePath(path) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) Win11Colors.ItemHover else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(if (selected) Win11Colors.AccentBlue else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = label,
            color = Win11Colors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FileGridItem(
    entry: FileEntryItem,
    onOpen: () -> Unit,
    onOpenInNotepad: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x14FFFFFF))
            .pointerInput(entry.path) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (currentEvent.buttons.isSecondaryPressed) {
                        down.consume()
                        menuExpanded = true
                    }
                }
            }
            .clickable(onClick = onOpen)
            .padding(8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            FileEntryGraphic(entry = entry, sizeDp = 40.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.name,
                color = Win11Colors.TextPrimary,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "File actions",
                tint = Win11Colors.TextSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable { menuExpanded = true }
            )
            FileActionsDropdown(
                expanded = menuExpanded,
                entry = entry,
                onDismiss = { menuExpanded = false },
                onOpen = onOpen,
                onOpenInNotepad = onOpenInNotepad,
                onCut = onCut,
                onCopy = onCopy,
                onRename = onRename,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun FileListRow(
    entry: FileEntryItem,
    onOpen: () -> Unit,
    onOpenInNotepad: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dateStr = remember(entry.lastModified) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(entry.lastModified))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(entry.path) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (currentEvent.buttons.isSecondaryPressed) {
                        down.consume()
                        menuExpanded = true
                    }
                }
            }
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            FileEntryGraphic(entry = entry, sizeDp = 20.dp)
            Text(
                text = entry.name,
                color = Win11Colors.TextPrimary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = dateStr,
            color = Win11Colors.TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = if (entry.isDirectory) "Folder" else entry.extension.uppercase().ifEmpty { "File" },
            color = Win11Colors.TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(74.dp)
        )
        Text(
            text = if (entry.isDirectory) "—" else formatFileSize(entry.sizeBytes),
            color = Win11Colors.TextSecondary,
            fontSize = 11.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(68.dp)
        )

        Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.CenterEnd) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Actions",
                tint = Win11Colors.TextSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { menuExpanded = true }
            )
            FileActionsDropdown(
                expanded = menuExpanded,
                entry = entry,
                onDismiss = { menuExpanded = false },
                onOpen = onOpen,
                onOpenInNotepad = onOpenInNotepad,
                onCut = onCut,
                onCopy = onCopy,
                onRename = onRename,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun FileActionsDropdown(
    expanded: Boolean,
    entry: FileEntryItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onOpenInNotepad: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(Win11Colors.FlyoutSurface)
    ) {
        DropdownMenuItem(
            text = { Text("Open", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
            onClick = { onDismiss(); onOpen() }
        )
        if (!entry.isDirectory) {
            DropdownMenuItem(
                text = { Text("Open in Notepad", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.EditNote, null, tint = Win11Colors.AccentBlue, modifier = Modifier.size(16.dp)) },
                onClick = { onDismiss(); onOpenInNotepad() }
            )
        }
        DropdownMenuItem(
            text = { Text("Cut", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.ContentCut, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
            onClick = { onDismiss(); onCut() }
        )
        DropdownMenuItem(
            text = { Text("Copy", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
            onClick = { onDismiss(); onCopy() }
        )
        DropdownMenuItem(
            text = { Text("Rename", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
            onClick = { onDismiss(); onRename() }
        )
        DropdownMenuItem(
            text = { Text("Delete", color = Color(0xFFF87171), fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFF87171), modifier = Modifier.size(16.dp)) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}

@Composable
private fun FileEntryGraphic(entry: FileEntryItem, sizeDp: androidx.compose.ui.unit.Dp) {
    val (icon, tint) = when {
        entry.isDirectory -> Icons.Rounded.Folder to Color(0xFFFFCA28)
        entry.isTextEditable -> Icons.Rounded.Description to Color(0xFF60CDFF)
        entry.extension in setOf("png", "jpg", "jpeg", "webp", "gif") -> Icons.Rounded.Image to Color(0xFF34D399)
        entry.extension in setOf("mp3", "wav", "flac", "m4a") -> Icons.Rounded.MusicNote to Color(0xFFF472B6)
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile to Win11Colors.TextSecondary
    }
    Icon(
        imageVector = icon,
        contentDescription = entry.name,
        tint = tint,
        modifier = Modifier.size(sizeDp)
    )
}

@Composable
private fun DialogButtonsRow(
    confirmLabel: String,
    isDestructive: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.End,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Cancel",
            color = Win11Colors.TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onCancel)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = confirmLabel,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (isDestructive) Win11Colors.CloseRedHover else Win11Colors.AccentBlueDark)
                .clickable(onClick = onConfirm)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    else -> String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f))
}
