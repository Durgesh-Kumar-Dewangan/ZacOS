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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.ClipboardEntryEntity
import com.example.database.NoteEntity
import com.example.database.SavedLayoutEntity
import com.example.database.WindowSessionEntity
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "Floating Desktop",
            subtitle = "${activeWindows.size} active • ${minimizedOrHibernated.size} minimized/hibernated",
            onBack = onBack
        ) {
            OutlinedButton(onClick = onCascade) { Text("Cascade") }
            Spacer(Modifier.width(6.dp))
            OutlinedButton(onClick = onTile) { Text("Grid") }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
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
                FilterChip(
                    selected = activeWindows.any { it.appId == id },
                    onClick = { onOpenMiniApp(id, title) },
                    label = { Text("+ $title") }
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(8.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ZacBgSecondary)
                .border(1.dp, ZacBorder, RoundedCornerShape(18.dp))
        ) {
            val density = LocalDensity.current
            val containerW = with(density) { maxWidth.toPx() }
            val containerH = with(density) { maxHeight.toPx() }

            if (activeWindows.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No active floating windows", style = MaterialTheme.typography.titleMedium)
                    Text("Tap any mini-app chip above to spawn a floating window.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                }
            }

            activeWindows.forEach { win ->
                val wx = if (win.isMaximized) 0f else (win.xNorm * containerW)
                val wy = if (win.isMaximized) 0f else (win.yNorm * containerH)
                val ww = if (win.isMaximized) maxWidth else (maxWidth * win.widthNorm.coerceIn(0.32f, 1f))
                val wh = if (win.isMaximized) maxHeight else (maxHeight * win.heightNorm.coerceIn(0.28f, 1f))

                val latestWin by androidx.compose.runtime.rememberUpdatedState(win)
                val latestOnUpdateWindow by androidx.compose.runtime.rememberUpdatedState(onUpdateWindow)
                Column(
                    modifier = Modifier
                        .offset { IntOffset(wx.roundToInt(), wy.roundToInt()) }
                        .width(ww)
                        .height(wh)
                        .zIndex(win.zOrder.toFloat())
                        .clip(RoundedCornerShape(16.dp))
                        .background(ZacSurface)
                        .border(1.2.dp, ZacCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .clickable { onFocusWindow(win.id) }
                        .testTag("floating_window_${win.id}")
                ) {
                    // Draggable Title Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ZacSurfaceElevated)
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
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ZacCyan))
                        Spacer(Modifier.width(8.dp))
                        Text(win.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onUpdateWindow(WindowLayoutEngine.snapLeft(win)) }, contentPadding = PaddingValues(4.dp)) {
                            Text("L", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { onUpdateWindow(WindowLayoutEngine.snapRight(win)) }, contentPadding = PaddingValues(4.dp)) {
                            Text("R", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { onUpdateWindow(win.copy(isMinimized = true)) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Minimize, contentDescription = "Minimize", tint = ZacTextSecondary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onUpdateWindow(win.copy(isMaximized = !win.isMaximized)) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.CropSquare, contentDescription = "Maximize/Restore", tint = ZacCyan, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onCloseWindow(win.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = ZacCrimson, modifier = Modifier.size(16.dp))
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
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Resize window",
                                tint = ZacCyan,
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
                    OutlinedButton(
                        onClick = {
                            onUpdateWindow(win.copy(isMinimized = false, isHibernated = false))
                            onFocusWindow(win.id)
                        }
                    ) {
                        Text("${win.title} (${if (win.isHibernated) "Hibernated" else "Min"})", style = MaterialTheme.typography.labelSmall)
                    }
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "Window & Activity Manager",
            subtitle = "${windows.size} workspace sessions • Max active limit: $maxActiveWindows",
            onBack = onBack
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { OutlinedButton(onClick = onOpenFloatingDesktop) { Icon(Icons.Default.OpenInFull, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Desktop") } }
            item { OutlinedButton(onClick = onTileGrid) { Icon(Icons.Default.GridView, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Tile Grid") } }
            item { OutlinedButton(onClick = onCascade) { Icon(Icons.Default.Layers, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Cascade") } }
            item { OutlinedButton(onClick = { onOpenSplitLayout("Split2") }) { Icon(Icons.Default.ViewColumn, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Split 2/3/4") } }
            item { OutlinedButton(onClick = onOpenSavedLayouts) { Text("Saved Layouts") } }
            item { OutlinedButton(onClick = onCloseAll) { Text("Close All", color = ZacCrimson) } }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Max Active Windows Before Hibernation", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { if (maxActiveWindows > 1) onChangeMaxWindows(maxActiveWindows - 1) }) { Text("-") }
                Text("$maxActiveWindows", style = MaterialTheme.typography.titleMedium, color = ZacCyan)
                OutlinedButton(onClick = { if (maxActiveWindows < 8) onChangeMaxWindows(maxActiveWindows + 1) }) { Text("+") }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(windows, key = { it.id }) { win ->
                ZacPanelCard(
                    borderColor = if (win.isHibernated) ZacViolet else ZacCyan.copy(alpha = 0.5f),
                    onClick = {
                        onRestoreWindow(win)
                        onOpenFloatingDesktop()
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(win.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onCloseWindow(win.id) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = ZacCrimson, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("App: ${win.appId}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Text("Group: ${win.groupTag}", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                    Spacer(Modifier.height(8.dp))
                    ZacStatusBadge(
                        label = when {
                            win.isHibernated -> "HIBERNATED"
                            win.isMinimized -> "MINIMIZED"
                            else -> "ACTIVE"
                        },
                        color = if (win.isHibernated) ZacViolet else if (win.isMinimized) ZacAmber else ZacEmerald
                    )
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
        ZacScreenHeader("Multi-Pane Split Workspace", subtitle = "Mode: $mode", onBack = onBack)
        Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Split2" to "2-Pane", "Split3" to "3-Pane", "Grid4" to "4-Pane").forEach { (id, label) ->
                FilterChip(selected = mode == id, onClick = { mode = id }, label = { Text(label) })
            }
        }

        Column(modifier = Modifier.weight(1f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mode == "Split2") {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paneApps.forEach { win ->
                        PaneContainer(win, notes, clipboardEntries, windows, onSaveNote, onDeleteNote, onAddClipboard, onDeleteClipboard, onClearSensitiveClipboard, onRunCommand, onOpenExplorer, onUpdateWindow, Modifier.weight(1f))
                    }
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(ZacSurface)
            .border(1.dp, ZacBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZacSurfaceElevated)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(win.title, style = MaterialTheme.typography.labelLarge, color = ZacCyan)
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
            subtitle = "One-tap multi-window presets & crash-safe snapshots",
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
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    onSaveCurrentLayout(layoutName.ifBlank { "Custom Snapshot" })
                    layoutName = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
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
                                ZacStatusBadge(layout.paneMode, if (layout.isPreset) ZacCyan else ZacViolet)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(layout.description, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        IconButton(onClick = { onRestoreLayout(layout) }) {
                            Icon(Icons.Default.Restore, contentDescription = "Restore Layout", tint = ZacEmerald)
                        }
                        if (!layout.isPreset) {
                            IconButton(onClick = { onDeleteLayout(layout.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Layout", tint = ZacCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}
