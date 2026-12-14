package com.example.settings

import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.authentication.AuthSessionState
import com.example.common.ZacCapsuleChip
import com.example.common.ZacCircleIconButton
import com.example.common.ZacOsRoute
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacSettingIconRow
import com.example.common.ZacStatusBadge
import com.example.database.ZacOsBackupManager
import com.example.database.ZacOsDirectories
import com.example.database.ZacOsSettingsState
import com.example.filemanager.FileManagerEngine
import com.example.launcher.DeviceAppsRepository
import com.example.security.ByokSecretStore
import com.example.security.ByokSecretsSnapshot
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacDarkOnAccent
import com.example.ui.theme.ZacLime
import com.example.ui.theme.ZacLimeBorder
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsScreen(
    settings: ZacOsSettingsState,
    authSession: AuthSessionState,
    byokSecrets: ByokSecretsSnapshot,
    onSaveByokPrimary: (String, String) -> Result<ByokSecretsSnapshot>,
    onSaveByokOAuth: (String, String) -> Result<ByokSecretsSnapshot>,
    onLinkGoogleNow: () -> Unit,
    onConfigurePattern: () -> Unit,
    onTogglePref: (String, Boolean) -> Unit,
    onUpdateInt: (String, Int) -> Unit,
    onUpdateString: (String, String) -> Unit,
    onNavigate: (ZacOsRoute) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var byokSecretDraft by remember(byokSecrets.primaryByokSecret) { mutableStateOf("") }
    var byokLabelDraft by remember(byokSecrets.primaryByokLabel) { mutableStateOf(byokSecrets.primaryByokLabel) }
    var oauthClientDraft by remember(byokSecrets.googleWebClientId) { mutableStateOf("") }
    var oauthSecretDraft by remember(byokSecrets.googleWebClientSecret) { mutableStateOf("") }
    var showPrimarySecret by remember { mutableStateOf(false) }
    var showOauthSecret by remember { mutableStateOf(false) }
    var byokFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "Launcher Settings",
            subtitle = "Settings / ${settings.googleEmail} (${settings.authMode})",
            onBack = onBack
        )

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Panel 05: Multi-Window, Gestures & Biometric Setting Rows
            item {
                val isHome = remember { DeviceAppsRepository.checkIsDefaultHome(context) }
                val homeRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
                ZacSettingIconRow(
                    icon = Icons.Rounded.Home,
                    title = "Default Home Launcher",
                    subtitle = if (isHome) "ZacOS is your active Android Home launcher" else "Tap to set ZacOS as Android Home replacement",
                    iconTint = ZacLime,
                    onClick = { runCatching { homeRoleLauncher.launch(DeviceAppsRepository.createDefaultHomeIntent(context)) } },
                    trailing = {
                        if (isHome) ZacStatusBadge("ACTIVE", ZacLime)
                        else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ZacTextSecondary)
                    }
                )
            }

            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Window,
                    title = "Edge Workspace Sidebar",
                    subtitle = "Swipe from left edge for workspace drawer",
                    iconTint = ZacLime,
                    trailing = {
                        Switch(checked = settings.gestureEdgeLeftSidebar, onCheckedChange = { onTogglePref("g_left", it) })
                    }
                )
            }

            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Layers,
                    title = "Edge Window Switcher",
                    subtitle = "Swipe from right edge for active tabs",
                    iconTint = ZacLime,
                    trailing = {
                        Switch(checked = settings.gestureEdgeRightWindows, onCheckedChange = { onTogglePref("g_right", it) })
                    }
                )
            }

            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = "Biometric Unlock Enabled",
                    subtitle = "Use device biometrics for ZacOS unlock",
                    iconTint = ZacLime,
                    trailing = {
                        Switch(checked = settings.biometricEnabled, onCheckedChange = { onTogglePref("biometric", it) })
                    }
                )
            }

            // Personalization & Window Density Card (Panel 05)
            item {
                ZacPanelCard {
                    Text("Appearance & Multi-Window Density", style = MaterialTheme.typography.titleSmall, color = ZacLime)
                    Spacer(Modifier.height(8.dp))
                    Text("Icon Shape", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("neon_squircle" to "Squircle", "circle" to "Circle", "sharp_frame" to "Frame").forEach { (id, label) ->
                            ZacCapsuleChip(label = label, selected = settings.iconStyle == id, onClick = { onUpdateString("icon_style", id) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Wallpaper Accent", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("matrix_emerald" to "Lime", "nebula_cyan" to "Obsidian", "violet_pulse" to "Violet").forEach { (wp, label) ->
                            ZacCapsuleChip(label = label, selected = settings.wallpaperStyle == wp, onClick = { onUpdateString("wallpaper", wp) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Max Active Floating Windows: ${settings.maxActiveWindows}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4, 6).forEach { count ->
                            ZacCapsuleChip(label = "$count", selected = settings.maxActiveWindows == count, onClick = { onUpdateInt("max_windows", count) })
                        }
                    }
                }
            }

            // BYOK Secret & OAuth Setup Card (preserving all testTags and functionality)
            item {
                ZacPanelCard(borderColor = ZacLimeBorder) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = ZacLime)
                            Spacer(Modifier.width(8.dp))
                            Text("BYOK Secret & Key Setup", style = MaterialTheme.typography.titleSmall, color = ZacLime)
                        }
                        ZacStatusBadge(
                            if (byokSecrets.primaryByokSecret.isNotBlank()) "SAVED" else "SETUP",
                            if (byokSecrets.primaryByokSecret.isNotBlank()) ZacLime else ZacAmber
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Save your own API keys, secrets, and Google OAuth Client ID permanently in Android Keystore (AES-256-GCM)—persists across restarts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZacTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Primary Secret (${byokSecrets.primaryByokLabel}): ${ByokSecretStore.maskSecret(byokSecrets.primaryByokSecret)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (byokSecrets.primaryByokSecret.isNotBlank()) ZacLime else ZacTextSecondary
                    )
                    Text(
                        "Google OAuth Client ID: ${ByokSecretStore.maskSecret(byokSecrets.googleWebClientId)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (byokSecrets.googleWebClientId.isNotBlank()) ZacLime else ZacTextSecondary
                    )
                    Text(
                        "Google Web Client Secret: ${ByokSecretStore.maskSecret(byokSecrets.googleWebClientSecret)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (byokSecrets.googleWebClientSecret.isNotBlank()) ZacLime else ZacTextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = byokLabelDraft,
                        onValueChange = { byokLabelDraft = it },
                        label = { Text("BYOK Key Label (e.g. Gemini / OpenAI / Service)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = byokSecretDraft,
                        onValueChange = { byokSecretDraft = it },
                        label = { Text("BYOK Secret Value (Mandatory to Save)") },
                        placeholder = { Text("Paste or enter secret key value...") },
                        singleLine = true,
                        visualTransformation = if (showPrimarySecret) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPrimarySecret = !showPrimarySecret }) {
                                Icon(
                                    if (showPrimarySecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle Secret Visibility",
                                    tint = ZacLime
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_byok_secret_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onSaveByokPrimary(byokLabelDraft, byokSecretDraft)
                                .onSuccess {
                                    byokSecretDraft = ""
                                    byokFeedback = "OK: BYOK secret saved permanently in Keystore vault." to true
                                }
                                .onFailure { err ->
                                    byokFeedback = (err.message ?: "Secret value is required.") to false
                                }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ZacLime, contentColor = ZacDarkOnAccent),
                        modifier = Modifier.fillMaxWidth().testTag("settings_byok_ok_button")
                    ) { Text("OK — Save BYOK Secret Permanently", fontWeight = FontWeight.Bold) }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = oauthClientDraft,
                        onValueChange = { oauthClientDraft = it },
                        label = { Text("Google OAuth Web Client ID (Add Now or Later)") },
                        placeholder = { Text("xxxx.apps.googleusercontent.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_oauth_client_input")
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = oauthSecretDraft,
                        onValueChange = { oauthSecretDraft = it },
                        label = { Text("Google Web Client Secret (BYOK)") },
                        placeholder = { Text("GOCSPX-...") },
                        singleLine = true,
                        visualTransformation = if (showOauthSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showOauthSecret = !showOauthSecret }) {
                                Icon(
                                    if (showOauthSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle OAuth Secret Visibility",
                                    tint = ZacViolet
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("settings_oauth_secret_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                onSaveByokOAuth(oauthClientDraft, oauthSecretDraft)
                                    .onSuccess {
                                        oauthClientDraft = ""
                                        oauthSecretDraft = ""
                                        byokFeedback = "OK: Google Web Client ID & Secret saved permanently." to true
                                    }
                                    .onFailure { err ->
                                        byokFeedback = (err.message ?: "Enter a Google Client ID or Secret.") to false
                                    }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("settings_oauth_ok_button")
                        ) { Text("OK — Save Google Keys") }

                        OutlinedButton(
                            onClick = { onNavigate(ZacOsRoute.ByokSecrets) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("settings_open_byok_manager")
                        ) { Text("All Keys (${byokSecrets.customSecrets.size})") }
                    }
                    if (byokSecrets.googleWebClientId.isNotBlank() && settings.authMode != "GOOGLE_OAUTH") {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onLinkGoogleNow,
                            enabled = !authSession.isLoading,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().testTag("settings_link_google_button")
                        ) { Text(if (authSession.isLoading) "Connecting Google..." else "Link / Sign In with Google Account Now") }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onConfigurePattern,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().testTag("settings_configure_pattern_button")
                    ) {
                        Text(if (authSession.hasPatternConfigured) "Update Unlock Pattern" else "Set Unlock Pattern (Optional)")
                    }

                    byokFeedback?.let { (msg, ok) ->
                        Spacer(Modifier.height(6.dp))
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = if (ok) ZacLime else ZacCrimson)
                    }
                    authSession.statusNote?.let { note ->
                        Spacer(Modifier.height(4.dp))
                        Text(note, style = MaterialTheme.typography.bodySmall, color = ZacLime)
                    }
                    authSession.errorMessage?.let { err ->
                        Spacer(Modifier.height(4.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = ZacCrimson)
                    }
                }
            }

            // Modules & Recovery Navigation Rows
            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Videocam,
                    title = "Capture Studio Settings",
                    subtitle = "Screen recording resolution, FPS & gesture triggers",
                    iconTint = ZacLime,
                    onClick = { onNavigate(ZacOsRoute.CaptureSettings) },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ZacTextSecondary) }
                )
            }
            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Backup,
                    title = "Encrypted Backup & Restore",
                    subtitle = "PBKDF2 + AES-256-GCM workspace snapshots",
                    iconTint = ZacLime,
                    onClick = { onNavigate(ZacOsRoute.BackupRestore) },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ZacTextSecondary) }
                )
            }
            item {
                ZacSettingIconRow(
                    icon = Icons.Rounded.Healing,
                    title = "Error Recovery & Diagnostics",
                    subtitle = "Safe mode, session reset & layout restore",
                    iconTint = ZacAmber,
                    onClick = { onNavigate(ZacOsRoute.ErrorRecovery) },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ZacTextSecondary) }
                )
            }
            item {
                ZacSettingIconRow(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = "Logout & Switch Account",
                    subtitle = "Sign out of current profile (${settings.googleEmail})",
                    iconTint = ZacCrimson,
                    onClick = onLogout,
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ZacCrimson) }
                )
            }
        }
    }
}

@Composable
fun BackupRestoreScreen(
    backupManager: ZacOsBackupManager,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var passphrase by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var existingBackups by remember { mutableStateOf(ZacOsDirectories.backupDir(context).listFiles()?.toList().orEmpty()) }

    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && passphrase.length >= 6) {
            scope.launch {
                runCatching {
                    val bundle = backupManager.restoreFromUri(uri, passphrase)
                    status = "Restored ${bundle.workspaces.size} workspaces, ${bundle.notes.size} notes, ${bundle.savedLayouts.size} layouts."
                }.onFailure { status = "Restore failed: ${it.message}" }
            }
        } else if (uri != null) {
            status = "Enter your 6+ character backup passphrase first."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Encrypted Backup & Restore", subtitle = "Backup / PBKDF2 + AES-256-GCM", onBack = onBack)

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ZacPanelCard {
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Backup Passphrase (6+ chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val file = backupManager.createEncryptedBackup(passphrase)
                                        existingBackups = ZacOsDirectories.backupDir(context).listFiles()?.toList().orEmpty()
                                        status = "Encrypted backup created: ${file.name}"
                                    }.onFailure { status = "Backup failed: ${it.message}" }
                                }
                            },
                            enabled = passphrase.length >= 6,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Create Backup") }

                        OutlinedButton(
                            onClick = { restorePicker.launch(arrayOf("*/*")) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("Restore SAF") }
                    }
                    if (status.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(status, style = MaterialTheme.typography.bodySmall, color = ZacLime)
                    }
                }
            }

            items(existingBackups, key = { it.absolutePath }) { file ->
                ZacPanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.titleSmall)
                            Text("${file.length()} bytes", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                        }
                        ZacCapsuleChip(label = "Export", selected = true, onClick = { FileManagerEngine.shareFile(context, file) })
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorRecoveryScreen(
    onRestoreLastLayout: () -> Unit,
    onResetWindowPositions: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zacos_crash", android.content.Context.MODE_PRIVATE) }
    var unclean by remember { mutableStateOf(prefs.getBoolean("unclean_exit", false)) }
    var crashMsg by remember { mutableStateOf(prefs.getString("crash_msg", "No recent crash detected.") ?: "") }
    var status by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ZacScreenHeader("Error Recovery & Safe Mode", subtitle = "Diagnostics / Session integrity", onBack = onBack)

        ZacPanelCard(borderColor = if (unclean) ZacAmber else ZacLime) {
            Text(if (unclean) "Unclean Shutdown Detected" else "Environment Healthy", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(crashMsg, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
        }

        Button(
            onClick = {
                onRestoreLastLayout()
                status = "Restored last saved window layout."
            },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Restore Last Saved Layout") }

        OutlinedButton(
            onClick = {
                onResetWindowPositions()
                status = "Reset all internal window sessions."
            },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Reset All Floating Window Sessions") }

        OutlinedButton(
            onClick = {
                prefs.edit().putBoolean("unclean_exit", false).remove("crash_msg").apply()
                unclean = false
                crashMsg = "Diagnostics cleared."
                status = "Cleared recovery flag."
            },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Clear Recovery Flag") }

        if (status.isNotBlank()) Text(status, color = ZacLime)
    }
}

@Composable
fun ByokSecretsScreen(
    snapshot: ByokSecretsSnapshot,
    onSavePrimary: (String, String) -> Result<ByokSecretsSnapshot>,
    onClearPrimary: () -> Result<ByokSecretsSnapshot>,
    onSaveOAuth: (String, String) -> Result<ByokSecretsSnapshot>,
    onClearOAuth: () -> Result<ByokSecretsSnapshot>,
    onClearOAuthSecret: () -> Result<ByokSecretsSnapshot>,
    onUpsertCustom: (String?, String, String, String) -> Result<ByokSecretsSnapshot>,
    onDeleteCustom: (String) -> Result<ByokSecretsSnapshot>,
    onBack: () -> Unit
) {
    var primaryLabel by remember(snapshot.primaryByokLabel) { mutableStateOf(snapshot.primaryByokLabel) }
    var primaryValue by remember { mutableStateOf("") }
    var showPrimary by remember { mutableStateOf(false) }

    var oauthValue by remember { mutableStateOf("") }
    var oauthSecretValue by remember { mutableStateOf("") }
    var showOauth by remember { mutableStateOf(false) }

    var customName by remember { mutableStateOf("") }
    var customProvider by remember { mutableStateOf("Custom API") }
    var customValue by remember { mutableStateOf("") }
    var showCustomInput by remember { mutableStateOf(false) }

    var revealedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var feedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "BYOK Secrets Manager",
            subtitle = "Keystore / Permanent AES-256-GCM Storage",
            onBack = onBack
        )

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            feedback?.let { (msg, ok) ->
                item {
                    ZacPanelCard(borderColor = if (ok) ZacLime else ZacCrimson) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = if (ok) ZacLime else ZacCrimson)
                    }
                }
            }

            item {
                ZacPanelCard(borderColor = ZacLimeBorder) {
                    Text("Primary BYOK Secret Key", style = MaterialTheme.typography.titleSmall, color = ZacLime)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Stored: ${if (showPrimary && snapshot.primaryByokSecret.isNotBlank()) snapshot.primaryByokSecret else ByokSecretStore.maskSecret(snapshot.primaryByokSecret)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (snapshot.primaryByokSecret.isNotBlank()) ZacLime else ZacTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = primaryLabel,
                        onValueChange = { primaryLabel = it },
                        label = { Text("Key Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = primaryValue,
                        onValueChange = { primaryValue = it },
                        label = { Text("New BYOK Secret Value (Mandatory)") },
                        singleLine = true,
                        visualTransformation = if (showPrimary) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPrimary = !showPrimary }) {
                                Icon(if (showPrimary) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Reveal", tint = ZacLime)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("byok_mgr_primary_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSavePrimary(primaryLabel, primaryValue)
                                    .onSuccess {
                                        primaryValue = ""
                                        feedback = "OK: Primary BYOK secret saved permanently." to true
                                    }
                                    .onFailure { err ->
                                        feedback = (err.message ?: "Secret value is required.") to false
                                    }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("byok_mgr_primary_ok")
                        ) { Text("OK — Save Permanently") }
                        if (snapshot.primaryByokSecret.isNotBlank()) {
                            OutlinedButton(onClick = {
                                onClearPrimary()
                                feedback = "Primary BYOK secret cleared." to true
                            }, shape = CircleShape) { Text("Clear") }
                        }
                    }
                }
            }

            item {
                ZacPanelCard(borderColor = ZacViolet.copy(alpha = 0.5f)) {
                    Text("Google OAuth Web Client ID & Secret", style = MaterialTheme.typography.titleSmall, color = ZacViolet)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Client ID: ${if (showOauth && snapshot.googleWebClientId.isNotBlank()) snapshot.googleWebClientId else ByokSecretStore.maskSecret(snapshot.googleWebClientId)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (snapshot.googleWebClientId.isNotBlank()) ZacLime else ZacTextSecondary
                    )
                    Text(
                        "Client Secret: ${if (showOauth && snapshot.googleWebClientSecret.isNotBlank()) snapshot.googleWebClientSecret else ByokSecretStore.maskSecret(snapshot.googleWebClientSecret)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (snapshot.googleWebClientSecret.isNotBlank()) ZacLime else ZacTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = oauthValue,
                        onValueChange = { oauthValue = it },
                        label = { Text("Google OAuth 2.0 Web Client ID") },
                        singleLine = true,
                        visualTransformation = if (showOauth) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showOauth = !showOauth }) {
                                Icon(if (showOauth) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Reveal", tint = ZacViolet)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = oauthSecretValue,
                        onValueChange = { oauthSecretValue = it },
                        label = { Text("Google Web Client Secret") },
                        singleLine = true,
                        visualTransformation = if (showOauth) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSaveOAuth(oauthValue, oauthSecretValue)
                                    .onSuccess {
                                        oauthValue = ""
                                        oauthSecretValue = ""
                                        feedback = "OK: Google Web Client ID/Secret saved permanently." to true
                                    }
                                    .onFailure { err ->
                                        feedback = (err.message ?: "Enter Client ID or Client Secret.") to false
                                    }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) { Text("OK — Save Permanently") }
                        if (snapshot.googleWebClientId.isNotBlank() || snapshot.googleWebClientSecret.isNotBlank()) {
                            OutlinedButton(onClick = {
                                onClearOAuth()
                                onClearOAuthSecret()
                                feedback = "Google OAuth credentials cleared." to true
                            }, shape = CircleShape) { Text("Clear") }
                        }
                    }
                }
            }

            item {
                ZacPanelCard {
                    Text("Add Custom BYOK Secret", style = MaterialTheme.typography.titleSmall, color = ZacLime)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Key Name (e.g. OPENAI_API_KEY)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customProvider,
                        onValueChange = { customProvider = it },
                        label = { Text("Provider / Service") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customValue,
                        onValueChange = { customValue = it },
                        label = { Text("Secret Value (Mandatory)") },
                        singleLine = true,
                        visualTransformation = if (showCustomInput) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showCustomInput = !showCustomInput }) {
                                Icon(if (showCustomInput) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Reveal", tint = ZacLime)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onUpsertCustom(null, customName, customProvider, customValue)
                                .onSuccess {
                                    customName = ""
                                    customValue = ""
                                    feedback = "OK: Custom BYOK secret saved permanently." to true
                                }
                                .onFailure { err ->
                                    feedback = (err.message ?: "Name and secret value are required.") to false
                                }
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("OK — Save Custom Secret Permanently") }
                }
            }

            items(snapshot.customSecrets, key = { it.id }) { entry ->
                val revealed = entry.id in revealedIds
                ZacPanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(entry.keyName, style = MaterialTheme.typography.titleSmall)
                                ZacStatusBadge(entry.provider, ZacLime)
                            }
                            Text(
                                if (revealed) entry.secretValue else ByokSecretStore.maskSecret(entry.secretValue),
                                style = MaterialTheme.typography.bodySmall,
                                color = ZacTextSecondary
                            )
                        }
                        ZacCircleIconButton(
                            icon = if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Reveal Secret",
                            onClick = { revealedIds = if (revealed) revealedIds - entry.id else revealedIds + entry.id },
                            size = 34.dp,
                            iconSize = 17.dp,
                            tint = ZacLime
                        )
                        Spacer(Modifier.width(6.dp))
                        ZacCircleIconButton(
                            icon = Icons.Rounded.Delete,
                            contentDescription = "Delete Secret",
                            onClick = {
                                onDeleteCustom(entry.id)
                                feedback = "Deleted ${entry.keyName}." to true
                            },
                            size = 34.dp,
                            iconSize = 17.dp,
                            tint = ZacCrimson
                        )
                    }
                }
            }
        }
    }
}
