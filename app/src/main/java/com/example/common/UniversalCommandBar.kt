package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacTextSecondary

data class CommandAction(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val isDestructive: Boolean = false
)

object CommandCatalog {
    val allCommands = listOf(
        CommandAction("open_downloads", "Open Downloads", "Open ZacOS Explorer at Downloads", "Explorer"),
        CommandAction("open_explorer", "Open File Manager", "Launch ZacOS Explorer", "Explorer"),
        CommandAction("open_dual_explorer", "Open Dual-Pane Explorer", "Launch side-by-side file manager", "Explorer"),
        CommandAction("open_linux", "Open Linux", "Open Debian ARM64 Installation & Environment", "Linux"),
        CommandAction("open_terminal", "Open Terminal", "Open Debian Userspace Shell Terminal", "Linux"),
        CommandAction("open_vm", "Open VM", "Open ZacOS Virtual Machine Dashboard", "Virtualization"),
        CommandAction("open_iso_library", "Open ISO Library", "Inspect and import OS ISO images", "Virtualization"),
        CommandAction("switch_sandbox_01", "Open Sandbox 01", "Switch active workspace to Sandbox 01", "Workspace"),
        CommandAction("create_workspace", "Create Workspace", "Open Workspace Manager to create workspace", "Workspace"),
        CommandAction("lock_vault", "Lock Vault", "Seal Encrypted Vault & navigate to Vault", "Security"),
        CommandAction("lock_zacos", "Lock ZacOS", "Immediately lock ZacOS back to Pattern Unlock", "Security", isDestructive = true),
        CommandAction("panic_lock", "Panic Lock", "Close windows, clear sensitive clipboard, stop Linux/VM & lock", "Security", isDestructive = true),
        CommandAction("new_note", "New Note", "Open Scratchpad Notes floating window", "Mini-App"),
        CommandAction("open_calculator", "Open Calculator", "Open Floating Scientific Calculator", "Mini-App"),
        CommandAction("open_web_reader", "Open Safe Web Reader", "Open isolated WebView reader", "Mini-App"),
        CommandAction("close_all_windows", "Close All Windows", "Close all internal floating windows in current workspace", "Windows", isDestructive = true),
        CommandAction("restore_last_layout", "Restore Last Layout", "Restore most recent saved layout snapshot", "Windows"),
        CommandAction("enable_focus_mode", "Enable Focus Mode", "Activate Focus Mode & Quiet Workspace rules", "Routines"),
        CommandAction("find_large_files", "Find Large Files", "Search Explorer for files over 10 MB", "Explorer"),
        CommandAction("open_firewall", "Open Firewall", "Open ZacOS VpnService Network Firewall", "Network"),
        CommandAction("take_screenshot", "Take Screenshot", "Capture ZacOS screen with Capture Studio", "Capture"),
        CommandAction("start_recording", "Start Screen Recording", "Open Capture Studio screen recorder", "Capture"),
        CommandAction("open_people", "Open People Hub", "Open pinned contacts & workspace communication hub", "People"),
        CommandAction("open_monitor", "Open Resource Monitor", "View real-time RAM, CPU, battery & storage", "System"),
        CommandAction("open_byok_secrets", "Open BYOK Secrets & Keys", "Configure permanent encrypted API keys and OAuth IDs", "Security"),
        CommandAction("open_backup", "Open Backup & Restore", "Create or restore encrypted ZacOS backups", "System")
    )

    fun match(query: String): List<CommandAction> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allCommands
        if (q.startsWith("search files ")) {
            val term = query.trim().substringAfter(" ", "").substringAfter(" ", "").trim()
            return listOf(
                CommandAction("search_files:$term", "Search Files: \"$term\"", "Run ZacOS Explorer search for \"$term\"", "Explorer")
            ) + allCommands.filter { it.title.lowercase().contains(q) }
        }
        return allCommands.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }
}

@Composable
fun UniversalCommandBarScreen(
    onBack: () -> Unit,
    onExecuteCommand: (CommandAction) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var pendingDestructive by remember { mutableStateOf<CommandAction?>(null) }
    val matches = remember(query) { CommandCatalog.match(query) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        ZacScreenHeader(
            title = "Universal Command Bar",
            subtitle = "Type natural actions, workspace switches, or file queries",
            onBack = onBack
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("e.g. Open Terminal, Search Files report, Start Screen Recording") },
            leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null, tint = ZacCyan) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("command_bar_input")
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(matches, key = { it.id }) { cmd ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ZacSurface)
                        .border(1.dp, if (cmd.isDestructive) ZacAmber.copy(alpha = 0.5f) else ZacBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            if (cmd.isDestructive) {
                                pendingDestructive = cmd
                            } else {
                                onExecuteCommand(cmd)
                            }
                        }
                        .padding(14.dp)
                        .testTag("cmd_item_${cmd.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(cmd.title, style = MaterialTheme.typography.titleMedium)
                            ZacStatusBadge(cmd.category, if (cmd.isDestructive) ZacAmber else ZacCyan)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(cmd.description, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    }
                    Icon(
                        imageVector = if (cmd.isDestructive) Icons.Default.Warning else Icons.Default.PlayArrow,
                        contentDescription = "Execute",
                        tint = if (cmd.isDestructive) ZacAmber else ZacEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    pendingDestructive?.let { cmd ->
        AlertDialog(
            onDismissRequest = { pendingDestructive = null },
            title = { Text("Confirm ${cmd.title}") },
            text = { Text("${cmd.description}. Are you sure you want to proceed?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDestructive = null
                        onExecuteCommand(cmd)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZacCrimson)
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDestructive = null }) { Text("Cancel") }
            }
        )
    }
}
