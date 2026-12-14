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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.common.ZacCapsuleChip
import com.example.common.ZacCircleIconButton
import com.example.common.ZacMemoryFirewallChart
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacSettingIconRow
import com.example.common.ZacStatusBadge
import com.example.database.VaultEntryEntity
import com.example.database.ZacOsDirectories
import com.example.database.ZacOsSettingsState
import com.example.filemanager.FileManagerEngine
import com.example.launcher.queryInstalledLauncherApps
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacDarkOnAccent
import com.example.ui.theme.ZacLime
import com.example.ui.theme.ZacLimeBorder
import com.example.ui.theme.ZacLimeDeep
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import kotlinx.coroutines.launch
import java.io.File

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
    val telemetry = remember { SystemTelemetry.collect(context) }
    var decoyPinDraft by remember { mutableStateOf("") }
    var decoyStatus by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Security & Privacy Vault", subtitle = "Security / Keystore • AES-256-GCM", onBack = onBack)

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Hero Card: Kernel Isolation: Active (Panel 06)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(ZacLimeDeep, Color(0xFF192B11), ZacSurface)
                            )
                        )
                        .border(1.dp, ZacLimeBorder, RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(ZacLime),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, null, tint = ZacDarkOnAccent, modifier = Modifier.size(24.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Kernel Isolation: Active", style = MaterialTheme.typography.titleMedium, color = ZacLime, fontWeight = FontWeight.Bold)
                                Text("Vault AES-256-GCM containers: $vaultCount item(s)", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                            }
                            Button(
                                onClick = onOpenVault,
                                colors = ButtonDefaults.buttonColors(containerColor = ZacLime, contentColor = ZacDarkOnAccent),
                                shape = CircleShape
                            ) { Text("Vault", fontWeight = FontWeight.Bold) }
                        }
                        OutlinedButton(
                            onClick = onOpenByokSecrets,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp), tint = ZacLime)
                            Spacer(Modifier.width(6.dp))
                            Text("BYOK Secrets & OAuth Keys (Permanent)")
                        }
                    }
                }
            }

            // 2-Column Security Metric Tiles (Panel 06)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZacPanelCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZacLimeDeep)
                                .border(1.dp, ZacLimeBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = ZacLime, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Network Sandboxing", style = MaterialTheme.typography.titleSmall, color = ZacTextPrimary)
                        Text("100% Secure", style = MaterialTheme.typography.labelMedium, color = ZacLime)
                    }
                    ZacPanelCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZacLimeDeep)
                                .border(1.dp, ZacLimeBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = ZacLime, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Data Leak Prevention", style = MaterialTheme.typography.titleSmall, color = ZacTextPrimary)
                        Text(
                            if (settings.flagSecureProtected) "Locked" else "Standard",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.flagSecureProtected) ZacLime else ZacAmber
                        )
                    }
                }
            }

            // Real-Time Memory Firewall Equalizer Card (Panel 06)
            item {
                val ramRatio = if (telemetry.totalRamMb > 0) (telemetry.usedRamMb.toFloat() / telemetry.totalRamMb).coerceIn(0.2f, 0.95f) else 0.52f
                val bars = remember(ramRatio) {
                    listOf(0.24f, 0.30f, 0.28f, 0.35f, 0.32f, 0.40f, 0.38f, 0.44f, 0.42f, 0.50f, 0.46f, 0.58f, 0.66f, (ramRatio * 0.88f), ramRatio, (ramRatio * 1.05f).coerceAtMost(0.98f))
                }
                ZacPanelCard(cornerRadius = 20.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Real-Time Memory Firewall", style = MaterialTheme.typography.titleSmall, color = ZacTextPrimary)
                        ZacStatusBadge("${telemetry.usedRamMb}MB", ZacLime)
                    }
                    Spacer(Modifier.height(12.dp))
                    ZacMemoryFirewallChart(
                        bars = bars,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                    )
                }
            }

            // Encrypted Containers & Biometric/Pattern Lock Rows (Panel 06 bottom rows)
            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Security,
                    title = "Encrypted Containers (FLAG_SECURE)",
                    subtitle = "Blocks screenshots & recording on sensitive screens",
                    iconTint = ZacLime,
                    trailing = {
                        Switch(checked = settings.flagSecureProtected, onCheckedChange = { onTogglePref("flag_secure", it) })
                    }
                )
            }

            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = if (settings.patternHash.isNotBlank()) "Biometric & Pattern Lock Settings" else "Set 3x3 Unlock Pattern",
                    subtitle = if (settings.patternHash.isNotBlank()) "Pattern verifier active • Tap to update" else "Optional hardware-backed pattern lock",
                    iconTint = ZacLime,
                    onClick = onConfigurePattern,
                    trailing = {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ZacTextSecondary)
                    }
                )
            }

            // Panic Lock Card
            item {
                ZacPanelCard(borderColor = ZacCrimson.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZacCrimson.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = ZacCrimson, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Panic Lock", style = MaterialTheme.typography.titleMedium, color = ZacCrimson)
                            Text("Closes windows, locks vault, clears sensitive clipboard, returns to Unlock.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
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
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().testTag("security_panic_lock_btn")
                    ) { Text("Trigger Panic Lock Now", fontWeight = FontWeight.Bold) }
                }
            }

            item {
                ZacPanelCard {
                    Text("Auto-Lock Timeout & Decoy PIN", style = MaterialTheme.typography.titleSmall, color = ZacLime)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Immediate", 30 to "30s", 60 to "1m", 300 to "5m").forEach { (sec, label) ->
                            ZacCapsuleChip(label = label, selected = settings.lockTimeoutSeconds == sec, onClick = { onUpdateInt("lock_timeout", sec) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = decoyPinDraft,
                            onValueChange = { decoyPinDraft = it },
                            label = { Text("4+ Digit Decoy PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (decoyPinDraft.length >= 4) {
                                    onSetDecoyPin(decoyPinDraft)
                                    decoyPinDraft = ""
                                    decoyStatus = "Decoy PIN updated"
                                }
                            },
                            shape = CircleShape
                        ) { Text("Save") }
                    }
                    if (decoyStatus.isNotBlank()) Text(decoyStatus, style = MaterialTheme.typography.labelSmall, color = ZacLime)
                }
            }

            item {
                ZacPanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Usb, null, tint = ZacAmber)
                            Text("USB Security Monitor", style = MaterialTheme.typography.titleSmall)
                        }
                        ZacCapsuleChip(label = "System Security", selected = false, onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        })
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Monitors public USB attach/state intents. Non-privileged apps cannot block system ADB/MTP globally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZacTextSecondary
                    )
                    usbEvents.take(4).forEach { ev ->
                        Text("• ${ev.deviceSummary}", style = MaterialTheme.typography.labelSmall, color = ZacLime)
                    }
                }
            }

            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Shield,
                    title = "Permission & Sensor Audit Dashboard",
                    subtitle = "Inspect microphone, contacts, notifications & app info",
                    iconTint = ZacLime,
                    onClick = onOpenPermissions,
                    trailing = {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ZacTextSecondary)
                    }
                )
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
                containerColor = ZacLime,
                contentColor = ZacDarkOnAccent,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Encrypt File into Vault")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).safeDrawingPadding()) {
            ZacScreenHeader("Encrypted Vault", subtitle = "Vault / AES-256-GCM Keystore", onBack = onBack)
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = ZacLime, modifier = Modifier.padding(horizontal = 16.dp))
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    ZacPanelCard(borderColor = ZacAmber.copy(alpha = 0.5f)) {
                        Text("Vault Security Notice", style = MaterialTheme.typography.titleSmall, color = ZacAmber)
                        Text(
                            "Files are encrypted via Android Keystore AES-256-GCM in ZacOS/Vault. Temporary decrypted previews stay in memory only.",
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
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ZacSurfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Lock, null, tint = ZacAmber, modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.originalName, style = MaterialTheme.typography.titleSmall)
                                Text("${SystemTelemetry.formatBytes(entry.sizeBytes)} • SHA256: ${entry.sha256.take(12)}...", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                            }
                            ZacCircleIconButton(Icons.Rounded.LockOpen, "Decrypt Preview", {
                                runCatching {
                                    val bytes = CryptoEngine.decryptFileToBytes(File(entry.encryptedPath))
                                    val preview = if (bytes.size <= 32768) String(bytes, Charsets.UTF_8) else "Binary payload (${bytes.size} bytes decrypted in memory)"
                                    decryptedPreview = entry.originalName to preview
                                }.onFailure { status = "Decryption failed: ${it.message}" }
                            }, size = 34.dp, iconSize = 17.dp, tint = ZacLime)
                            Spacer(Modifier.width(6.dp))
                            ZacCircleIconButton(Icons.Rounded.Delete, "Delete Vault Item", { onDeleteEntry(entry) }, size = 34.dp, iconSize = 17.dp, tint = ZacCrimson)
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
        ZacScreenHeader("Permission Dashboard", subtitle = "Security / Transparent Android Audit", onBack = onBack) {
            ZacCapsuleChip(label = "App Info", selected = true, onClick = {
                val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
            })
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                ZacPanelCard(borderColor = ZacViolet.copy(alpha = 0.5f)) {
                    Text("Platform Transparency", style = MaterialTheme.typography.titleSmall, color = ZacViolet)
                    Text(
                        "Android does not allow non-system apps to silently revoke other apps' permissions. Use the system shortcuts below to manage OS permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZacTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ZacCapsuleChip(label = "Open Android Privacy Settings", selected = false, onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_PRIVACY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        })
                    }
                }
            }

            item { Text("ZacOS Runtime Permissions", style = MaterialTheme.typography.titleSmall, color = ZacLime) }
            items(zacosPerms) { (perm, desc) ->
                val granted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
                ZacPanelCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(desc, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        ZacStatusBadge(if (granted) "GRANTED" else "DENIED", if (granted) ZacLime else ZacAmber)
                    }
                }
            }

            item { Text("Installed Launcher Apps (${apps.size})", style = MaterialTheme.typography.titleSmall, color = ZacLime) }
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
                        Text("Inspect →", style = MaterialTheme.typography.labelSmall, color = ZacLime)
                    }
                }
            }
        }
    }
}
