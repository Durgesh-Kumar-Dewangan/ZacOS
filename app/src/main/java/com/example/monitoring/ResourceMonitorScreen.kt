package com.example.monitoring

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.common.ZacPanelCard
import com.example.common.ZacResourceBar
import com.example.common.ZacScreenHeader
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet

@Composable
fun ResourceMonitorScreen(
    activeWindowCount: Int,
    maxWindowLimit: Int,
    linuxStatus: String,
    vmRunningCount: Int,
    firewallRunning: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val snap = remember(tick) { SystemTelemetry.collect(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader("Resource Monitor", subtitle = "Real-time hardware & ZacOS telemetry", onBack = onBack) {
            OutlinedButton(onClick = { tick++ }) { Text("Refresh") }
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ZacPanelCard {
                    Text("Memory & CPU", style = MaterialTheme.typography.titleMedium, color = ZacCyan)
                    Spacer(Modifier.height(8.dp))
                    val ramFrac = if (snap.totalRamMb > 0) snap.usedRamMb.toFloat() / snap.totalRamMb else 0f
                    ZacResourceBar(
                        label = "System RAM (${if (snap.lowMemory) "LOW MEMORY" else "Healthy"})",
                        valueLabel = "${snap.usedRamMb} / ${snap.totalRamMb} MB",
                        fraction = ramFrac,
                        color = if (snap.lowMemory) ZacCrimson else ZacCyan
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("CPU Cores: ${snap.cpuCores} • Primary ABI: ${snap.cpuAbi}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Text("SoC / Hardware: ${snap.cpuHardware}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Text("OS: ${snap.androidVersion}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                }
            }

            item {
                ZacPanelCard {
                    Text("Storage & Battery", style = MaterialTheme.typography.titleMedium, color = ZacEmerald)
                    Spacer(Modifier.height(8.dp))
                    val usedStorage = (snap.totalStorageGb - snap.freeStorageGb).coerceAtLeast(0f)
                    val storageFrac = if (snap.totalStorageGb > 0f) usedStorage / snap.totalStorageGb else 0f
                    ZacResourceBar(
                        label = "App/Internal Storage",
                        valueLabel = "${"%.2f".format(snap.freeStorageGb)} GB free / ${"%.2f".format(snap.totalStorageGb)} GB",
                        fraction = storageFrac,
                        color = ZacEmerald
                    )
                    Spacer(Modifier.height(8.dp))
                    ZacResourceBar(
                        label = "Battery (${if (snap.isCharging) "Charging" else "Discharging"} • ${snap.batteryTempC}°C)",
                        valueLabel = "${snap.batteryPercent}%",
                        fraction = snap.batteryPercent / 100f,
                        color = if (snap.batteryPercent <= 20) ZacAmber else ZacEmerald
                    )
                }
            }

            item {
                ZacPanelCard {
                    Text("ZacOS Subsystems & Network", style = MaterialTheme.typography.titleMedium, color = ZacViolet)
                    Spacer(Modifier.height(6.dp))
                    Text("Active Internal Windows: $activeWindowCount / $maxWindowLimit (auto-hibernation enforced)", style = MaterialTheme.typography.bodySmall)
                    Text("Debian Userspace Status: $linuxStatus", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Text("Running Virtual Machines: $vmRunningCount", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Text("Local Firewall VPN: ${if (firewallRunning) "Active" else "Stopped"}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Text("Network: ${snap.networkLabel} (Metered=${snap.isMetered})", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                    Text("Device TrafficStats: RX ${SystemTelemetry.formatBytes(snap.rxBytes)} • TX ${SystemTelemetry.formatBytes(snap.txBytes)}", style = MaterialTheme.typography.labelSmall, color = ZacCyan)
                }
            }
        }
    }
}
