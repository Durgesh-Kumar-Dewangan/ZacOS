package com.example.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.common.ZacAppIconTile
import com.example.common.ZacAppIconVisual
import com.example.common.ZacCapsuleChip
import com.example.common.ZacCircleIconButton
import com.example.common.ZacCommandSearchPill
import com.example.common.ZacLimeBarMetric
import com.example.common.ZacMiniAppGlyph
import com.example.common.ZacOsRoute
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacSegmentedCapsuleBar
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
import com.example.windowmanager.WindowLayoutEngine

data class InternalAppItem(
    val id: String,
    val title: String,
    val category: String,
    val icon: ImageVector,
    val accent: Color,
    val visual: ZacAppIconVisual,
    val route: ZacOsRoute? = null,
    val miniAppId: String? = null
)

object ZacOsAppRegistry {
    val allApps = listOf(
        InternalAppItem(
            "explorer", "Explorer", "System", Icons.Rounded.Folder, Color(0xFF2F9BFF),
            ZacAppIconVisual(Color(0xFF3DA9FF), Color(0xFF165CE6)),
            route = ZacOsRoute.Explorer()
        ),
        InternalAppItem(
            "dual_explorer", "Dual Pane", "System", Icons.Rounded.ViewColumn, Color(0xFF26C6DA),
            ZacAppIconVisual(Color(0xFF2CD4FF), Color(0xFF1A6DFF)),
            route = ZacOsRoute.Explorer(dualPane = true)
        ),
        InternalAppItem(
            "floating_desktop", "Desktop", "Windows", Icons.Rounded.SpaceDashboard, ZacLime,
            ZacAppIconVisual(Color(0xFF2E3542), Color(0xFF171A21), ZacLime),
            route = ZacOsRoute.FloatingWindows
        ),
        InternalAppItem(
            "window_manager", "Windows", "Windows", Icons.Rounded.GridView, Color(0xFF6E56FF),
            ZacAppIconVisual(Color(0xFF7B66FF), Color(0xFF4733CC)),
            route = ZacOsRoute.WindowManager
        ),
        InternalAppItem(
            "split_layout", "Split View", "Windows", Icons.Rounded.VerticalSplit, Color(0xFF18D690),
            ZacAppIconVisual(Color(0xFF2EE89E), Color(0xFF0A8F5D)),
            route = ZacOsRoute.SplitLayout()
        ),
        InternalAppItem(
            "saved_layouts", "Layouts", "Windows", Icons.Rounded.DashboardCustomize, ZacAmber,
            ZacAppIconVisual(Color(0xFFFFB830), Color(0xFFD96F00), Color(0xFF15120A)),
            route = ZacOsRoute.SavedLayouts
        ),
        InternalAppItem(
            "linux_install", "Debian Setup", "Linux", Icons.Rounded.DeveloperBoard, Color(0xFFE03E6C),
            ZacAppIconVisual(Color(0xFFF04E7C), Color(0xFF9C1E48)),
            route = ZacOsRoute.LinuxInstall
        ),
        InternalAppItem(
            "linux_terminal", "Linux Shell", "Linux", Icons.Rounded.Terminal, ZacLime,
            ZacAppIconVisual(Color(0xFF262B34), Color(0xFF12151A), ZacLime),
            route = ZacOsRoute.LinuxTerminal
        ),
        InternalAppItem(
            "linux_desktop", "Linux XFCE", "Linux", Icons.Rounded.Computer, Color(0xFF368CFF),
            ZacAppIconVisual(Color(0xFF479EFF), Color(0xFF1D52C4)),
            route = ZacOsRoute.LinuxDesktop
        ),
        InternalAppItem(
            "vm_dashboard", "ZacOS VM", "Virtualization", Icons.Rounded.Memory, Color(0xFF9B5CFF),
            ZacAppIconVisual(Color(0xFFAB73FF), Color(0xFF602EE0)),
            route = ZacOsRoute.VmDashboard
        ),
        InternalAppItem(
            "iso_library", "ISO Library", "Virtualization", Icons.Rounded.Album, Color(0xFF4E80D4),
            ZacAppIconVisual(Color(0xFF5C90E6), Color(0xFF2A4C8A)),
            route = ZacOsRoute.IsoLibrary
        ),
        InternalAppItem(
            "capture_studio", "Capture", "Studio", Icons.Rounded.Videocam, Color(0xFFFF4E50),
            ZacAppIconVisual(Color(0xFFFF5E62), Color(0xFFC72137)),
            route = ZacOsRoute.CaptureStudio
        ),
        InternalAppItem(
            "vault", "AES Vault", "Security", Icons.Rounded.Lock, Color(0xFFF7B733),
            ZacAppIconVisual(Color(0xFFFFC83B), Color(0xFFCC7D00), Color(0xFF181408)),
            route = ZacOsRoute.Vault
        ),
        InternalAppItem(
            "firewall", "Firewall", "Security", Icons.Rounded.VpnLock, ZacLime,
            ZacAppIconVisual(Color(0xFFC6FF1A), Color(0xFF6AB800), Color(0xFF0E1406)),
            route = ZacOsRoute.Firewall
        ),
        InternalAppItem(
            "security_hub", "Security", "Security", Icons.Rounded.VerifiedUser, ZacLime,
            ZacAppIconVisual(Color(0xFFB4F51A), Color(0xFF349E2A), Color(0xFF0B1408)),
            route = ZacOsRoute.SecurityDashboard
        ),
        InternalAppItem(
            "permissions", "Permissions", "Security", Icons.Rounded.Shield, Color(0xFF26D993),
            ZacAppIconVisual(Color(0xFF35E39F), Color(0xFF0E8F61), Color(0xFF071912)),
            route = ZacOsRoute.PermissionDashboard
        ),
        InternalAppItem(
            "people_hub", "People", "Social", Icons.Rounded.Groups, Color(0xFF3B82F6),
            ZacAppIconVisual(Color(0xFF5596FF), Color(0xFF1E54D6)),
            route = ZacOsRoute.PeopleHub
        ),
        InternalAppItem(
            "resource_monitor", "Monitor", "System", Icons.Rounded.Equalizer, ZacLime,
            ZacAppIconVisual(Color(0xFF2A303B), Color(0xFF151920), ZacLime),
            route = ZacOsRoute.ResourceMonitor
        ),
        InternalAppItem(
            "routines", "Routines", "System", Icons.Rounded.AutoAwesome, Color(0xFFA855F7),
            ZacAppIconVisual(Color(0xFFBA6BFF), Color(0xFF6E25B8)),
            route = ZacOsRoute.RoutineManager
        ),
        InternalAppItem(
            "focus_mode", "Focus Mode", "System", Icons.Rounded.DoNotDisturbOn, ZacLime,
            ZacAppIconVisual(Color(0xFFB4F51A), Color(0xFF3C9E1F), Color(0xFF0C1406)),
            route = ZacOsRoute.FocusMode
        ),
        InternalAppItem(
            "quick_tools", "Mini-Apps", "Tools", Icons.Rounded.Build, Color(0xFFFF7A2F),
            ZacAppIconVisual(Color(0xFFFF8C47), Color(0xFFD64B00)),
            route = ZacOsRoute.QuickTools
        ),
        InternalAppItem(
            "notes", "Notes", "Tools", Icons.Rounded.EditNote, Color(0xFFFFD426),
            ZacAppIconVisual(Color(0xFFFFDF3D), Color(0xFFE09F00), Color(0xFF1A1504)),
            miniAppId = "notes"
        ),
        InternalAppItem(
            "web_reader", "Safe Browser", "Tools", Icons.Rounded.Public, Color(0xFF29B6F6),
            ZacAppIconVisual(Color(0xFF3BC4FF), Color(0xFF0375BD)),
            miniAppId = "web_reader"
        ),
        InternalAppItem(
            "calculator", "Calculator", "Tools", Icons.Rounded.Calculate, Color(0xFFFF9800),
            ZacAppIconVisual(Color(0xFF323844), Color(0xFF1D2129), Color(0xFFFFB02E)),
            miniAppId = "calculator"
        ),
        InternalAppItem(
            "clipboard", "Clipboard", "Tools", Icons.Rounded.ContentPaste, ZacLime,
            ZacAppIconVisual(Color(0xFFA8F000), Color(0xFF359E18), Color(0xFF0C1406)),
            miniAppId = "clipboard"
        ),
        InternalAppItem(
            "backup", "Backup", "System", Icons.Rounded.CloudDone, Color(0xFF4F78B8),
            ZacAppIconVisual(Color(0xFF5D8BD4), Color(0xFF2C4878)),
            route = ZacOsRoute.BackupRestore
        ),
        InternalAppItem(
            "settings", "Settings", "System", Icons.Rounded.Settings, Color(0xFF6B7385),
            ZacAppIconVisual(Color(0xFF646D7E), Color(0xFF373D49)),
            route = ZacOsRoute.Settings
        )
    )

    fun findById(id: String): InternalAppItem? {
        return allApps.find { it.id == id || it.miniAppId == id }
    }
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
    var selectedHubTab by remember { mutableIntStateOf(0) }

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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZacTopSystemBar(
                    workspaceName = activeWorkspace.name,
                    workspaceAccent = Color(activeWorkspace.accentHex),
                    telemetry = telemetry,
                    isFirewallActive = isFirewallActive,
                    isRecordingActive = isRecordingActive,
                    windowCount = workspaceWindows.size,
                    onOpenWorkspaceSwitcher = { showLeftSidebar = !showLeftSidebar },
                    onOpenRoutines = { onNavigate(ZacOsRoute.RoutineManager) },
                    onOpenSettings = { onNavigate(ZacOsRoute.Settings) },
                    onPanicLock = onPanicLock,
                    onOpenWindows = { onNavigate(ZacOsRoute.WindowManager) }
                )

                // Hero Headline + "+ Pane" Pill (inspired by Workspace Performance Hub screenshot)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${activeWorkspace.name} Hub",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ZacTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = ZacSurfaceElevated,
                        shape = CircleShape,
                        modifier = Modifier
                            .border(1.dp, ZacBorder, CircleShape)
                            .clickable { onNavigate(ZacOsRoute.FloatingWindows) }
                            .testTag("home_add_pane_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = ZacTextPrimary, modifier = Modifier.size(16.dp))
                            Text("Pane", style = MaterialTheme.typography.labelLarge, color = ZacTextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Circular Filter Actions + Workspace Pills Strip (matching Image 1 filter row)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        ZacCircleIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Command Search",
                            onClick = { onNavigate(ZacOsRoute.CommandBar) },
                            size = 38.dp,
                            iconSize = 18.dp
                        )
                    }
                    item {
                        ZacCircleIconButton(
                            icon = Icons.Rounded.StarOutline,
                            contentDescription = "Saved Layouts",
                            onClick = { onNavigate(ZacOsRoute.SavedLayouts) },
                            size = 38.dp,
                            iconSize = 18.dp
                        )
                    }
                    item {
                        ZacCircleIconButton(
                            icon = Icons.Rounded.VerticalSplit,
                            contentDescription = "Split View",
                            onClick = { onNavigate(ZacOsRoute.SplitLayout("Split2")) },
                            size = 38.dp,
                            iconSize = 18.dp,
                            containerColor = ZacWhitePill,
                            borderColor = ZacWhitePill,
                            tint = ZacDarkOnAccent
                        )
                    }
                    items(workspaces, key = { it.id }) { ws ->
                        val selected = ws.id == activeWorkspace.id
                        ZacCapsuleChip(
                            label = ws.name,
                            selected = selected,
                            onClick = { onSwitchWorkspace(ws.id) },
                            modifier = Modifier.testTag("home_ws_pill_${ws.id}")
                        )
                    }
                }

                // Segmented Capsule Mode Switcher (Panes | Clusters | Linux | Security)
                ZacSegmentedCapsuleBar(
                    tabs = listOf("Panes", "Clusters", "Linux & VM", "Security"),
                    selectedIndex = selectedHubTab,
                    onSelect = { selectedHubTab = it }
                )

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isWideTablet = maxWidth >= 760.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedHubTab == 0 || selectedHubTab == 1) {
                            // Hero Isolated Sandbox Banner (Panel 01 & Image 3 Overview Bar style)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(ZacLimeDeep, Color(0xFF172611), ZacSurface)
                                        )
                                    )
                                    .border(1.dp, ZacLimeBorder, RoundedCornerShape(20.dp))
                                    .clickable { onNavigate(ZacOsRoute.SecurityDashboard) }
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(ZacLime)
                                                .border(1.dp, ZacLime, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ZacDarkOnAccent, modifier = Modifier.size(22.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (activeWorkspace.isProtected) "Isolated Sandbox • 100% Safe" else "${activeWorkspace.name} • Active Session",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ZacLime,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Windows: ${workspaceWindows.size}/${settings.maxActiveWindows} • Linux: $linuxStatus • VMs: $vmRunningCount",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ZacTextSecondary
                                            )
                                        }
                                        ZacStatusBadge(if (settings.focusModeActive) "FOCUS" else "SAFE", ZacLime)
                                    }
                                    val ramFrac = if (telemetry.totalRamMb > 0) telemetry.usedRamMb.toFloat() / telemetry.totalRamMb else 0f
                                    ZacLimeBarMetric(
                                        label = "RAM Active",
                                        valueLabel = "${(ramFrac * 100).toInt()}% (${telemetry.usedRamMb}MB)",
                                        fraction = ramFrac
                                    )
                                }
                            }
                        }

                        if (selectedHubTab == 0 || selectedHubTab == 1) {
                            // Sandboxed App Clusters Header (Panel 01)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Sandboxed App Clusters",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ZacTextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${clusterApps.size} pinned modules in ${activeWorkspace.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZacTextSecondary
                                    )
                                }
                                Surface(
                                    color = ZacLime,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .clickable { onNavigate(ZacOsRoute.AppDrawer) }
                                        .testTag("home_see_all_apps")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = ZacDarkOnAccent, modifier = Modifier.size(15.dp))
                                        Text("See All", style = MaterialTheme.typography.labelLarge, color = ZacDarkOnAccent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            val leftCluster = clusterApps.take(4)
                            val rightCluster = clusterApps.drop(4).take(4).ifEmpty {
                                ZacOsAppRegistry.allApps.filter { it !in leftCluster }.take(4)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClusterBoxCard(
                                    title = "Core Cluster",
                                    apps = leftCluster,
                                    iconStyle = settings.iconStyle,
                                    onTapApp = { item ->
                                        if (item.route != null) onNavigate(item.route)
                                        else if (item.miniAppId != null) onOpenMiniApp(item.miniAppId, item.title)
                                    },
                                    onLongPressApp = { quickPeekItem = it },
                                    modifier = Modifier.weight(1f)
                                )
                                ClusterBoxCard(
                                    title = "Sandbox & Linux",
                                    apps = rightCluster,
                                    iconStyle = settings.iconStyle,
                                    onTapApp = { item ->
                                        if (item.route != null) onNavigate(item.route)
                                        else if (item.miniAppId != null) onOpenMiniApp(item.miniAppId, item.title)
                                    },
                                    onLongPressApp = { quickPeekItem = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (selectedHubTab == 0) {
                            // Recent Tabs Header + Acid Lime "All Tabs" Pill (exact match to Image 1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Recent Tabs",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ZacTextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${workspaceWindows.size} in-app windows ready",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZacTextSecondary
                                    )
                                }
                                Surface(
                                    color = ZacLime,
                                    shape = CircleShape,
                                    modifier = Modifier.clickable { onNavigate(ZacOsRoute.WindowManager) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ZacDarkOnAccent, modifier = Modifier.size(16.dp))
                                        Text("All Tabs", style = MaterialTheme.typography.labelLarge, color = ZacDarkOnAccent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (workspaceWindows.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(workspaceWindows, key = { it.id }) { win ->
                                        val appMeta = ZacOsAppRegistry.findById(win.appId)
                                        val initials = win.title.take(2).uppercase()
                                        ZacPanelCard(
                                            cornerRadius = 18.dp,
                                            borderColor = if (!win.isHibernated && !win.isMinimized) ZacLime.copy(alpha = 0.55f) else ZacBorder,
                                            onClick = { onNavigate(ZacOsRoute.FloatingWindows) },
                                            modifier = Modifier.width(205.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(if (!win.isHibernated) ZacLime else ZacSurfaceElevated),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (appMeta != null) {
                                                        Icon(
                                                            appMeta.icon,
                                                            contentDescription = null,
                                                            tint = if (!win.isHibernated) ZacDarkOnAccent else ZacTextSecondary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    } else {
                                                        Text(initials, style = MaterialTheme.typography.labelMedium, color = ZacDarkOnAccent, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(win.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        if (win.isHibernated) "Hibernated" else if (win.isMinimized) "Minimized" else "Active Tab",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (!win.isHibernated && !win.isMinimized) ZacLime else ZacTextSecondary
                                                    )
                                                }
                                                ZacCircleIconButton(
                                                    icon = Icons.Rounded.Close,
                                                    contentDescription = "Manage Window",
                                                    onClick = { onNavigate(ZacOsRoute.WindowManager) },
                                                    size = 28.dp,
                                                    iconSize = 14.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                ZacCommandSearchPill(
                                    placeholder = "Search apps, files, or launch a floating tab...",
                                    onClick = { onNavigate(ZacOsRoute.CommandBar) }
                                )
                            }

                            // Platform Panes Section (exact match to Image 1's Codeforces / Codolio cards!)
                            Text(
                                text = "Platform Panes",
                                style = MaterialTheme.typography.titleMedium,
                                color = ZacTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Isolated operating environments & live engines",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZacTextSecondary
                            )

                            PlatformPaneCard(
                                initials = "EX",
                                title = "ZacOS Explorer",
                                subtitle = "Files • Dual-Pane SAF",
                                statusSummary = "Storage: ${String.format("%.1f GB", telemetry.freeStorageGb)} free • Bookmarks & ZIP tools",
                                tags = listOf("Files", if (isWideTablet) "Tablet" else "Dual"),
                                active = true,
                                onOpenPrimary = { onNavigate(ZacOsRoute.Explorer()) },
                                onOpenSecondary = { onNavigate(ZacOsRoute.Explorer(dualPane = true)) },
                                onSplit = { onNavigate(ZacOsRoute.SplitLayout("Split2")) },
                                onEdit = { onNavigate(ZacOsRoute.SearchResults("")) }
                            )

                            PlatformPaneCard(
                                initials = "DE",
                                title = "Debian ARM64 & VM",
                                subtitle = "Virtualization • Isolated",
                                statusSummary = "Linux: $linuxStatus • Active VMs: $vmRunningCount",
                                tags = listOf("PRoot", "QEMU"),
                                active = vmRunningCount > 0 || linuxStatus != "Not Installed",
                                onOpenPrimary = { onNavigate(ZacOsRoute.LinuxTerminal) },
                                onOpenSecondary = { onNavigate(ZacOsRoute.LinuxDesktop) },
                                onSplit = { onNavigate(ZacOsRoute.VmDashboard) },
                                onEdit = { onNavigate(ZacOsRoute.LinuxInstall) }
                            )
                        }

                        if (selectedHubTab == 2) {
                            // Linux & VM Dedicated Cards
                            PlatformPaneCard(
                                initials = "SH",
                                title = "Debian Linux Shell",
                                subtitle = "Userspace • PRoot ARM64",
                                statusSummary = "Status: $linuxStatus • Run bash & dev packages",
                                tags = listOf("Terminal", "XFCE"),
                                active = linuxStatus != "Not Installed",
                                onOpenPrimary = { onNavigate(ZacOsRoute.LinuxTerminal) },
                                onOpenSecondary = { onNavigate(ZacOsRoute.LinuxDesktop) },
                                onSplit = { onNavigate(ZacOsRoute.LinuxInstall) },
                                onEdit = { onNavigate(ZacOsRoute.LinuxInstall) }
                            )
                            PlatformPaneCard(
                                initials = "VM",
                                title = "ZacOS QEMU Virtualizer",
                                subtitle = "Hardware VM • ISO Boot",
                                statusSummary = "$vmRunningCount running session(s) • Manage ISO images",
                                tags = listOf("QEMU", "ISO"),
                                active = vmRunningCount > 0,
                                onOpenPrimary = { onNavigate(ZacOsRoute.VmDashboard) },
                                onOpenSecondary = { onNavigate(ZacOsRoute.IsoLibrary) },
                                onSplit = { onNavigate(ZacOsRoute.VmCreation) },
                                onEdit = { onNavigate(ZacOsRoute.ResourceMonitor) }
                            )
                            PlatformPaneCard(
                                initials = "CS",
                                title = "Capture Studio",
                                subtitle = "Screen & Audio • Floating Bubble",
                                statusSummary = if (isRecordingActive) "Recording active" else "Ready for screenshot, trim & annotation",
                                tags = listOf("1080p", "Edit"),
                                active = isRecordingActive,
                                onOpenPrimary = { onNavigate(ZacOsRoute.CaptureStudio) },
                                onOpenSecondary = onThreeFingerHoldCapture,
                                onSplit = { onNavigate(ZacOsRoute.CaptureSettings) },
                                onEdit = { onNavigate(ZacOsRoute.CaptureSettings) }
                            )
                        }

                        if (selectedHubTab == 3) {
                            // Security & Vault Dedicated Cards
                            PlatformPaneCard(
                                initials = "VK",
                                title = "AES-256-GCM Vault",
                                subtitle = "Keystore • Zero-Knowledge",
                                statusSummary = "Encrypt documents, keys, and screenshots inside ZacOS/Vault",
                                tags = listOf("Keystore", "AES"),
                                active = true,
                                onOpenPrimary = { onNavigate(ZacOsRoute.Vault) },
                                onOpenSecondary = { onNavigate(ZacOsRoute.SecurityDashboard) },
                                onSplit = { onNavigate(ZacOsRoute.ByokSecrets) },
                                onEdit = { onNavigate(ZacOsRoute.PermissionDashboard) }
                            )
                            PlatformPaneCard(
                                initials = "FW",
                                title = "VpnService Firewall",
                                subtitle = "Network Isolation • Per-App",
                                statusSummary = if (isFirewallActive) "Active local VPN packet filter" else "Standby — tap to inspect connection rules",
                                tags = listOf("VPN", "Rules"),
                                active = isFirewallActive,
                                onOpenPrimary = { onNavigate(ZacOsRoute.Firewall) },
                                onOpenSecondary = { onNavigate(ZacOsRoute.SecurityDashboard) },
                                onSplit = { onNavigate(ZacOsRoute.BackupRestore) },
                                onEdit = { onNavigate(ZacOsRoute.Settings) }
                            )
                        }

                        // Quick Toggle Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickToggleTile(
                                label = "Desktop",
                                icon = Icons.Rounded.SpaceDashboard,
                                visual = ZacAppIconVisual(Color(0xFF2D3442), Color(0xFF171B22), ZacLime),
                                onClick = { onNavigate(ZacOsRoute.FloatingWindows) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickToggleTile(
                                label = "Capture",
                                icon = Icons.Rounded.CameraAlt,
                                visual = ZacAppIconVisual(Color(0xFFFF5E62), Color(0xFFC72137)),
                                onClick = onThreeFingerHoldCapture,
                                modifier = Modifier.weight(1f)
                            )
                            QuickToggleTile(
                                label = "Mini-Apps",
                                icon = Icons.Rounded.Build,
                                visual = ZacAppIconVisual(Color(0xFFFF8C47), Color(0xFFD64B00)),
                                onClick = { onNavigate(ZacOsRoute.QuickTools) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Gesture Edge Hints
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { showLeftSidebar = true }) { Text("◂ Workspaces", color = ZacTextSecondary) }
                            TextButton(onClick = { onNavigate(ZacOsRoute.ResourceMonitor) }) { Text("Telemetry", color = ZacLime) }
                            TextButton(onClick = { showRightWindowSwitcher = true }) { Text("Windows ▸", color = ZacTextSecondary) }
                        }
                    }
                }

                // Floating Centered Bottom Capsule Dock (exact match to Image 1 & Image 3!)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = ZacSurface.copy(alpha = 0.98f),
                        shape = CircleShape,
                        modifier = Modifier
                            .border(1.dp, ZacBorder, CircleShape)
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. White Active Circle -> App Drawer
                            ZacCircleIconButton(
                                icon = Icons.Rounded.GridView,
                                contentDescription = "App Drawer",
                                onClick = { onNavigate(ZacOsRoute.AppDrawer) },
                                size = 44.dp,
                                iconSize = 20.dp,
                                containerColor = ZacWhitePill,
                                borderColor = ZacWhitePill,
                                tint = ZacDarkOnAccent,
                                modifier = Modifier.testTag("dock_app_drawer")
                            )
                            // 2. Code / Terminal
                            val firstDock = dockApps.getOrNull(1)
                            ZacCircleIconButton(
                                icon = Icons.Rounded.Code,
                                contentDescription = firstDock?.title ?: "Linux Shell",
                                onClick = {
                                    if (firstDock?.route != null) onNavigate(firstDock.route)
                                    else onNavigate(ZacOsRoute.LinuxTerminal)
                                },
                                size = 44.dp,
                                iconSize = 20.dp,
                                modifier = Modifier.testTag("dock_${firstDock?.id ?: "linux_terminal"}")
                            )
                            // 3. Desktop / Floating Tabs (with green live indicator dot if windows exist)
                            ZacCircleIconButton(
                                icon = Icons.Rounded.SpaceDashboard,
                                contentDescription = "Floating Desktop",
                                onClick = { onNavigate(ZacOsRoute.FloatingWindows) },
                                size = 44.dp,
                                iconSize = 20.dp,
                                showDot = workspaceWindows.isNotEmpty(),
                                modifier = Modifier.testTag("dock_floating_desktop")
                            )
                            // 4. Notes / Quick Tools
                            ZacCircleIconButton(
                                icon = Icons.Rounded.MenuBook,
                                contentDescription = "Mini-Apps & Notes",
                                onClick = { onOpenMiniApp("notes", "Scratchpad Notes") },
                                size = 44.dp,
                                iconSize = 20.dp,
                                modifier = Modifier.testTag("dock_notes")
                            )
                            // Hairline separator
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(ZacBorder)
                            )
                            // 5. Acid Lime Signature Folder/Explorer Circle
                            ZacCircleIconButton(
                                icon = Icons.Rounded.FolderOpen,
                                contentDescription = "ZacOS Explorer",
                                onClick = { onNavigate(ZacOsRoute.Explorer()) },
                                size = 44.dp,
                                iconSize = 20.dp,
                                containerColor = ZacLime,
                                borderColor = ZacLime,
                                tint = ZacDarkOnAccent,
                                modifier = Modifier.testTag("dock_explorer")
                            )
                        }
                    }
                }
            }

            // Floating Workspace Sidebar
            AnimatedVisibility(visible = showLeftSidebar, modifier = Modifier.align(Alignment.CenterStart)) {
                Surface(
                    color = ZacBgSecondary,
                    shape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
                    modifier = Modifier
                        .width(256.dp)
                        .fillMaxHeight()
                        .border(1.dp, ZacLime.copy(alpha = 0.5f), RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Image(painterResource(R.drawable.zacos_logo_icon), contentDescription = null, modifier = Modifier.size(22.dp))
                                Text("Workspaces", style = MaterialTheme.typography.titleMedium, color = ZacLime)
                            }
                            TextButton(onClick = { showLeftSidebar = false }) { Text("Close") }
                        }
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(workspaces, key = { it.id }) { ws ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (ws.id == activeWorkspace.id) ZacLimeDeep else ZacSurface)
                                        .border(
                                            1.dp,
                                            if (ws.id == activeWorkspace.id) ZacLimeBorder else ZacBorder,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            onSwitchWorkspace(ws.id)
                                            showLeftSidebar = false
                                        }
                                        .padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        ws.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (ws.id == activeWorkspace.id) ZacLime else ZacTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (ws.isProtected) Icon(Icons.Rounded.Lock, contentDescription = null, tint = ZacAmber, modifier = Modifier.size(14.dp))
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
                    shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
                    modifier = Modifier
                        .width(256.dp)
                        .fillMaxHeight()
                        .border(1.dp, ZacViolet.copy(alpha = 0.5f), RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Active Windows", style = MaterialTheme.typography.titleMedium, color = ZacLime)
                            TextButton(onClick = { showRightWindowSwitcher = false }) { Text("Close") }
                        }
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(workspaceWindows, key = { it.id }) { w ->
                                val meta = ZacOsAppRegistry.findById(w.appId)
                                ZacPanelCard(onClick = {
                                    showRightWindowSwitcher = false
                                    onNavigate(ZacOsRoute.FloatingWindows)
                                }) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (meta != null) {
                                            ZacMiniAppGlyph(meta.icon, meta.visual, tileSize = 26.dp, glyphSize = 14.dp)
                                        }
                                        Column {
                                            Text(w.title, style = MaterialTheme.typography.bodyMedium)
                                            Text(if (w.isHibernated) "Hibernated" else "Running", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                                        }
                                    }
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
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZacMiniAppGlyph(item.icon, item.visual, tileSize = 36.dp, glyphSize = 18.dp)
                    Text(item.title)
                }
            },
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
private fun PlatformPaneCard(
    initials: String,
    title: String,
    subtitle: String,
    statusSummary: String,
    tags: List<String>,
    active: Boolean,
    onOpenPrimary: () -> Unit,
    onOpenSecondary: () -> Unit,
    onSplit: () -> Unit,
    onEdit: () -> Unit
) {
    ZacPanelCard(cornerRadius = 22.dp, onClick = onOpenPrimary) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ZacSurfaceElevated)
                    .border(1.dp, ZacBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(initials, style = MaterialTheme.typography.labelLarge, color = ZacTextPrimary, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = ZacTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ZacCircleIconButton(Icons.Rounded.OpenInNew, "Open", onOpenPrimary, size = 34.dp, iconSize = 16.dp)
                ZacCircleIconButton(Icons.Rounded.Public, "Alternate View", onOpenSecondary, size = 34.dp, iconSize = 16.dp)
                ZacCircleIconButton(Icons.Rounded.OpenInFull, "Split / Expand", onSplit, size = 34.dp, iconSize = 16.dp)
                ZacCircleIconButton(Icons.Rounded.Edit, "Configure", onEdit, size = 34.dp, iconSize = 16.dp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(statusSummary, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (active) ZacLime else ZacTextSecondary)
                )
                Text(
                    if (active) "Active" else "Standby",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) ZacTextPrimary else ZacTextSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tags.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ZacSurfaceElevated)
                            .border(1.dp, ZacBorder, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(tag, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClusterBoxCard(
    title: String,
    apps: List<InternalAppItem>,
    iconStyle: String,
    onTapApp: (InternalAppItem) -> Unit,
    onLongPressApp: (InternalAppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ZacSurface.copy(alpha = 0.96f))
            .border(1.dp, ZacBorder, RoundedCornerShape(20.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = ZacTextSecondary,
            maxLines = 1
        )
        val rows = apps.take(4).chunked(2)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { item ->
                    ZacAppIconTile(
                        label = item.title,
                        icon = item.icon,
                        visual = item.visual,
                        iconStyle = iconStyle,
                        tileSize = 46.dp,
                        onClick = null,
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(item.id) {
                                detectTapGestures(
                                    onLongPress = { onLongPressApp(item) },
                                    onTap = { onTapApp(item) }
                                )
                            }
                            .testTag("cluster_app_${item.id}")
                    )
                }
                repeat(2 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun QuickToggleTile(
    label: String,
    icon: ImageVector,
    visual: ZacAppIconVisual,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(ZacSurface)
            .border(1.dp, ZacBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        ZacMiniAppGlyph(icon = icon, visual = visual, tileSize = 26.dp, glyphSize = 14.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = ZacTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
        ZacScreenHeader("Application Drawer", subtitle = "ZacOS Environment / App Drawer", onBack = onBack) {
            ZacCapsuleChip(
                label = "Default Home",
                selected = true,
                onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } }
            )
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search Applications") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ZacTextSecondary) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("app_drawer_search")
        )

        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ZacOS Apps", "Device Apps (${installedApps.size})").forEach { tab ->
                val key = if (tab.startsWith("ZacOS")) "ZacOS Apps" else "Device"
                ZacCapsuleChip(
                    label = tab,
                    selected = (selectedTab == "ZacOS Apps" && key == "ZacOS Apps") || (selectedTab == "Device" && key == "Device"),
                    onClick = { selectedTab = key }
                )
            }
        }

        if (selectedTab == "ZacOS Apps") {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 88.dp),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredInternal, key = { it.id }) { app ->
                    ZacAppIconTile(
                        label = app.title,
                        icon = app.icon,
                        visual = app.visual,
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
                            ZacMiniAppGlyph(
                                icon = Icons.Rounded.Apps,
                                visual = ZacAppIconVisual(Color(0xFF3E4756), Color(0xFF232830), ZacLime),
                                tileSize = 40.dp,
                                glyphSize = 20.dp
                            )
                            Spacer(Modifier.width(10.dp))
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
        ZacScreenHeader("Built-in Floating Mini-Apps", subtitle = "Tools / Floating Mini-Apps", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(tools) { (id, title, desc) ->
                val meta = ZacOsAppRegistry.findById(id)
                ZacPanelCard(onClick = { onOpenMiniApp(id, title) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ZacMiniAppGlyph(
                            icon = meta?.icon ?: Icons.Rounded.Build,
                            visual = meta?.visual ?: ZacAppIconVisual(Color(0xFF2E3440), Color(0xFF1A1E24), ZacLime),
                            tileSize = 40.dp,
                            glyphSize = 20.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = ZacTextPrimary)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        ZacStatusBadge("LAUNCH", ZacLime)
                    }
                }
            }
        }
    }
}
