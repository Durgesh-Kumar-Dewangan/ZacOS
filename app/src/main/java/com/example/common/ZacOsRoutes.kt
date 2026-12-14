package com.example.common

import kotlinx.serialization.Serializable

sealed interface ZacOsRoute {
    @Serializable data object Home : ZacOsRoute
    @Serializable data object AppDrawer : ZacOsRoute
    @Serializable data object WorkspaceManager : ZacOsRoute
    @Serializable data class WorkspaceEditor(val workspaceId: String) : ZacOsRoute
    @Serializable data object WindowManager : ZacOsRoute
    @Serializable data object FloatingWindows : ZacOsRoute
    @Serializable data class SplitLayout(val mode: String = "Split2") : ZacOsRoute
    @Serializable data object SavedLayouts : ZacOsRoute
    @Serializable data object PeopleHub : ZacOsRoute
    @Serializable data class Explorer(val initialPath: String = "", val dualPane: Boolean = false) : ZacOsRoute
    @Serializable data class SearchResults(val query: String = "") : ZacOsRoute
    @Serializable data class FilePreview(val filePath: String) : ZacOsRoute
    @Serializable data object IsoLibrary : ZacOsRoute
    @Serializable data object LinuxInstall : ZacOsRoute
    @Serializable data object LinuxTerminal : ZacOsRoute
    @Serializable data object LinuxDesktop : ZacOsRoute
    @Serializable data object VmDashboard : ZacOsRoute
    @Serializable data object VmCreation : ZacOsRoute
    @Serializable data class VmConsole(val vmId: String = "") : ZacOsRoute
    @Serializable data object Firewall : ZacOsRoute
    @Serializable data object SecurityDashboard : ZacOsRoute
    @Serializable data object Vault : ZacOsRoute
    @Serializable data object PermissionDashboard : ZacOsRoute
    @Serializable data object QuickTools : ZacOsRoute
    @Serializable data object CommandBar : ZacOsRoute
    @Serializable data object ResourceMonitor : ZacOsRoute
    @Serializable data object FocusMode : ZacOsRoute
    @Serializable data object RoutineManager : ZacOsRoute
    @Serializable data object Settings : ZacOsRoute
    @Serializable data object ByokSecrets : ZacOsRoute
    @Serializable data object BackupRestore : ZacOsRoute
    @Serializable data object ErrorRecovery : ZacOsRoute
    @Serializable data object CaptureStudio : ZacOsRoute
    @Serializable data class ScreenshotEditor(val imagePath: String) : ZacOsRoute
    @Serializable data object CaptureSettings : ZacOsRoute
}
