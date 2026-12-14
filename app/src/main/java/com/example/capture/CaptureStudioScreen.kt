package com.example.capture

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.CaptureRecordEntity
import com.example.database.ZacOsDirectories
import com.example.database.ZacOsSettingsState
import com.example.filemanager.FileManagerEngine
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CaptureStudioScreen(
    controller: CaptureController,
    settings: ZacOsSettingsState,
    captures: List<CaptureRecordEntity>,
    activeWorkspaceId: String,
    onEditScreenshot: (String) -> Unit,
    onEncryptCapture: (File) -> Unit,
    onDeleteCapture: (CaptureRecordEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExplorerCaptures: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val state by controller.state.collectAsState()
    var filterCat by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    var countdownRemaining by remember { mutableStateOf(0) }
    var pendingMode by remember { mutableStateOf("RECORD") }

    val mediaProjLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && res.data != null) {
            if (pendingMode == "SHOT") {
                controller.startMediaProjectionScreenshot(res.resultCode, res.data!!, activeWorkspaceId)
            } else {
                controller.startMediaProjectionRecording(
                    resultCode = res.resultCode,
                    data = res.data!!,
                    resolution = settings.captureResolution,
                    fps = settings.captureFps,
                    recordMic = settings.captureRecordMic,
                    workspaceId = activeWorkspaceId
                )
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            pendingMode = "RECORD"
            mediaProjLauncher.launch(controller.createMediaProjectionIntent())
        }
    }

    val filtered = captures.filter { rec ->
        (filterCat == "All" || rec.category == filterCat) &&
            (search.isBlank() || rec.title.contains(search, ignoreCase = true))
    }
    val totalUsed = captures.sumOf { it.sizeBytes }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "Capture Studio",
            subtitle = "${captures.size} captures • ${SystemTelemetry.formatBytes(totalUsed)}",
            onBack = onBack
        ) {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Capture Settings", tint = ZacCyan)
            }
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ZacPanelCard(borderColor = if (state.isRecording) ZacCrimson else ZacCyan.copy(alpha = 0.6f)) {
                    Text("Buttonless Capture Controls", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Respects FLAG_SECURE & Android 10 playback restrictions. Always requires system projection consent for full-device capture.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZacTextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    if (countdownRemaining > 0) {
                        Text("Starting in ${countdownRemaining}s...", style = MaterialTheme.typography.titleLarge, color = ZacAmber)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                scope.launch {
                                    controller.captureInternalViewScreenshot(view, activeWorkspaceId)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ZacCyan, contentColor = ZacBgPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CameraAlt, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ZacOS Shot")
                        }
                        OutlinedButton(
                            onClick = {
                                pendingMode = "SHOT"
                                mediaProjLauncher.launch(controller.createMediaProjectionIntent())
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Full Screen") }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.isRecording) {
                        val sec = state.elapsedMs / 1000L
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            ZacStatusBadge("REC %02d:%02d".format(sec / 60, sec % 60), ZacCrimson)
                            OutlinedButton(onClick = { if (state.isPaused) controller.resumeRecording() else controller.pauseRecording() }) {
                                Text(if (state.isPaused) "Resume" else "Pause")
                            }
                            Button(
                                onClick = { controller.stopRecording() },
                                colors = ButtonDefaults.buttonColors(containerColor = ZacCrimson)
                            ) { Text("Stop") }
                        }
                    } else {
                        Button(
                            onClick = {
                                scope.launch {
                                    if (settings.captureCountdownSec > 0) {
                                        for (s in settings.captureCountdownSec downTo 1) {
                                            countdownRemaining = s
                                            delay(1000L)
                                        }
                                        countdownRemaining = 0
                                    }
                                    if (settings.captureRecordMic && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        pendingMode = "RECORD"
                                        mediaProjLauncher.launch(controller.createMediaProjectionIntent())
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ZacCrimson),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Videocam, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Recording (${settings.captureResolution} • ${settings.captureFps} FPS)")
                        }
                    }
                    state.errorMessage?.let { err ->
                        Spacer(Modifier.height(6.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = ZacCrimson)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search Capture Library") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        items(listOf("All", "Screenshots", "Recordings", "Edited")) { cat ->
                            FilterChip(selected = filterCat == cat, onClick = { filterCat = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedButton(onClick = { onOpenExplorerCaptures(ZacOsDirectories.capturesDir(context).absolutePath) }) {
                        Text("Explorer")
                    }
                }
            }

            items(filtered, key = { it.id }) { rec ->
                val f = File(rec.filePath)
                ZacPanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (rec.mimeType.startsWith("image/") && f.exists()) {
                            AsyncImage(
                                model = f,
                                contentDescription = rec.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall)
                            Text("${rec.category} • ${SystemTelemetry.formatBytes(rec.sizeBytes)} • ${rec.workspaceId}", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                        }
                        if (rec.mimeType.startsWith("image/") && f.exists()) {
                            IconButton(onClick = { onEditScreenshot(rec.filePath) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Screenshot", tint = ZacCyan)
                            }
                        }
                        if (f.exists()) {
                            IconButton(onClick = { FileManagerEngine.shareFile(context, f) }) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = ZacEmerald)
                            }
                            IconButton(onClick = { onEncryptCapture(f) }) {
                                Icon(Icons.Default.Lock, contentDescription = "Move to Vault", tint = ZacAmber)
                            }
                        }
                        IconButton(onClick = { onDeleteCapture(rec) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ZacCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CaptureSettingsScreen(
    settings: ZacOsSettingsState,
    onTogglePref: (String, Boolean) -> Unit,
    onUpdateInt: (String, Int) -> Unit,
    onUpdateString: (String, String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Capture Studio Settings", subtitle = "Gestures, Bubble & Recording Quality", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ZacPanelCard {
                    Text("Triggers & Floating Controls", style = MaterialTheme.typography.titleSmall, color = ZacCyan)
                    ToggleLine("Floating Capture Bubble", settings.captureBubbleVisible) { onTogglePref("c_bubble", it) }
                    ToggleLine("Three-Finger Swipe Down Screenshot", settings.gestureThreeFingerShot) { onTogglePref("g_3f_shot", it) }
                    ToggleLine("Three-Finger Hold Capture Menu", settings.gestureThreeFingerHoldCapture) { onTogglePref("g_3f_hold", it) }
                    ToggleLine("Upper-Corner Swipe Screenshot", settings.gestureUpperCornerShot) { onTogglePref("g_corner", it) }
                }
            }
            item {
                ZacPanelCard {
                    Text("Video Quality & Audio", style = MaterialTheme.typography.titleSmall, color = ZacViolet)
                    Spacer(Modifier.height(6.dp))
                    Text("Resolution", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720p", "1080p").forEach { res ->
                            FilterChip(selected = settings.captureResolution == res, onClick = { onUpdateString("c_res", res) }, label = { Text(res) })
                        }
                    }
                    Text("Frame Rate", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60).forEach { fps ->
                            FilterChip(selected = settings.captureFps == fps, onClick = { onUpdateInt("c_fps", fps) }, label = { Text("$fps FPS") })
                        }
                    }
                    Text("Countdown Timer", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 3, 5).forEach { sec ->
                            FilterChip(selected = settings.captureCountdownSec == sec, onClick = { onUpdateInt("c_countdown", sec) }, label = { Text("${sec}s") })
                        }
                    }
                    ToggleLine("Record Microphone Audio", settings.captureRecordMic) { onTogglePref("c_mic", it) }
                    ToggleLine("Internal Playback Audio (Android 10+)", settings.captureRecordInternalAudio) { onTogglePref("c_internal", it) }
                }
            }
        }
    }
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
