package com.example.capture

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurfaceElevated
import kotlin.math.roundToInt

@Composable
fun FloatingCaptureBubble(
    captureState: CaptureUiState,
    onTakeScreenshot: () -> Unit,
    onStartRecording: () -> Unit,
    onPauseRecording: () -> Unit,
    onResumeRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onOpenCaptureStudio: () -> Unit,
    onOpenCaptureSettings: () -> Unit,
    onOpenEditorLatest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(240f) }
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    offsetX = (offsetX + drag.x).coerceAtLeast(0f)
                    offsetY = (offsetY + drag.y).coerceAtLeast(0f)
                }
            },
        horizontalAlignment = Alignment.Start
    ) {
        if (captureState.isRecording) {
            Surface(
                color = ZacBgSecondary.copy(alpha = 0.96f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .border(1.5.dp, ZacCrimson, RoundedCornerShape(24.dp))
                    .testTag("recording_floating_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(ZacCrimson))
                    val sec = captureState.elapsedMs / 1000L
                    Text("%02d:%02d".format(sec / 60, sec % 60), style = MaterialTheme.typography.labelLarge)
                    IconButton(
                        onClick = { if (captureState.isPaused) onResumeRecording() else onPauseRecording() },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (captureState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Pause/Resume",
                            tint = ZacCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onStopRecording, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop Recording", tint = ZacCrimson, modifier = Modifier.size(18.dp))
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ZacSurfaceElevated.copy(alpha = 0.92f))
                    .border(1.5.dp, ZacCyan.copy(alpha = 0.75f), CircleShape)
                    .clickable { expanded = !expanded }
                    .testTag("floating_capture_bubble"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = "Capture Bubble", tint = ZacCyan, modifier = Modifier.size(22.dp))
            }

            AnimatedVisibility(visible = expanded) {
                Surface(
                    color = ZacBgSecondary.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .border(1.dp, ZacBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BubbleMenuRow(Icons.Default.CameraAlt, "Screenshot", ZacCyan) { expanded = false; onTakeScreenshot() }
                        BubbleMenuRow(Icons.Default.Videocam, "Record Screen", ZacCrimson) { expanded = false; onStartRecording() }
                        BubbleMenuRow(Icons.Default.VideoLibrary, "Capture Library", ZacEmerald) { expanded = false; onOpenCaptureStudio() }
                        BubbleMenuRow(Icons.Default.Edit, "Quick Editor", ZacCyan) { expanded = false; onOpenEditorLatest() }
                        BubbleMenuRow(Icons.Default.Settings, "Capture Settings", ZacCyan) { expanded = false; onOpenCaptureSettings() }
                        BubbleMenuRow(Icons.Default.Close, "Collapse", ZacCrimson) { expanded = false }
                    }
                }
            }
        }
    }
}

@Composable
private fun BubbleMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
