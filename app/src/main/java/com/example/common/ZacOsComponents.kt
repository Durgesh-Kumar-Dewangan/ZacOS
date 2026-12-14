package com.example.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.monitoring.SystemTelemetrySnapshot
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBlue
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ZacWallpaperBackground(
    wallpaperStyle: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val accent = when (wallpaperStyle) {
        "matrix_emerald" -> ZacEmerald
        "violet_pulse" -> ZacViolet
        "amber_circuit" -> ZacAmber
        "cobalt_grid" -> ZacBlue
        "obsidian_slate" -> Color(0xFF4C5675)
        "deep_void" -> Color(0xFF1A2035)
        else -> ZacCyan
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.14f),
                    radius = size.maxDimension * 0.55f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(ZacViolet.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.82f),
                    radius = size.maxDimension * 0.50f
                )
            )
        }
        content()
    }
}

@Composable
fun ZacPanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ZacBorder,
    backgroundColor: Color = ZacSurface.copy(alpha = 0.92f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val baseModifier = modifier
        .clip(RoundedCornerShape(18.dp))
        .background(backgroundColor)
        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseModifier.padding(14.dp),
        content = content
    )
}

@Composable
fun ZacScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("screen_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ZacCyan)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = ZacTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZacTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

@Composable
fun ZacTopSystemBar(
    workspaceName: String,
    workspaceAccent: Color,
    telemetry: SystemTelemetrySnapshot,
    isFirewallActive: Boolean,
    isRecordingActive: Boolean,
    onOpenWorkspaceSwitcher: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenSettings: () -> Unit,
    onPanicLock: () -> Unit
) {
    var nowText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            val now = Date()
            nowText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            dateText = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
            delay(15_000L)
        }
    }

    Surface(
        color = ZacBgSecondary.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ZacBorder, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(workspaceAccent)
                )
                Column(modifier = Modifier.clickable(onClick = onOpenWorkspaceSwitcher).testTag("top_workspace_pill")) {
                    Text(
                        text = workspaceName,
                        style = MaterialTheme.typography.titleSmall,
                        color = ZacTextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "$nowText • $dateText",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZacTextSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isRecordingActive) {
                    ZacStatusBadge("REC", ZacCrimson)
                }
                if (isFirewallActive) {
                    ZacStatusBadge("VPN", ZacEmerald)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ZacSurfaceElevated)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = telemetry.networkLabel,
                        tint = if (telemetry.networkLabel == "Offline") ZacCrimson else ZacCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(telemetry.networkLabel, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                        contentDescription = "Battery",
                        tint = if (telemetry.batteryPercent <= 20) ZacAmber else ZacEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelSmall, color = ZacTextPrimary)
                }

                IconButton(onClick = onOpenRoutines, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Notifications, contentDescription = "Routines & Focus", tint = ZacTextSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onPanicLock, modifier = Modifier.size(34.dp).testTag("panic_lock_button")) {
                    Icon(Icons.Default.Lock, contentDescription = "Lock ZacOS", tint = ZacAmber, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp).testTag("top_settings_button")) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = ZacCyan, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun ZacStatusBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.2f))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ZacCommandSearchPill(
    placeholder: String = "Search apps, files, or run ZacOS command...",
    onClick: () -> Unit
) {
    Surface(
        color = ZacSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ZacBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("universal_command_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = "Command Bar", tint = ZacCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = ZacTextSecondary, modifier = Modifier.weight(1f))
            ZacStatusBadge("⌘ CMD", ZacViolet)
        }
    }
}

@Composable
fun ZacAppIconTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    iconStyle: String = "neon_squircle",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = when (iconStyle) {
        "circle" -> CircleShape
        "sharp_frame" -> RoundedCornerShape(8.dp)
        else -> RoundedCornerShape(16.dp)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.28f), ZacSurfaceElevated)
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.6f), shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ZacTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ZacResourceBar(
    label: String,
    valueLabel: String,
    fraction: Float,
    color: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = ZacTextPrimary)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            color = color,
            trackColor = ZacBgPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}
