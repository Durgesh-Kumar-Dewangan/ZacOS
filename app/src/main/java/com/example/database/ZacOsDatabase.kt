package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

@Database(
    entities = [
        WorkspaceEntity::class,
        WindowSessionEntity::class,
        SavedLayoutEntity::class,
        VaultEntryEntity::class,
        NoteEntity::class,
        ClipboardEntryEntity::class,
        FirewallRuleEntity::class,
        ConnectionLogEntity::class,
        RoutineRuleEntity::class,
        PeopleContactEntity::class,
        IsoImageEntity::class,
        VmConfigEntity::class,
        LinuxConfigEntity::class,
        CaptureRecordEntity::class,
        FileBookmarkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ZacOsDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun windowSessionDao(): WindowSessionDao
    abstract fun savedLayoutDao(): SavedLayoutDao
    abstract fun vaultDao(): VaultDao
    abstract fun noteDao(): NoteDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun firewallDao(): FirewallDao
    abstract fun routineDao(): RoutineDao
    abstract fun peopleDao(): PeopleDao
    abstract fun virtualizationDao(): VirtualizationDao
    abstract fun captureDao(): CaptureDao
    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        @Volatile
        private var INSTANCE: ZacOsDatabase? = null

        fun getInstance(context: Context): ZacOsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZacOsDatabase::class.java,
                    "zacos_core.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object ZacOsDirectories {
    fun rootDir(context: Context): File = File(context.filesDir, "ZacOS").apply { mkdirs() }
    fun capturesDir(context: Context): File = File(rootDir(context), "Captures").apply { mkdirs() }
    fun screenshotsDir(context: Context): File = File(capturesDir(context), "Screenshots").apply { mkdirs() }
    fun recordingsDir(context: Context): File = File(capturesDir(context), "Recordings").apply { mkdirs() }
    fun editedCapturesDir(context: Context): File = File(capturesDir(context), "Edited").apply { mkdirs() }
    fun tempCapturesDir(context: Context): File = File(capturesDir(context), "Temporary").apply { mkdirs() }
    fun isoDir(context: Context): File = File(rootDir(context), "ISOs").apply { mkdirs() }
    fun vmDisksDir(context: Context): File = File(rootDir(context), "VM_Disks").apply { mkdirs() }
    fun linuxDir(context: Context): File = File(rootDir(context), "Linux").apply { mkdirs() }
    fun linuxHomeDir(context: Context): File = File(linuxDir(context), "home/zacos").apply { mkdirs() }
    fun vaultDir(context: Context): File = File(rootDir(context), "Vault").apply { mkdirs() }
    fun trashDir(context: Context): File = File(rootDir(context), "Trash").apply { mkdirs() }
    fun documentsDir(context: Context): File = File(rootDir(context), "Documents").apply { mkdirs() }
    fun backupDir(context: Context): File = File(rootDir(context), "Backups").apply { mkdirs() }

    fun ensureAll(context: Context) {
        rootDir(context)
        screenshotsDir(context)
        recordingsDir(context)
        editedCapturesDir(context)
        tempCapturesDir(context)
        isoDir(context)
        vmDisksDir(context)
        linuxHomeDir(context)
        vaultDir(context)
        trashDir(context)
        documentsDir(context)
        backupDir(context)
    }
}
