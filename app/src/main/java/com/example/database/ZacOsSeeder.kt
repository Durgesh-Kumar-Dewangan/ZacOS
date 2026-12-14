package com.example.database

import android.content.Context
import java.io.File

object ZacOsSeeder {
    suspend fun seedIfEmpty(context: Context, db: ZacOsDatabase) {
        ZacOsDirectories.ensureAll(context)
        seedSampleFiles(context)

        val workspaceDao = db.workspaceDao()
        if (workspaceDao.getAllOnce().isEmpty()) {
            val defaults = listOf(
                WorkspaceEntity(
                    id = "personal",
                    name = "Personal",
                    iconKey = "home",
                    accentHex = 0xFF00D5FF,
                    wallpaperStyle = "nebula_cyan",
                    assignedAppsCsv = "explorer,notes,web_reader,capture_studio,calculator",
                    layoutPreset = "Freeform",
                    sortOrder = 0
                ),
                WorkspaceEntity(
                    id = "work",
                    name = "Work",
                    iconKey = "work",
                    accentHex = 0xFF3978FF,
                    wallpaperStyle = "cobalt_grid",
                    assignedAppsCsv = "explorer,text_editor,web_reader,people_hub,notes",
                    layoutPreset = "Split 2-Pane",
                    sortOrder = 1
                ),
                WorkspaceEntity(
                    id = "environment",
                    name = "Environment",
                    iconKey = "hub",
                    accentHex = 0xFF10E88A,
                    wallpaperStyle = "matrix_emerald",
                    assignedAppsCsv = "explorer,firewall,security_hub,resource_monitor,command_console",
                    layoutPreset = "Three-Pane",
                    sortOrder = 2
                ),
                WorkspaceEntity(
                    id = "sandbox_01",
                    name = "Sandbox 01",
                    iconKey = "shield",
                    accentHex = 0xFF9257FF,
                    wallpaperStyle = "violet_pulse",
                    isProtected = true,
                    assignedAppsCsv = "web_reader,vault,explorer,clipboard,firewall",
                    layoutPreset = "Isolated Dual",
                    sortOrder = 3
                ),
                WorkspaceEntity(
                    id = "sandbox_02",
                    name = "Sandbox 02",
                    iconKey = "security",
                    accentHex = 0xFF00D5FF,
                    wallpaperStyle = "obsidian_slate",
                    isProtected = true,
                    assignedAppsCsv = "web_reader,file_drop,notes",
                    layoutPreset = "Freeform",
                    sortOrder = 4
                ),
                WorkspaceEntity(
                    id = "pipeline_01",
                    name = "Pipeline 01",
                    iconKey = "terminal",
                    accentHex = 0xFFFFB020,
                    wallpaperStyle = "amber_circuit",
                    assignedAppsCsv = "command_console,task_inspector,text_editor,linux_terminal",
                    layoutPreset = "Four-Pane",
                    sortOrder = 5
                ),
                WorkspaceEntity(
                    id = "development",
                    name = "Development",
                    iconKey = "code",
                    accentHex = 0xFF00D5FF,
                    wallpaperStyle = "cobalt_grid",
                    assignedAppsCsv = "text_editor,command_console,linux_terminal,explorer,system_info",
                    layoutPreset = "Code + Terminal",
                    sortOrder = 6
                ),
                WorkspaceEntity(
                    id = "focus",
                    name = "Focus",
                    iconKey = "center_focus_strong",
                    accentHex = 0xFF10E88A,
                    wallpaperStyle = "deep_void",
                    focusEnabled = true,
                    notificationPolicy = "quiet",
                    assignedAppsCsv = "notes,text_editor,unit_converter",
                    layoutPreset = "Single Focus",
                    sortOrder = 7
                ),
                WorkspaceEntity(
                    id = "debian_lab",
                    name = "Debian Lab",
                    iconKey = "developer_board",
                    accentHex = 0xFF9257FF,
                    wallpaperStyle = "violet_pulse",
                    assignedAppsCsv = "linux_terminal,linux_desktop,vm_dashboard,iso_library,explorer",
                    layoutPreset = "Linux + Notes",
                    sortOrder = 8
                )
            )
            workspaceDao.upsertAll(defaults)
        }

        val layoutDao = db.savedLayoutDao()
        if (layoutDao.getAllOnce().isEmpty()) {
            val presets = listOf(
                SavedLayoutEntity(
                    id = "preset_browser_notes",
                    name = "Browser + Notes",
                    description = "Safe Web Reader alongside Scratchpad Notes",
                    workspaceId = "personal",
                    paneMode = "Split2",
                    windowsJson = "web_reader|Safe Web Reader|0.02|0.04|0.56|0.88;notes|Scratchpad Notes|0.60|0.04|0.38|0.88",
                    isPreset = true
                ),
                SavedLayoutEntity(
                    id = "preset_explorer_pdf",
                    name = "File Manager + PDF",
                    description = "ZacOS Explorer paired with Document Preview",
                    workspaceId = "work",
                    paneMode = "Split2",
                    windowsJson = "explorer|ZacOS Explorer|0.02|0.04|0.48|0.88;text_editor|Document Viewer|0.52|0.04|0.46|0.88",
                    isPreset = true
                ),
                SavedLayoutEntity(
                    id = "preset_code_terminal",
                    name = "Code Editor + Terminal",
                    description = "Code Editor & Command Console developer pair",
                    workspaceId = "development",
                    paneMode = "Split2",
                    windowsJson = "text_editor|Code Editor|0.02|0.04|0.52|0.88;command_console|Command Console|0.56|0.04|0.42|0.88",
                    isPreset = true
                ),
                SavedLayoutEntity(
                    id = "preset_linux_notes",
                    name = "Linux + Notes",
                    description = "Debian Userspace Shell with Scratchpad Notes",
                    workspaceId = "debian_lab",
                    paneMode = "Split2",
                    windowsJson = "command_console|Debian Shell|0.02|0.04|0.58|0.88;notes|Lab Notes|0.62|0.04|0.36|0.88",
                    isPreset = true
                ),
                SavedLayoutEntity(
                    id = "preset_chat_browser",
                    name = "Chat + Browser",
                    description = "People Hub quick relay with Safe Web Reader",
                    workspaceId = "sandbox_01",
                    paneMode = "Split2",
                    windowsJson = "file_drop|Quick File Drop|0.02|0.04|0.42|0.88;web_reader|Safe Web Reader|0.46|0.04|0.52|0.88",
                    isPreset = true
                ),
                SavedLayoutEntity(
                    id = "preset_three_pane_research",
                    name = "Three-pane Research",
                    description = "Safe Web Reader + Notes + Clipboard History",
                    workspaceId = "environment",
                    paneMode = "Split3",
                    windowsJson = "web_reader|Safe Web Reader|0.02|0.04|0.48|0.88;notes|Research Notes|0.52|0.04|0.46|0.43;clipboard|Clipboard History|0.52|0.49|0.46|0.43",
                    isPreset = true
                ),
                SavedLayoutEntity(
                    id = "preset_four_pane_prod",
                    name = "Four-pane Productivity",
                    description = "Notes + Calculator + System Info + Task Inspector",
                    workspaceId = "pipeline_01",
                    paneMode = "Grid4",
                    windowsJson = "notes|Notes|0.02|0.04|0.47|0.43;calculator|Calculator|0.51|0.04|0.47|0.43;system_info|System Info|0.02|0.49|0.47|0.43;task_inspector|Task Inspector|0.51|0.49|0.47|0.43",
                    isPreset = true
                )
            )
            layoutDao.upsertAll(presets)
        }

        val routineDao = db.routineDao()
        if (routineDao.getAllOnce().isEmpty()) {
            routineDao.upsertAll(
                listOf(
                    RoutineRuleEntity(
                        id = "routine_low_battery",
                        name = "Low Battery Workspace Guard",
                        triggerType = "BATTERY_BELOW",
                        triggerValue = "20",
                        targetWorkspaceId = "focus",
                        enableFocus = true,
                        enableQuiet = true,
                        isEnabled = true
                    ),
                    RoutineRuleEntity(
                        id = "routine_work_wifi",
                        name = "Workday Focus Suggestion",
                        triggerType = "TIME_RANGE",
                        triggerValue = "09:00-17:00",
                        targetWorkspaceId = "work",
                        enableFocus = false,
                        enableQuiet = false,
                        isEnabled = true
                    ),
                    RoutineRuleEntity(
                        id = "routine_bt_keyboard",
                        name = "External Keyboard Dev Layout",
                        triggerType = "BLUETOOTH_HID",
                        triggerValue = "Keyboard",
                        targetWorkspaceId = "development",
                        enableFocus = false,
                        enableQuiet = false,
                        isEnabled = true
                    )
                )
            )
        }

        val virtDao = db.virtualizationDao()
        if (virtDao.getLinuxConfigOnce() == null) {
            virtDao.upsertLinuxConfig(
                LinuxConfigEntity(
                    id = "debian_arm64_primary",
                    distro = "Debian 12 (Bookworm)",
                    arch = "arm64",
                    rootfsPath = File(ZacOsDirectories.linuxDir(context), "debian-arm64-rootfs").absolutePath,
                    homePath = ZacOsDirectories.linuxHomeDir(context).absolutePath,
                    desktopEnv = "XFCE",
                    resolution = "1440x900",
                    status = "Not Installed"
                )
            )
        }

        val noteDao = db.noteDao()
        if (noteDao.getAllOnce().isEmpty()) {
            noteDao.upsert(
                NoteEntity(
                    id = "note_welcome",
                    workspaceId = "personal",
                    title = "ZacOS Quick Field Guide",
                    content = "• Swipe upper-left edge for Workspaces\n• Swipe upper-right edge for Window Switcher\n• Three-finger swipe down for Capture Studio Screenshot\n• Press Command Bar (⌘) to launch tools or run actions"
                )
            )
        }
    }

    private fun seedSampleFiles(context: Context) {
        val docs = ZacOsDirectories.documentsDir(context)
        val readme = File(docs, "ZacOS_QuickStart.md")
        if (!readme.exists()) {
            readme.writeText(
                """
                # ZacOS Operating Environment
                
                - **Workspaces**: 9 isolated environments with independent windows & focus modes.
                - **ZacOS Explorer**: Multi-tab & dual-pane file browser with SHA-256 verification and ZIP tools.
                - **Capture Studio**: Buttonless screenshots, screen recording, and full annotation editor.
                - **Security**: Android Keystore AES-256-GCM vault & local VpnService firewall.
                """.trimIndent()
            )
        }
        val script = File(docs, "debian_env_check.sh")
        if (!script.exists()) {
            script.writeText(
                """
                #!/bin/sh
                uname -a
                echo "HOME=${'$'}HOME"
                df -h
                """.trimIndent()
            )
        }
    }
}
