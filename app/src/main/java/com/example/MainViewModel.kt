package com.example

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.CommandAction
import com.example.common.ZacOsRoute
import com.example.database.CaptureRecordEntity
import com.example.database.ClipboardEntryEntity
import com.example.database.FileBookmarkEntity
import com.example.database.FirewallRuleEntity
import com.example.database.IsoImageEntity
import com.example.database.LinuxConfigEntity
import com.example.database.NoteEntity
import com.example.database.PeopleContactEntity
import com.example.database.RoutineRuleEntity
import com.example.database.SavedLayoutEntity
import com.example.database.VaultEntryEntity
import com.example.database.VmConfigEntity
import com.example.database.WindowSessionEntity
import com.example.database.WorkspaceEntity
import com.example.database.ZacOsDirectories
import com.example.database.ZacOsSettingsState
import com.example.launcher.InstalledAndroidApp
import com.example.linux.LinuxEnvironmentManager
import com.example.security.ByokSecretsSnapshot
import com.example.security.CryptoEngine
import com.example.virtualization.VmEngineManager
import com.example.windowmanager.WindowLayoutEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ZacOsApplication
    private val db = app.database
    val prefs = app.preferences
    val authRepository = app.authRepository
    val captureController = app.captureController
    val firewallController = app.firewallController
    val backupManager = app.backupManager
    val usbMonitor = app.usbSecurityMonitor
    val byokSecretStore = app.byokSecretStore
    val deviceAppsRepository = app.deviceAppsRepository

    val installedApps: StateFlow<List<InstalledAndroidApp>> = deviceAppsRepository.installedApps
    val isLoadingApps: StateFlow<Boolean> = deviceAppsRepository.isLoading
    val isDefaultHome: StateFlow<Boolean> = deviceAppsRepository.isDefaultHome

    val settings: StateFlow<ZacOsSettingsState> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ZacOsSettingsState())

    val byokSecrets: StateFlow<ByokSecretsSnapshot> = byokSecretStore.snapshot

    val workspaces: StateFlow<List<WorkspaceEntity>> = db.workspaceDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeWorkspace: StateFlow<WorkspaceEntity> = combine(workspaces, settings) { list, st ->
        list.find { it.id == st.activeWorkspaceId }
            ?: list.firstOrNull()
            ?: WorkspaceEntity(id = "personal", name = "Personal")
    }.stateIn(viewModelScope, SharingStarted.Eagerly, WorkspaceEntity(id = "personal", name = "Personal"))

    val workspaceWindows: StateFlow<List<WindowSessionEntity>> = settings
        .flatMapLatest { db.windowSessionDao().observeByWorkspace(it.activeWorkspaceId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savedLayouts: StateFlow<List<SavedLayoutEntity>> = db.savedLayoutDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notes: StateFlow<List<NoteEntity>> = settings
        .flatMapLatest { db.noteDao().observeByWorkspace(it.activeWorkspaceId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val clipboardEntries: StateFlow<List<ClipboardEntryEntity>> = settings
        .flatMapLatest { db.clipboardDao().observeByWorkspace(it.activeWorkspaceId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val vaultEntries: StateFlow<List<VaultEntryEntity>> = db.vaultDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val firewallRules: StateFlow<List<FirewallRuleEntity>> = db.firewallDao().observeRules()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val connectionLogs = db.firewallDao().observeLogs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val routines: StateFlow<List<RoutineRuleEntity>> = db.routineDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val peopleContacts: StateFlow<List<PeopleContactEntity>> = db.peopleDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val isos: StateFlow<List<IsoImageEntity>> = db.virtualizationDao().observeIsos()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val vms: StateFlow<List<VmConfigEntity>> = db.virtualizationDao().observeVms()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val linuxConfig: StateFlow<LinuxConfigEntity?> = db.virtualizationDao().observeLinuxConfig()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val captures: StateFlow<List<CaptureRecordEntity>> = db.captureDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarks: StateFlow<List<FileBookmarkEntity>> = db.bookmarkDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun switchWorkspace(id: String) = viewModelScope.launch {
        prefs.setActiveWorkspace(id)
    }

    fun refreshLauncherState() {
        deviceAppsRepository.refreshDefaultHomeStatus()
        deviceAppsRepository.refreshApps()
    }

    fun togglePinPackage(packageName: String) = viewModelScope.launch {
        val current = settings.value.pinnedPackagesCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        if (packageName in current) {
            current.removeAll { it == packageName }
        } else {
            current.add(0, packageName)
        }
        prefs.updateString("pinned_packages", current.distinct().take(12).joinToString(","))
    }

    fun upsertWorkspace(ws: WorkspaceEntity) = viewModelScope.launch {
        db.workspaceDao().upsert(ws)
    }

    fun duplicateWorkspace(ws: WorkspaceEntity) = viewModelScope.launch {
        db.workspaceDao().upsert(
            ws.copy(
                id = "ws_${UUID.randomUUID().toString().take(8)}",
                name = "${ws.name} Copy",
                sortOrder = workspaces.value.size
            )
        )
    }

    fun deleteWorkspace(id: String) = viewModelScope.launch {
        db.workspaceDao().deleteById(id)
        db.windowSessionDao().clearWorkspace(id)
        if (settings.value.activeWorkspaceId == id) prefs.setActiveWorkspace("personal")
    }

    fun saveWorkspaceSnapshot(ws: WorkspaceEntity) = viewModelScope.launch {
        val serialized = WindowLayoutEngine.serializeWindows(workspaceWindows.value)
        db.workspaceDao().upsert(ws.copy(snapshotJson = serialized))
    }

    fun openMiniAppWindow(appId: String, title: String) = viewModelScope.launch {
        val wsId = settings.value.activeWorkspaceId
        val existing = workspaceWindows.value.find { it.appId == appId }
        val maxZ = (workspaceWindows.value.maxOfOrNull { it.zOrder } ?: 0) + 1
        if (existing != null) {
            db.windowSessionDao().upsert(existing.copy(isMinimized = false, isHibernated = false, zOrder = maxZ))
        } else {
            val offset = (workspaceWindows.value.size % 4) * 0.04f
            val newWin = WindowSessionEntity(
                id = UUID.randomUUID().toString(),
                workspaceId = wsId,
                appId = appId,
                title = title,
                xNorm = 0.04f + offset,
                yNorm = 0.05f + offset,
                widthNorm = 0.86f,
                heightNorm = 0.56f,
                zOrder = maxZ
            )
            val updated = WindowLayoutEngine.applyHibernationLimit(workspaceWindows.value + newWin, settings.value.maxActiveWindows)
            db.windowSessionDao().upsertAll(updated)
        }
    }

    fun updateWindow(win: WindowSessionEntity) = viewModelScope.launch {
        db.windowSessionDao().upsert(win.copy(updatedAt = System.currentTimeMillis()))
    }

    fun focusWindow(id: String) = viewModelScope.launch {
        val maxZ = (workspaceWindows.value.maxOfOrNull { it.zOrder } ?: 0) + 1
        workspaceWindows.value.find { it.id == id }?.let { win ->
            db.windowSessionDao().upsert(win.copy(zOrder = maxZ, isMinimized = false, isHibernated = false))
        }
    }

    fun closeWindow(id: String) = viewModelScope.launch {
        db.windowSessionDao().deleteById(id)
    }

    fun closeAllWindowsInWorkspace() = viewModelScope.launch {
        db.windowSessionDao().clearWorkspace(settings.value.activeWorkspaceId)
    }

    fun cascadeWindows() = viewModelScope.launch {
        val updated = WindowLayoutEngine.cascade(workspaceWindows.value)
        if (updated.isNotEmpty()) db.windowSessionDao().upsertAll(updated)
    }

    fun tileWindows() = viewModelScope.launch {
        val updated = WindowLayoutEngine.tileGrid(workspaceWindows.value)
        if (updated.isNotEmpty()) db.windowSessionDao().upsertAll(updated)
    }

    fun saveCurrentLayout(name: String) = viewModelScope.launch {
        val serialized = WindowLayoutEngine.serializeWindows(workspaceWindows.value)
        db.savedLayoutDao().upsert(
            SavedLayoutEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                description = "${workspaceWindows.value.size} window(s) in ${activeWorkspace.value.name}",
                workspaceId = activeWorkspace.value.id,
                paneMode = "Custom",
                windowsJson = serialized,
                isPreset = false
            )
        )
    }

    fun restoreLayout(layout: SavedLayoutEntity) = viewModelScope.launch {
        val wsId = settings.value.activeWorkspaceId
        db.windowSessionDao().clearWorkspace(wsId)
        val restored = WindowLayoutEngine.deserializeToSessions(layout.windowsJson, wsId)
        if (restored.isNotEmpty()) db.windowSessionDao().upsertAll(restored)
    }

    fun restoreLastLayout() = viewModelScope.launch {
        val first = savedLayouts.value.firstOrNull() ?: return@launch
        restoreLayout(first)
    }

    fun deleteLayout(id: String) = viewModelScope.launch { db.savedLayoutDao().deleteById(id) }

    fun saveNote(note: NoteEntity) = viewModelScope.launch { db.noteDao().upsert(note) }
    fun deleteNote(id: String) = viewModelScope.launch { db.noteDao().deleteById(id) }

    fun addClipboard(content: String, isSensitive: Boolean) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        val expirySec = settings.value.clipboardExpirySeconds
        db.clipboardDao().purgeExpired(now)
        db.clipboardDao().upsert(
            ClipboardEntryEntity(
                id = UUID.randomUUID().toString(),
                workspaceId = settings.value.activeWorkspaceId,
                content = content,
                isSensitive = isSensitive,
                expiresAt = if (expirySec > 0) now + expirySec * 1000L else 0L
            )
        )
    }

    fun deleteClipboard(id: String) = viewModelScope.launch { db.clipboardDao().deleteById(id) }
    fun clearSensitiveClipboard() = viewModelScope.launch { db.clipboardDao().clearSensitive() }

    fun encryptFileToVault(source: File) = viewModelScope.launch(Dispatchers.IO) {
        if (!source.exists() || !source.isFile) return@launch
        val sha = CryptoEngine.computeDigest(source, "SHA-256")
        val target = File(ZacOsDirectories.vaultDir(app), "${UUID.randomUUID()}.zacvault")
        CryptoEngine.encryptFile(source, target)
        db.vaultDao().upsert(
            VaultEntryEntity(
                id = UUID.randomUUID().toString(),
                originalName = source.name,
                encryptedPath = target.absolutePath,
                mimeType = source.extension,
                sizeBytes = source.length(),
                sha256 = sha,
                workspaceId = settings.value.activeWorkspaceId
            )
        )
    }

    fun deleteVaultEntry(entry: VaultEntryEntity) = viewModelScope.launch(Dispatchers.IO) {
        File(entry.encryptedPath).delete()
        db.vaultDao().deleteById(entry.id)
    }

    fun addBookmark(label: String, path: String) = viewModelScope.launch {
        db.bookmarkDao().upsert(
            FileBookmarkEntity(
                id = UUID.randomUUID().toString(),
                label = label,
                path = path,
                workspaceId = settings.value.activeWorkspaceId
            )
        )
    }

    fun upsertFirewallRule(rule: FirewallRuleEntity) = viewModelScope.launch { db.firewallDao().upsertRule(rule) }
    fun clearFirewallLogs() = viewModelScope.launch { db.firewallDao().clearLogs() }

    fun upsertRoutine(rule: RoutineRuleEntity) = viewModelScope.launch { db.routineDao().upsert(rule) }
    fun deleteRoutine(id: String) = viewModelScope.launch { db.routineDao().deleteById(id) }
    fun applyRoutineSuggestion(rule: RoutineRuleEntity) = viewModelScope.launch {
        prefs.setActiveWorkspace(rule.targetWorkspaceId)
        if (rule.enableFocus) prefs.updateBoolean("focus_mode", true)
        if (rule.enableQuiet) prefs.updateBoolean("quiet_mode", true)
    }

    fun upsertContact(c: PeopleContactEntity) = viewModelScope.launch { db.peopleDao().upsert(c) }
    fun deleteContact(id: String) = viewModelScope.launch { db.peopleDao().deleteById(id) }

    fun addIso(iso: IsoImageEntity) = viewModelScope.launch { db.virtualizationDao().upsertIso(iso) }
    fun deleteIso(id: String) = viewModelScope.launch { db.virtualizationDao().deleteIso(id) }
    fun saveVm(vm: VmConfigEntity) = viewModelScope.launch { db.virtualizationDao().upsertVm(vm) }
    fun deleteVm(id: String) = viewModelScope.launch {
        VmEngineManager.stopVm(id)
        db.virtualizationDao().deleteVm(id)
    }
    fun saveLinuxConfig(cfg: LinuxConfigEntity) = viewModelScope.launch { db.virtualizationDao().upsertLinuxConfig(cfg) }

    fun saveCaptureRecord(record: CaptureRecordEntity) = viewModelScope.launch { db.captureDao().upsert(record) }
    fun deleteCaptureRecord(record: CaptureRecordEntity) = viewModelScope.launch(Dispatchers.IO) {
        File(record.filePath).delete()
        db.captureDao().deleteById(record.id)
    }

    fun toggleBoolPref(key: String, value: Boolean) = viewModelScope.launch { prefs.updateBoolean(key, value) }
    fun updateIntPref(key: String, value: Int) = viewModelScope.launch { prefs.updateInt(key, value) }
    fun updateStringPref(key: String, value: String) = viewModelScope.launch { prefs.updateString(key, value) }

    fun saveByokGoogleClientId(clientId: String): Result<ByokSecretsSnapshot> =
        byokSecretStore.saveGoogleWebClientId(clientId)

    fun saveByokGoogleClientSecret(secret: String): Result<ByokSecretsSnapshot> =
        byokSecretStore.saveGoogleWebClientSecret(secret)

    fun saveByokGoogleCredentials(clientId: String, clientSecret: String): Result<ByokSecretsSnapshot> =
        byokSecretStore.saveGoogleWebCredentials(clientId, clientSecret)

    fun clearByokGoogleClientId(): Result<ByokSecretsSnapshot> =
        byokSecretStore.clearGoogleWebClientId()

    fun clearByokGoogleClientSecret(): Result<ByokSecretsSnapshot> =
        byokSecretStore.clearGoogleWebClientSecret()

    fun savePrimaryByokSecret(label: String, secretValue: String): Result<ByokSecretsSnapshot> =
        byokSecretStore.savePrimaryByokSecret(label, secretValue)

    fun clearPrimaryByokSecret(): Result<ByokSecretsSnapshot> =
        byokSecretStore.clearPrimaryByokSecret()

    fun upsertCustomByokSecret(id: String?, keyName: String, provider: String, secretValue: String): Result<ByokSecretsSnapshot> =
        byokSecretStore.upsertCustomSecret(id, keyName, provider, secretValue)

    fun deleteCustomByokSecret(id: String): Result<ByokSecretsSnapshot> =
        byokSecretStore.deleteCustomSecret(id)

    fun setDecoyPin(pin: String) = viewModelScope.launch { authRepository.setDecoyPin(pin) }

    fun panicLock() = viewModelScope.launch {
        db.windowSessionDao().clearAll()
        db.clipboardDao().clearSensitive()
        if (settings.value.panicStopLinux) {
            LinuxEnvironmentManager.stopSessionService(app)
            linuxConfig.value?.let { db.virtualizationDao().upsertLinuxConfig(it.copy(status = "Stopped (Panic)")) }
        }
        if (settings.value.panicStopVm) {
            VmEngineManager.stopAllVms()
        }
        authRepository.lockSession()
    }

    fun runConsoleCommand(raw: String): String {
        val trimmed = raw.trim().lowercase()
        return when {
            trimmed == "help" -> "Commands: status, lock, close windows, focus on, focus off, windows"
            trimmed == "status" -> "Workspace=${activeWorkspace.value.name}, Windows=${workspaceWindows.value.size}, Linux=${linuxConfig.value?.status}"
            trimmed == "windows" -> workspaceWindows.value.joinToString("\n") { "${it.title} (${it.appId})" }.ifBlank { "No open windows" }
            trimmed == "close windows" -> { closeAllWindowsInWorkspace(); "Closed workspace windows." }
            trimmed == "focus on" -> { toggleBoolPref("focus_mode", true); "Focus mode enabled." }
            trimmed == "focus off" -> { toggleBoolPref("focus_mode", false); "Focus mode disabled." }
            trimmed == "lock" -> { authRepository.lockSession(); "Locking ZacOS." }
            else -> "Executed locally: $raw"
        }
    }

    fun executeUniversalCommand(cmd: CommandAction, navigate: (ZacOsRoute) -> Unit, triggerScreenshot: () -> Unit) {
        when {
            cmd.id == "open_downloads" -> {
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)?.absolutePath
                    ?: ZacOsDirectories.documentsDir(app).absolutePath
                navigate(ZacOsRoute.Explorer(initialPath = dl))
            }
            cmd.id == "open_explorer" -> navigate(ZacOsRoute.Explorer())
            cmd.id == "open_dual_explorer" -> navigate(ZacOsRoute.Explorer(dualPane = true))
            cmd.id == "open_linux" -> navigate(ZacOsRoute.LinuxInstall)
            cmd.id == "open_terminal" -> navigate(ZacOsRoute.LinuxTerminal)
            cmd.id == "open_vm" -> navigate(ZacOsRoute.VmDashboard)
            cmd.id == "open_iso_library" -> navigate(ZacOsRoute.IsoLibrary)
            cmd.id == "switch_sandbox_01" -> { switchWorkspace("sandbox_01"); navigate(ZacOsRoute.Home) }
            cmd.id == "create_workspace" -> navigate(ZacOsRoute.WorkspaceManager)
            cmd.id == "lock_vault" -> navigate(ZacOsRoute.Vault)
            cmd.id == "lock_zacos" -> authRepository.lockSession()
            cmd.id == "panic_lock" -> panicLock()
            cmd.id == "new_note" -> { openMiniAppWindow("notes", "Scratchpad Notes"); navigate(ZacOsRoute.FloatingWindows) }
            cmd.id == "open_calculator" -> { openMiniAppWindow("calculator", "Calculator"); navigate(ZacOsRoute.FloatingWindows) }
            cmd.id == "open_web_reader" -> { openMiniAppWindow("web_reader", "Safe Web Reader"); navigate(ZacOsRoute.FloatingWindows) }
            cmd.id == "close_all_windows" -> { closeAllWindowsInWorkspace(); navigate(ZacOsRoute.Home) }
            cmd.id == "restore_last_layout" -> { restoreLastLayout(); navigate(ZacOsRoute.FloatingWindows) }
            cmd.id == "enable_focus_mode" -> { toggleBoolPref("focus_mode", true); navigate(ZacOsRoute.FocusMode) }
            cmd.id == "find_large_files" -> navigate(ZacOsRoute.SearchResults(query = ""))
            cmd.id.startsWith("search_files:") -> navigate(ZacOsRoute.SearchResults(query = cmd.id.substringAfter(":")))
            cmd.id == "open_firewall" -> navigate(ZacOsRoute.Firewall)
            cmd.id == "take_screenshot" -> { navigate(ZacOsRoute.Home); triggerScreenshot() }
            cmd.id == "start_recording" -> navigate(ZacOsRoute.CaptureStudio)
            cmd.id == "open_people" -> navigate(ZacOsRoute.PeopleHub)
            cmd.id == "open_monitor" -> navigate(ZacOsRoute.ResourceMonitor)
            cmd.id == "open_byok_secrets" -> navigate(ZacOsRoute.ByokSecrets)
            cmd.id == "open_backup" -> navigate(ZacOsRoute.BackupRestore)
        }
    }
}
