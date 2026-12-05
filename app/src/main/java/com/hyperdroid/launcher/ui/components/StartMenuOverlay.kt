package com.hyperdroid.launcher.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.data.InstalledApp
import com.hyperdroid.launcher.ui.layout.TabletLayoutSpec
import com.hyperdroid.launcher.ui.theme.Win11Colors

@Composable
fun StartMenuOverlay(
    visible: Boolean,
    layoutSpec: TabletLayoutSpec,
    allApps: List<InstalledApp>,
    pinnedApps: List<InstalledApp>,
    searchQuery: String,
    focusSearch: Boolean,
    isDefaultLauncher: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenNotepad: () -> Unit,
    onTogglePinTaskbar: (String) -> Unit,
    onOpenPersonalize: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAllApps by remember(visible) { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val pinnedIds = remember(pinnedApps) { pinnedApps.map { it.id }.toSet() }

    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) {
            allApps
        } else {
            val q = searchQuery.trim().lowercase()
            allApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
    }

    LaunchedEffect(visible, focusSearch) {
        if (visible && focusSearch) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 8 },
        exit = fadeOut(tween(130)) + slideOutVertically(tween(130)) { it / 8 },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .width(layoutSpec.startMenuWidth)
                .height(layoutSpec.startMenuHeight)
                .shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(layoutSpec.windowCornerRadius),
                    clip = false
                )
                .clip(RoundedCornerShape(layoutSpec.windowCornerRadius))
                .background(Win11Colors.FlyoutSurface)
                .border(
                    width = 1.dp,
                    color = Win11Colors.FlyoutBorder,
                    shape = RoundedCornerShape(layoutSpec.windowCornerRadius)
                )
        ) {
            // Top Search Bar
            Column(modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 22.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141822))
                        .border(1.dp, Win11Colors.SearchBorder, CircleShape)
                        .padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Win11Colors.AccentBlue,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search for apps, packages, and settings",
                                color = Win11Colors.TextMuted,
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Win11Colors.TextPrimary,
                                fontSize = 13.sp
                            ),
                            cursorBrush = SolidColor(Win11Colors.AccentBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Win11Colors.TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Body: Search results OR Pinned / All apps
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 28.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            searchQuery.isNotBlank() -> "Search results (${filteredApps.size})"
                            showAllApps -> "All apps (${allApps.size})"
                            else -> "Pinned"
                        },
                        color = Win11Colors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (searchQuery.isBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Win11Colors.ItemHover)
                                .border(1.dp, Color(0x20FFFFFF), RoundedCornerShape(6.dp))
                                .clickable { showAllApps = !showAllApps }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            if (showAllApps) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = Win11Colors.TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Back", color = Win11Colors.TextPrimary, fontSize = 12.sp)
                            } else {
                                Text("All apps", color = Win11Colors.TextPrimary, fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Win11Colors.TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val displayedApps = when {
                    searchQuery.isNotBlank() -> filteredApps
                    showAllApps -> allApps
                    else -> pinnedApps.ifEmpty { allApps.take(18) }
                }
                val showCalculatorPin = searchQuery.isBlank() ||
                    "calculator".contains(searchQuery.trim().lowercase())
                val showNotepadPin = searchQuery.isBlank() ||
                    "notepad".contains(searchQuery.trim().lowercase())

                LazyVerticalGrid(
                    columns = GridCells.Fixed(layoutSpec.startMenuColumns),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (showCalculatorPin) {
                        item(key = "builtin:calculator") {
                            StartMenuBuiltInTile(
                                label = "Calculator",
                                icon = Icons.Rounded.Calculate,
                                onClick = onOpenCalculator
                            )
                        }
                    }
                    if (showNotepadPin) {
                        item(key = "builtin:notepad") {
                            StartMenuBuiltInTile(
                                label = "Notepad",
                                icon = Icons.Rounded.EditNote,
                                onClick = onOpenNotepad
                            )
                        }
                    }
                    items(displayedApps, key = { it.id }) { app ->
                        StartMenuAppTile(
                            app = app,
                            isPinned = app.id in pinnedIds,
                            onLaunch = { onLaunchApp(app) },
                            onTogglePin = { onTogglePinTaskbar(app.id) }
                        )
                    }
                }
            }

            // Bottom Footer Bar
            HorizontalDivider(thickness = 1.dp, color = Win11Colors.DividerSubtle)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF161920))
                    .padding(horizontal = 28.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Win11Colors.AccentBlueDark)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = "HyperDroid User",
                        color = Win11Colors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isDefaultLauncher) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Win11Colors.AccentBlueDark.copy(alpha = 0.85f))
                                .clickable(onClick = onOpenDefaultLauncherSettings)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Set Default",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenPersonalize,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Personalize",
                            tint = Win11Colors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenAndroidSettings,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Android Settings",
                            tint = Win11Colors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StartMenuAppTile(
    app: InstalledApp,
    isPinned: Boolean,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onLaunch)
            .padding(horizontal = 4.dp, vertical = 8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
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
                lineHeight = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // Small pin badge in top-right corner for quick Taskbar pinning
        Icon(
            imageVector = Icons.Rounded.PushPin,
            contentDescription = if (isPinned) "Unpin from Taskbar" else "Pin to Taskbar",
            tint = if (isPinned) Win11Colors.AccentBlue else Color(0x40FFFFFF),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(14.dp)
                .clickable(onClick = onTogglePin)
        )
    }
}

@Composable
private fun StartMenuBuiltInTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF152842))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Win11Colors.AccentBlue,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = Win11Colors.TextPrimary,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
