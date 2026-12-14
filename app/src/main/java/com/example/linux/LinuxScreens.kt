package com.example.linux

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.LinuxConfigEntity
import com.example.database.ZacOsDirectories
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import kotlinx.coroutines.launch

@Composable
fun LinuxInstallScreen(
    config: LinuxConfigEntity?,
    onSaveConfig: (LinuxConfigEntity) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenDesktop: () -> Unit,
    onOpenExplorerAtLinux: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val current = config ?: LinuxConfigEntity(
        id = "debian_arm64_primary",
        rootfsPath = "${ZacOsDirectories.linuxDir(context).absolutePath}/debian-arm64-rootfs",
        homePath = ZacOsDirectories.linuxHomeDir(context).absolutePath
    )
    val caps = remember(current) { LinuxEnvironmentManager.inspectCapabilities(context, current) }
    var desktopEnv by remember(current) { mutableStateOf(current.desktopEnv) }
    var resolution by remember(current) { mutableStateOf(current.resolution) }
    var envVars by remember(current) { mutableStateOf(current.envVarsJson) }
    var packageName by remember { mutableStateOf("") }
    var showDownloadConsent by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Debian ARM64 Environment", subtitle = "Non-root PRoot Userspace Wizard", onBack = onBack)

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ZacPanelCard(borderColor = ZacViolet.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Architecture & PRoot Status", style = MaterialTheme.typography.titleMedium)
                    ZacStatusBadge(current.status, if (caps.hasProotBinary && caps.hasRootfs) ZacEmerald else ZacAmber)
                }
                Spacer(Modifier.height(6.dp))
                Text("Device Primary ABI: ${caps.primaryAbi} (ARM64=${caps.isArm64})", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                Text("PRoot Engine Binary: ${if (caps.hasProotBinary) "Detected in nativeLibDir" else "Not bundled (uses local shell workspace until PRoot rootfs is imported)"}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                Text("Rootfs Size: ${SystemTelemetry.formatBytes(caps.rootfsSizeBytes)}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Transparency: PRoot runs a Debian ARM64 userspace over the Android kernel; it is not a separate Linux kernel boot.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZacCyan
                )
            }

            ZacPanelCard {
                Text("Desktop Environment Option", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("XFCE", "LXDE", "Headless CLI").forEach { de ->
                        FilterChip(selected = desktopEnv == de, onClick = { desktopEnv = de }, label = { Text(de) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Display Resolution", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("1280x720", "1440x900", "1920x1080").forEach { res ->
                        FilterChip(selected = resolution == res, onClick = { resolution = res }, label = { Text(res) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = envVars,
                    onValueChange = { envVars = it },
                    label = { Text("Environment Variables") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ZacPanelCard {
                Text("Userspace Package Manifest", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text("Tracked packages: ${current.installedPackagesCsv}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = packageName,
                        onValueChange = { packageName = it },
                        label = { Text("Add apt package (e.g. git, python3)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val pkg = packageName.trim()
                        if (pkg.isNotBlank()) {
                            val updated = (current.installedPackagesCsv.split(",") + pkg).map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(",")
                            onSaveConfig(current.copy(installedPackagesCsv = updated))
                            packageName = ""
                        }
                    }) { Text("Queue") }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { showDownloadConsent = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary),
                    modifier = Modifier.weight(1f)
                ) { Text("Initialize Rootfs") }
                OutlinedButton(
                    onClick = {
                        onSaveConfig(current.copy(desktopEnv = desktopEnv, resolution = resolution, envVarsJson = envVars, status = "Running", lastStartedAt = System.currentTimeMillis()))
                        LinuxEnvironmentManager.startSessionService(context)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Start Session") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = {
                    LinuxEnvironmentManager.stopSessionService(context)
                    onSaveConfig(current.copy(status = "Stopped"))
                }, modifier = Modifier.weight(1f)) { Text("Stop", color = ZacCrimson) }
                OutlinedButton(onClick = onOpenTerminal, modifier = Modifier.weight(1f)) { Text("Terminal") }
                OutlinedButton(onClick = onOpenDesktop, modifier = Modifier.weight(1f)) { Text("Desktop") }
            }

            OutlinedButton(
                onClick = { onOpenExplorerAtLinux(current.homePath) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Open Debian Home in ZacOS Explorer") }
        }
    }

    if (showDownloadConsent) {
        AlertDialog(
            onDismissRequest = { showDownloadConsent = false },
            title = { Text("Initialize Debian ARM64 Workspace") },
            text = {
                Text("Creates the persistent Debian ARM64 directory layout, HOME profile, and configuration in app storage. Large desktop archives (XFCE/LXDE) are never downloaded automatically without your explicit action.")
            },
            confirmButton = {
                Button(onClick = {
                    val initialized = LinuxEnvironmentManager.initializeWorkspaceSkeleton(
                        context,
                        current.copy(desktopEnv = desktopEnv, resolution = resolution, envVarsJson = envVars)
                    )
                    onSaveConfig(initialized)
                    showDownloadConsent = false
                }) { Text("Initialize Locally") }
            },
            dismissButton = {
                TextButton(onClick = { showDownloadConsent = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun LinuxTerminalScreen(
    config: LinuxConfigEntity?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var command by remember { mutableStateOf("") }
    val history = remember {
        mutableStateListOf(
            "ZacOS Debian ARM64 Shell (${config?.status ?: "Local"})",
            "Type `zacos-status`, `uname -a`, `ls -la`, or `pwd`."
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
            .padding(12.dp)
    ) {
        ZacScreenHeader("Linux Terminal", subtitle = config?.homePath ?: "Debian ARM64 HOME", onBack = onBack)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ZacBgSecondary)
                .border(1.dp, ZacBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(history) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = if (line.startsWith("$ ")) ZacCyan else ZacEmerald
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                label = { Text("sh / proot command") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("linux_terminal_input")
            )
            Button(
                onClick = {
                    val cmd = command
                    command = ""
                    history.add("$ $cmd")
                    scope.launch {
                        val out = LinuxEnvironmentManager.runShellCommand(context, config, cmd)
                        history.add(out)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary)
            ) { Text("Run") }
        }
    }
}

@Composable
fun LinuxDesktopScreen(
    config: LinuxConfigEntity?,
    onStartSession: () -> Unit,
    onStopSession: () -> Unit,
    onOpenTerminal: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val caps = remember(config) { LinuxEnvironmentManager.inspectCapabilities(context, config) }
    val desktopEnv = config?.desktopEnv ?: "XFCE"
    val resolution = config?.resolution ?: "1440x900"
    var pointerMode by remember { mutableStateOf("Touchpad") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "Linux Desktop ($desktopEnv)",
            subtitle = "Resolution: $resolution • Pointer: $pointerMode",
            onBack = onBack
        ) {
            OutlinedButton(onClick = { pointerMode = if (pointerMode == "Touchpad") "Direct Mouse" else "Touchpad" }) {
                Text(pointerMode)
            }
        }

        Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onStartSession) { Text("Start Display") }
            OutlinedButton(onClick = onStopSession) { Text("Stop", color = ZacCrimson) }
            OutlinedButton(onClick = onOpenTerminal) { Text("Shell") }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ZacSurface)
                .border(1.dp, ZacViolet.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                ZacStatusBadge(
                    if (caps.hasProotBinary && caps.hasRootfs && config?.status == "Running") "X11/VNC ACTIVE" else "DISPLAY STANDBY",
                    if (caps.hasProotBinary && caps.hasRootfs) ZacEmerald else ZacAmber
                )
                Spacer(Modifier.height(12.dp))
                Text("$desktopEnv Desktop Bridge ($resolution)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (caps.hasProotBinary && caps.hasRootfs) {
                        "Local PRoot X11/VNC framebuffer ready. External keyboard, mouse, and clipboard sync active."
                    } else {
                        "PRoot + $desktopEnv desktop packages are not installed in this APK build. Use the Debian Setup wizard to prepare the ARM64 rootfs or open the local Shell."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ZacTextSecondary
                )
            }
        }
    }
}
