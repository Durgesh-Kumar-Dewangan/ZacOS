package com.example.firewall

import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.core.content.ContextCompat
import com.example.database.FirewallRuleEntity
import com.example.database.ZacOsDatabase
import com.example.database.ZacOsPreferences
import com.example.launcher.queryInstalledLauncherApps
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class FirewallUiState(
    val isRunning: Boolean = false,
    val totalTxBytes: Long = 0L,
    val totalRxBytes: Long = 0L
)

class FirewallController(
    private val context: Context,
    private val db: ZacOsDatabase,
    private val preferences: ZacOsPreferences
) {
    private val _state = MutableStateFlow(FirewallUiState())
    val state = _state.asStateFlow()

    fun setRunningState(running: Boolean) {
        _state.value = _state.value.copy(isRunning = running)
    }

    fun addTrafficBytes(rx: Long, tx: Long) {
        _state.value = _state.value.copy(
            totalRxBytes = _state.value.totalRxBytes + rx,
            totalTxBytes = _state.value.totalTxBytes + tx
        )
    }

    fun prepareVpnIntent(): Intent? = VpnService.prepare(context)

    fun startVpnService() {
        val intent = Intent(context, ZacOsFirewallVpnService::class.java)
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopVpnService() {
        runCatching {
            context.startService(Intent(context, ZacOsFirewallVpnService::class.java).apply {
                action = ZacOsFirewallVpnService.ACTION_STOP
            })
        }
        setRunningState(false)
    }

    suspend fun syncInstalledAppsToRules(activeWorkspaceId: String) {
        val existing = db.firewallDao().getRulesOnce().associateBy { it.packageName }
        val installed = queryInstalledLauncherApps(context)
        val merged = installed.map { app ->
            existing[app.packageName] ?: FirewallRuleEntity(
                packageName = app.packageName,
                appLabel = app.label,
                workspaceId = activeWorkspaceId
            )
        }
        if (merged.isNotEmpty()) db.firewallDao().upsertRules(merged)
    }
}
