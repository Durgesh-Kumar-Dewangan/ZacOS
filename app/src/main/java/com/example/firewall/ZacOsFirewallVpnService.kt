package com.example.firewall

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.ZacOsApplication
import com.example.database.ConnectionLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.UUID

class ZacOsFirewallVpnService : VpnService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunInterface: ParcelFileDescriptor? = null
    private var packetJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopFirewall()
            return START_NOT_STICKY
        }
        startForegroundNotification()
        startVpnTunnel()
        return START_STICKY
    }

    private fun startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(R.string.firewall_channel_name), NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_capture_tile)
            .setContentTitle("ZacOS Network Firewall")
            .setContentText("Local VPN packet & DNS filter active (no remote server routing)")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun startVpnTunnel() {
        stopTunnelOnly()
        val app = ZacOsApplication.from(this)
        serviceScope.launch {
            val rules = app.database.firewallDao().getRulesOnce()
            val blockedPkgs = rules.filter { it.isBlocked }.map { it.packageName }.toSet()
            val prefs = app.preferences.getSnapshot()
            val blockedDomains = prefs.blockedDomainsCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()

            val builder = Builder()
                .setSession("ZacOS Local Firewall")
                .addAddress("10.10.0.2", 32)
                .addDnsServer("10.10.0.1")
                .addRoute("10.10.0.1", 32)
                .setMtu(1500)

            // Apply per-app firewall blocking via VpnService disallowed/allowed routing
            // Note: Android routes blocked apps through the sinkhole TUN interface while allowing permitted apps bypass/direct transport.
            val installed = runCatching {
                packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())
            for (appInfo in installed) {
                if (appInfo.packageName == packageName) {
                    runCatching { builder.addDisallowedApplication(packageName) }
                    continue
                }
                if (appInfo.packageName !in blockedPkgs) {
                    runCatching { builder.addDisallowedApplication(appInfo.packageName) }
                }
            }

            tunInterface = runCatching { builder.establish() }.getOrNull()
            val tun = tunInterface
            if (tun == null) {
                app.firewallController.setRunningState(false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
                return@launch
            }
            app.firewallController.setRunningState(true)

            packetJob = launch {
                val input = FileInputStream(tun.fileDescriptor)
                val output = FileOutputStream(tun.fileDescriptor)
                val packet = ByteArray(32767)
                try {
                    while (isActive) {
                        val length = runCatching { input.read(packet) }.getOrDefault(-1)
                        if (length <= 0) {
                            if (length < 0) break
                            continue
                        }
                        processIpv4Packet(packet, length, output, blockedDomains, app)
                    }
                } finally {
                    runCatching { input.close() }
                    runCatching { output.close() }
                }
            }
        }
    }

    private suspend fun processIpv4Packet(
        packet: ByteArray,
        length: Int,
        output: FileOutputStream,
        blockedDomains: Set<String>,
        app: ZacOsApplication
    ) {
        if (length < 20) return
        val version = (packet[0].toInt() shr 4) and 0xF
        if (version != 4) return
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (length < ihl + 8) return
        val protocol = packet[9].toInt() and 0xFF
        val dstIp = "${packet[16].toInt() and 0xFF}.${packet[17].toInt() and 0xFF}.${packet[18].toInt() and 0xFF}.${packet[19].toInt() and 0xFF}"

        app.firewallController.addTrafficBytes(rx = 0L, tx = length.toLong())

        if (protocol == 17) { // UDP
            val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
            if (dstPort == 53 && length > ihl + 20) {
                val qname = parseDnsQueryName(packet, ihl + 8, length)
                val isBlocked = blockedDomains.any { qname.endsWith(it) }
                app.database.firewallDao().insertLog(
                    ConnectionLogEntity(
                        id = UUID.randomUUID().toString(),
                        packageName = "vpn.dns",
                        destinationHost = qname.ifBlank { dstIp },
                        destinationIp = dstIp,
                        port = 53,
                        protocol = "UDP/DNS",
                        action = if (isBlocked) "BLOCKED_NXDOMAIN" else "FILTERED"
                    )
                )
                if (isBlocked) {
                    buildNxDomainDnsResponse(packet, ihl, length)?.let { resp ->
                        runCatching { output.write(resp) }
                    }
                }
                return
            }
        }

        app.database.firewallDao().insertLog(
            ConnectionLogEntity(
                id = UUID.randomUUID().toString(),
                packageName = "blocked.app",
                destinationHost = dstIp,
                destinationIp = dstIp,
                port = if (protocol == 6 || protocol == 17) ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF) else 0,
                protocol = if (protocol == 6) "TCP" else if (protocol == 17) "UDP" else "IP/$protocol",
                action = "SINKHOLED"
            )
        )
    }

    private fun parseDnsQueryName(pkt: ByteArray, udpOffset: Int, len: Int): String {
        var idx = udpOffset + 8 + 12 // UDP header (8) + DNS header (12)
        val sb = StringBuilder()
        while (idx < len) {
            val labelLen = pkt[idx].toInt() and 0xFF
            if (labelLen == 0 || labelLen > 63 || idx + labelLen >= len) break
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(String(pkt, idx + 1, labelLen, Charsets.US_ASCII))
            idx += 1 + labelLen
        }
        return sb.toString().lowercase()
    }

    private fun buildNxDomainDnsResponse(req: ByteArray, ihl: Int, len: Int): ByteArray? {
        val dnsOffset = ihl + 8
        if (len <= dnsOffset + 12) return null
        val resp = req.copyOf(len)
        // Swap IPv4 src/dst
        for (i in 0 until 4) {
            val tmp = resp[12 + i]
            resp[12 + i] = resp[16 + i]
            resp[16 + i] = tmp
        }
        // Swap UDP src/dst ports
        val p0 = resp[ihl]; val p1 = resp[ihl + 1]
        resp[ihl] = resp[ihl + 2]; resp[ihl + 1] = resp[ihl + 3]
        resp[ihl + 2] = p0; resp[ihl + 3] = p1
        // Set DNS QR=1, RCODE=3 (NXDOMAIN)
        resp[dnsOffset + 2] = (resp[dnsOffset + 2].toInt() or 0x80).toByte()
        resp[dnsOffset + 3] = ((resp[dnsOffset + 3].toInt() and 0xF0) or 0x03).toByte()
        // Zero UDP checksum (optional for IPv4) and recompute IPv4 checksum
        resp[ihl + 6] = 0; resp[ihl + 7] = 0
        resp[10] = 0; resp[11] = 0
        var sum = 0
        val bb = ByteBuffer.wrap(resp, 0, ihl)
        while (bb.remaining() >= 2) {
            sum += bb.short.toInt() and 0xFFFF
        }
        while ((sum shr 16) != 0) sum = (sum and 0xFFFF) + (sum shr 16)
        val csum = sum.inv() and 0xFFFF
        resp[10] = (csum shr 8).toByte()
        resp[11] = (csum and 0xFF).toByte()
        return resp
    }

    private fun stopTunnelOnly() {
        packetJob?.cancel()
        packetJob = null
        runCatching { tunInterface?.close() }
        tunInterface = null
    }

    private fun stopFirewall() {
        stopTunnelOnly()
        ZacOsApplication.from(this).firewallController.setRunningState(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopTunnelOnly()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "zacos_firewall_vpn"
        const val NOTIF_ID = 4301
        const val ACTION_STOP = "com.example.firewall.STOP"
    }
}
