package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String = "layers",
    val accentHex: Long = 0xFF00D5FF,
    val wallpaperStyle: String = "nebula_cyan",
    val isProtected: Boolean = false,
    val isDecoy: Boolean = false,
    val focusEnabled: Boolean = false,
    val notificationPolicy: String = "standard",
    val assignedAppsCsv: String = "",
    val pinnedFilesCsv: String = "",
    val layoutPreset: String = "Freeform",
    val snapshotJson: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "window_sessions")
data class WindowSessionEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val appId: String,
    val title: String,
    val xNorm: Float = 0.08f,
    val yNorm: Float = 0.08f,
    val widthNorm: Float = 0.82f,
    val heightNorm: Float = 0.48f,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val isHibernated: Boolean = false,
    val zOrder: Int = 1,
    val groupTag: String = "Default",
    val statePayload: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "saved_layouts")
data class SavedLayoutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val workspaceId: String,
    val paneMode: String,
    val windowsJson: String,
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey val id: String,
    val originalName: String,
    val encryptedPath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val workspaceId: String,
    val isCapture: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "clipboard_entries")
data class ClipboardEntryEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val content: String,
    val isSensitive: Boolean = false,
    val expiresAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "firewall_rules")
data class FirewallRuleEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val allowWifi: Boolean = true,
    val allowCellular: Boolean = true,
    val isBlocked: Boolean = false,
    val workspaceId: String = "all",
    val bytesRx: Long = 0L,
    val bytesTx: Long = 0L
)

@Serializable
@Entity(tableName = "connection_logs")
data class ConnectionLogEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val destinationHost: String,
    val destinationIp: String,
    val port: Int,
    val protocol: String,
    val action: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "routine_rules")
data class RoutineRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val triggerType: String,
    val triggerValue: String,
    val targetWorkspaceId: String,
    val enableFocus: Boolean = false,
    val enableQuiet: Boolean = false,
    val isEnabled: Boolean = true
)

@Serializable
@Entity(tableName = "people_contacts")
data class PeopleContactEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val phone: String = "",
    val email: String = "",
    val workspaceId: String = "personal",
    val sharedFilePath: String = "",
    val privacyRule: String = "Standard",
    val isPinned: Boolean = true,
    val lastInteractionAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "iso_images")
data class IsoImageEntity(
    @PrimaryKey val id: String,
    val name: String,
    val filePath: String,
    val sizeBytes: Long,
    val volumeId: String,
    val arch: String,
    val osFamily: String,
    val sha256: String,
    val isCompatible: Boolean,
    val compatibilityNote: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "vm_configs")
data class VmConfigEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isoId: String,
    val isoPath: String,
    val arch: String,
    val ramMb: Int = 1024,
    val cpuCores: Int = 2,
    val diskPath: String,
    val diskSizeGb: Int = 8,
    val bootOrder: String = "cd,disk",
    val resolution: String = "1280x720",
    val networkMode: String = "user-nat",
    val sharedDir: String = "",
    val status: String = "Stopped",
    val lastRunAt: Long = 0L
)

@Serializable
@Entity(tableName = "linux_configs")
data class LinuxConfigEntity(
    @PrimaryKey val id: String,
    val distro: String = "Debian 12 (Bookworm)",
    val arch: String = "arm64",
    val rootfsPath: String,
    val homePath: String,
    val desktopEnv: String = "XFCE",
    val resolution: String = "1440x900",
    val status: String = "Not Installed",
    val envVarsJson: String = "HOME=/root,TERM=xterm-256color,LANG=C.UTF-8",
    val installedPackagesCsv: String = "bash,coreutils,apt",
    val lastStartedAt: Long = 0L
)

@Serializable
@Entity(tableName = "capture_records")
data class CaptureRecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val category: String,
    val mimeType: String,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val workspaceId: String = "personal",
    val isEncrypted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "file_bookmarks")
data class FileBookmarkEntity(
    @PrimaryKey val id: String,
    val label: String,
    val path: String,
    val isSavedSearch: Boolean = false,
    val query: String = "",
    val workspaceId: String = "personal",
    val createdAt: Long = System.currentTimeMillis()
)
