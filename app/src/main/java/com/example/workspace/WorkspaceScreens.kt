package com.example.workspace

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.UserManager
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.WorkspaceEntity
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBlue
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import java.util.UUID

@Composable
fun WorkspaceManagerScreen(
    workspaces: List<WorkspaceEntity>,
    activeWorkspaceId: String,
    isDecoySession: Boolean,
    onSelectWorkspace: (String) -> Unit,
    onEditWorkspace: (String) -> Unit,
    onCreateWorkspace: (WorkspaceEntity) -> Unit,
    onDuplicateWorkspace: (WorkspaceEntity) -> Unit,
    onDeleteWorkspace: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    val managedProfileStatus = remember {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val um = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val profiles = try { um?.userProfiles?.size ?: 1 } catch (_: Throwable) { 1 }
        val isManagedProfileSupported = dpm != null && profiles > 1
        if (isManagedProfileSupported) "Android Work Profile detected ($profiles profiles)"
        else "Standard user profile (ZacOS app-level workspace isolation active)"
    }

    Scaffold(
        containerColor = ZacBgPrimary,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ZacCyan,
                contentColor = ZacBgPrimary,
                modifier = Modifier.testTag("create_workspace_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Workspace")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .safeDrawingPadding()
        ) {
            ZacScreenHeader(
                title = "Workspace Manager",
                subtitle = if (isDecoySession) "Decoy Isolation Active" else "${workspaces.size} configured workspaces",
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ZacPanelCard(borderColor = ZacBlue.copy(alpha = 0.5f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = ZacCyan, modifier = Modifier.size(18.dp))
                            Text("Isolation Architecture", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "$managedProfileStatus. ZacOS workspaces isolate internal windows, notes, clipboard, firewall profiles, and pinned files at the application layer—distinct from Android Enterprise DevicePolicyManager managed profiles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZacTextSecondary
                        )
                    }
                }

                items(workspaces, key = { it.id }) { ws ->
                    val isActive = ws.id == activeWorkspaceId
                    val accent = Color(ws.accentHex)
                    ZacPanelCard(
                        borderColor = if (isActive) accent else ZacBorder,
                        onClick = { onSelectWorkspace(ws.id) },
                        modifier = Modifier.testTag("workspace_card_${ws.id}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(ws.name, style = MaterialTheme.typography.titleMedium)
                                    if (isActive) ZacStatusBadge("ACTIVE", ZacEmerald)
                                    if (ws.isProtected) ZacStatusBadge("LOCKED", ZacAmber)
                                    if (ws.focusEnabled) ZacStatusBadge("FOCUS", ZacViolet)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "Layout: ${ws.layoutPreset} • Wallpaper: ${ws.wallpaperStyle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZacTextSecondary
                                )
                            }
                            IconButton(onClick = { onEditWorkspace(ws.id) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit ${ws.name}", tint = ZacCyan)
                            }
                            IconButton(onClick = { onDuplicateWorkspace(ws) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate ${ws.name}", tint = ZacTextSecondary)
                            }
                            if (ws.id != "personal" && workspaces.size > 1) {
                                IconButton(onClick = { onDeleteWorkspace(ws.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete ${ws.name}", tint = ZacCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create New Workspace") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Workspace Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_workspace_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newName.trim().ifBlank { "Workspace ${workspaces.size + 1}" }
                        val created = WorkspaceEntity(
                            id = "ws_${UUID.randomUUID().toString().take(8)}",
                            name = clean,
                            accentHex = 0xFF00D5FF,
                            wallpaperStyle = "nebula_cyan",
                            assignedAppsCsv = "explorer,notes,web_reader",
                            sortOrder = workspaces.size
                        )
                        onCreateWorkspace(created)
                        newName = ""
                        showCreateDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun WorkspaceEditorScreen(
    workspace: WorkspaceEntity?,
    onSave: (WorkspaceEntity) -> Unit,
    onSaveSnapshot: (WorkspaceEntity) -> Unit,
    onBack: () -> Unit
) {
    if (workspace == null) {
        Column(modifier = Modifier.fillMaxSize().background(ZacBgPrimary).safeDrawingPadding()) {
            ZacScreenHeader("Workspace Editor", onBack = onBack)
            Text("Workspace not found.", modifier = Modifier.padding(16.dp), color = ZacTextSecondary)
        }
        return
    }

    var name by remember(workspace.id) { mutableStateOf(workspace.name) }
    var wallpaper by remember(workspace.id) { mutableStateOf(workspace.wallpaperStyle) }
    var accentHex by remember(workspace.id) { mutableStateOf(workspace.accentHex) }
    var isProtected by remember(workspace.id) { mutableStateOf(workspace.isProtected) }
    var focusEnabled by remember(workspace.id) { mutableStateOf(workspace.focusEnabled) }
    var notifPolicy by remember(workspace.id) { mutableStateOf(workspace.notificationPolicy) }
    var layoutPreset by remember(workspace.id) { mutableStateOf(workspace.layoutPreset) }
    var assignedApps by remember(workspace.id) { mutableStateOf(workspace.assignedAppsCsv) }
    var pinnedFiles by remember(workspace.id) { mutableStateOf(workspace.pinnedFilesCsv) }

    val wallpapers = listOf("nebula_cyan", "cobalt_grid", "matrix_emerald", "violet_pulse", "amber_circuit", "obsidian_slate", "deep_void")
    val accents = listOf(0xFF00D5FFL, 0xFF3978FFL, 0xFF9257FFL, 0xFF10E88AL, 0xFFFFB020L)
    val layouts = listOf("Freeform", "Split 2-Pane", "Three-Pane", "Four-Pane", "Code + Terminal", "Linux + Notes")
    val appChoices = listOf("explorer", "notes", "web_reader", "text_editor", "calculator", "clipboard", "file_drop", "command_console", "linux_terminal", "vm_dashboard", "firewall", "vault", "capture_studio")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "Edit: ${workspace.name}",
            subtitle = "Customize workspace environment & isolation",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Workspace Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            ZacPanelCard {
                Text("Accent Color", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    accents.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (accentHex == hex) 3.dp else 1.dp,
                                    color = if (accentHex == hex) Color.White else ZacBorder,
                                    shape = CircleShape
                                )
                                .clickable { accentHex = hex }
                        )
                    }
                }
            }

            ZacPanelCard {
                Text("Wallpaper Theme", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(wallpapers) { style ->
                        FilterChip(
                            selected = wallpaper == style,
                            onClick = { wallpaper = style },
                            label = { Text(style.replace("_", " ")) }
                        )
                    }
                }
            }

            ZacPanelCard {
                Text("Default Layout Preset", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(layouts) { preset ->
                        FilterChip(
                            selected = layoutPreset == preset,
                            onClick = { layoutPreset = preset },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            ZacPanelCard {
                Text("Assigned Internal Apps", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                val activeSet = assignedApps.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(appChoices) { appId ->
                        val selected = appId in activeSet
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) activeSet.remove(appId) else activeSet.add(appId)
                                assignedApps = activeSet.joinToString(",")
                            },
                            label = { Text(appId.replace("_", " ")) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = pinnedFiles,
                onValueChange = { pinnedFiles = it },
                label = { Text("Pinned File Paths (comma-separated)") },
                modifier = Modifier.fillMaxWidth()
            )

            ZacPanelCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Protect Workspace", style = MaterialTheme.typography.titleSmall)
                        Text("Require pattern confirmation when entering", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    }
                    Switch(checked = isProtected, onCheckedChange = { isProtected = it })
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Focus & Quiet Policy", style = MaterialTheme.typography.titleSmall)
                        Text("Suppress non-essential prompts while active", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    }
                    Switch(checked = focusEnabled, onCheckedChange = {
                        focusEnabled = it
                        notifPolicy = if (it) "quiet" else "standard"
                    })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val updated = workspace.copy(
                            name = name.ifBlank { workspace.name },
                            wallpaperStyle = wallpaper,
                            accentHex = accentHex,
                            isProtected = isProtected,
                            focusEnabled = focusEnabled,
                            notificationPolicy = notifPolicy,
                            layoutPreset = layoutPreset,
                            assignedAppsCsv = assignedApps,
                            pinnedFilesCsv = pinnedFiles
                        )
                        onSaveSnapshot(updated)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Snapshot")
                }

                Button(
                    onClick = {
                        onSave(
                            workspace.copy(
                                name = name.ifBlank { workspace.name },
                                wallpaperStyle = wallpaper,
                                accentHex = accentHex,
                                isProtected = isProtected,
                                focusEnabled = focusEnabled,
                                notificationPolicy = notifPolicy,
                                layoutPreset = layoutPreset,
                                assignedAppsCsv = assignedApps,
                                pinnedFilesCsv = pinnedFiles
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply Changes")
                }
            }
        }
    }
}
