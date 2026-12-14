package com.example.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.common.ZacAppIconTile
import com.example.common.ZacCommandSearchPill
import com.example.common.ZacOsRoute
import com.example.common.ZacPanelCard
import com.example.common.ZacResourceBar
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.common.ZacTopSystemBar
import com.example.common.ZacWallpaperBackground
import com.example.database.WindowSessionEntity
import com.example.database.WorkspaceEntity
import com.example.database.ZacOsSettingsState
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBlue
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import com.example.windowmanager.WindowLayoutEngine

data class InternalAppItem(
    val id: String,
    val title: String,
    val category: String,
    val icon: ImageVector,
    val accent: Color,
    val route: ZacOsRoute? = null,
    val miniAppId: String? = null
)

object ZacOsAppRegistry {
    val allApps = listOf(
        InternalAppItem("explorer", "Explorer", "System", Icons.Default.FolderOpen, ZacCyan, route = ZacOsRoute.Explorer()),
        InternalAppItem("dual_explorer", "Dual Pane", "System", Icons.Default.ViewColumn, ZacBlue, route = ZacOsRoute.Explorer(dualPane = true)),
        InternalAppItem("floating_desktop", "Desktop", "Windows", Icons.Default.Dashboard, ZacCyan, route = ZacOsRoute.FloatingWindows),
        InternalAppItem("window_manager", "Windows", "Windows", Icons.Default.Apps, ZacViolet, route = ZacOsRoute.WindowManager),
        InternalAppItem("split_layout", "Split View", "Windows", Icons.Default.ViewColumn, ZacEmerald, route = ZacOsRoute.SplitLayout()),
        InternalAppItem("saved_layouts", "Layouts", "Windows", Icons.Default.Tune, ZacAmber, route = ZacOsRoute.SavedLayouts),
        InternalAppItem("linux_install", "Debian Setup", "Linux", Icons.Default.DeveloperBoard, ZacViolet, route = ZacOsRoute.LinuxInstall),
        InternalAppItem("linux_terminal", "Linux Shell", "Linux", Icons.Default.Terminal, ZacEmerald, route = ZacOsRoute.LinuxTerminal),
        InternalAppItem("linux_desktop", "Linux XFCE", "Linux", Icons.Default.Computer, ZacCyan, route = ZacOsRoute.LinuxDesktop),
        InternalAppItem("vm_dashboard", "ZacOS VM", "Virtualization", Icons.Default.Memory, ZacAmber, route = ZacOsRoute.VmDashboard),
        InternalAppItem("iso_library", "ISO Library", "Virtualization", Icons.Default.Storage, ZacBlue, route = ZacOsRoute.IsoLibrary),
        InternalAppItem("capture_studio", "Capture", "Studio", Icons.Default.Videocam, ZacCrimson, route = ZacOsRoute.CaptureStudio),
        InternalAppItem("vault", "AES Vault", "Security", Icons.Default.Lock, ZacAmber, route = ZacOsRoute.Vault),
        InternalAppItem("firewall", "Firewall", "Security", Icons.Default.VpnLock, ZacEmerald, route = ZacOsRoute.Firewall),
        InternalAppItem("security_hub", "Security", "Security", Icons.Default.Security, ZacCyan, route = ZacOsRoute.SecurityDashboard),
        InternalAppItem("permissions", "Permissions", "Security", Icons.Default.Shield, ZacViolet, route = ZacOsRoute.PermissionDashboard),
        InternalAppItem("people_hub", "People", "Social", Icons.Default.Groups, ZacCyan, route = ZacOsRoute.PeopleHub),
        InternalAppItem("resource_monitor", "Monitor", "System", Icons.Default.Speed, ZacEmerald, route = ZacOsRoute.ResourceMonitor),
        InternalAppItem("routines", "Routines", "System", Icons.Default.Tune, ZacViolet, route = ZacOsRoute.RoutineManager),
        InternalAppItem("focus_mode", "Focus Mode", "System", Icons.Default.Shield, ZacEmerald, route = ZacOsRoute.FocusMode),
        InternalAppItem("quick_tools", "Mini-Apps", "Tools", Icons.Default.Build, ZacAmber, route = ZacOsRoute.QuickTools),
        InternalAppItem("notes", "Notes", "Tools", Icons.Default.EditNote, ZacAmber, miniAppId = "notes"),
        InternalAppItem("web_reader", "Safe Browser", "Tools", Icons.Default.Public, ZacCyan, miniAppId = "web_reader"),
        InternalAppItem("calculator", "Calculator", "Tools", Icons.Default.Calculate, ZacViolet, miniAppId = "calculator"),
        InternalAppItem("clipboard", "Clipboard", "Tools", Icons.Default.ContentPaste, ZacEmerald, miniAppId = "clipboard"),
        InternalAppItem("backup", "Backup", "System", Icons.Default.Storage, ZacBlue, route = ZacOsRoute.BackupRestore),
        InternalAppItem("settings", "Settings", "System", Icons.Default.Settings, ZacCyan, route = ZacOsRoute.Settings)
    )
}

data class InstalledAndroidApp(
    val packageName: String,
    val label: String
)

fun queryInstalledLauncherApps(context: Context): List<InstalledAndroidApp> {
    return try {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            val label = info.loadLabel(pm).toString().ifBlank { pkg }
            InstalledAndroidApp(pkg, label)
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    } catch (_: Throwable) {
        emptyList()
    }
}

@Composable
fun ZacOsHomeScreen(
    settings: ZacOsSettingsState,
    workspaces: List<WorkspaceEntity>,
    activeWorkspace: WorkspaceEntity,
    workspaceWindows: List<WindowSessionEntity>,
    isFirewallActive: Boolean,
    isRecordingActive: Boolean,
    linuxStatus: String,
    vmRunningCount: Int,
    onSwitchWorkspace: (String) -> Unit,
    onNavigate: (ZacOsRoute) -> Unit,
    onOpenMiniApp: (String, String) -> Unit,
    onPanicLock: () -> Unit,
    onQuickScreenshot: () -> Unit,
    onThreeFingerHoldCapture: () -> Unit,
    onToggleFocusMode: () -> Unit
) {
    val context = LocalContext.current
    val telemetry = remember(activeWorkspace.id) { SystemTelemetry.collect(context) }
    var showLeftSidebar by remember { mutableStateOf(false) }
    var showRightWindowSwitcher by remember { mutableStateOf(false) }
    var quickPeekItem by remember { mutableStateOf<InternalAppItem?>(null) }

    val assignedIds = activeWorkspace.assignedAppsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val clusterApps = ZacOsAppRegistry.allApps.filter { it.id in assignedIds }.ifEmpty { ZacOsAppRegistry.allApps.take(8) }
    val dockApps = settings.dockAppsCsv.split(",").mapNotNull { id -> ZacOsAppRegistry.allApps.find { it.id == id.trim() } }

    BackHandler(enabled = showLeftSidebar || showRightWindowSwitcher) {
        showLeftSidebar = false
        showRightWindowSwitcher = false
    }

    ZacWallpaperBackground(wallpaperStyle = activeWorkspace.wallpaperStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .pointerInput(
                    settings.gestureThreeFingerShot,
                    settings.gestureThreeFingerHoldCapture,
                    settings.gestureUpperCornerShot,
                    settings.gestureEdgeLeftSidebar,
                    settings.gestureEdgeRightWindows
                ) {
                    awaitPointerEventScope {
                        var threeFingerStartMs = 0L
                        var threeFingerTriggered = false
                        var cornerStart: androidx.compose.ui.geometry.Offset? = null
                        var edgeStartX = -1f
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 3) {
                                val now = System.currentTimeMillis()
                                if (threeFingerStartMs == 0L) {
                                    threeFingerStartMs = now
                                    threeFingerTriggered = false
                                }
                                val avgDy = pressed.map { it.position.y - it.previousPosition.y }.average()
                                val threshold = 24.0 * (1.4 - settings.captureGestureSensitivity.coerceIn(0.2f, 1.2f))
                                if (settings.gestureThreeFingerShot && !threeFingerTriggered && avgDy > threshold) {
                                    threeFingerTriggered = true
                                    onQuickScreenshot()
                                } else if (settings.gestureThreeFingerHoldCapture && !threeFingerTriggered && (now - threeFingerStartMs) > 550L) {
                                    threeFingerTriggered = true
                                    onThreeFingerHoldCapture()
                                }
                            } else {
                                threeFingerStartMs = 0L
                                threeFingerTriggered = false
                            }

                            if (pressed.size == 1) {
                                val p = pressed.first()
                                if (p.pressed && !p.previousPressed) {
                                    edgeStartX = p.position.x
                                    val inUpperCorner = p.position.y < size.height * 0.16f &&
                                        (p.position.x < size.width * 0.18f || p.position.x > size.width * 0.82f)
                                    cornerStart = if (inUpperCorner) p.position else null
                                } else {
                                    val dxTotal = if (edgeStartX >= 0f) p.position.x - edgeStartX else 0f
                                    if (settings.gestureEdgeLeftSidebar && edgeStartX in 0f..(36f * density) && dxTotal > 64f * density) {
                                        showLeftSidebar = true
                                        edgeStartX = -1f
                                    } else if (settings.gestureEdgeRightWindows && edgeStartX > size.width - 36f * density && dxTotal < -64f * density) {
                                        showRightWindowSwitcher = true
                                        edgeStartX = -1f
                                    }
                                    val cStart = cornerStart
                                    if (settings.gestureUpperCornerShot && cStart != null) {
                                        val dyCorner = p.position.y - cStart.y
                                        if (dyCorner > 72f * density) {
                                            cornerStart = null
                                            onQuickScreenshot()
                                        }
                                    }
                                }
                            } else if (pressed.isEmpty()) {
                                edgeStartX = -1f
                                cornerStart = null
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { onToggleFocusMode() },
                        onLongPress = { onNavigate(ZacOsRoute.WorkspaceEditor(activeWorkspace.id)) }
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ZacTopSystemBar(
                    workspaceName = activeWorkspace.name,
                    workspaceAccent = Color(activeWorkspace.accentHex),
                    telemetry = telemetry,
                    isFirewallActive = isFirewallActive,
                    isRecordingActive = isRecordingActive,
                    onOpenWorkspaceSwitcher = { showLeftSidebar = !showLeftSidebar },
                    onOpenRoutines = { onNavigate(ZacOsRoute.RoutineManager) },
                    onOpenSettings = { onNavigate(ZacOsRoute.Settings) },
                    onPanicLock = onPanicLock
                )

                // Horizontal Workspace Switcher Pills
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(workspaces, key = { it.id }) { ws ->
                        val selected = ws.id == activeWorkspace.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSwitchWorkspace(ws.id) },
                            label = { Text(ws.name) },
                            modifier = Modifier.testTag("home_ws_pill_${ws.id}")
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Isolated Environment Status Card (from Reference Image 01)
                    ZacPanelCard(
                        borderColor = Color(activeWorkspace.accentHex).copy(alpha = 0.65f),
                        onClick = { onNavigate(ZacOsRoute.SecurityDashboard) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = ZacEmerald, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${activeWorkspace.name} • ${if (activeWorkspace.isProtected) "Protected Sandbox" else "Active Workspace"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ZacEmerald
                                )
                                Text(
                                    "Windows: ${workspaceWindows.size}/${settings.maxActiveWindows} • Linux: $linuxStatus • VMs: $vmRunningCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZacTextSecondary
                                )
                            }
                            ZacStatusBadge(if (settings.focusModeActive) "FOCUS" else "READY", ZacCyan)
                        }
                        Spacer(Modifier.height(10.dp))
                        val ramFrac = if (telemetry.totalRamMb > 0) telemetry.usedRamMb.toFloat() / telemetry.totalRamMb else 0f
                        ZacResourceBar(
                            label = "Memory Utilization",
                            valueLabel = "${telemetry.usedRamMb} / ${telemetry.totalRamMb} MB",
                            fraction = ramFrac,
                            color = if (telemetry.lowMemory) ZacCrimson else ZacCyan
                        )
                    }

                    // Universal Command Bar Pill
                    ZacCommandSearchPill(onClick = { onNavigate(ZacOsRoute.CommandBar) })

                    // Quick Action Strip (Windows, Capture, Linux, VM, Firewall, Vault)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { onNavigate(ZacOsRoute.FloatingWindows) }, modifier = Modifier.weight(1f)) {
                            Text("Desktop", maxLines = 1)
                        }
                        OutlinedButton(onClick = { onNavigate(ZacOsRoute.SplitLayout("Split2")) }, modifier = Modifier.weight(1f)) {
                            Text("Split", maxLines = 1)
                        }
                        OutlinedButton(onClick = onThreeFingerHoldCapture, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Capture Studio", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Capture", maxLines = 1)
                        }
                    }

                    // Sandboxed App Clusters Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Workspace Environment Apps", style = MaterialTheme.typography.titleSmall, color = ZacTextSecondary)
                        TextButton(onClick = { onNavigate(ZacOsRoute.AppDrawer) }) {
                            Text("All Apps →", color = ZacCyan)
                        }
                    }

                    ZacPanelCard {
                        val rows = clusterApps.chunked(4)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    rowItems.forEach { item ->
                                        ZacAppIconTile(
                                            label = item.title,
                                            icon = item.icon,
                                            accent = item.accent,
                                            iconStyle = settings.iconStyle,
                                            onClick = {
                                                if (item.route != null) onNavigate(item.route)
                                                else if (item.miniAppId != null) onOpenMiniApp(item.miniAppId, item.title)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .pointerInput(item.id) {
                                                    detectTapGestures(
                                                        onLongPress = { quickPeekItem = item },
                                                        onTap = {
                                                            if (item.route != null) onNavigate(item.route)
                                                            else if (item.miniAppId != null) onOpenMiniApp(item.miniAppId, item.title)
                                                        }
                                                    )
                                                }
                                        )
                                    }
                                    repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }

                    // Recent Internal Windows
                    if (workspaceWindows.isNotEmpty()) {
                        Text("Recent Internal Windows", style = MaterialTheme.typography.titleSmall, color = ZacTextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(workspaceWindows, key = { it.id }) { win ->
                                ZacPanelCard(
                                    onClick = { onNavigate(ZacOsRoute.FloatingWindows) },
                                    modifier = Modifier.width(170.dp)
                                ) {
                                    Text(win.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        if (win.isHibernated) "Hibernated state saved" else "Active container",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZacTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Gesture Edge Hints
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showLeftSidebar = true }) { Text("◂ Workspaces", color = ZacTextSecondary) }
                        TextButton(onClick = { onNavigate(ZacOsRoute.QuickTools) }) { Text("Mini-Apps", color = ZacCyan) }
                        TextButton(onClick = { showRightWindowSwitcher = true }) { Text("Windows ▸", color = ZacTextSecondary) }
                    }
                }

                // Bottom Dock with swipe-up App Drawer & swipe-left/right Workspace Switching
                Surface(
                    color = ZacSurfaceElevated.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ZacBorder, RoundedCornerShape(22.dp))
                        .pointerInput(workspaces, activeWorkspace.id) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                if (drag.y < -35f) {
                                    onNavigate(ZacOsRoute.AppDrawer)
                                } else if (drag.x < -55f) {
                                    val idx = workspaces.indexOfFirst { it.id == activeWorkspace.id }
                                    if (idx >= 0 && idx + 1 < workspaces.size) onSwitchWorkspace(workspaces[idx + 1].id)
                                } else if (drag.x > 55f) {
                                    val idx = workspaces.indexOfFirst { it.id == activeWorkspace.id }
                                    if (idx > 0) onSwitchWorkspace(workspaces[idx - 1].id)
                                }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.take(5).forEach { app ->
                            IconButton(
                                onClick = {
                                    if (app.route != null) onNavigate(app.route)
                                    else if (app.miniAppId != null) onOpenMiniApp(app.miniAppId, app.title)
                                },
                                modifier = Modifier.testTag("dock_${app.id}")
                            ) {
                                Icon(app.icon, contentDescription = app.title, tint = app.accent)
                            }
                        }
                        IconButton(
                            onClick = { onNavigate(ZacOsRoute.AppDrawer) },
                            modifier = Modifier.testTag("dock_app_drawer")
                        ) {
                            Icon(Icons.Default.Apps, contentDescription = "App Drawer", tint = ZacCyan)
                        }
                    }
                }
            }

            // Floating Workspace Sidebar
            AnimatedVisibility(visible = showLeftSidebar, modifier = Modifier.align(Alignment.CenterStart)) {
                Surface(
                    color = ZacBgSecondary,
                    shape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp),
                    modifier = Modifier
                        .width(240.dp)
                        .fillMaxHeight()
                        .border(1.dp, ZacCyan.copy(alpha = 0.5f), RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Workspaces", style = MaterialTheme.typography.titleMedium, color = ZacCyan)
                            TextButton(onClick = { showLeftSidebar = false }) { Text("Close") }
                        }
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(workspaces, key = { it.id }) { ws ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (ws.id == activeWorkspace.id) ZacCyan.copy(alpha = 0.16f) else ZacSurface)
                                        .clickable {
                                            onSwitchWorkspace(ws.id)
                                            showLeftSidebar = false
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ws.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    if (ws.isProtected) Icon(Icons.Default.Lock, contentDescription = null, tint = ZacAmber, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        Button(
                            onClick = {
                                showLeftSidebar = false
                                onNavigate(ZacOsRoute.WorkspaceManager)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Manage All") }
                    }
                }
            }

            // Floating Window Switcher Sidebar
            AnimatedVisibility(visible = showRightWindowSwitcher, modifier = Modifier.align(Alignment.CenterEnd)) {
                Surface(
                    color = ZacBgSecondary,
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                    modifier = Modifier
                        .width(240.dp)
                        .fillMaxHeight()
                        .border(1.dp, ZacViolet.copy(alpha = 0.5f), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Active Windows", style = MaterialTheme.typography.titleMedium, color = ZacViolet)
                            TextButton(onClick = { showRightWindowSwitcher = false }) { Text("Close") }
                        }
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(workspaceWindows, key = { it.id }) { w ->
                                ZacPanelCard(onClick = {
                                    showRightWindowSwitcher = false
                                    onNavigate(ZacOsRoute.FloatingWindows)
                                }) {
                                    Text(w.title, style = MaterialTheme.typography.bodyMedium)
                                    Text(if (w.isHibernated) "Hibernated" else "Running", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                showRightWindowSwitcher = false
                                onNavigate(ZacOsRoute.WindowManager)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Window Manager") }
                    }
                }
            }
        }
    }

    quickPeekItem?.let { item ->
        AlertDialog(
            onDismissRequest = { quickPeekItem = null },
            title = { Text(item.title) },
            text = { Text("Category: ${item.category}\nOpen directly or launch inside ZacOS floating desktop.") },
            confirmButton = {
                Button(onClick = {
                    quickPeekItem = null
                    if (item.route != null) onNavigate(item.route)
                    else if (item.miniAppId != null) onOpenMiniApp(item.miniAppId, item.title)
                }) { Text("Open") }
            },
            dismissButton = {
                TextButton(onClick = { quickPeekItem = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun AppDrawerScreen(
    onNavigate: (ZacOsRoute) -> Unit,
    onOpenMiniApp: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("ZacOS Apps") }
    val installedApps = remember { queryInstalledLauncherApps(context) }

    val filteredInternal = ZacOsAppRegistry.allApps.filter {
        search.isBlank() || it.title.contains(search, ignoreCase = true) || it.category.contains(search, ignoreCase = true)
    }
    val filteredExternal = installedApps.filter {
        search.isBlank() || it.label.contains(search, ignoreCase = true) || it.packageName.contains(search, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Application Drawer", subtitle = "ZacOS Environment & Installed Android Apps", onBack = onBack) {
            TextButton(onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            }) {
                Text("Default Launcher", color = ZacCyan)
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search Applications") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("app_drawer_search")
        )

        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ZacOS Apps", "Device Apps (${installedApps.size})").forEach { tab ->
                val key = if (tab.startsWith("ZacOS")) "ZacOS Apps" else "Device"
                FilterChip(
                    selected = (selectedTab == "ZacOS Apps" && key == "ZacOS Apps") || (selectedTab == "Device" && key == "Device"),
                    onClick = { selectedTab = key },
                    label = { Text(tab) }
                )
            }
        }

        if (selectedTab == "ZacOS Apps") {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 90.dp),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredInternal, key = { it.id }) { app ->
                    ZacAppIconTile(
                        label = app.title,
                        icon = app.icon,
                        accent = app.accent,
                        onClick = {
                            if (app.route != null) onNavigate(app.route)
                            else if (app.miniAppId != null) onOpenMiniApp(app.miniAppId, app.title)
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (filteredExternal.isEmpty()) {
                    item {
                        Text("No third-party launcher apps matched your filter.", color = ZacTextSecondary)
                    }
                }
                items(filteredExternal, key = { it.packageName }) { ext ->
                    ZacPanelCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ext.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ext.packageName, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                            }
                            OutlinedButton(onClick = {
                                val launch = context.packageManager.getLaunchIntentForPackage(ext.packageName)
                                if (launch != null) {
                                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(launch)
                                }
                            }) { Text("Open") }
                            Spacer(Modifier.width(6.dp))
                            OutlinedButton(onClick = {
                                WindowLayoutEngine.launchExternalAppAdjacent(context, ext.packageName)
                            }) { Text("Split") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickToolsScreen(
    onOpenMiniApp: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val tools = listOf(
        Triple("notes", "Scratchpad Notes", "Workspace-scoped markdown & scratch notes"),
        Triple("clipboard", "Clipboard History", "Workspace-separated clips with sensitive warning & expiry"),
        Triple("calculator", "Calculator", "Expression evaluator for floating desktop"),
        Triple("file_drop", "Quick File Drop", "Save text or code snippets straight into ZacOS/Documents"),
        Triple("web_reader", "Safe Web Reader", "WebView with Safe Browsing, JS off by default, tracking strip"),
        Triple("text_editor", "Text & Code Editor", "Edit files on disk with monospace code view"),
        Triple("unit_converter", "Unit Converter", "Storage, temperature, and distance conversions"),
        Triple("system_info", "System Information", "Real RAM, CPU ABI, storage, battery & network telemetry"),
        Triple("task_inspector", "Task Inspector", "Inspect active, minimized, and hibernated internal windows"),
        Triple("command_console", "Command Console", "Run ZacOS actions and inspect environment status")
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Built-in Floating Mini-Apps", subtitle = "All 10 tools launch inside ZacOS floating windows", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(tools) { (id, title, desc) ->
                ZacPanelCard(onClick = { onOpenMiniApp(id, title) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = ZacCyan)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        ZacStatusBadge("LAUNCH", ZacEmerald)
                    }
                }
            }
        }
    }
}
