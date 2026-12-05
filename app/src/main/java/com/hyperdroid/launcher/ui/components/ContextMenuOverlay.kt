package com.hyperdroid.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.data.DesktopIconSize
import com.hyperdroid.launcher.data.DesktopItem
import com.hyperdroid.launcher.data.DesktopItemKind
import com.hyperdroid.launcher.data.DesktopSortOrder
import com.hyperdroid.launcher.ui.theme.Win11Colors
import kotlin.math.roundToInt

sealed interface ContextMenuTarget {
    data class Desktop(val anchorPx: Offset) : ContextMenuTarget
    data class Item(val item: DesktopItem, val anchorPx: Offset) : ContextMenuTarget
}

private enum class ActiveSubmenu {
    NONE, VIEW, SORT
}

@Composable
fun DesktopContextMenuOverlay(
    target: ContextMenuTarget,
    containerWidth: Dp,
    containerHeight: Dp,
    menuWidth: Dp,
    currentIconSize: DesktopIconSize,
    isItemPinned: Boolean,
    onSetIconSize: (DesktopIconSize) -> Unit,
    onSortBy: (DesktopSortOrder) -> Unit,
    onRefresh: () -> Unit,
    onNewFolder: () -> Unit,
    onPersonalize: () -> Unit,
    onLaunchItem: (DesktopItem) -> Unit,
    onTogglePinTaskbar: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onRemoveFromDesktop: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    val maxW = with(density) { containerWidth.toPx() }
    val maxH = with(density) { containerHeight.toPx() }
    val menuWPx = with(density) { menuWidth.toPx() }
    val estimatedMenuHPx = with(density) { 260.dp.toPx() }

    val rawAnchor = when (target) {
        is ContextMenuTarget.Desktop -> target.anchorPx
        is ContextMenuTarget.Item -> target.anchorPx
    }

    val clampedX = rawAnchor.x.coerceIn(12f, (maxW - menuWPx - 16f).coerceAtLeast(12f))
    val clampedY = rawAnchor.y.coerceIn(12f, (maxH - estimatedMenuHPx - 16f).coerceAtLeast(12f))

    var submenu by remember(target) { mutableStateOf(ActiveSubmenu.NONE) }

    Column(
        modifier = Modifier
            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
            .width(menuWidth)
            .clip(RoundedCornerShape(10.dp))
            .background(Win11Colors.FlyoutSurface)
            .border(1.dp, Win11Colors.FlyoutBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp)
    ) {
        when (target) {
            is ContextMenuTarget.Desktop -> {
                ContextMenuRow(
                    icon = Icons.Rounded.GridView,
                    label = "View",
                    trailing = if (submenu == ActiveSubmenu.VIEW) "▾" else "▸",
                    onClick = {
                        submenu = if (submenu == ActiveSubmenu.VIEW) ActiveSubmenu.NONE else ActiveSubmenu.VIEW
                    }
                )
                if (submenu == ActiveSubmenu.VIEW) {
                    DesktopIconSize.entries.forEach { sizeOption ->
                        ContextMenuSubRow(
                            label = sizeOption.label,
                            checked = currentIconSize == sizeOption,
                            onClick = {
                                onSetIconSize(sizeOption)
                                onDismiss()
                            }
                        )
                    }
                }

                ContextMenuRow(
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    label = "Sort by",
                    trailing = if (submenu == ActiveSubmenu.SORT) "▾" else "▸",
                    onClick = {
                        submenu = if (submenu == ActiveSubmenu.SORT) ActiveSubmenu.NONE else ActiveSubmenu.SORT
                    }
                )
                if (submenu == ActiveSubmenu.SORT) {
                    DesktopSortOrder.entries.forEach { sortOption ->
                        ContextMenuSubRow(
                            label = sortOption.label,
                            checked = false,
                            onClick = {
                                onSortBy(sortOption)
                                onDismiss()
                            }
                        )
                    }
                }

                ContextMenuRow(
                    icon = Icons.Rounded.Refresh,
                    label = "Refresh",
                    onClick = {
                        onRefresh()
                        onDismiss()
                    }
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = Win11Colors.DividerSubtle,
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                )

                ContextMenuRow(
                    icon = Icons.Rounded.CreateNewFolder,
                    label = "New Folder",
                    onClick = {
                        onNewFolder()
                        onDismiss()
                    }
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = Win11Colors.DividerSubtle,
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                )

                ContextMenuRow(
                    icon = Icons.Rounded.Palette,
                    label = "Personalize",
                    onClick = {
                        onPersonalize()
                        onDismiss()
                    }
                )
            }

            is ContextMenuTarget.Item -> {
                val item = target.item
                ContextMenuRow(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = "Open",
                    onClick = {
                        onLaunchItem(item)
                        onDismiss()
                    }
                )

                if (item.kind == DesktopItemKind.APP && item.packageName != null) {
                    ContextMenuRow(
                        icon = Icons.Rounded.PushPin,
                        label = if (isItemPinned) "Unpin from taskbar" else "Pin to taskbar",
                        onClick = {
                            onTogglePinTaskbar(item.id)
                            onDismiss()
                        }
                    )
                    ContextMenuRow(
                        icon = Icons.Rounded.Info,
                        label = "App info",
                        onClick = {
                            onAppInfo(item.packageName)
                            onDismiss()
                        }
                    )
                }

                if (item.kind == DesktopItemKind.APP || item.kind == DesktopItemKind.FOLDER) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = Win11Colors.DividerSubtle,
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                    )
                    ContextMenuRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Remove from desktop",
                        onClick = {
                            onRemoveFromDesktop(item.id)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    trailing: String? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Win11Colors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                color = Win11Colors.TextPrimary,
                fontSize = 13.sp
            )
        }
        if (trailing != null) {
            Text(
                text = trailing,
                color = Win11Colors.TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ContextMenuSubRow(
    label: String,
    checked: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(start = 28.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Win11Colors.AccentBlue,
                modifier = Modifier.size(14.dp)
            )
        } else {
            Spacer(modifier = Modifier.size(14.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = Win11Colors.TextPrimary,
            fontSize = 12.sp
        )
    }
}
