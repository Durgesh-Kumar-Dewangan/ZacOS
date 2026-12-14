package com.example.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UsbSecurityEvent(
    val connected: Boolean,
    val deviceSummary: String,
    val timestamp: Long = System.currentTimeMillis()
)

class UsbSecurityMonitor : BroadcastReceiver() {
    private val _events = MutableStateFlow<List<UsbSecurityEvent>>(emptyList())
    val events = _events.asStateFlow()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val summary = when (action) {
            UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                }
                "USB Device Attached: ${dev?.productName ?: dev?.deviceName ?: "Unknown USB"}"
            }
            UsbManager.ACTION_USB_DEVICE_DETACHED -> "USB Device Detached"
            "android.hardware.usb.action.USB_STATE" -> {
                val connected = intent.getBooleanExtra("connected", false)
                val adb = intent.getBooleanExtra("adb", false)
                val mtp = intent.getBooleanExtra("mtp", false)
                if (connected) "USB Host Link Active (MTP=$mtp, ADB=$adb)" else "USB Link Disconnected"
            }
            else -> return
        }
        val ev = UsbSecurityEvent(
            connected = !summary.contains("Detached") && !summary.contains("Disconnected"),
            deviceSummary = summary
        )
        _events.value = (listOf(ev) + _events.value).take(20)
    }
}
