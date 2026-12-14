package com.example.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.monitoring.SystemTelemetrySnapshot
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacBlue
import com.example.ui.theme.ZacBorder
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacDarkOnAccent
import com.example.ui.theme.ZacLime
import com.example.ui.theme.ZacSurface
import com.example.ui.theme.ZacSurfaceElevated
import com.example.ui.theme.ZacTextMuted
import com.example.ui.theme.ZacTextPrimary
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import com.example.ui.theme.ZacWhitePill
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ZacAppIconVisual(
    val topColor: Color,
    val bottomColor: Color,
    val glyphColor: Color = Color.White
)

@Composable
fun ZacWallpaperBackground(
    wallpaperStyle: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val accent = when (wallpaperStyle) {
        "matrix_emerald" -> ZacLime
        "violet_pulse" -> ZacViolet
        "amber_circuit" -> ZacAmber
        "cobalt_grid" -> ZacBlue
        "obsidian_slate" -> Color(0xFF475063)
        "deep_void" -> Color(0xFF151820)
        else -> ZacLime
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.maxDimension * 0.52f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF232936).copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.85f),
                    radius = size.maxDimension * 0.48f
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
    backgroundColor: Color = ZacSurface.copy(alpha = 0.96f),
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(backgroundColor)
        .border(1.dp, borderColor, shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseModifier.padding(14.dp),
        content = content
    )
}

@Composable
fun ZacCircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 18.dp,
    containerColor: Color = ZacSurfaceElevated,
    borderColor: Color = ZacBorder,
    tint: Color = ZacTextPrimary,
    showDot: Boolean = false
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(ZacLime)
                    .border(1.5.dp, ZacBgPrimary, CircleShape)
            )
        }
    }
}

@Composable
fun ZacCapsuleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    selectedBg: Color = ZacWhitePill,
    selectedText: Color = ZacDarkOnAccent
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) selectedBg else ZacSurface)
            .border(1.dp, if (selected) selectedBg else ZacBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) selectedText else ZacTextSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) selectedText else ZacTextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun ZacSegmentedCapsuleBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(ZacBgSecondary)
            .border(1.dp, ZacBorder, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (selected) ZacWhitePill else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) ZacDarkOnAccent else ZacTextSecondary,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ZacLimeBarMetric(
    label: String,
    valueLabel: String,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0.08f, 1f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ZacTextSecondary,
            modifier = Modifier.width(86.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(26.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ZacBgSecondary)
                .border(1.dp, ZacBorder, RoundedCornerShape(10.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ZacLime),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZacDarkOnAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }
    }
}

@Composable
fun ZacScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!subtitle.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = ZacTextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZacTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                ZacCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    iconSize = 19.dp,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .testTag("screen_back_button")
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = ZacTextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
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
    onPanicLock: () -> Unit,
    windowCount: Int = 0,
    onOpenWindows: () -> Unit = {}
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: ZacOS Emblem + White Workspace Pill (exact match to Workspace UI screenshot)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.zacos_logo_icon),
                    contentDescription = "ZacOS Logo",
                    modifier = Modifier
                        .size(28.dp)
                        .clickable(onClick = onOpenWorkspaceSwitcher)
                )
                Surface(
                    color = ZacWhitePill,
                    shape = CircleShape,
                    modifier = Modifier
                        .clickable(onClick = onOpenWorkspaceSwitcher)
                        .testTag("top_workspace_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = "Switch Workspace",
                            tint = ZacDarkOnAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = workspaceName,
                            style = MaterialTheme.typography.titleSmall,
                            color = ZacDarkOnAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Right: Lime Tab Counter Circle + Circular Action Buttons (matching Screenshot 1 & 3)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isRecordingActive) {
                    ZacStatusBadge("REC", ZacCrimson)
                }
                if (isFirewallActive) {
                    ZacStatusBadge("VPN", ZacLime)
                }

                // Acid Lime Tab Counter Circle Badge
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ZacLime)
                        .clickable(onClick = onOpenWindows)
                        .testTag("top_tab_count_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(21.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.8.dp, ZacDarkOnAccent, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = windowCount.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = ZacDarkOnAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                ZacCircleIconButton(
                    icon = Icons.Rounded.NotificationsNone,
                    contentDescription = "Routines & Focus",
                    onClick = onOpenRoutines,
                    size = 38.dp,
                    iconSize = 18.dp,
                    showDot = true
                )
                ZacCircleIconButton(
                    icon = Icons.Rounded.Lock,
                    contentDescription = "Lock ZacOS",
                    onClick = onPanicLock,
                    size = 38.dp,
                    iconSize = 17.dp,
                    tint = ZacAmber,
                    modifier = Modifier.testTag("panic_lock_button")
                )
                ZacCircleIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                    size = 38.dp,
                    iconSize = 18.dp,
                    modifier = Modifier.testTag("top_settings_button")
                )
            }
        }

        // Breadcrumb + Live Telemetry Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ZacTextSecondary, modifier = Modifier.size(14.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(workspaceAccent)
                )
                Text(
                    text = "Workspace  /  $workspaceName",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZacTextSecondary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$nowText • $dateText",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZacTextMuted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ZacSurface)
                        .border(1.dp, ZacBorder, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = telemetry.networkLabel,
                        tint = if (telemetry.networkLabel == "Offline") ZacCrimson else ZacLime,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(telemetry.networkLabel, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery",
                        tint = if (telemetry.batteryPercent <= 20) ZacAmber else ZacLime,
                        modifier = Modifier.size(12.dp)
                    )
                    Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelSmall, color = ZacTextPrimary)
                }
            }
        }
    }
}

@Composable
fun ZacStatusBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.65f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ZacCommandSearchPill(
    placeholder: String = "Search apps, files, or command...",
    onClick: () -> Unit
) {
    Surface(
        color = ZacSurface,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ZacBorder, CircleShape)
            .clickable(onClick = onClick)
            .testTag("universal_command_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = "Command Bar", tint = ZacTextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = ZacTextSecondary, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ZacSurfaceElevated)
                    .border(1.dp, ZacBorder, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text("⌘", style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ZacMiniAppGlyph(
    icon: ImageVector,
    visual: ZacAppIconVisual,
    iconStyle: String = "neon_squircle",
    tileSize: Dp = 48.dp,
    glyphSize: Dp = 24.dp,
    contentDescription: String? = null
) {
    val shape = when (iconStyle) {
        "circle" -> CircleShape
        "sharp_frame" -> RoundedCornerShape(8.dp)
        else -> RoundedCornerShape((tileSize.value * 0.28f).dp)
    }
    Box(
        modifier = Modifier
            .size(tileSize)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(visual.topColor, visual.bottomColor)))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = visual.glyphColor,
            modifier = Modifier.size(glyphSize)
        )
    }
}

@Composable
fun ZacAppIconTile(
    label: String,
    icon: ImageVector,
    visual: ZacAppIconVisual,
    iconStyle: String = "neon_squircle",
    tileSize: Dp = 48.dp,
    showLabel: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(4.dp)
    ) {
        ZacMiniAppGlyph(
            icon = icon,
            visual = visual,
            iconStyle = iconStyle,
            tileSize = tileSize,
            glyphSize = (tileSize.value * 0.50f).dp,
            contentDescription = label
        )
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ZacTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ZacAndroidAppIconTile(
    label: String,
    bitmap: androidx.compose.ui.graphics.ImageBitmap?,
    iconStyle: String = "neon_squircle",
    tileSize: Dp = 48.dp,
    showLabel: Boolean = true,
    isPinned: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = when (iconStyle) {
        "circle" -> CircleShape
        "sharp_frame" -> RoundedCornerShape(8.dp)
        else -> RoundedCornerShape((tileSize.value * 0.28f).dp)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier.size(tileSize),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(ZacSurfaceElevated)
                    .border(1.dp, ZacBorder, shape),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = label,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = label,
                        tint = ZacLime,
                        modifier = Modifier.size((tileSize.value * 0.48f).dp)
                    )
                }
            }
            if (isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(ZacLime)
                        .border(1.5.dp, ZacBgPrimary, CircleShape)
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ZacTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun ZacSettingIconRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color = ZacTextPrimary,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ZacSurface)
            .border(1.dp, ZacBorder, RoundedCornerShape(16.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ZacSurfaceElevated)
                .border(1.dp, ZacBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ZacTextPrimary, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
            }
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

@Composable
fun ZacMemoryFirewallChart(
    bars: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = bars.size.coerceAtLeast(1)
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
        val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        bars.forEachIndexed { idx, value ->
            val clamped = value.coerceIn(0.12f, 1f)
            val h = size.height * clamped
            val x = idx * (barWidth + gap)
            val y = size.height - h
            val isLimeZone = idx >= (count * 0.65f).toInt()
            val barColor = when {
                idx >= (count * 0.80f).toInt() -> ZacLime
                isLimeZone -> ZacLime.copy(alpha = 0.68f)
                else -> Color(0xFF434A59)
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = radius
            )
        }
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
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            color = color,
            trackColor = ZacBgSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}
