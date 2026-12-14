package com.example.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.common.ZacCircleIconButton
import com.example.common.ZacMiniAppGlyph
import com.example.common.ZacOsRoute
import com.example.common.ZacPanelCard
import com.example.database.WindowSessionEntity
import com.example.database.WorkspaceEntity
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacLime
import com.example.ui.theme.ZacLimeBorder
import com.example.ui.theme.ZacLimeDeep
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet

@Composable
internal fun PlatformPaneCard(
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
                ZacCircleIconButton(Icons.AutoMirrored.Rounded.OpenInNew, "Open", onOpenPrimary, size = 34.dp, iconSize = 16.dp)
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
internal fun ClusterBoxCard(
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
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary, maxLines = 1)
        apps.take(4).chunked(2).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
internal fun DeviceAppsClusterBoxCard(
    title: String,
    apps: List<InstalledAndroidApp>,
    pinnedPackages: Set<String>,
    iconStyle: String,
    onTapApp: (InstalledAndroidApp) -> Unit,
    onLongPressApp: (InstalledAndroidApp) -> Unit,
    onSeeAll: () -> Unit,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = ZacLime, maxLines = 1)
            Text(
                text = "Edit",
                style = MaterialTheme.typography.labelSmall,
                color = ZacTextSecondary,
                modifier = Modifier.clickable(onClick = onSeeAll)
            )
        }
        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clickable(onClick = onSeeAll),
                contentAlignment = Alignment.Center
            ) {
                Text("Loading apps...", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
            }
        } else {
            apps.take(4).chunked(2).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowItems.forEach { app ->
                        ZacAndroidAppIconTile(
                            label = app.label,
                            bitmap = app.icon,
                            iconStyle = iconStyle,
                            tileSize = 46.dp,
                            isPinned = app.packageName in pinnedPackages,
                            onClick = null,
                            modifier = Modifier
                                .weight(1f)
                                .pointerInput(app.stableKey) {
                                    detectTapGestures(
                                        onLongPress = { onLongPressApp(app) },
                                        onTap = { onTapApp(app) }
                                    )
                                }
                                .testTag("home_device_app_${app.packageName}")
                        )
                    }
                    repeat(2 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun QuickToggleTile(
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
internal fun LauncherWorkspaceSidebar(
    workspaces: List<WorkspaceEntity>,
    activeWorkspaceId: String,
    onSwitchWorkspace: (String) -> Unit,
    onManageAll: () -> Unit,
    onClose: () -> Unit
) {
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
                TextButton(onClick = onClose) { Text("Close") }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(workspaces, key = { it.id }) { ws ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (ws.id == activeWorkspaceId) ZacLimeDeep else ZacSurface)
                            .border(
                                1.dp,
                                if (ws.id == activeWorkspaceId) ZacLimeBorder else ZacBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSwitchWorkspace(ws.id) }
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            ws.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (ws.id == activeWorkspaceId) ZacLime else ZacTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (ws.isProtected) Icon(Icons.Rounded.Lock, contentDescription = null, tint = ZacAmber, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Button(onClick = onManageAll, modifier = Modifier.fillMaxWidth()) { Text("Manage All") }
        }
    }
}

@Composable
internal fun LauncherWindowSwitcherSidebar(
    workspaceWindows: List<WindowSessionEntity>,
    onOpenFloatingDesktop: () -> Unit,
    onOpenWindowManager: () -> Unit,
    onClose: () -> Unit
) {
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
                TextButton(onClick = onClose) { Text("Close") }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(workspaceWindows, key = { it.id }) { w ->
                    val meta = ZacOsAppRegistry.findById(w.appId)
                    ZacPanelCard(onClick = onOpenFloatingDesktop) {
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
            Button(onClick = onOpenWindowManager, modifier = Modifier.fillMaxWidth()) { Text("Window Manager") }
        }
    }
}

@Composable
internal fun LauncherInternalAppDialog(
    item: InternalAppItem,
    onDismiss: () -> Unit,
    onOpen: (InternalAppItem) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZacMiniAppGlyph(item.icon, item.visual, tileSize = 36.dp, glyphSize = 18.dp)
                Text(item.title)
            }
        },
        text = { Text("Category: ${item.category}\nOpen directly inside ZacOS environment.") },
        confirmButton = { Button(onClick = { onOpen(item) }) { Text("Open") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
internal fun LauncherExternalAppDialog(
    app: InstalledAndroidApp,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ZacSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (app.icon != null) {
                        Image(bitmap = app.icon, contentDescription = app.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Rounded.Apps, contentDescription = app.label, tint = ZacLime)
                    }
                }
                Column {
                    Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        DeviceAppsRepository.launchInSplitScreen(context, app.packageName)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.VerticalSplit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open in Split Screen")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onTogglePin()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isPinned) "Unpin from Home" else "Pin to Home")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        DeviceAppsRepository.openAppInfo(context, app.packageName)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("App Info & Permissions") }
            }
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                DeviceAppsRepository.launchApp(context, app)
            }) { Text("Open App") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
