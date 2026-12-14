package com.example.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.common.ZacAndroidAppIconTile
import com.example.common.ZacAppIconTile
import com.example.common.ZacCapsuleChip
import com.example.common.ZacCircleIconButton
import com.example.common.ZacOsRoute
import com.example.common.ZacScreenHeader
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacDarkOnAccent
import com.example.ui.theme.ZacLime
import com.example.ui.theme.ZacLimeDeep
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacWhitePill
import kotlinx.coroutines.launch

@Composable
fun AppDrawerScreen(
    installedApps: List<InstalledAndroidApp>,
    isLoadingApps: Boolean,
    pinnedPackages: Set<String>,
    isDefaultHome: Boolean,
    iconStyle: String,
    onTogglePinPackage: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRefreshApps: () -> Unit,
    onNavigate: (ZacOsRoute) -> Unit,
    onOpenMiniApp: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    var search by remember { mutableStateOf("") }
    var selectedScope by remember { mutableStateOf("All") }
    var selectedCategory by remember { mutableStateOf("All") }
    var actionTargetApp by remember { mutableStateOf<InstalledAndroidApp?>(null) }

    val categories = remember(installedApps) {
        listOf("All") + installedApps.map { it.categoryLabel }.distinct().sorted()
    }

    val filteredExternal = remember(installedApps, search, selectedScope, selectedCategory, pinnedPackages) {
        installedApps.filter { app ->
            val matchesScope = when (selectedScope) {
                "Pinned" -> app.packageName in pinnedPackages
                "ZacOS" -> false
                else -> true
            }
            val matchesCategory = selectedCategory == "All" || app.categoryLabel == selectedCategory
            val matchesQuery = search.isBlank() ||
                app.label.contains(search, ignoreCase = true) ||
                app.packageName.contains(search, ignoreCase = true)
            matchesScope && matchesCategory && matchesQuery
        }
    }

    val filteredInternal = remember(search, selectedScope) {
        if (selectedScope == "Device" || selectedScope == "Pinned") emptyList()
        else ZacOsAppRegistry.allApps.filter {
            search.isBlank() ||
                it.title.contains(search, ignoreCase = true) ||
                it.category.contains(search, ignoreCase = true)
        }
    }

    val availableLetters = remember(filteredExternal) {
        filteredExternal.mapNotNull { it.label.firstOrNull()?.uppercaseChar() }.distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "All Apps",
            subtitle = "${installedApps.size} device apps • ${ZacOsAppRegistry.allApps.size} ZacOS modules",
            onBack = onBack
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ZacCircleIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Refresh Apps",
                    onClick = onRefreshApps,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                ZacCapsuleChip(
                    label = if (isDefaultHome) "Home ✓" else "Set Home",
                    leadingIcon = Icons.Rounded.Home,
                    selected = !isDefaultHome,
                    selectedBg = ZacWhitePill,
                    selectedText = ZacDarkOnAccent,
                    onClick = onRequestDefaultHome
                )
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search all installed apps & ZacOS tools...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ZacLime) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("app_drawer_search")
        )

        // Primary Scope Switcher
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val scopes = listOf(
                "All" to "All Apps",
                "Device" to "Device (${installedApps.size})",
                "Pinned" to "Pinned (${pinnedPackages.size})",
                "ZacOS" to "ZacOS (${ZacOsAppRegistry.allApps.size})"
            )
            items(scopes, key = { it.first }) { (key, label) ->
                ZacCapsuleChip(
                    label = label,
                    selected = selectedScope == key,
                    selectedBg = if (selectedScope == key) ZacLime else ZacWhitePill,
                    selectedText = ZacDarkOnAccent,
                    onClick = { selectedScope = key }
                )
            }
        }

        // Category + A-Z Jump Strip when viewing Device Apps
        if (selectedScope != "ZacOS" && installedApps.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(categories, key = { "cat_$it" }) { cat ->
                    ZacCapsuleChip(
                        label = cat,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
            if (availableLetters.size > 4 && selectedScope != "Pinned") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(availableLetters, key = { "ltr_$it" }) { letter ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(ZacSurfaceElevated)
                                .border(1.dp, ZacBorder, CircleShape)
                                .pointerInput(letter) {
                                    detectTapGestures(onTap = {
                                        val externalOffset = if (selectedScope == "All" && filteredInternal.isNotEmpty()) 2 + filteredInternal.size else 1
                                        val targetIdx = filteredExternal.indexOfFirst {
                                            it.label.firstOrNull()?.uppercaseChar() == letter
                                        }
                                        if (targetIdx >= 0) {
                                            scope.launch { gridState.animateScrollToItem(externalOffset + targetIdx) }
                                        }
                                    })
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ZacLime,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(6.dp))
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 84.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (filteredInternal.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "hdr_internal") {
                    Text(
                        text = "ZacOS Modules (${filteredInternal.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = ZacLime,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
                items(filteredInternal, key = { "int_${it.id}" }) { app ->
                    ZacAppIconTile(
                        label = app.title,
                        icon = app.icon,
                        visual = app.visual,
                        iconStyle = iconStyle,
                        tileSize = 52.dp,
                        onClick = {
                            if (app.route != null) onNavigate(app.route)
                            else if (app.miniAppId != null) onOpenMiniApp(app.miniAppId, app.title)
                        },
                        modifier = Modifier.testTag("drawer_int_${app.id}")
                    )
                }
            }

            if (selectedScope != "ZacOS") {
                item(span = { GridItemSpan(maxLineSpan) }, key = "hdr_external") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedScope == "Pinned") "Pinned Device Apps (${filteredExternal.size})"
                            else "Device Apps (${filteredExternal.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ZacTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Hold icon for actions",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZacTextSecondary
                        )
                    }
                }

                if (isLoadingApps && installedApps.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "loading_apps") {
                        Text(
                            text = "Indexing installed applications...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZacTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else if (filteredExternal.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty_external") {
                        Text(
                            text = if (selectedScope == "Pinned") "Long-press any device app to pin it to Home."
                            else "No installed apps match \"$search\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZacTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(filteredExternal, key = { "ext_${it.stableKey}" }) { app ->
                        ZacAndroidAppIconTile(
                            label = app.label,
                            bitmap = app.icon,
                            iconStyle = iconStyle,
                            tileSize = 52.dp,
                            isPinned = app.packageName in pinnedPackages,
                            onClick = null,
                            modifier = Modifier
                                .pointerInput(app.stableKey) {
                                    detectTapGestures(
                                        onTap = { DeviceAppsRepository.launchApp(context, app) },
                                        onLongPress = { actionTargetApp = app }
                                    )
                                }
                                .testTag("drawer_ext_${app.packageName}")
                        )
                    }
                }
            }
        }
    }

    actionTargetApp?.let { app ->
        val pinned = app.packageName in pinnedPackages
        AlertDialog(
            onDismissRequest = { actionTargetApp = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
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
                            actionTargetApp = null
                            DeviceAppsRepository.launchInSplitScreen(context, app.packageName)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.VerticalSplit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open in Split View")
                    }
                    OutlinedButton(
                        onClick = {
                            actionTargetApp = null
                            onTogglePinPackage(app.packageName)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (pinned) "Unpin from Home Screen" else "Pin to Home Screen")
                    }
                    OutlinedButton(
                        onClick = {
                            actionTargetApp = null
                            DeviceAppsRepository.openAppInfo(context, app.packageName)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("App Info & Permissions")
                    }
                    if (!app.isSystemApp) {
                        OutlinedButton(
                            onClick = {
                                actionTargetApp = null
                                DeviceAppsRepository.requestUninstall(context, app.packageName)
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ZacCrimson),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Uninstall App")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    actionTargetApp = null
                    DeviceAppsRepository.launchApp(context, app)
                }) { Text("Open") }
            },
            dismissButton = { TextButton(onClick = { actionTargetApp = null }) { Text("Close") } }
        )
    }
}
