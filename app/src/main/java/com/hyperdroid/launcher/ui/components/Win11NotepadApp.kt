package com.hyperdroid.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.data.FileEntryItem
import com.hyperdroid.launcher.data.QuickAccessSection
import com.hyperdroid.launcher.notepad.NotepadState
import com.hyperdroid.launcher.ui.theme.Win11Colors
import java.io.File

private enum class NotepadPickerMode {
    OPEN,
    SAVE_AS
}

@Composable
fun Win11NotepadApp(
    state: NotepadState,
    hasStoragePermission: Boolean,
    onValueChange: (TextFieldValue) -> Unit,
    onNewFile: () -> Unit,
    onOpenFile: (String) -> Unit,
    onSaveIfPossible: () -> Boolean,
    onSaveAs: (dirPath: String, fileName: String) -> Unit,
    onUndo: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onSelectAll: () -> Unit,
    onGetQuickAccessPath: (QuickAccessSection) -> String,
    onListDirectory: suspend (String) -> List<FileEntryItem>,
    onOpenStorageSettings: () -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fileMenuExpanded by remember { mutableStateOf(false) }
    var editMenuExpanded by remember { mutableStateOf(false) }
    var pickerMode by remember { mutableStateOf<NotepadPickerMode?>(null) }

    val (lineNum, colNum) = state.cursorLineColumn
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF191D26))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Document Tab Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Color(0xFF141820))
                    .padding(horizontal = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(Color(0xFF1F2430))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = Win11Colors.AccentBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (state.isDirty) "*${state.fileName}" else state.fileName,
                        color = Win11Colors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Menu Bar (File / Edit)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Color(0xFF1E232E))
                    .padding(horizontal = 8.dp)
            ) {
                Box {
                    MenuTopButton(label = "File", onClick = { fileMenuExpanded = true })
                    DropdownMenu(
                        expanded = fileMenuExpanded,
                        onDismissRequest = { fileMenuExpanded = false },
                        modifier = Modifier.background(Win11Colors.FlyoutSurface)
                    ) {
                        DropdownMenuItem(
                            text = { Text("New", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.NoteAdd, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                fileMenuExpanded = false
                                onNewFile()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open...", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.FolderOpen, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                fileMenuExpanded = false
                                pickerMode = NotepadPickerMode.OPEN
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Save", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Save, null, tint = Win11Colors.AccentBlue, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                fileMenuExpanded = false
                                if (!onSaveIfPossible()) {
                                    pickerMode = NotepadPickerMode.SAVE_AS
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Save As...", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.SaveAs, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                fileMenuExpanded = false
                                pickerMode = NotepadPickerMode.SAVE_AS
                            }
                        )
                    }
                }

                Box {
                    MenuTopButton(label = "Edit", onClick = { editMenuExpanded = true })
                    DropdownMenu(
                        expanded = editMenuExpanded,
                        onDismissRequest = { editMenuExpanded = false },
                        modifier = Modifier.background(Win11Colors.FlyoutSurface)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Undo",
                                    color = if (state.canUndo) Win11Colors.TextPrimary else Win11Colors.TextMuted,
                                    fontSize = 12.sp
                                )
                            },
                            enabled = state.canUndo,
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Undo, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                editMenuExpanded = false
                                onUndo()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Cut", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCut, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                editMenuExpanded = false
                                onCut()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                editMenuExpanded = false
                                onCopy()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Paste", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.ContentPaste, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                editMenuExpanded = false
                                onPaste()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Select All", color = Win11Colors.TextPrimary, fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.SelectAll, null, tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                editMenuExpanded = false
                                onSelectAll()
                            }
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)

            // Main Text Editor Surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(16.dp)
            ) {
                if (state.textFieldValue.text.isEmpty()) {
                    Text(
                        text = "Start typing...",
                        color = Win11Colors.TextMuted,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                BasicTextField(
                    value = state.textFieldValue,
                    onValueChange = onValueChange,
                    textStyle = TextStyle(
                        color = Win11Colors.TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    cursorBrush = SolidColor(Win11Colors.AccentBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 280.dp)
                )
            }

            // Bottom Windows 11 Status Bar
            HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(Color(0xFF161A22))
                    .padding(horizontal = 14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text(
                        text = "Ln $lineNum, Col $colNum",
                        color = Win11Colors.TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${state.characterCount} characters",
                        color = Win11Colors.TextSecondary,
                        fontSize = 11.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (!state.statusMessage.isNullOrBlank()) {
                        Text(
                            text = state.statusMessage,
                            color = Win11Colors.AccentBlue,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable(onClick = onClearStatus)
                        )
                    }
                    Text(
                        text = "UTF-8",
                        color = Win11Colors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Open / Save As Internal Storage Picker Dialog
        pickerMode?.let { mode ->
            NotepadStoragePickerDialog(
                mode = mode,
                initialFileName = state.fileName,
                hasStoragePermission = hasStoragePermission,
                onGetQuickAccessPath = onGetQuickAccessPath,
                onListDirectory = onListDirectory,
                onOpenStorageSettings = onOpenStorageSettings,
                onSelectFileToOpen = { path ->
                    onOpenFile(path)
                    pickerMode = null
                },
                onSaveToDir = { dirPath, fileName ->
                    onSaveAs(dirPath, fileName)
                    pickerMode = null
                },
                onDismiss = { pickerMode = null }
            )
        }
    }
}

@Composable
private fun MenuTopButton(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = Win11Colors.TextPrimary,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

@Composable
private fun NotepadStoragePickerDialog(
    mode: NotepadPickerMode,
    initialFileName: String,
    hasStoragePermission: Boolean,
    onGetQuickAccessPath: (QuickAccessSection) -> String,
    onListDirectory: suspend (String) -> List<FileEntryItem>,
    onOpenStorageSettings: () -> Unit,
    onSelectFileToOpen: (String) -> Unit,
    onSaveToDir: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var currentDir by remember { mutableStateOf(onGetQuickAccessPath(QuickAccessSection.DOCUMENTS)) }
    var entries by remember { mutableStateOf<List<FileEntryItem>>(emptyList()) }
    var fileNameInput by remember { mutableStateOf(initialFileName) }

    LaunchedEffect(currentDir, hasStoragePermission) {
        entries = onListDirectory(currentDir)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .width(460.dp)
                .height(380.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Win11Colors.FlyoutSurface)
                .border(1.dp, Win11Colors.FlyoutBorder, RoundedCornerShape(10.dp))
                .clickable(enabled = false, onClick = {})
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (mode == NotepadPickerMode.OPEN) "Open File" else "Save As",
                    color = Win11Colors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = {
                        File(currentDir).parentFile?.absolutePath?.let { currentDir = it }
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.ArrowUpward, "Parent folder", tint = Win11Colors.TextSecondary, modifier = Modifier.size(16.dp))
                }
            }

            // Quick jump chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    QuickAccessSection.DOCUMENTS,
                    QuickAccessSection.DOWNLOADS,
                    QuickAccessSection.DESKTOP,
                    QuickAccessSection.INTERNAL_STORAGE
                ).forEach { section ->
                    val path = onGetQuickAccessPath(section)
                    val active = currentDir == path
                    Text(
                        text = section.label,
                        color = if (active) Color(0xFF0A1424) else Win11Colors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) Win11Colors.AccentBlue else Win11Colors.FlyoutSubSurface)
                            .clickable { currentDir = path }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = currentDir,
                color = Win11Colors.TextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!hasStoragePermission) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF2B2416))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Storage access needed for Internal Storage.",
                        color = Win11Colors.TextPrimary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Grant",
                        color = Color(0xFF0A1424),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFFBBF24))
                            .clickable(onClick = onOpenStorageSettings)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF141820))
                    .padding(6.dp)
            ) {
                items(entries, key = { it.path }) { entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .clickable {
                                if (entry.isDirectory) {
                                    currentDir = entry.path
                                } else if (mode == NotepadPickerMode.OPEN) {
                                    onSelectFileToOpen(entry.path)
                                } else {
                                    fileNameInput = entry.name
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                            contentDescription = null,
                            tint = if (entry.isDirectory) Color(0xFFFFCA28) else Win11Colors.AccentBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = entry.name,
                            color = Win11Colors.TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (mode == NotepadPickerMode.SAVE_AS) {
                OutlinedTextField(
                    value = fileNameInput,
                    onValueChange = { fileNameInput = it },
                    label = { Text("File name", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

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
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                )
                if (mode == NotepadPickerMode.SAVE_AS) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Win11Colors.AccentBlueDark)
                            .clickable { onSaveToDir(currentDir, fileNameInput) }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}
