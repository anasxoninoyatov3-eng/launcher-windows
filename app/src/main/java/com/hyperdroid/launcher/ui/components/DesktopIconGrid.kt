package com.hyperdroid.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.hyperdroid.launcher.data.DesktopItem
import com.hyperdroid.launcher.data.DesktopItemKind
import com.hyperdroid.launcher.ui.layout.TabletLayoutSpec
import com.hyperdroid.launcher.ui.theme.Win11Colors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Windows 11 Desktop icon grid supporting:
 * - Free grid-cell placement & snap-to-cell drag-and-drop (touch and mouse)
 * - Right-click & long-press desktop/item context menus
 * - Crisp Fluent selection, hover, and drop-target highlights
 */
@Composable
fun DesktopIconGrid(
    items: List<DesktopItem>,
    selectedItemId: String?,
    layoutSpec: TabletLayoutSpec,
    onSelectItem: (String?) -> Unit,
    onLaunchItem: (DesktopItem) -> Unit,
    onMoveItem: (itemId: String, targetCol: Int, targetRow: Int) -> Unit,
    onEmptyDesktopContextMenu: (Offset) -> Unit,
    onItemContextMenu: (DesktopItem, Offset) -> Unit,
    onEmptyDesktopTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val cellWidthPx = with(density) { layoutSpec.cellWidth.toPx() }
    val cellHeightPx = with(density) { layoutSpec.cellHeight.toPx() }
    val padLeftPx = with(density) { layoutSpec.gridHorizontalPadding.toPx() }
    val padTopPx = with(density) { layoutSpec.gridTopPadding.toPx() }

    var draggingItemId by remember { mutableStateOf<String?>(null) }
    var dragOriginPx by remember { mutableStateOf(Offset.Zero) }
    var dragDeltaPx by remember { mutableStateOf(Offset.Zero) }

    val hoverTargetCell: Pair<Int, Int>? = remember(draggingItemId, dragOriginPx, dragDeltaPx, layoutSpec) {
        if (draggingItemId == null) {
            null
        } else {
            val centerX = dragOriginPx.x + dragDeltaPx.x + cellWidthPx * 0.5f
            val centerY = dragOriginPx.y + dragDeltaPx.y + cellHeightPx * 0.5f
            val col = floor((centerX / cellWidthPx).toDouble()).toInt()
                .coerceIn(0, (layoutSpec.columns - 1).coerceAtLeast(0))
            val row = floor((centerY / cellHeightPx).toDouble()).toInt()
                .coerceIn(0, (layoutSpec.rows - 1).coerceAtLeast(0))
            col to row
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(layoutSpec) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val isRightClick = currentEvent.buttons.isSecondaryPressed
                    if (isRightClick) {
                        down.consume()
                        onEmptyDesktopContextMenu(downPos)
                        return@awaitEachGesture
                    }

                    var longPressTriggered = false
                    val longPressJob: Job = scope.launch {
                        delay(480L)
                        longPressTriggered = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEmptyDesktopContextMenu(downPos)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            longPressJob.cancel()
                            if (!longPressTriggered && !change.isConsumed) {
                                onEmptyDesktopTap()
                            }
                            break
                        }
                        if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > viewConfiguration.touchSlop) {
                            longPressJob.cancel()
                        }
                    }
                }
            }
            .padding(
                start = layoutSpec.gridHorizontalPadding,
                end = layoutSpec.gridHorizontalPadding,
                top = layoutSpec.gridTopPadding,
                bottom = layoutSpec.gridBottomPadding
            )
    ) {
        // Drop target cell highlight while dragging
        if (draggingItemId != null && hoverTargetCell != null) {
            val (targetCol, targetRow) = hoverTargetCell
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (targetCol * cellWidthPx).roundToInt(),
                            y = (targetRow * cellHeightPx).roundToInt()
                        )
                    }
                    .size(layoutSpec.cellWidth, layoutSpec.cellHeight)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Win11Colors.DropTargetFill)
                    .border(
                        width = 1.5.dp,
                        color = Win11Colors.DropTargetBorder,
                        shape = RoundedCornerShape(8.dp)
                    )
            )
        }

        items.forEach { item ->
            val isDragging = draggingItemId == item.id
            val baseX = item.col * cellWidthPx
            val baseY = item.row * cellHeightPx

            var isHovered by remember { mutableStateOf(false) }

            DesktopIconTile(
                item = item,
                layoutSpec = layoutSpec,
                isSelected = selectedItemId == item.id,
                isHovered = isHovered,
                isDragging = isDragging,
                modifier = Modifier
                    .zIndex(if (isDragging) 10f else 1f)
                    .offset {
                        if (isDragging) {
                            IntOffset(
                                x = (dragOriginPx.x + dragDeltaPx.x).roundToInt(),
                                y = (dragOriginPx.y + dragDeltaPx.y).roundToInt()
                            )
                        } else {
                            IntOffset(baseX.roundToInt(), baseY.roundToInt())
                        }
                    }
                    .size(layoutSpec.cellWidth, layoutSpec.cellHeight)
                    .pointerInput(item.id, layoutSpec) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                when (event.type) {
                                    PointerEventType.Enter -> isHovered = true
                                    PointerEventType.Exit -> isHovered = false
                                }
                            }
                        }
                    }
                    .pointerInput(item.id, item.col, item.row, layoutSpec) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = true)
                            down.consume()
                            val downPos = down.position
                            val globalMenuPos = Offset(
                                x = padLeftPx + baseX + downPos.x,
                                y = padTopPx + baseY + downPos.y
                            )

                            if (currentEvent.buttons.isSecondaryPressed) {
                                onSelectItem(item.id)
                                onItemContextMenu(item, globalMenuPos)
                                return@awaitEachGesture
                            }

                            var isDragActive = false
                            var longPressTriggered = false

                            val longPressJob = scope.launch {
                                delay(460L)
                                if (!isDragActive) {
                                    longPressTriggered = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectItem(item.id)
                                    onItemContextMenu(item, globalMenuPos)
                                }
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break

                                if (!change.pressed) {
                                    longPressJob.cancel()
                                    if (isDragActive) {
                                        val centerX = dragOriginPx.x + dragDeltaPx.x + cellWidthPx * 0.5f
                                        val centerY = dragOriginPx.y + dragDeltaPx.y + cellHeightPx * 0.5f
                                        val targetCol = floor((centerX / cellWidthPx).toDouble()).toInt()
                                        val targetRow = floor((centerY / cellHeightPx).toDouble()).toInt()
                                        draggingItemId = null
                                        dragDeltaPx = Offset.Zero
                                        onMoveItem(item.id, targetCol, targetRow)
                                    } else if (!longPressTriggered) {
                                        onSelectItem(item.id)
                                        onLaunchItem(item)
                                    }
                                    break
                                }

                                val delta = change.position - downPos
                                if (!isDragActive && !longPressTriggered &&
                                    hypot(delta.x, delta.y) > viewConfiguration.touchSlop
                                ) {
                                    longPressJob.cancel()
                                    isDragActive = true
                                    draggingItemId = item.id
                                    dragOriginPx = Offset(baseX, baseY)
                                    dragDeltaPx = delta
                                    change.consume()
                                } else if (isDragActive) {
                                    dragDeltaPx += change.position - change.previousPosition
                                    change.consume()
                                }
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun DesktopIconTile(
    item: DesktopItem,
    layoutSpec: TabletLayoutSpec,
    isSelected: Boolean,
    isHovered: Boolean,
    isDragging: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isDragging -> Win11Colors.ItemSelected
        isSelected -> Win11Colors.ItemSelected
        isHovered -> Win11Colors.ItemHover
        else -> Color.Transparent
    }
    val borderColor = when {
        isDragging || isSelected -> Win11Colors.ItemSelectedBorder
        isHovered -> Color(0x26FFFFFF)
        else -> Color.Transparent
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
        modifier = modifier
            .padding(4.dp)
            .alpha(if (isDragging) 0.88f else 1f)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        DesktopItemGraphic(
            item = item,
            sizeDp = layoutSpec.desktopIconSize
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = item.label,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = TextStyle(
                color = Win11Colors.TextPrimary,
                fontSize = layoutSpec.desktopLabelSize,
                fontWeight = FontWeight.Normal,
                lineHeight = 14.sp,
                shadow = Shadow(
                    color = Win11Colors.DesktopLabelShadow,
                    offset = Offset(0f, 1.5f),
                    blurRadius = 5f
                )
            )
        )
    }
}

@Composable
fun DesktopItemGraphic(
    item: DesktopItem,
    sizeDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    when {
        item.icon != null -> {
            Image(
                bitmap = item.icon,
                contentDescription = item.label,
                contentScale = ContentScale.Fit,
                modifier = modifier
                    .size(sizeDp)
                    .clip(RoundedCornerShape(10.dp))
            )
        }

        item.kind == DesktopItemKind.SYSTEM_THIS_PC -> {
            SystemFluentBadge(
                tint = Color(0xFF4CC2FF),
                bg = Color(0xFF132D4F),
                icon = Icons.Rounded.Computer,
                sizeDp = sizeDp,
                modifier = modifier
            )
        }

        item.kind == DesktopItemKind.SYSTEM_CALCULATOR -> {
            SystemFluentBadge(
                tint = Color(0xFF60CDFF),
                bg = Color(0xFF152842),
                icon = Icons.Rounded.Calculate,
                sizeDp = sizeDp,
                modifier = modifier
            )
        }

        item.kind == DesktopItemKind.SYSTEM_NOTEPAD -> {
            SystemFluentBadge(
                tint = Color(0xFF7DD3FC),
                bg = Color(0xFF172C3D),
                icon = Icons.Rounded.EditNote,
                sizeDp = sizeDp,
                modifier = modifier
            )
        }

        item.kind == DesktopItemKind.SYSTEM_SETTINGS -> {
            SystemFluentBadge(
                tint = Color(0xFFD0DAE8),
                bg = Color(0xFF283446),
                icon = Icons.Rounded.Settings,
                sizeDp = sizeDp,
                modifier = modifier
            )
        }

        item.kind == DesktopItemKind.SYSTEM_RECYCLE_BIN -> {
            SystemFluentBadge(
                tint = Color(0xFFA0D8FF),
                bg = Color(0xFF1E2D3D),
                icon = Icons.Rounded.DeleteOutline,
                sizeDp = sizeDp,
                modifier = modifier
            )
        }

        item.kind == DesktopItemKind.FOLDER -> {
            SystemFluentBadge(
                tint = Color(0xFFFFCA28),
                bg = Color(0xFF2D2719),
                icon = Icons.Rounded.Folder,
                sizeDp = sizeDp,
                modifier = modifier
            )
        }

        else -> {
            SystemFluentBadge(
                tint = Color(0xFF60CDFF),
                bg = Color(0xFF1E293B),
                icon = Icons.Rounded.Android,
                sizeDp = sizeDp,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun SystemFluentBadge(
    tint: Color,
    bg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    sizeDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(sizeDp * 0.62f)
        )
    }
}
