package com.example.windowmanager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.common.ZacAppIconVisual
import com.example.common.ZacCapsuleChip
import com.example.common.ZacCircleIconButton
import com.example.common.ZacMemoryFirewallChart
import com.example.common.ZacMiniAppGlyph
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.ClipboardEntryEntity
import com.example.database.NoteEntity
import com.example.database.SavedLayoutEntity
import com.example.database.WindowSessionEntity
import com.example.launcher.ZacOsAppRegistry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacDarkOnAccent
import com.example.ui.theme.ZacLime
import com.example.ui.theme.ZacLimeBorder
import com.example.ui.theme.ZacLimeDeep
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import com.example.ui.theme.ZacWhitePill
import kotlin.math.roundToInt

@Composable
fun FloatingWindowsCanvasScreen(
    workspaceId: String,
    windows: List<WindowSessionEntity>,
    notes: List<NoteEntity>,
    clipboardEntries: List<ClipboardEntryEntity>,
    onUpdateWindow: (WindowSessionEntity) -> Unit,
    onCloseWindow: (String) -> Unit,
    onFocusWindow: (String) -> Unit,
    onOpenMiniApp: (String, String) -> Unit,
    onCascade: () -> Unit,
    onTile: () -> Unit,
    onOpenExplorer: () -> Unit,
    onSaveNote: (NoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAddClipboard: (String, Boolean) -> Unit,
    onDeleteClipboard: (String) -> Unit,
    onClearSensitiveClipboard: () -> Unit,
    onRunCommand: (String) -> String,
    onBack: () -> Unit
) {
    val activeWindows = windows.filter { !it.isMinimized && !it.isHibernated }.sortedBy { it.zOrder }
    val minimizedOrHibernated = windows.filter { it.isMinimized || it.isHibernated }
    val maxZ = activeWindows.maxOfOrNull { it.zOrder } ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "Floating Tabs",
            subtitle = "Workspace / ${activeWindows.size} active • ${minimizedOrHibernated.size} minimized",
            onBack = onBack
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ZacCircleIconButton(Icons.Rounded.Layers, "Cascade", onCascade, size = 38.dp, iconSize = 18.dp)
                ZacCircleIconButton(Icons.Rounded.GridView, "Tile Grid", onTile, size = 38.dp, iconSize = 18.dp)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tools = listOf(
                "notes" to "Notes",
                "web_reader" to "Safe Browser",
                "calculator" to "Calculator",
                "clipboard" to "Clipboard",
                "text_editor" to "Code Editor",
                "file_drop" to "File Drop",
                "unit_converter" to "Converter",
                "system_info" to "SysInfo",
                "task_inspector" to "Tasks",
                "command_console" to "Console"
            )
            items(tools) { (id, title) ->
                val isOpen = activeWindows.any { it.appId == id }
                ZacCapsuleChip(
                    label = "+ $title",
                    selected = isOpen,
                    selectedBg = ZacLime,
                    selectedText = ZacDarkOnAccent,
                    onClick = { onOpenMiniApp(id, title) }
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(ZacBgSecondary)
                .border(1.dp, ZacBorder, RoundedCornerShape(22.dp))
        ) {
            val density = LocalDensity.current
            val containerW = with(density) { maxWidth.toPx() }
            val containerH = with(density) { maxHeight.toPx() }

            if (activeWindows.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No active floating tabs", style = MaterialTheme.typography.titleMedium, color = ZacTextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap any tool pill above to launch a floating window.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                }
            }

            activeWindows.forEach { win ->
                val wx = if (win.isMaximized) 0f else (win.xNorm * containerW)
                val wy = if (win.isMaximized) 0f else (win.yNorm * containerH)
                val ww = if (win.isMaximized) maxWidth else (maxWidth * win.widthNorm.coerceIn(0.32f, 1f))
                val wh = if (win.isMaximized) maxHeight else (maxHeight * win.heightNorm.coerceIn(0.28f, 1f))
                val isTopFocused = win.zOrder == maxZ
                val appMeta = ZacOsAppRegistry.findById(win.appId)

                val latestWin by rememberUpdatedState(win)
                val latestOnUpdateWindow by rememberUpdatedState(onUpdateWindow)
                Column(
                    modifier = Modifier
                        .offset { IntOffset(wx.roundToInt(), wy.roundToInt()) }
                        .width(ww)
                        .height(wh)
                        .zIndex(win.zOrder.toFloat())
                        .clip(RoundedCornerShape(18.dp))
                        .background(ZacSurface)
                        .border(
                            1.2.dp,
                            if (isTopFocused) ZacLime.copy(alpha = 0.72f) else ZacBorder,
                            RoundedCornerShape(18.dp)
                        )
                        .clickable { onFocusWindow(win.id) }
                        .testTag("floating_window_${win.id}")
                ) {
                    // Draggable Title Bar (Panel 02 compact desktop window header)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isTopFocused) ZacSurfaceElevated else ZacBgSecondary)
                            .pointerInput(win.id, win.isMaximized) {
                                if (latestWin.isMaximized) return@pointerInput
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val wNow = latestWin
                                    val nx = (wNow.xNorm + dragAmount.x / containerW).coerceIn(0f, 1f - wNow.widthNorm)
                                    val ny = (wNow.yNorm + dragAmount.y / containerH).coerceIn(0f, 1f - wNow.heightNorm)
                                    latestOnUpdateWindow(wNow.copy(xNorm = nx, yNorm = ny))
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZacMiniAppGlyph(
                            icon = appMeta?.icon ?: Icons.Rounded.Build,
                            visual = appMeta?.visual ?: ZacAppIconVisual(Color(0xFF3A414E), Color(0xFF21262F), ZacLime),
                            tileSize = 22.dp,
                            glyphSize = 13.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            win.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = ZacTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onUpdateWindow(WindowLayoutEngine.snapLeft(win)) }, contentPadding = PaddingValues(4.dp)) {
                            Text("L", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                        }
                        TextButton(onClick = { onUpdateWindow(WindowLayoutEngine.snapRight(win)) }, contentPadding = PaddingValues(4.dp)) {
                            Text("R", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                        }
                        IconButton(onClick = { onUpdateWindow(win.copy(isMinimized = true)) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.Minimize, contentDescription = "Minimize", tint = ZacTextSecondary, modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = { onUpdateWindow(win.copy(isMaximized = !win.isMaximized)) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.CropSquare, contentDescription = "Maximize/Restore", tint = ZacLime, modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = { onCloseWindow(win.id) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ZacCrimson, modifier = Modifier.size(15.dp))
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        MiniAppBody(
                            window = win,
                            notes = notes,
                            clipboardEntries = clipboardEntries,
                            allWindows = windows,
                            onSaveNote = onSaveNote,
                            onDeleteNote = onDeleteNote,
                            onAddClipboard = onAddClipboard,
                            onDeleteClipboard = onDeleteClipboard,
                            onClearSensitiveClipboard = onClearSensitiveClipboard,
                            onRunCommand = onRunCommand,
                            onOpenExplorer = onOpenExplorer,
                            onUpdateWindowState = onUpdateWindow
                        )

                        // Bottom-right Resize Handle
                        if (!win.isMaximized) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Resize window",
                                tint = ZacLime,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(20.dp)
                                    .pointerInput(win.id) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val wNow = latestWin
                                            val nw = (wNow.widthNorm + dragAmount.x / containerW).coerceIn(0.35f, 1f - wNow.xNorm)
                                            val nh = (wNow.heightNorm + dragAmount.y / containerH).coerceIn(0.30f, 1f - wNow.yNorm)
                                            latestOnUpdateWindow(wNow.copy(widthNorm = nw, heightNorm = nh))
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }

        if (minimizedOrHibernated.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(minimizedOrHibernated, key = { it.id }) { win ->
                    ZacCapsuleChip(
                        label = "${win.title} (${if (win.isHibernated) "Hibernated" else "Min"})",
                        selected = false,
                        onClick = {
                            onUpdateWindow(win.copy(isMinimized = false, isHibernated = false))
                            onFocusWindow(win.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun WindowManagerScreen(
    windows: List<WindowSessionEntity>,
    maxActiveWindows: Int,
    onChangeMaxWindows: (Int) -> Unit,
    onTileGrid: () -> Unit,
    onCascade: () -> Unit,
    onCloseAll: () -> Unit,
    onRestoreWindow: (WindowSessionEntity) -> Unit,
    onCloseWindow: (String) -> Unit,
    onOpenSplitLayout: (String) -> Unit,
    onOpenSavedLayouts: () -> Unit,
    onOpenFloatingDesktop: () -> Unit,
    onBack: () -> Unit
) {
    var filterGroup by remember { mutableStateOf("All") }
    val filteredWindows = remember(windows, filterGroup) {
        when (filterGroup) {
            "Active" -> windows.filter { !it.isMinimized && !it.isHibernated }
            "Hibernated" -> windows.filter { it.isHibernated || it.isMinimized }
            else -> windows
        }
    }
    val topZ = windows.filter { !it.isMinimized && !it.isHibernated }.maxOfOrNull { it.zOrder } ?: -1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        // Header matching Image 2 (Recent Tabs) + Panel 04 (Window & Activity Manager)
        ZacScreenHeader(
            title = "Recent Tabs",
            subtitle = "Window Manager / ${windows.size} workspace tabs",
            onBack = onBack
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ZacCircleIconButton(Icons.Rounded.Bookmarks, "Saved Layouts", onOpenSavedLayouts, size = 38.dp, iconSize = 18.dp)
                ZacCircleIconButton(Icons.Rounded.GridView, "Tile Grid", onTileGrid, size = 38.dp, iconSize = 18.dp)
                ZacCircleIconButton(Icons.Rounded.Layers, "Cascade", onCascade, size = 38.dp, iconSize = 18.dp)
                ZacCircleIconButton(Icons.Rounded.DeleteSweep, "Close All", onCloseAll, size = 38.dp, iconSize = 18.dp, tint = ZacCrimson)
                Surface(
                    color = ZacWhitePill,
                    shape = CircleShape,
                    modifier = Modifier.clickable(onClick = onOpenFloatingDesktop)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ZacDarkOnAccent, modifier = Modifier.size(16.dp))
                        Text("Tab", style = MaterialTheme.typography.labelLarge, color = ZacDarkOnAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Filter Chips + Max Windows Pill Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(listOf("All", "Active", "Hibernated")) { tab ->
                ZacCapsuleChip(label = tab, selected = filterGroup == tab, onClick = { filterGroup = tab })
            }
            item {
                ZacCapsuleChip(
                    label = "Split View",
                    selected = false,
                    leadingIcon = Icons.Rounded.ViewColumn,
                    onClick = { onOpenSplitLayout("Split2") }
                )
            }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ZacSurface)
                        .border(1.dp, ZacBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Max:", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                    Text(
                        "-",
                        style = MaterialTheme.typography.labelLarge,
                        color = ZacTextPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { if (maxActiveWindows > 1) onChangeMaxWindows(maxActiveWindows - 1) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Text("$maxActiveWindows", style = MaterialTheme.typography.labelLarge, color = ZacLime, fontWeight = FontWeight.Bold)
                    Text(
                        "+",
                        style = MaterialTheme.typography.labelLarge,
                        color = ZacTextPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { if (maxActiveWindows < 8) onChangeMaxWindows(maxActiveWindows + 1) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // 2-Column Live Tab Cards (exact match to Image 2 & Panel 04)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 165.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filteredWindows, key = { it.id }) { win ->
                val isActiveTop = !win.isMinimized && !win.isHibernated && win.zOrder == topZ
                val appMeta = ZacOsAppRegistry.findById(win.appId)
                val initials = win.title.trim().take(2).uppercase().ifBlank { "ZO" }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(ZacSurface)
                        .border(
                            1.dp,
                            if (isActiveTop) ZacLimeBorder else ZacBorder,
                            RoundedCornerShape(22.dp)
                        )
                        .clickable {
                            onRestoreWindow(win)
                            onOpenFloatingDesktop()
                        }
                ) {
                    // Card Header with Lime tint when Active (exact match to Image 2 top-left card)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isActiveTop) Color(0xFF263310) else ZacSurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (isActiveTop) ZacLime else ZacBgSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActiveTop) ZacDarkOnAccent else ZacTextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                win.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = ZacTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                win.appId,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZacTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ZacCircleIconButton(
                            icon = Icons.Rounded.PushPin,
                            contentDescription = "Focus Window",
                            onClick = {
                                onRestoreWindow(win)
                                onOpenFloatingDesktop()
                            },
                            size = 28.dp,
                            iconSize = 14.dp,
                            tint = if (isActiveTop) ZacLime else ZacTextSecondary
                        )
                        ZacCircleIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            onClick = { onCloseWindow(win.id) },
                            size = 28.dp,
                            iconSize = 14.dp,
                            tint = ZacCrimson
                        )
                    }

                    // Live Mini-Preview Area (Panel 04 Analytics & Image 2 Tab Thumbnails)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ZacBgPrimary)
                            .border(1.dp, ZacBorder, RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        when (win.appId) {
                            "system_info", "task_inspector", "resource_monitor" -> {
                                ZacMemoryFirewallChart(
                                    bars = listOf(0.28f, 0.42f, 0.36f, 0.55f, 0.48f, 0.70f, 0.85f, 0.94f),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            "command_console" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("zacos@arm64:~$ status", style = MaterialTheme.typography.labelSmall, color = ZacLime, fontFamily = FontFamily.Monospace)
                                    Text("isolation: active", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary, fontFamily = FontFamily.Monospace)
                                    Text("group: ${win.groupTag}", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary, fontFamily = FontFamily.Monospace)
                                }
                            }
                            else -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (appMeta != null) {
                                            ZacMiniAppGlyph(appMeta.icon, appMeta.visual, tileSize = 20.dp, glyphSize = 11.dp)
                                        }
                                        Text(
                                            win.statePayload.ifBlank { "Container ready • ${win.groupTag}" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ZacTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(modifier = Modifier.fillMaxWidth(0.75f).height(6.dp).clip(CircleShape).background(ZacSurfaceElevated))
                                    Box(modifier = Modifier.fillMaxWidth(0.55f).height(6.dp).clip(CircleShape).background(ZacSurfaceElevated))
                                }
                            }
                        }

                        // Bottom Overlay Badges (Image 2: lime "Active" pill + circular ">" action)
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            win.isHibernated -> ZacViolet.copy(alpha = 0.25f)
                                            win.isMinimized -> ZacAmber.copy(alpha = 0.25f)
                                            else -> ZacLime
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = when {
                                        win.isHibernated -> "Hibernated"
                                        win.isMinimized -> "Minimized"
                                        else -> "Active"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!win.isHibernated && !win.isMinimized) ZacDarkOnAccent else ZacTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            ZacCircleIconButton(
                                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open Tab",
                                onClick = {
                                    onRestoreWindow(win)
                                    onOpenFloatingDesktop()
                                },
                                size = 28.dp,
                                iconSize = 16.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SplitLayoutScreen(
    initialMode: String,
    workspaceId: String,
    windows: List<WindowSessionEntity>,
    notes: List<NoteEntity>,
    clipboardEntries: List<ClipboardEntryEntity>,
    onSaveNote: (NoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAddClipboard: (String, Boolean) -> Unit,
    onDeleteClipboard: (String) -> Unit,
    onClearSensitiveClipboard: () -> Unit,
    onRunCommand: (String) -> String,
    onOpenExplorer: () -> Unit,
    onUpdateWindow: (WindowSessionEntity) -> Unit,
    onBack: () -> Unit
) {
    var mode by remember { mutableStateOf(initialMode) }
    val paneApps = remember(mode, windows) {
        val defaults = listOf(
            "web_reader" to "Safe Web Reader",
            "notes" to "Scratchpad Notes",
            "clipboard" to "Clipboard History",
            "command_console" to "Command Console"
        )
        val count = when (mode) {
            "Split3" -> 3
            "Grid4" -> 4
            else -> 2
        }
        (0 until count).map { idx ->
            windows.getOrNull(idx) ?: WindowSessionEntity(
                id = "pane_$idx",
                workspaceId = workspaceId,
                appId = defaults[idx].first,
                title = defaults[idx].second
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Split-Screen Panes", subtitle = "Multi-Pane / Mode: $mode", onBack = onBack)
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Split2" to "2-Pane", "Split3" to "3-Pane", "Grid4" to "4-Pane").forEach { (id, label) ->
                ZacCapsuleChip(label = label, selected = mode == id, onClick = { mode = id })
            }
        }

        Column(modifier = Modifier.weight(1f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mode == "Split2") {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PaneContainer(paneApps[0], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                    // Vertical Divider Pill Handle (matching Panel 03)
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(ZacSurfaceElevated)
                            .border(1.dp, ZacBorder, CircleShape)
                    )
                    PaneContainer(paneApps[1], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                }
            } else if (mode == "Split3") {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaneContainer(paneApps[0], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaneContainer(paneApps[1], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                        PaneContainer(paneApps[2], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                    }
                }
            } else {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaneContainer(paneApps[0], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                    PaneContainer(paneApps[1], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                }
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaneContainer(paneApps[2], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                    PaneContainer(paneApps[3], notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                }
            }
        }

        // Bottom Green Status Pill (exact match to Panel 03: "Active Multi-Pane: Dual Sandboxed")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(CircleShape)
                .background(ZacLimeDeep)
                .border(1.dp, ZacLimeBorder, CircleShape)
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ZacLime))
                Text(
                    text = "Active Multi-Pane: $mode Sandboxed",
                    style = MaterialTheme.typography.labelLarge,
                    color = ZacLime,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PaneContainer(
    win: WindowSessionEntity,
    notes: List<NoteEntity>,
    clipboardEntries: List<ClipboardEntryEntity>,
    allWindows: List<WindowSessionEntity>,
    onSaveNote: (NoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAddClipboard: (String, Boolean) -> Unit,
    onDeleteClipboard: (String) -> Unit,
    onClearSensitiveClipboard: () -> Unit,
    onRunCommand: (String) -> String,
    onOpenExplorer: () -> Unit,
    onUpdateWindow: (WindowSessionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val meta = ZacOsAppRegistry.findById(win.appId)
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(ZacSurface)
            .border(1.dp, ZacBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZacSurfaceElevated)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (meta != null) {
                ZacMiniAppGlyph(meta.icon, meta.visual, tileSize = 20.dp, glyphSize = 11.dp)
            }
            Text(win.title, style = MaterialTheme.typography.labelLarge, color = ZacTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        MiniAppBody(
            window = win,
            notes = notes,
            clipboardEntries = clipboardEntries,
            allWindows = allWindows,
            onSaveNote = onSaveNote,
            onDeleteNote = onDeleteNote,
            onAddClipboard = onAddClipboard,
            onDeleteClipboard = onDeleteClipboard,
            onClearSensitiveClipboard = onClearSensitiveClipboard,
            onRunCommand = onRunCommand,
            onOpenExplorer = onOpenExplorer,
            onUpdateWindowState = onUpdateWindow
        )
    }
}

@Composable
fun SavedLayoutsScreen(
    layouts: List<SavedLayoutEntity>,
    onSaveCurrentLayout: (String) -> Unit,
    onRestoreLayout: (SavedLayoutEntity) -> Unit,
    onDeleteLayout: (String) -> Unit,
    onBack: () -> Unit
) {
    var layoutName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "Saved Layouts & Recovery",
            subtitle = "Window Manager / One-tap multi-window presets",
            onBack = onBack
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = layoutName,
                onValueChange = { layoutName = it },
                label = { Text("Snapshot Name") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    onSaveCurrentLayout(layoutName.ifBlank { "Custom Snapshot" })
                    layoutName = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZacLime, contentColor = ZacDarkOnAccent),
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(layouts, key = { it.id }) { layout ->
                ZacPanelCard(onClick = { onRestoreLayout(layout) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(layout.name, style = MaterialTheme.typography.titleMedium)
                                ZacStatusBadge(layout.paneMode, if (layout.isPreset) ZacLime else ZacViolet)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(layout.description, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        ZacCircleIconButton(Icons.Rounded.Restore, "Restore Layout", { onRestoreLayout(layout) }, size = 36.dp, iconSize = 18.dp, tint = ZacLime)
                        if (!layout.isPreset) {
                            Spacer(Modifier.width(6.dp))
                            ZacCircleIconButton(Icons.Rounded.Delete, "Delete Layout", { onDeleteLayout(layout.id) }, size = 36.dp, iconSize = 18.dp, tint = ZacCrimson)
                        }
                    }
                }
            }
        }
    }
}
