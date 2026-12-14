package com.example.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zacos_preferences")

data class ZacOsSettingsState(
    val googleEmail: String = "",
    val googleDisplayName: String = "",
    val googleSubjectId: String = "",
    val authMode: String = "UNAUTHENTICATED",
    val patternSalt: String = "",
    val patternHash: String = "",
    val decoySalt: String = "",
    val decoyHash: String = "",
    val isUnlockedSession: Boolean = false,
    val activeWorkspaceId: String = "personal",
    val lockTimeoutSeconds: Int = 60,
    val biometricEnabled: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L,
    val maxActiveWindows: Int = 3,
    val wallpaperStyle: String = "nebula_cyan",
    val iconStyle: String = "neon_squircle",
    val dockAppsCsv: String = "explorer,terminal,web_reader,capture_studio,settings",
    val pinnedPackagesCsv: String = "",
    val flagSecureProtected: Boolean = true,
    val clipboardExpirySeconds: Int = 180,
    val panicStopLinux: Boolean = true,
    val panicStopVm: Boolean = true,
    val focusModeActive: Boolean = false,
    val quietModeActive: Boolean = false,
    val firewallWifiOnly: Boolean = false,
    val blockedDomainsCsv: String = "telemetry.example.invalid,ads.tracking.invalid",
    val gestureEdgeLeftSidebar: Boolean = true,
    val gestureEdgeRightWindows: Boolean = true,
    val gestureThreeFingerShot: Boolean = true,
    val gestureThreeFingerHoldCapture: Boolean = true,
    val gestureUpperCornerShot: Boolean = false,
    val captureBubbleVisible: Boolean = true,
    val captureResolution: String = "720p",
    val captureFps: Int = 30,
    val captureCountdownSec: Int = 0,
    val captureRecordMic: Boolean = false,
    val captureRecordInternalAudio: Boolean = false,
    val captureGestureSensitivity: Float = 0.7f,
    val safeModeDetected: Boolean = false,
    val lastCrashNote: String = ""
)

class ZacOsPreferences(private val context: Context) {
    private object Keys {
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_NAME = stringPreferencesKey("google_name")
        val GOOGLE_SUB = stringPreferencesKey("google_sub")
        val AUTH_MODE = stringPreferencesKey("auth_mode")
        val PATTERN_SALT = stringPreferencesKey("pattern_salt")
        val PATTERN_HASH = stringPreferencesKey("pattern_hash")
        val DECOY_SALT = stringPreferencesKey("decoy_salt")
        val DECOY_HASH = stringPreferencesKey("decoy_hash")
        val ACTIVE_WORKSPACE_ID = stringPreferencesKey("active_workspace_id")
        val LOCK_TIMEOUT_SEC = intPreferencesKey("lock_timeout_sec")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val LOCKOUT_UNTIL_MS = longPreferencesKey("lockout_until_ms")
        val MAX_ACTIVE_WINDOWS = intPreferencesKey("max_active_windows")
        val WALLPAPER_STYLE = stringPreferencesKey("wallpaper_style")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val DOCK_APPS = stringPreferencesKey("dock_apps")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure")
        val CLIPBOARD_EXPIRY = intPreferencesKey("clipboard_expiry")
        val PANIC_STOP_LINUX = booleanPreferencesKey("panic_stop_linux")
        val PANIC_STOP_VM = booleanPreferencesKey("panic_stop_vm")
        val FOCUS_MODE = booleanPreferencesKey("focus_mode")
        val QUIET_MODE = booleanPreferencesKey("quiet_mode")
        val FIREWALL_WIFI_ONLY = booleanPreferencesKey("firewall_wifi_only")
        val BLOCKED_DOMAINS = stringPreferencesKey("blocked_domains")
        val GESTURE_LEFT_SIDEBAR = booleanPreferencesKey("gesture_left_sidebar")
        val GESTURE_RIGHT_WINDOWS = booleanPreferencesKey("gesture_right_windows")
        val GESTURE_3F_SHOT = booleanPreferencesKey("gesture_3f_shot")
        val GESTURE_3F_HOLD = booleanPreferencesKey("gesture_3f_hold")
        val GESTURE_CORNER_SHOT = booleanPreferencesKey("gesture_corner_shot")
        val CAPTURE_BUBBLE = booleanPreferencesKey("capture_bubble")
        val CAPTURE_RES = stringPreferencesKey("capture_res")
        val CAPTURE_FPS = intPreferencesKey("capture_fps")
        val CAPTURE_COUNTDOWN = intPreferencesKey("capture_countdown")
        val CAPTURE_MIC = booleanPreferencesKey("capture_mic")
        val CAPTURE_INTERNAL_AUDIO = booleanPreferencesKey("capture_internal_audio")
        val CAPTURE_SENSITIVITY = stringPreferencesKey("capture_sensitivity")
        val CLEAN_SHUTDOWN = booleanPreferencesKey("clean_shutdown")
        val LAST_CRASH_NOTE = stringPreferencesKey("last_crash_note")
    }

    val settingsFlow: Flow<ZacOsSettingsState> = context.dataStore.data.map { p ->
        ZacOsSettingsState(
            googleEmail = p[Keys.GOOGLE_EMAIL] ?: "",
            googleDisplayName = p[Keys.GOOGLE_NAME] ?: "",
            googleSubjectId = p[Keys.GOOGLE_SUB] ?: "",
            authMode = p[Keys.AUTH_MODE] ?: "UNAUTHENTICATED",
            patternSalt = p[Keys.PATTERN_SALT] ?: "",
            patternHash = p[Keys.PATTERN_HASH] ?: "",
            decoySalt = p[Keys.DECOY_SALT] ?: "",
            decoyHash = p[Keys.DECOY_HASH] ?: "",
            activeWorkspaceId = p[Keys.ACTIVE_WORKSPACE_ID] ?: "personal",
            lockTimeoutSeconds = p[Keys.LOCK_TIMEOUT_SEC] ?: 60,
            biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: false,
            failedAttempts = p[Keys.FAILED_ATTEMPTS] ?: 0,
            lockoutUntilMs = p[Keys.LOCKOUT_UNTIL_MS] ?: 0L,
            maxActiveWindows = p[Keys.MAX_ACTIVE_WINDOWS] ?: 3,
            wallpaperStyle = p[Keys.WALLPAPER_STYLE] ?: "nebula_cyan",
            iconStyle = p[Keys.ICON_STYLE] ?: "neon_squircle",
            dockAppsCsv = p[Keys.DOCK_APPS] ?: "explorer,terminal,web_reader,capture_studio,settings",
            pinnedPackagesCsv = p[Keys.PINNED_PACKAGES] ?: "",
            flagSecureProtected = p[Keys.FLAG_SECURE] ?: true,
            clipboardExpirySeconds = p[Keys.CLIPBOARD_EXPIRY] ?: 180,
            panicStopLinux = p[Keys.PANIC_STOP_LINUX] ?: true,
            panicStopVm = p[Keys.PANIC_STOP_VM] ?: true,
            focusModeActive = p[Keys.FOCUS_MODE] ?: false,
            quietModeActive = p[Keys.QUIET_MODE] ?: false,
            firewallWifiOnly = p[Keys.FIREWALL_WIFI_ONLY] ?: false,
            blockedDomainsCsv = p[Keys.BLOCKED_DOMAINS] ?: "telemetry.example.invalid,ads.tracking.invalid",
            gestureEdgeLeftSidebar = p[Keys.GESTURE_LEFT_SIDEBAR] ?: true,
            gestureEdgeRightWindows = p[Keys.GESTURE_RIGHT_WINDOWS] ?: true,
            gestureThreeFingerShot = p[Keys.GESTURE_3F_SHOT] ?: true,
            gestureThreeFingerHoldCapture = p[Keys.GESTURE_3F_HOLD] ?: true,
            gestureUpperCornerShot = p[Keys.GESTURE_CORNER_SHOT] ?: false,
            captureBubbleVisible = p[Keys.CAPTURE_BUBBLE] ?: true,
            captureResolution = p[Keys.CAPTURE_RES] ?: "720p",
            captureFps = p[Keys.CAPTURE_FPS] ?: 30,
            captureCountdownSec = p[Keys.CAPTURE_COUNTDOWN] ?: 0,
            captureRecordMic = p[Keys.CAPTURE_MIC] ?: false,
            captureRecordInternalAudio = p[Keys.CAPTURE_INTERNAL_AUDIO] ?: false,
            captureGestureSensitivity = (p[Keys.CAPTURE_SENSITIVITY]?.toFloatOrNull()) ?: 0.7f,
            safeModeDetected = p[Keys.CLEAN_SHUTDOWN] == false,
            lastCrashNote = p[Keys.LAST_CRASH_NOTE] ?: ""
        )
    }

    suspend fun getSnapshot(): ZacOsSettingsState = settingsFlow.first()

    suspend fun saveGoogleAccount(email: String, name: String, subjectId: String, mode: String) {
        context.dataStore.edit {
            it[Keys.GOOGLE_EMAIL] = email
            it[Keys.GOOGLE_NAME] = name
            it[Keys.GOOGLE_SUB] = subjectId
            it[Keys.AUTH_MODE] = mode
        }
    }

    suspend fun clearAccountAndSecurity() {
        context.dataStore.edit {
            it.remove(Keys.GOOGLE_EMAIL)
            it.remove(Keys.GOOGLE_NAME)
            it.remove(Keys.GOOGLE_SUB)
            it[Keys.AUTH_MODE] = "UNAUTHENTICATED"
            it.remove(Keys.PATTERN_SALT)
            it.remove(Keys.PATTERN_HASH)
            it.remove(Keys.DECOY_SALT)
            it.remove(Keys.DECOY_HASH)
            it[Keys.FAILED_ATTEMPTS] = 0
            it[Keys.LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun savePatternHash(salt: String, hash: String) {
        context.dataStore.edit {
            it[Keys.PATTERN_SALT] = salt
            it[Keys.PATTERN_HASH] = hash
            it[Keys.FAILED_ATTEMPTS] = 0
            it[Keys.LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun saveDecoyHash(salt: String, hash: String) {
        context.dataStore.edit {
            it[Keys.DECOY_SALT] = salt
            it[Keys.DECOY_HASH] = hash
        }
    }

    suspend fun recordAuthFailure(attempts: Int, lockoutUntilMs: Long) {
        context.dataStore.edit {
            it[Keys.FAILED_ATTEMPTS] = attempts
            it[Keys.LOCKOUT_UNTIL_MS] = lockoutUntilMs
        }
    }

    suspend fun clearAuthFailures() {
        context.dataStore.edit {
            it[Keys.FAILED_ATTEMPTS] = 0
            it[Keys.LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun setActiveWorkspace(workspaceId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_WORKSPACE_ID] = workspaceId }
    }

    suspend fun updateBoolean(keyName: String, value: Boolean) {
        context.dataStore.edit { p ->
            when (keyName) {
                "biometric" -> p[Keys.BIOMETRIC_ENABLED] = value
                "flag_secure" -> p[Keys.FLAG_SECURE] = value
                "panic_linux" -> p[Keys.PANIC_STOP_LINUX] = value
                "panic_vm" -> p[Keys.PANIC_STOP_VM] = value
                "focus_mode" -> p[Keys.FOCUS_MODE] = value
                "quiet_mode" -> p[Keys.QUIET_MODE] = value
                "fw_wifi_only" -> p[Keys.FIREWALL_WIFI_ONLY] = value
                "g_left" -> p[Keys.GESTURE_LEFT_SIDEBAR] = value
                "g_right" -> p[Keys.GESTURE_RIGHT_WINDOWS] = value
                "g_3f_shot" -> p[Keys.GESTURE_3F_SHOT] = value
                "g_3f_hold" -> p[Keys.GESTURE_3F_HOLD] = value
                "g_corner" -> p[Keys.GESTURE_CORNER_SHOT] = value
                "c_bubble" -> p[Keys.CAPTURE_BUBBLE] = value
                "c_mic" -> p[Keys.CAPTURE_MIC] = value
                "c_internal" -> p[Keys.CAPTURE_INTERNAL_AUDIO] = value
                "clean_shutdown" -> p[Keys.CLEAN_SHUTDOWN] = value
            }
        }
    }

    suspend fun updateInt(keyName: String, value: Int) {
        context.dataStore.edit { p ->
            when (keyName) {
                "lock_timeout" -> p[Keys.LOCK_TIMEOUT_SEC] = value
                "max_windows" -> p[Keys.MAX_ACTIVE_WINDOWS] = value.coerceIn(1, 8)
                "clipboard_expiry" -> p[Keys.CLIPBOARD_EXPIRY] = value
                "c_fps" -> p[Keys.CAPTURE_FPS] = value
                "c_countdown" -> p[Keys.CAPTURE_COUNTDOWN] = value
            }
        }
    }

    suspend fun updateString(keyName: String, value: String) {
        context.dataStore.edit { p ->
            when (keyName) {
                "wallpaper" -> p[Keys.WALLPAPER_STYLE] = value
                "icon_style" -> p[Keys.ICON_STYLE] = value
                "dock_apps" -> p[Keys.DOCK_APPS] = value
                "pinned_packages" -> p[Keys.PINNED_PACKAGES] = value
                "blocked_domains" -> p[Keys.BLOCKED_DOMAINS] = value
                "c_res" -> p[Keys.CAPTURE_RES] = value
                "c_sens" -> p[Keys.CAPTURE_SENSITIVITY] = value
                "crash_note" -> p[Keys.LAST_CRASH_NOTE] = value
            }
        }
    }
}
