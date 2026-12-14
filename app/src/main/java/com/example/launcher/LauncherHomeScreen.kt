package com.example.launcher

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.common.ZacAndroidAppIconTile
import com.example.common.ZacAppIconTile
import com.example.common.ZacAppIconVisual
import com.example.common.ZacCapsuleChip
import com.example.common.ZacCircleIconButton
import com.example.common.ZacCommandSearchPill
import com.example.common.ZacLimeBarMetric
import com.example.common.ZacMiniAppGlyph
import com.example.common.ZacOsRoute
import com.example.common.ZacPanelCard
import com.example.common.ZacSegmentedCapsuleBar
import com.example.common.ZacStatusBadge
import com.example.common.ZacTopSystemBar
import com.example.common.ZacWallpaperBackground
import com.example.database.WindowSessionEntity
import com.example.database.WorkspaceEntity
import com.example.database.ZacOsSettingsState
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgSecondary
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

@Composable
fun ZacOsHomeScreen(
    settings: ZacOsSettingsState,
    workspaces: List<WorkspaceEntity>,
    activeWorkspace: WorkspaceEntity,
    workspaceWindows: List<WindowSessionEntity>,
    installedApps: List<InstalledAndroidApp>,
    pinnedPackages: Set<String>,
    isDefaultHome: Boolean,
    homePressTick: Int,
    isFirewallActive: Boolean,
    isRecordingActive: Boolean,
    linuxStatus: String,
    vmRunningCount: Int,
    onSwitchWorkspace: (String) -> Unit,
    onTogglePinPackage: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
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
    var quickPeekExternalApp by remember { mutableStateOf<InstalledAndroidApp?>(null) }
    var selectedHubTab by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()

    // Pressing physical/gesture Android HOME returns Home cleanly to its clean desktop state
    LaunchedEffect(homePressTick) {
        if (homePressTick > 0) {
            showLeftSidebar = false
            showRightWindowSwitcher = false
            quickPeekItem = null
            quickPeekExternalApp = null
            selectedHubTab = 0
            scrollState.animateScrollTo(0)
        }
    }

    // As a System Home Launcher, Back button closes overlays/resets hub tab & NEVER exits the launcher!
    BackHandler(enabled = true) {
        when {
            quickPeekItem != null -> quickPeekItem = null
            quickPeekExternalApp != null -> quickPeekExternalApp = null
            showLeftSidebar || showRightWindowSwitcher -> {
                showLeftSidebar = false
                showRightWindowSwitcher = false
            }
            selectedHubTab != 0 -> selectedHubTab = 0
            scrollState.value > 0 -> { /* user can keep scrolling top via Home tap */ }
        }
    }

    val assignedIds = activeWorkspace.assignedAppsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val clusterApps = ZacOsAppRegistry.allApps.filter { it.id in assignedIds }.ifEmpty { ZacOsAppRegistry.allApps.take(4) }
    val dockApps = settings.dockAppsCsv.split(",").mapNotNull { id -> ZacOsAppRegistry.findById(id.trim()) }

    val homeDeviceApps = remember(installedApps, pinnedPackages) {
        val pinned = installedApps.filter { it.packageName in pinnedPackages }
        if (pinned.isNotEmpty()) pinned.take(4)
        else installedApps.filter { !it.isSystemApp }.ifEmpty { installedApps }.take(4)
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

                // Hero Headline + "+ Pane" / Home Status Pill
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = if (isDefaultHome) ZacLimeDeep else ZacWhitePill,
                            shape = CircleShape,
                            modifier = Modifier
                                .border(1.dp, if (isDefaultHome) ZacLimeBorder else ZacWhitePill, CircleShape)
                                .clickable { onRequestDefaultHome() }
                                .testTag("home_default_launcher_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Home,
                                    contentDescription = "System Home",
                                    tint = if (isDefaultHome) ZacLime else ZacDarkOnAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isDefaultHome) "Home Active" else "Set Home",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isDefaultHome) ZacLime else ZacDarkOnAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            color = ZacSurfaceElevated,
                            shape = CircleShape,
                            modifier = Modifier
                                .border(1.dp, ZacBorder, CircleShape)
                                .clickable { onNavigate(ZacOsRoute.FloatingWindows) }
                                .testTag("home_add_pane_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = ZacTextPrimary, modifier = Modifier.size(15.dp))
                                Text("Pane", style = MaterialTheme.typography.labelMedium, color = ZacTextPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Quick Action Circles + Workspace Pills
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        ZacCircleIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search Apps & Commands",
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
                        ZacCapsuleChip(
                            label = ws.name,
                            selected = ws.id == activeWorkspace.id,
                            onClick = { onSwitchWorkspace(ws.id) },
                            modifier = Modifier.testTag("home_ws_pill_${ws.id}")
                        )
                    }
                }

                // Segmented Capsule Mode Switcher
                ZacSegmentedCapsuleBar(
                    tabs = listOf("Home", "All Apps", "Linux & VM", "Security"),
                    selectedIndex = selectedHubTab,
                    onSelect = { idx ->
                        if (idx == 1) onNavigate(ZacOsRoute.AppDrawer)
                        else selectedHubTab = idx
                    }
                )

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isWideTablet = maxWidth >= 760.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedHubTab == 0) {
                            // Hero Isolated Sandbox + System Status Banner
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
                                                .background(ZacLime),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ZacDarkOnAccent, modifier = Modifier.size(22.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (activeWorkspace.isProtected) "Isolated Sandbox • 100% Safe" else "${activeWorkspace.name} • Active Desktop",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ZacLime,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${installedApps.size} device apps • Windows ${workspaceWindows.size}/${settings.maxActiveWindows} • Linux $linuxStatus",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ZacTextSecondary
                                            )
                                        }
                                        ZacStatusBadge(if (settings.focusModeActive) "FOCUS" else "HOME", ZacLime)
                                    }
                                    val ramFrac = if (telemetry.totalRamMb > 0) telemetry.usedRamMb.toFloat() / telemetry.totalRamMb else 0f
                                    ZacLimeBarMetric(
                                        label = "RAM Active",
                                        valueLabel = "${(ramFrac * 100).toInt()}% (${telemetry.usedRamMb}MB)",
                                        fraction = ramFrac
                                    )
                                }
                            }

                            // Universal Launcher Search Pill
                            ZacCommandSearchPill(
                                placeholder = "Search ${installedApps.size} installed apps, files, or actions...",
                                onClick = { onNavigate(ZacOsRoute.CommandBar) }
                            )

                            // Dual Clusters: ZacOS Modules + Real Installed Device Apps
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "App Clusters",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ZacTextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Tap to launch • Long-press to pin or split",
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
                                        Text(
                                            text = "All (${installedApps.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ZacDarkOnAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClusterBoxCard(
                                    title = "ZacOS Core",
                                    apps = clusterApps.take(4),
                                    iconStyle = settings.iconStyle,
                                    onTapApp = { item ->
                                        if (item.route != null) onNavigate(item.route)
                                        else if (item.miniAppId != null) onOpenMiniApp(item.miniAppId, item.title)
                                    },
                                    onLongPressApp = { quickPeekItem = it },
                                    modifier = Modifier.weight(1f)
                                )
                                DeviceAppsClusterBoxCard(
                                    title = if (pinnedPackages.isNotEmpty()) "Pinned Device Apps" else "Device Apps",
                                    apps = homeDeviceApps,
                                    pinnedPackages = pinnedPackages,
                                    iconStyle = settings.iconStyle,
                                    onTapApp = { app -> DeviceAppsRepository.launchApp(context, app) },
                                    onLongPressApp = { quickPeekExternalApp = it },
                                    onSeeAll = { onNavigate(ZacOsRoute.AppDrawer) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Quick App Strip if device has many apps
                            if (installedApps.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(installedApps.take(16), key = { "strip_${it.stableKey}" }) { app ->
                                        ZacAndroidAppIconTile(
                                            label = app.label,
                                            bitmap = app.icon,
                                            iconStyle = settings.iconStyle,
                                            tileSize = 46.dp,
                                            isPinned = app.packageName in pinnedPackages,
                                            onClick = null,
                                            modifier = Modifier
                                                .width(66.dp)
                                                .pointerInput(app.stableKey) {
                                                    detectTapGestures(
                                                        onTap = { DeviceAppsRepository.launchApp(context, app) },
                                                        onLongPress = { quickPeekExternalApp = app }
                                                    )
                                                }
                                        )
                                    }
                                }
                            }

                            // Recent Tabs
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
                            }

                            // Platform Panes
                            Text(
                                text = "Platform Panes",
                                style = MaterialTheme.typography.titleMedium,
                                color = ZacTextPrimary,
                                fontWeight = FontWeight.SemiBold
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

                // Floating Centered Bottom Capsule Dock (Swipe up anywhere here for All Apps Drawer)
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
                                    if (drag.y < -30f) {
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
                            ZacCircleIconButton(
                                icon = Icons.Rounded.GridView,
                                contentDescription = "All Apps Drawer",
                                onClick = { onNavigate(ZacOsRoute.AppDrawer) },
                                size = 44.dp,
                                iconSize = 20.dp,
                                containerColor = ZacWhitePill,
                                borderColor = ZacWhitePill,
                                tint = ZacDarkOnAccent,
                                modifier = Modifier.testTag("dock_app_drawer")
                            )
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
                            ZacCircleIconButton(
                                icon = Icons.Rounded.SpaceDashboard,
                                contentDescription = "Floating Desktop",
                                onClick = { onNavigate(ZacOsRoute.FloatingWindows) },
                                size = 44.dp,
                                iconSize = 20.dp,
                                showDot = workspaceWindows.isNotEmpty(),
                                modifier = Modifier.testTag("dock_floating_desktop")
                            )
                            ZacCircleIconButton(
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "Mini-Apps & Notes",
                                onClick = { onOpenMiniApp("notes", "Scratchpad Notes") },
                                size = 44.dp,
                                iconSize = 20.dp,
                                modifier = Modifier.testTag("dock_notes")
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(ZacBorder)
                            )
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
                LauncherWorkspaceSidebar(
                    workspaces = workspaces,
                    activeWorkspaceId = activeWorkspace.id,
                    onSwitchWorkspace = {
                        onSwitchWorkspace(it)
                        showLeftSidebar = false
                    },
                    onManageAll = {
                        showLeftSidebar = false
                        onNavigate(ZacOsRoute.WorkspaceManager)
                    },
                    onClose = { showLeftSidebar = false }
                )
            }

            // Floating Window Switcher Sidebar
            AnimatedVisibility(visible = showRightWindowSwitcher, modifier = Modifier.align(Alignment.CenterEnd)) {
                LauncherWindowSwitcherSidebar(
                    workspaceWindows = workspaceWindows,
                    onOpenFloatingDesktop = {
                        showRightWindowSwitcher = false
                        onNavigate(ZacOsRoute.FloatingWindows)
                    },
                    onOpenWindowManager = {
                        showRightWindowSwitcher = false
                        onNavigate(ZacOsRoute.WindowManager)
                    },
                    onClose = { showRightWindowSwitcher = false }
                )
            }
        }
    }

    quickPeekItem?.let { item ->
        LauncherInternalAppDialog(
            item = item,
            onDismiss = { quickPeekItem = null },
            onOpen = {
                quickPeekItem = null
                if (it.route != null) onNavigate(it.route)
                else if (it.miniAppId != null) onOpenMiniApp(it.miniAppId, it.title)
            }
        )
    }

    quickPeekExternalApp?.let { app ->
        LauncherExternalAppDialog(
            app = app,
            isPinned = app.packageName in pinnedPackages,
            onDismiss = { quickPeekExternalApp = null },
            onTogglePin = { onTogglePinPackage(app.packageName) }
        )
    }
}
