package com.example.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.common.ZacAppIconVisual
import com.example.common.ZacMiniAppGlyph
import com.example.common.ZacOsRoute
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacLime
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary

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
