package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.authentication.AuthFlowHost
import com.example.authentication.AuthStage
import com.example.capture.CaptureSettingsScreen
import com.example.capture.CaptureStudioScreen
import com.example.capture.FloatingCaptureBubble
import com.example.capture.ScreenshotEditorScreen
import com.example.common.UniversalCommandBarScreen
import com.example.common.ZacOsRoute
import com.example.filemanager.ExplorerScreen
import com.example.filemanager.FilePreviewScreen
import com.example.filemanager.SearchResultsScreen
import com.example.firewall.FirewallScreen
import com.example.launcher.AppDrawerScreen
import com.example.launcher.DeviceAppsRepository
import com.example.launcher.QuickToolsScreen
import com.example.launcher.ZacOsHomeScreen
import com.example.linux.LinuxDesktopScreen
import com.example.linux.LinuxEnvironmentManager
import com.example.linux.LinuxInstallScreen
import com.example.linux.LinuxTerminalScreen
import com.example.monitoring.ResourceMonitorScreen
import com.example.notifications.FocusModeScreen
import com.example.notifications.RoutineManagerScreen
import com.example.people.PeopleHubScreen
import com.example.security.PermissionDashboardScreen
import com.example.security.SecurityDashboardScreen
import com.example.security.VaultScreen
import com.example.settings.BackupRestoreScreen
import com.example.settings.ByokSecretsScreen
import com.example.settings.ErrorRecoveryScreen
import com.example.settings.SettingsScreen
import com.example.ui.theme.ZacBgSecondary
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacOSTheme
import com.example.virtualization.IsoLibraryScreen
import com.example.virtualization.VmConsoleScreen
import com.example.virtualization.VmCreationScreen
import com.example.virtualization.VmDashboardScreen
import com.example.virtualization.VmEngineManager
import com.example.windowmanager.FloatingWindowsCanvasScreen
import com.example.windowmanager.SavedLayoutsScreen
import com.example.windowmanager.SplitLayoutScreen
import com.example.windowmanager.WindowManagerScreen
import com.example.workspace.WorkspaceEditorScreen
import com.example.workspace.WorkspaceManagerScreen
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val pendingIntentRoute = mutableStateOf<String?>(null)
    private val homePressTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingIntentRoute.value = intent?.getStringExtra("open_route")

        setContent {
            ZacOSTheme {
                val routeRequest by pendingIntentRoute
                val homeTick by homePressTick
                ZacOsRootShell(
                    viewModel = viewModel,
                    initialIntentRoute = routeRequest,
                    homePressTick = homeTick,
                    onConsumedIntentRoute = { pendingIntentRoute.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val req = intent.getStringExtra("open_route")
        if (!req.isNullOrBlank()) {
            pendingIntentRoute.value = req
        } else if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homePressTick.intValue += 1
        }
    }
}

@Composable
private fun ZacOsRootShell(
    viewModel: MainViewModel,
    initialIntentRoute: String?,
    homePressTick: Int,
    onConsumedIntentRoute: () -> Unit
) {
    val authSession by viewModel.authRepository.session.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val byokSecrets by viewModel.byokSecrets.collectAsState()
    val workspaces by viewModel.workspaces.collectAsState()
    val activeWorkspace by viewModel.activeWorkspace.collectAsState()
    val windows by viewModel.workspaceWindows.collectAsState()
    val savedLayouts by viewModel.savedLayouts.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val clipboardEntries by viewModel.clipboardEntries.collectAsState()
    val vaultEntries by viewModel.vaultEntries.collectAsState()
    val firewallRules by viewModel.firewallRules.collectAsState()
    val connectionLogs by viewModel.connectionLogs.collectAsState()
    val routines by viewModel.routines.collectAsState()
    val peopleContacts by viewModel.peopleContacts.collectAsState()
    val isos by viewModel.isos.collectAsState()
    val vms by viewModel.vms.collectAsState()
    val linuxConfig by viewModel.linuxConfig.collectAsState()
    val captures by viewModel.captures.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val captureState by viewModel.captureController.state.collectAsState()
    val firewallState by viewModel.firewallController.state.collectAsState()
    val vmSessions by VmEngineManager.sessions.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val isLoadingApps by viewModel.isLoadingApps.collectAsState()
    val isDefaultHome by viewModel.isDefaultHome.collectAsState()

    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLauncherState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (authSession.stage != AuthStage.AUTHENTICATED) {
        ApplyFlagSecure(enabled = settings.flagSecureProtected)
        AuthFlowHost(
            authRepository = viewModel.authRepository,
            session = authSession,
            biometricEnabled = settings.biometricEnabled,
            hasDecoyPin = settings.decoyHash.isNotBlank()
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val routeString = backStackEntry?.destination?.route.orEmpty()
    val isSensitiveScreen = routeString.contains("Vault") ||
        routeString.contains("SecurityDashboard") ||
        routeString.contains("BackupRestore") ||
        routeString.contains("ByokSecrets")

    ApplyFlagSecure(enabled = settings.flagSecureProtected && isSensitiveScreen)

    LaunchedEffect(initialIntentRoute) {
        if (initialIntentRoute == "capture_studio") {
            onConsumedIntentRoute()
            navController.navigate(ZacOsRoute.CaptureStudio)
        }
    }

    LaunchedEffect(homePressTick) {
        if (homePressTick > 0) {
            navController.popBackStack(ZacOsRoute.Home, inclusive = false)
        }
    }

    val defaultHomeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.refreshLauncherState()
    }
    val onRequestDefaultHome = {
        runCatching {
            defaultHomeLauncher.launch(DeviceAppsRepository.createDefaultHomeIntent(view.context))
        }
        Unit
    }

    val pinnedPackageNames = remember(settings.pinnedPackagesCsv) {
        settings.pinnedPackagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    val quickRecordLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && res.data != null) {
            viewModel.captureController.startMediaProjectionRecording(
                resultCode = res.resultCode,
                data = res.data!!,
                resolution = settings.captureResolution,
                fps = settings.captureFps,
                recordMic = settings.captureRecordMic,
                workspaceId = activeWorkspace.id
            )
        }
    }

    val quickPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        quickRecordLauncher.launch(viewModel.captureController.createMediaProjectionIntent())
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ZacOsRoute.Home
        ) {
            composable<ZacOsRoute.Home> {
                ZacOsHomeScreen(
                    settings = settings,
                    workspaces = workspaces,
                    activeWorkspace = activeWorkspace,
                    workspaceWindows = windows,
                    installedApps = installedApps,
                    pinnedPackages = pinnedPackageNames,
                    isDefaultHome = isDefaultHome,
                    homePressTick = homePressTick,
                    isFirewallActive = firewallState.isRunning,
                    isRecordingActive = captureState.isRecording,
                    linuxStatus = linuxConfig?.status ?: "Not Installed",
                    vmRunningCount = vmSessions.values.count { it.isRunning },
                    onSwitchWorkspace = { viewModel.switchWorkspace(it) },
                    onTogglePinPackage = { viewModel.togglePinPackage(it) },
                    onRequestDefaultHome = onRequestDefaultHome,
                    onNavigate = { navController.navigate(it) },
                    onOpenMiniApp = { id, title ->
                        viewModel.openMiniAppWindow(id, title)
                        navController.navigate(ZacOsRoute.FloatingWindows)
                    },
                    onPanicLock = { viewModel.panicLock() },
                    onQuickScreenshot = {
                        scope.launch {
                            viewModel.captureController.captureInternalViewScreenshot(view, activeWorkspace.id)
                        }
                    },
                    onThreeFingerHoldCapture = { navController.navigate(ZacOsRoute.CaptureStudio) },
                    onToggleFocusMode = { viewModel.toggleBoolPref("focus_mode", !settings.focusModeActive) }
                )
            }

            composable<ZacOsRoute.AppDrawer> {
                AppDrawerScreen(
                    installedApps = installedApps,
                    isLoadingApps = isLoadingApps,
                    pinnedPackages = pinnedPackageNames,
                    isDefaultHome = isDefaultHome,
                    iconStyle = settings.iconStyle,
                    onTogglePinPackage = { viewModel.togglePinPackage(it) },
                    onRequestDefaultHome = onRequestDefaultHome,
                    onRefreshApps = { viewModel.refreshLauncherState() },
                    onNavigate = { navController.navigate(it) },
                    onOpenMiniApp = { id, title ->
                        viewModel.openMiniAppWindow(id, title)
                        navController.navigate(ZacOsRoute.FloatingWindows)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.WorkspaceManager> {
                WorkspaceManagerScreen(
                    workspaces = workspaces,
                    activeWorkspaceId = activeWorkspace.id,
                    isDecoySession = authSession.isDecoySession,
                    onSelectWorkspace = {
                        viewModel.switchWorkspace(it)
                        navController.popBackStack()
                    },
                    onEditWorkspace = { navController.navigate(ZacOsRoute.WorkspaceEditor(it)) },
                    onCreateWorkspace = { viewModel.upsertWorkspace(it) },
                    onDuplicateWorkspace = { viewModel.duplicateWorkspace(it) },
                    onDeleteWorkspace = { viewModel.deleteWorkspace(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.WorkspaceEditor> { entry ->
                val route = entry.toRoute<ZacOsRoute.WorkspaceEditor>()
                WorkspaceEditorScreen(
                    workspace = workspaces.find { it.id == route.workspaceId },
                    onSave = {
                        viewModel.upsertWorkspace(it)
                        navController.popBackStack()
                    },
                    onSaveSnapshot = { viewModel.saveWorkspaceSnapshot(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.WindowManager> {
                WindowManagerScreen(
                    windows = windows,
                    maxActiveWindows = settings.maxActiveWindows,
                    onChangeMaxWindows = { viewModel.updateIntPref("max_windows", it) },
                    onTileGrid = { viewModel.tileWindows() },
                    onCascade = { viewModel.cascadeWindows() },
                    onCloseAll = { viewModel.closeAllWindowsInWorkspace() },
                    onRestoreWindow = { viewModel.focusWindow(it.id) },
                    onCloseWindow = { viewModel.closeWindow(it) },
                    onOpenSplitLayout = { navController.navigate(ZacOsRoute.SplitLayout(it)) },
                    onOpenSavedLayouts = { navController.navigate(ZacOsRoute.SavedLayouts) },
                    onOpenFloatingDesktop = { navController.navigate(ZacOsRoute.FloatingWindows) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.FloatingWindows> {
                FloatingWindowsCanvasScreen(
                    workspaceId = activeWorkspace.id,
                    windows = windows,
                    notes = notes,
                    clipboardEntries = clipboardEntries,
                    onUpdateWindow = { viewModel.updateWindow(it) },
                    onCloseWindow = { viewModel.closeWindow(it) },
                    onFocusWindow = { viewModel.focusWindow(it) },
                    onOpenMiniApp = { id, title -> viewModel.openMiniAppWindow(id, title) },
                    onCascade = { viewModel.cascadeWindows() },
                    onTile = { viewModel.tileWindows() },
                    onOpenExplorer = { navController.navigate(ZacOsRoute.Explorer()) },
                    onSaveNote = { viewModel.saveNote(it) },
                    onDeleteNote = { viewModel.deleteNote(it) },
                    onAddClipboard = { txt, sens -> viewModel.addClipboard(txt, sens) },
                    onDeleteClipboard = { viewModel.deleteClipboard(it) },
                    onClearSensitiveClipboard = { viewModel.clearSensitiveClipboard() },
                    onRunCommand = { viewModel.runConsoleCommand(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.SplitLayout> { entry ->
                val route = entry.toRoute<ZacOsRoute.SplitLayout>()
                SplitLayoutScreen(
                    initialMode = route.mode,
                    workspaceId = activeWorkspace.id,
                    windows = windows,
                    notes = notes,
                    clipboardEntries = clipboardEntries,
                    onSaveNote = { viewModel.saveNote(it) },
                    onDeleteNote = { viewModel.deleteNote(it) },
                    onAddClipboard = { txt, sens -> viewModel.addClipboard(txt, sens) },
                    onDeleteClipboard = { viewModel.deleteClipboard(it) },
                    onClearSensitiveClipboard = { viewModel.clearSensitiveClipboard() },
                    onRunCommand = { viewModel.runConsoleCommand(it) },
                    onOpenExplorer = { navController.navigate(ZacOsRoute.Explorer()) },
                    onUpdateWindow = { viewModel.updateWindow(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.SavedLayouts> {
                SavedLayoutsScreen(
                    layouts = savedLayouts,
                    onSaveCurrentLayout = { viewModel.saveCurrentLayout(it) },
                    onRestoreLayout = {
                        viewModel.restoreLayout(it)
                        navController.navigate(ZacOsRoute.FloatingWindows)
                    },
                    onDeleteLayout = { viewModel.deleteLayout(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.PeopleHub> {
                PeopleHubScreen(
                    contacts = peopleContacts,
                    activeWorkspaceId = activeWorkspace.id,
                    onAddContact = { viewModel.upsertContact(it) },
                    onDeleteContact = { viewModel.deleteContact(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.Explorer> { entry ->
                val route = entry.toRoute<ZacOsRoute.Explorer>()
                ExplorerScreen(
                    initialPath = route.initialPath,
                    initialDualPane = route.dualPane,
                    bookmarks = bookmarks,
                    onOpenPreview = { navController.navigate(ZacOsRoute.FilePreview(it)) },
                    onOpenSearch = { navController.navigate(ZacOsRoute.SearchResults(it)) },
                    onEncryptToVault = { viewModel.encryptFileToVault(it) },
                    onAddBookmark = { label, path -> viewModel.addBookmark(label, path) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.SearchResults> { entry ->
                val route = entry.toRoute<ZacOsRoute.SearchResults>()
                SearchResultsScreen(
                    initialQuery = route.query,
                    onOpenPreview = { navController.navigate(ZacOsRoute.FilePreview(it)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.FilePreview> { entry ->
                val route = entry.toRoute<ZacOsRoute.FilePreview>()
                FilePreviewScreen(
                    filePath = route.filePath,
                    onEncryptToVault = { viewModel.encryptFileToVault(it) },
                    onOpenInImageEditor = { navController.navigate(ZacOsRoute.ScreenshotEditor(it)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.IsoLibrary> {
                IsoLibraryScreen(
                    isos = isos,
                    onAddIso = { viewModel.addIso(it) },
                    onDeleteIso = { viewModel.deleteIso(it) },
                    onCreateVmFromIso = { navController.navigate(ZacOsRoute.VmCreation) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.LinuxInstall> {
                LinuxInstallScreen(
                    config = linuxConfig,
                    onSaveConfig = { viewModel.saveLinuxConfig(it) },
                    onOpenTerminal = { navController.navigate(ZacOsRoute.LinuxTerminal) },
                    onOpenDesktop = { navController.navigate(ZacOsRoute.LinuxDesktop) },
                    onOpenExplorerAtLinux = { path -> navController.navigate(ZacOsRoute.Explorer(initialPath = path)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.LinuxTerminal> {
                LinuxTerminalScreen(
                    config = linuxConfig,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.LinuxDesktop> {
                val ctx = LocalView.current.context
                LinuxDesktopScreen(
                    config = linuxConfig,
                    onStartSession = {
                        LinuxEnvironmentManager.startSessionService(ctx)
                        linuxConfig?.let { viewModel.saveLinuxConfig(it.copy(status = "Running")) }
                    },
                    onStopSession = {
                        LinuxEnvironmentManager.stopSessionService(ctx)
                        linuxConfig?.let { viewModel.saveLinuxConfig(it.copy(status = "Stopped")) }
                    },
                    onOpenTerminal = { navController.navigate(ZacOsRoute.LinuxTerminal) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.VmDashboard> {
                VmDashboardScreen(
                    vms = vms,
                    onCreateVm = { navController.navigate(ZacOsRoute.VmCreation) },
                    onOpenConsole = { vmId -> navController.navigate(ZacOsRoute.VmConsole(vmId)) },
                    onDeleteVm = { viewModel.deleteVm(it) },
                    onOpenIsoLibrary = { navController.navigate(ZacOsRoute.IsoLibrary) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.VmCreation> {
                VmCreationScreen(
                    isos = isos,
                    onSaveVm = {
                        viewModel.saveVm(it)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.VmConsole> { entry ->
                val route = entry.toRoute<ZacOsRoute.VmConsole>()
                VmConsoleScreen(
                    vm = vms.find { it.id == route.vmId } ?: vms.firstOrNull(),
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.Firewall> {
                FirewallScreen(
                    controller = viewModel.firewallController,
                    settings = settings,
                    rules = firewallRules,
                    logs = connectionLogs,
                    activeWorkspaceId = activeWorkspace.id,
                    onToggleRule = { viewModel.upsertFirewallRule(it) },
                    onSaveBlockedDomains = { viewModel.updateStringPref("blocked_domains", it) },
                    onToggleWifiOnly = { viewModel.toggleBoolPref("fw_wifi_only", it) },
                    onClearLogs = { viewModel.clearFirewallLogs() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.SecurityDashboard> {
                SecurityDashboardScreen(
                    settings = settings,
                    vaultCount = vaultEntries.size,
                    usbMonitor = viewModel.usbMonitor,
                    onTogglePref = { k, v -> viewModel.toggleBoolPref(k, v) },
                    onUpdateInt = { k, v -> viewModel.updateIntPref(k, v) },
                    onSetDecoyPin = { viewModel.setDecoyPin(it) },
                    onPanicLock = { viewModel.panicLock() },
                    onOpenVault = { navController.navigate(ZacOsRoute.Vault) },
                    onOpenPermissions = { navController.navigate(ZacOsRoute.PermissionDashboard) },
                    onOpenByokSecrets = { navController.navigate(ZacOsRoute.ByokSecrets) },
                    onConfigurePattern = { viewModel.authRepository.goToStage(AuthStage.PATTERN_CREATE) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.Vault> {
                VaultScreen(
                    entries = vaultEntries,
                    activeWorkspaceId = activeWorkspace.id,
                    onEncryptFile = { viewModel.encryptFileToVault(it) },
                    onDeleteEntry = { viewModel.deleteVaultEntry(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.PermissionDashboard> {
                PermissionDashboardScreen(onBack = { navController.popBackStack() })
            }

            composable<ZacOsRoute.QuickTools> {
                QuickToolsScreen(
                    onOpenMiniApp = { id, title ->
                        viewModel.openMiniAppWindow(id, title)
                        navController.navigate(ZacOsRoute.FloatingWindows)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.CommandBar> {
                UniversalCommandBarScreen(
                    installedApps = installedApps,
                    onBack = { navController.popBackStack() },
                    onExecuteCommand = { cmd ->
                        viewModel.executeUniversalCommand(
                            cmd = cmd,
                            navigate = { target ->
                                navController.popBackStack()
                                navController.navigate(target)
                            },
                            triggerScreenshot = {
                                scope.launch {
                                    viewModel.captureController.captureInternalViewScreenshot(view, activeWorkspace.id)
                                }
                            }
                        )
                    }
                )
            }

            composable<ZacOsRoute.ResourceMonitor> {
                ResourceMonitorScreen(
                    activeWindowCount = windows.count { !it.isMinimized && !it.isHibernated },
                    maxWindowLimit = settings.maxActiveWindows,
                    linuxStatus = linuxConfig?.status ?: "Not Installed",
                    vmRunningCount = vmSessions.values.count { it.isRunning },
                    firewallRunning = firewallState.isRunning,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.FocusMode> {
                FocusModeScreen(
                    settings = settings,
                    activeWorkspace = activeWorkspace,
                    onToggleFocus = { viewModel.toggleBoolPref("focus_mode", it) },
                    onToggleQuiet = { viewModel.toggleBoolPref("quiet_mode", it) },
                    onSwitchToFocusWorkspace = { viewModel.switchWorkspace("focus") },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.RoutineManager> {
                RoutineManagerScreen(
                    routines = routines,
                    workspaces = workspaces,
                    onUpsertRoutine = { viewModel.upsertRoutine(it) },
                    onDeleteRoutine = { viewModel.deleteRoutine(it) },
                    onApplyRoutineSuggestion = { viewModel.applyRoutineSuggestion(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.Settings> {
                val ctx = LocalView.current.context
                SettingsScreen(
                    settings = settings,
                    authSession = authSession,
                    byokSecrets = byokSecrets,
                    onSaveByokPrimary = { label, secret -> viewModel.savePrimaryByokSecret(label, secret) },
                    onSaveByokOAuth = { clientId, clientSecret ->
                        viewModel.saveByokGoogleCredentials(clientId, clientSecret)
                    },
                    onLinkGoogleNow = { scope.launch { viewModel.authRepository.signInWithGoogle(ctx) } },
                    onConfigurePattern = { viewModel.authRepository.goToStage(AuthStage.PATTERN_CREATE) },
                    onTogglePref = { k, v -> viewModel.toggleBoolPref(k, v) },
                    onUpdateInt = { k, v -> viewModel.updateIntPref(k, v) },
                    onUpdateString = { k, v -> viewModel.updateStringPref(k, v) },
                    onNavigate = { navController.navigate(it) },
                    onLogout = { scope.launch { viewModel.authRepository.logout() } },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.ByokSecrets> {
                ByokSecretsScreen(
                    snapshot = byokSecrets,
                    onSavePrimary = { label, secret -> viewModel.savePrimaryByokSecret(label, secret) },
                    onClearPrimary = { viewModel.clearPrimaryByokSecret() },
                    onSaveOAuth = { clientId, clientSecret ->
                        viewModel.saveByokGoogleCredentials(clientId, clientSecret)
                    },
                    onClearOAuth = { viewModel.clearByokGoogleClientId() },
                    onClearOAuthSecret = { viewModel.clearByokGoogleClientSecret() },
                    onUpsertCustom = { id, keyName, provider, secret ->
                        viewModel.upsertCustomByokSecret(id, keyName, provider, secret)
                    },
                    onDeleteCustom = { id -> viewModel.deleteCustomByokSecret(id) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.BackupRestore> {
                BackupRestoreScreen(
                    backupManager = viewModel.backupManager,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.ErrorRecovery> {
                ErrorRecoveryScreen(
                    onRestoreLastLayout = { viewModel.restoreLastLayout() },
                    onResetWindowPositions = { viewModel.closeAllWindowsInWorkspace() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.CaptureStudio> {
                CaptureStudioScreen(
                    controller = viewModel.captureController,
                    settings = settings,
                    captures = captures,
                    activeWorkspaceId = activeWorkspace.id,
                    onEditScreenshot = { path -> navController.navigate(ZacOsRoute.ScreenshotEditor(path)) },
                    onEncryptCapture = { viewModel.encryptFileToVault(it) },
                    onDeleteCapture = { viewModel.deleteCaptureRecord(it) },
                    onOpenSettings = { navController.navigate(ZacOsRoute.CaptureSettings) },
                    onOpenExplorerCaptures = { path -> navController.navigate(ZacOsRoute.Explorer(initialPath = path)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.ScreenshotEditor> { entry ->
                val route = entry.toRoute<ZacOsRoute.ScreenshotEditor>()
                ScreenshotEditorScreen(
                    imagePath = route.imagePath,
                    workspaceId = activeWorkspace.id,
                    onSavedCapture = { viewModel.saveCaptureRecord(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ZacOsRoute.CaptureSettings> {
                CaptureSettingsScreen(
                    settings = settings,
                    onTogglePref = { k, v -> viewModel.toggleBoolPref(k, v) },
                    onUpdateInt = { k, v -> viewModel.updateIntPref(k, v) },
                    onUpdateString = { k, v -> viewModel.updateStringPref(k, v) },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // Movable Floating Capture Bubble (shown when enabled and not currently inside ScreenshotEditor)
        if (settings.captureBubbleVisible && !routeString.contains("ScreenshotEditor")) {
            FloatingCaptureBubble(
                captureState = captureState,
                onTakeScreenshot = {
                    scope.launch {
                        viewModel.captureController.captureInternalViewScreenshot(view, activeWorkspace.id)
                    }
                },
                onStartRecording = {
                    val needed = buildList {
                        if (settings.captureRecordMic && ContextCompat.checkSelfPermission(view.context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            add(Manifest.permission.RECORD_AUDIO)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(view.context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    if (needed.isNotEmpty()) {
                        quickPermLauncher.launch(needed.toTypedArray())
                    } else {
                        quickRecordLauncher.launch(viewModel.captureController.createMediaProjectionIntent())
                    }
                },
                onPauseRecording = { viewModel.captureController.pauseRecording() },
                onResumeRecording = { viewModel.captureController.resumeRecording() },
                onStopRecording = { viewModel.captureController.stopRecording() },
                onOpenCaptureStudio = { navController.navigate(ZacOsRoute.CaptureStudio) },
                onOpenCaptureSettings = { navController.navigate(ZacOsRoute.CaptureSettings) },
                onOpenEditorLatest = {
                    val latest = captures.firstOrNull { it.mimeType.startsWith("image/") }
                    if (latest != null) navController.navigate(ZacOsRoute.ScreenshotEditor(latest.filePath))
                    else navController.navigate(ZacOsRoute.CaptureStudio)
                }
            )
        }

        // Post-Screenshot Quick Preview & Action Toolbar
        AnimatedVisibility(
            visible = captureState.lastScreenshotPath != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(16.dp)
        ) {
            val shotPath = captureState.lastScreenshotPath.orEmpty()
            Surface(
                color = ZacBgSecondary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ZacCyan, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Screenshot Saved", style = MaterialTheme.typography.titleSmall, color = ZacCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = {
                            viewModel.captureController.clearPreviewBanner()
                            navController.navigate(ZacOsRoute.ScreenshotEditor(shotPath))
                        }) { Text("Edit") }
                        OutlinedButton(onClick = {
                            viewModel.captureController.clearPreviewBanner()
                            navController.navigate(ZacOsRoute.CaptureStudio)
                        }) { Text("Library") }
                        TextButton(onClick = { viewModel.captureController.clearPreviewBanner() }) { Text("Dismiss") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplyFlagSecure(enabled: Boolean) {
    val context = LocalView.current.context
    DisposableEffect(enabled) {
        val window = (context as? Activity)?.window
        if (enabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
