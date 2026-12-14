package com.example.security

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.VaultEntryEntity
import com.example.database.ZacOsDirectories
import com.example.database.ZacOsSettingsState
import com.example.filemanager.FileManagerEngine
import com.example.launcher.queryInstalledLauncherApps
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Composable
fun SecurityDashboardScreen(
    settings: ZacOsSettingsState,
    vaultCount: Int,
    usbMonitor: UsbSecurityMonitor,
    onTogglePref: (String, Boolean) -> Unit,
    onUpdateInt: (String, Int) -> Unit,
    onSetDecoyPin: (String) -> Unit,
    onPanicLock: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenByokSecrets: () -> Unit,
    onConfigurePattern: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val usbEvents by usbMonitor.events.collectAsState()
    var decoyPinDraft by remember { mutableStateOf("") }
    var decoyStatus by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Security & Privacy Hub", subtitle = "Android Keystore • AES-256-GCM • Panic Lock", onBack = onBack)

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ZacPanelCard(borderColor = ZacEmerald.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Security, null, tint = ZacEmerald)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keystore Hardware Protection Active", style = MaterialTheme.typography.titleMedium, color = ZacEmerald)
                            Text("Vault entries encrypted with AES-256-GCM: $vaultCount item(s)", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        Button(onClick = onOpenVault) { Text("Vault") }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onOpenByokSecrets, modifier = Modifier.fillMaxWidth()) {
                        Text("BYOK Secrets & OAuth Keys (Permanent)")
                    }
                }
            }

            item {
                ZacPanelCard(borderColor = ZacCrimson.copy(alpha = 0.65f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, null, tint = ZacCrimson)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Panic Lock", style = MaterialTheme.typography.titleMedium, color = ZacCrimson)
                            Text("Closes windows, locks vault, clears sensitive clipboard, optionally stops Linux/VM, returns to Pattern Unlock.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Stop Debian Linux on Panic", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = settings.panicStopLinux, onCheckedChange = { onTogglePref("panic_linux", it) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Stop Active VMs on Panic", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = settings.panicStopVm, onCheckedChange = { onTogglePref("panic_vm", it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onPanicLock,
                        colors = ButtonDefaults.buttonColors(containerColor = ZacCrimson),
                        modifier = Modifier.fillMaxWidth().testTag("security_panic_lock_btn")
                    ) { Text("Trigger Panic Lock Now") }
                }
            }

            item {
                ZacPanelCard {
                    Text("Screen & Lock Hardening", style = MaterialTheme.typography.titleSmall, color = ZacCyan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FLAG_SECURE on Protected Screens", style = MaterialTheme.typography.bodyMedium)
                            Text("Blocks screenshots & screen recording on Vault and Security screens", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        Switch(checked = settings.flagSecureProtected, onCheckedChange = { onTogglePref("flag_secure", it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Background Auto-Lock Timeout", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Immediate", 30 to "30s", 60 to "1m", 300 to "5m").forEach { (sec, label) ->
                            FilterChip(selected = settings.lockTimeoutSeconds == sec, onClick = { onUpdateInt("lock_timeout", sec) }, label = { Text(label) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Decoy Workspace PIN (App-Level)", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = decoyPinDraft,
                            onValueChange = { decoyPinDraft = it },
                            label = { Text("4+ Digit Decoy PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (decoyPinDraft.length >= 4) {
                                onSetDecoyPin(decoyPinDraft)
                                decoyPinDraft = ""
                                decoyStatus = "Decoy PIN updated"
                            }
                        }) { Text("Save") }
                    }
                    if (decoyStatus.isNotBlank()) Text(decoyStatus, style = MaterialTheme.typography.labelSmall, color = ZacEmerald)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onConfigurePattern,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (settings.patternHash.isNotBlank()) "Change Unlock Pattern" else "Set 3x3 Unlock Pattern") }
                }
            }

            item {
                ZacPanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Usb, null, tint = ZacAmber)
                            Text("USB Security Monitor", style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }) { Text("System Security") }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Monitors public USB attach/state intents. Note: Non-privileged apps cannot block system ADB/MTP globally without system/enterprise privileges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZacTextSecondary
                    )
                    usbEvents.take(4).forEach { ev ->
                        Text("• ${ev.deviceSummary}", style = MaterialTheme.typography.labelSmall, color = ZacCyan)
                    }
                }
            }

            item {
                OutlinedButton(onClick = onOpenPermissions, modifier = Modifier.fillMaxWidth()) {
                    Text("Open Permission & Sensor Audit Dashboard")
                }
            }
        }
    }
}

@Composable
fun VaultScreen(
    entries: List<VaultEntryEntity>,
    activeWorkspaceId: String,
    onEncryptFile: (File) -> Unit,
    onDeleteEntry: (VaultEntryEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var decryptedPreview by remember { mutableStateOf<Pair<String, String>?>(null) }
    var status by remember { mutableStateOf("") }

    val safLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val temp = FileManagerEngine.importSafDocument(context, uri, ZacOsDirectories.tempCapturesDir(context))
                if (temp != null) {
                    onEncryptFile(temp)
                    temp.delete()
                    status = "Imported & encrypted ${temp.name} with AES-256-GCM"
                }
            }
        }
    }

    Scaffold(
        containerColor = ZacBgPrimary,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { safLauncher.launch(arrayOf("*/*")) },
                containerColor = ZacCyan,
                contentColor = ZacBgPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Encrypt File into Vault")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).safeDrawingPadding()) {
            ZacScreenHeader("Encrypted Vault", subtitle = "AES-256-GCM • Android Keystore Protected", onBack = onBack)
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = ZacEmerald, modifier = Modifier.padding(horizontal = 16.dp))
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    ZacPanelCard(borderColor = ZacAmber.copy(alpha = 0.5f)) {
                        Text("Vault Security Notice", style = MaterialTheme.typography.titleSmall, color = ZacAmber)
                        Text(
                            "Files are encrypted via Android Keystore AES-256-GCM in ZacOS/Vault. Temporary decrypted previews stay in memory and are never written unencrypted to shared storage unless you explicitly export.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZacTextSecondary
                        )
                    }
                }
                if (entries.isEmpty()) {
                    item {
                        ZacPanelCard {
                            Text("Vault is Empty", style = MaterialTheme.typography.titleMedium)
                            Text("Tap + to import and encrypt any document, image, or key file.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                    }
                }
                items(entries, key = { it.id }) { entry ->
                    ZacPanelCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, null, tint = ZacAmber)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.originalName, style = MaterialTheme.typography.titleSmall)
                                Text("${SystemTelemetry.formatBytes(entry.sizeBytes)} • SHA256: ${entry.sha256.take(12)}...", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                            }
                            IconButton(onClick = {
                                runCatching {
                                    val bytes = CryptoEngine.decryptFileToBytes(File(entry.encryptedPath))
                                    val preview = if (bytes.size <= 32768) String(bytes, Charsets.UTF_8) else "Binary payload (${bytes.size} bytes decrypted in memory)"
                                    decryptedPreview = entry.originalName to preview
                                }.onFailure { status = "Decryption failed: ${it.message}" }
                            }) {
                                Icon(Icons.Default.LockOpen, contentDescription = "Decrypt Preview", tint = ZacCyan)
                            }
                            IconButton(onClick = { onDeleteEntry(entry) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Vault Item", tint = ZacCrimson)
                            }
                        }
                    }
                }
            }
        }
    }

    decryptedPreview?.let { (name, text) ->
        AlertDialog(
            onDismissRequest = { decryptedPreview = null },
            title = { Text("Decrypted: $name") },
            text = { Text(text.take(2000), style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                TextButton(onClick = { decryptedPreview = null }) { Text("Lock & Purge Memory") }
            }
        )
    }
}

@Composable
fun PermissionDashboardScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val apps = remember { queryInstalledLauncherApps(context) }
    val zacosPerms = listOf(
        Manifest.permission.RECORD_AUDIO to "Microphone (Capture Studio opt-in)",
        Manifest.permission.READ_CONTACTS to "Contacts (People Hub opt-in)",
        Manifest.permission.POST_NOTIFICATIONS to "Notifications (Capture/Firewall FGS)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Permission & Sensor Dashboard", subtitle = "Transparent Android permission audit", onBack = onBack) {
            OutlinedButton(onClick = {
                val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
            }) { Text("App Info") }
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ZacPanelCard(borderColor = ZacViolet.copy(alpha = 0.5f)) {
                    Text("Platform Transparency", style = MaterialTheme.typography.titleSmall, color = ZacViolet)
                    Text(
                        "Android does not allow non-system apps to silently revoke other apps' permissions or monitor other apps' camera/mic streams globally. Use the system buttons below to manage OS-level permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZacTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_PRIVACY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }) { Text("Open Android Privacy Settings") }
                    }
                }
            }

            item { Text("ZacOS Runtime Permissions", style = MaterialTheme.typography.titleSmall, color = ZacCyan) }
            items(zacosPerms) { (perm, desc) ->
                val granted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
                ZacPanelCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(desc, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        ZacStatusBadge(if (granted) "GRANTED" else "DENIED", if (granted) ZacEmerald else ZacAmber)
                    }
                }
            }

            item { Text("Installed Launcher Apps (${apps.size})", style = MaterialTheme.typography.titleSmall, color = ZacCyan) }
            items(apps.take(30), key = { it.packageName }) { app ->
                ZacPanelCard(onClick = {
                    val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(i) }
                }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleSmall)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                        }
                        Text("Inspect →", style = MaterialTheme.typography.labelSmall, color = ZacCyan)
                    }
                }
            }
        }
    }
}
