package com.example.firewall

import android.app.Activity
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.ConnectionLogEntity
import com.example.database.FirewallRuleEntity
import com.example.database.ZacOsSettingsState
import com.example.monitoring.SystemTelemetry
import com.example.ui.theme.ZacAmber
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacTextSecondary

@Composable
fun FirewallScreen(
    controller: FirewallController,
    settings: ZacOsSettingsState,
    rules: List<FirewallRuleEntity>,
    logs: List<ConnectionLogEntity>,
    activeWorkspaceId: String,
    onToggleRule: (FirewallRuleEntity) -> Unit,
    onSaveBlockedDomains: (String) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onClearLogs: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val fwState by controller.state.collectAsState()
    val telemetry = remember { SystemTelemetry.collect(context) }
    var domainInput by remember(settings.blockedDomainsCsv) { mutableStateOf(settings.blockedDomainsCsv) }

    val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            controller.startVpnService()
        }
    }

    LaunchedEffect(activeWorkspaceId) {
        controller.syncInstalledAppsToRules(activeWorkspaceId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZacBgPrimary)
            .safeDrawingPadding()
    ) {
        ZacScreenHeader(
            title = "ZacOS Network Firewall",
            subtitle = "Local Android VpnService • Zero external server routing",
            onBack = onBack
        )

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ZacPanelCard(borderColor = if (fwState.isRunning) ZacEmerald else ZacCyan.copy(alpha = 0.45f)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(if (fwState.isRunning) "Firewall Tunnel Active" else "Firewall Stopped", style = MaterialTheme.typography.titleMedium)
                            Text("TUN Bytes: TX ${SystemTelemetry.formatBytes(fwState.totalTxBytes)} • Net: ${telemetry.networkLabel}", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                            if (telemetry.isMetered) {
                                Text("Metered connection warning: cellular/metered network active.", style = MaterialTheme.typography.labelSmall, color = ZacAmber)
                            }
                        }
                        Button(
                            onClick = {
                                if (fwState.isRunning) {
                                    controller.stopVpnService()
                                } else {
                                    val prep = controller.prepareVpnIntent()
                                    if (prep != null) vpnLauncher.launch(prep) else controller.startVpnService()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (fwState.isRunning) ZacCrimson else ZacEmerald,
                                contentColor = ZacBgPrimary
                            )
                        ) { Text(if (fwState.isRunning) "Stop" else "Start VPN") }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Android supports one active VPN tunnel device-wide; workspace profiles update ruleset policy when switched.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZacTextSecondary
                    )
                }
            }

            item {
                ZacPanelCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Wi-Fi-Only Workspace Preference", style = MaterialTheme.typography.titleSmall)
                            Text("Flag metered cellular connections", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                        Switch(checked = settings.firewallWifiOnly, onCheckedChange = onToggleWifiOnly)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = { Text("Local Blocked DNS Domains (comma-separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { onSaveBlockedDomains(domainInput) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Apply DNS Filter List")
                    }
                }
            }

            item {
                Text("Per-App Allowlist / Blocklist (${rules.size})", style = MaterialTheme.typography.titleSmall, color = ZacCyan)
            }

            items(rules.take(40), key = { it.packageName }) { rule ->
                ZacPanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.appLabel, style = MaterialTheme.typography.titleSmall)
                            Text(rule.packageName, style = MaterialTheme.typography.labelSmall, color = ZacTextSecondary)
                        }
                        ZacStatusBadge(if (rule.isBlocked) "BLOCKED" else "ALLOWED", if (rule.isBlocked) ZacCrimson else ZacEmerald)
                        Switch(
                            checked = !rule.isBlocked,
                            onCheckedChange = { allowed -> onToggleRule(rule.copy(isBlocked = !allowed)) }
                        )
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Connection & DNS Logs (${logs.size})", style = MaterialTheme.typography.titleSmall, color = ZacCyan)
                    OutlinedButton(onClick = onClearLogs) { Text("Clear") }
                }
            }

            items(logs.take(25), key = { it.id }) { log ->
                ZacPanelCard {
                    Text("${log.protocol} • ${log.destinationHost}:${log.port}", style = MaterialTheme.typography.bodySmall)
                    Text("${log.action} • ${log.packageName}", style = MaterialTheme.typography.labelSmall, color = if (log.action.contains("BLOCK")) ZacCrimson else ZacEmerald)
                }
            }
        }
    }
}
