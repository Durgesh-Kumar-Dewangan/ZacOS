package com.example.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.RoutineRuleEntity
import com.example.database.WorkspaceEntity
import com.example.database.ZacOsSettingsState
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import java.util.UUID

@Composable
fun FocusModeScreen(
    settings: ZacOsSettingsState,
    activeWorkspace: WorkspaceEntity,
    onToggleFocus: (Boolean) -> Unit,
    onToggleQuiet: (Boolean) -> Unit,
    onSwitchToFocusWorkspace: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val snap = remember { SystemTelemetry.collect(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Focus & Quiet Mode", subtitle = "Workspace: ${activeWorkspace.name}", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (snap.batteryPercent in 1..20) {
                item {
                    ZacPanelCard(borderColor = ZacAmber) {
                        Text("Low Power Suggestion (${snap.batteryPercent}%)", style = MaterialTheme.typography.titleSmall, color = ZacAmber)
                        Text("Battery is below 20%. Switch to the Focus / Low-Power workspace to minimize background windows.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onSwitchToFocusWorkspace) { Text("Switch to Focus Workspace") }
                    }
                }
            }
            item {
                ZacPanelCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Focus Mode", style = MaterialTheme.typography.titleMedium)
                            Text("Minimizes visual clutter and highlights priority workspace tools", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        Switch(checked = settings.focusModeActive, onCheckedChange = onToggleFocus)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quiet Workspace Policy", style = MaterialTheme.typography.titleMedium)
                            Text("Silences routine suggestion banners inside ZacOS", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        Switch(checked = settings.quietModeActive, onCheckedChange = onToggleQuiet)
                    }
                }
            }
        }
    }
}

@Composable
fun RoutineManagerScreen(
    routines: List<RoutineRuleEntity>,
    workspaces: List<WorkspaceEntity>,
    onUpsertRoutine: (RoutineRuleEntity) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onApplyRoutineSuggestion: (RoutineRuleEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val snap = remember { SystemTelemetry.collect(context) }
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var triggerType by remember { mutableStateOf("BATTERY_BELOW") }
    var triggerVal by remember { mutableStateOf("20") }
    var targetWs by remember { mutableStateOf(workspaces.firstOrNull()?.id ?: "focus") }

    Scaffold(
        containerColor = ZacBgPrimary,
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }, containerColor = ZacCyan, contentColor = ZacBgPrimary) {
                Icon(Icons.Default.Add, contentDescription = "Add Routine")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).safeDrawingPadding()) {
            ZacScreenHeader("Smart Routines", subtitle = "Transparent user-controlled workspace suggestions", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(routines, key = { it.id }) { rule ->
                    val triggeredNow = rule.isEnabled && rule.triggerType == "BATTERY_BELOW" &&
                        snap.batteryPercent <= (rule.triggerValue.toIntOrNull() ?: 20)
                    ZacPanelCard(borderColor = if (triggeredNow) ZacAmber else ZacCyan.copy(alpha = 0.35f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(rule.name, style = MaterialTheme.typography.titleSmall)
                                    ZacStatusBadge(rule.triggerType, ZacViolet)
                                }
                                Text("Condition: ${rule.triggerValue} → Workspace: ${rule.targetWorkspaceId}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                            }
                            Switch(checked = rule.isEnabled, onCheckedChange = { onUpsertRoutine(rule.copy(isEnabled = it)) })
                            IconButton(onClick = { onDeleteRoutine(rule.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Routine", tint = ZacCrimson)
                            }
                        }
                        if (triggeredNow) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = { onApplyRoutineSuggestion(rule) }) {
                                Text("Suggestion Ready: Switch to ${rule.targetWorkspaceId}")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Smart Routine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("BATTERY_BELOW", "WIFI_SSID", "TIME_RANGE").forEach { t ->
                            FilterChip(selected = triggerType == t, onClick = { triggerType = t }, label = { Text(t.substringBefore("_")) })
                        }
                    }
                    OutlinedTextField(value = triggerVal, onValueChange = { triggerVal = it }, label = { Text("Trigger Value") }, singleLine = true)
                    OutlinedTextField(value = targetWs, onValueChange = { targetWs = it }, label = { Text("Target Workspace ID") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpsertRoutine(
                        RoutineRuleEntity(
                            id = UUID.randomUUID().toString(),
                            name = name.ifBlank { "Custom Routine" },
                            triggerType = triggerType,
                            triggerValue = triggerVal,
                            targetWorkspaceId = targetWs.ifBlank { "personal" },
                            enableFocus = true
                        )
                    )
                    showCreate = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}
