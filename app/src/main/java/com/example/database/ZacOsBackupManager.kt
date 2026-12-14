package com.example.database

import android.content.Context
import android.net.Uri
import com.example.security.CryptoEngine
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ZacOsBackupBundle(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val workspaces: List<WorkspaceEntity>,
    val savedLayouts: List<SavedLayoutEntity>,
    val notes: List<NoteEntity>,
    val routines: List<RoutineRuleEntity>,
    val people: List<PeopleContactEntity>,
    val vmConfigs: List<VmConfigEntity>,
    val linuxConfig: LinuxConfigEntity?,
    val bookmarks: List<FileBookmarkEntity>
)

class ZacOsBackupManager(
    private val context: Context,
    private val db: ZacOsDatabase
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun createEncryptedBackup(passphrase: String): File {
        require(passphrase.length >= 6) { "Backup passphrase must be at least 6 characters" }
        val bundle = ZacOsBackupBundle(
            workspaces = db.workspaceDao().getAllOnce(),
            savedLayouts = db.savedLayoutDao().getAllOnce(),
            notes = db.noteDao().getAllOnce(),
            routines = db.routineDao().getAllOnce(),
            people = db.peopleDao().getAllOnce(),
            vmConfigs = db.virtualizationDao().getVmsOnce(),
            linuxConfig = db.virtualizationDao().getLinuxConfigOnce(),
            bookmarks = db.bookmarkDao().getAllOnce()
        )
        // Intentionally excludes raw passwords, pattern verifiers, OAuth tokens, and Keystore keys.
        val rawJson = json.encodeToString(bundle)
        val encrypted = CryptoEngine.encryptWithPassphrase(rawJson, passphrase)
        val outFile = File(
            ZacOsDirectories.backupDir(context),
            "zacos_backup_${System.currentTimeMillis()}.zacosbak"
        )
        outFile.writeText(encrypted)
        return outFile
    }

    suspend fun restoreFromEncryptedText(encryptedPayload: String, passphrase: String): ZacOsBackupBundle {
        val rawJson = CryptoEngine.decryptWithPassphrase(encryptedPayload.trim(), passphrase)
        val bundle = json.decodeFromString<ZacOsBackupBundle>(rawJson)
        if (bundle.workspaces.isNotEmpty()) db.workspaceDao().upsertAll(bundle.workspaces)
        if (bundle.savedLayouts.isNotEmpty()) db.savedLayoutDao().upsertAll(bundle.savedLayouts)
        if (bundle.notes.isNotEmpty()) db.noteDao().upsertAll(bundle.notes)
        if (bundle.routines.isNotEmpty()) db.routineDao().upsertAll(bundle.routines)
        if (bundle.people.isNotEmpty()) db.peopleDao().upsertAll(bundle.people)
        if (bundle.vmConfigs.isNotEmpty()) db.virtualizationDao().upsertVms(bundle.vmConfigs)
        bundle.linuxConfig?.let { db.virtualizationDao().upsertLinuxConfig(it) }
        if (bundle.bookmarks.isNotEmpty()) db.bookmarkDao().upsertAll(bundle.bookmarks)
        return bundle
    }

    suspend fun restoreFromUri(uri: Uri, passphrase: String): ZacOsBackupBundle {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: throw IllegalStateException("Unable to read backup file")
        return restoreFromEncryptedText(text, passphrase)
    }
}
