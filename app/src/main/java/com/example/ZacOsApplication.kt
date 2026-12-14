package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.authentication.AuthRepository
import com.example.capture.CaptureController
import com.example.database.ZacOsBackupManager
import com.example.database.ZacOsDatabase
import com.example.database.ZacOsPreferences
import com.example.database.ZacOsSeeder
import com.example.firewall.FirewallController
import com.example.launcher.DeviceAppsRepository
import com.example.security.ByokSecretStore
import com.example.security.UsbSecurityMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ZacOsApplication : Application(), DefaultLifecycleObserver {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: ZacOsDatabase
        private set
    lateinit var preferences: ZacOsPreferences
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var backupManager: ZacOsBackupManager
        private set
    lateinit var captureController: CaptureController
        private set
    lateinit var firewallController: FirewallController
        private set
    lateinit var usbSecurityMonitor: UsbSecurityMonitor
        private set
    lateinit var byokSecretStore: ByokSecretStore
        private set
    lateinit var deviceAppsRepository: DeviceAppsRepository
        private set

    private val _backgroundedAtMs = MutableStateFlow(0L)
    val backgroundedAtMs = _backgroundedAtMs.asStateFlow()

    override fun onCreate() {
        super<Application>.onCreate()
        database = ZacOsDatabase.getInstance(this)
        preferences = ZacOsPreferences(this)
        byokSecretStore = ByokSecretStore(this)
        authRepository = AuthRepository(this, preferences, byokSecretStore)
        backupManager = ZacOsBackupManager(this, database)
        captureController = CaptureController(this, database, preferences)
        firewallController = FirewallController(this, database, preferences)
        usbSecurityMonitor = UsbSecurityMonitor()
        deviceAppsRepository = DeviceAppsRepository(this)
        deviceAppsRepository.startObserving()

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                getSharedPreferences("zacos_crash", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("unclean_exit", true)
                    .putString("crash_msg", "${throwable::class.java.simpleName}: ${throwable.message}")
                    .apply()
            } catch (_: Throwable) {
            }
            previousHandler?.uncaughtException(thread, throwable)
        }

        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        val usbFilter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction("android.hardware.usb.action.USB_STATE")
        }
        ContextCompat.registerReceiver(
            this,
            usbSecurityMonitor,
            usbFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        appScope.launch {
            ZacOsSeeder.seedIfEmpty(this@ZacOsApplication, database)
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        _backgroundedAtMs.value = System.currentTimeMillis()
        appScope.launch {
            preferences.updateBoolean("clean_shutdown", true)
        }
    }

    @Volatile
    private var suppressNextAutoLockUntilMs: Long = 0L

    fun markLaunchingExternalApp() {
        // Give user uninterrupted Home experience when returning quickly from a launched Android app
        suppressNextAutoLockUntilMs = System.currentTimeMillis() + 5_000L
    }

    override fun onStart(owner: LifecycleOwner) {
        val now = System.currentTimeMillis()
        if (now < suppressNextAutoLockUntilMs) return
        val bgAt = _backgroundedAtMs.value
        if (bgAt > 0L) {
            appScope.launch {
                val settings = preferences.getSnapshot()
                val elapsedSec = (now - bgAt) / 1000L
                if (settings.patternHash.isNotBlank() && settings.lockTimeoutSeconds > 0 && elapsedSec >= settings.lockTimeoutSeconds) {
                    authRepository.lockSession()
                }
            }
        }
    }

    companion object {
        fun from(context: Context): ZacOsApplication =
            context.applicationContext as ZacOsApplication
    }
}
