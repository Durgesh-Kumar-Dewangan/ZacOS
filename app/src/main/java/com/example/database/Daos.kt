package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllOnce(): List<WorkspaceEntity>

    @Query("SELECT * FROM workspaces WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WorkspaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WorkspaceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<WorkspaceEntity>)

    @Query("DELETE FROM workspaces WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface WindowSessionDao {
    @Query("SELECT * FROM window_sessions WHERE workspaceId = :workspaceId ORDER BY zOrder ASC")
    fun observeByWorkspace(workspaceId: String): Flow<List<WindowSessionEntity>>

    @Query("SELECT * FROM window_sessions ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WindowSessionEntity>>

    @Query("SELECT * FROM window_sessions ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<WindowSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WindowSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<WindowSessionEntity>)

    @Query("DELETE FROM window_sessions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM window_sessions WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspace(workspaceId: String)

    @Query("DELETE FROM window_sessions")
    suspend fun clearAll()
}

@Dao
interface SavedLayoutDao {
    @Query("SELECT * FROM saved_layouts ORDER BY isPreset DESC, createdAt DESC")
    fun observeAll(): Flow<List<SavedLayoutEntity>>

    @Query("SELECT * FROM saved_layouts")
    suspend fun getAllOnce(): List<SavedLayoutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SavedLayoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SavedLayoutEntity>)

    @Query("DELETE FROM saved_layouts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<VaultEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VaultEntryEntity)

    @Query("DELETE FROM vault_entries WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE workspaceId = :workspaceId ORDER BY updatedAt DESC")
    fun observeByWorkspace(workspaceId: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllOnce(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_entries WHERE workspaceId = :workspaceId ORDER BY createdAt DESC")
    fun observeByWorkspace(workspaceId: String): Flow<List<ClipboardEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ClipboardEntryEntity)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM clipboard_entries WHERE isSensitive = 1")
    suspend fun clearSensitive()

    @Query("DELETE FROM clipboard_entries WHERE expiresAt > 0 AND expiresAt < :now")
    suspend fun purgeExpired(now: Long)
}

@Dao
interface FirewallDao {
    @Query("SELECT * FROM firewall_rules ORDER BY appLabel ASC")
    fun observeRules(): Flow<List<FirewallRuleEntity>>

    @Query("SELECT * FROM firewall_rules")
    suspend fun getRulesOnce(): List<FirewallRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: FirewallRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<FirewallRuleEntity>)

    @Query("SELECT * FROM connection_logs ORDER BY timestamp DESC LIMIT 150")
    fun observeLogs(): Flow<List<ConnectionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ConnectionLogEntity)

    @Query("DELETE FROM connection_logs")
    suspend fun clearLogs()
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_rules ORDER BY name ASC")
    fun observeAll(): Flow<List<RoutineRuleEntity>>

    @Query("SELECT * FROM routine_rules")
    suspend fun getAllOnce(): List<RoutineRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: RoutineRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<RoutineRuleEntity>)

    @Query("DELETE FROM routine_rules WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PeopleDao {
    @Query("SELECT * FROM people_contacts ORDER BY isPinned DESC, displayName ASC")
    fun observeAll(): Flow<List<PeopleContactEntity>>

    @Query("SELECT * FROM people_contacts")
    suspend fun getAllOnce(): List<PeopleContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: PeopleContactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(contacts: List<PeopleContactEntity>)

    @Query("DELETE FROM people_contacts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface VirtualizationDao {
    @Query("SELECT * FROM iso_images ORDER BY addedAt DESC")
    fun observeIsos(): Flow<List<IsoImageEntity>>

    @Query("SELECT * FROM iso_images")
    suspend fun getIsosOnce(): List<IsoImageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIso(iso: IsoImageEntity)

    @Query("DELETE FROM iso_images WHERE id = :id")
    suspend fun deleteIso(id: String)

    @Query("SELECT * FROM vm_configs ORDER BY lastRunAt DESC, name ASC")
    fun observeVms(): Flow<List<VmConfigEntity>>

    @Query("SELECT * FROM vm_configs")
    suspend fun getVmsOnce(): List<VmConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVm(vm: VmConfigEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVms(vms: List<VmConfigEntity>)

    @Query("DELETE FROM vm_configs WHERE id = :id")
    suspend fun deleteVm(id: String)

    @Query("SELECT * FROM linux_configs LIMIT 1")
    fun observeLinuxConfig(): Flow<LinuxConfigEntity?>

    @Query("SELECT * FROM linux_configs LIMIT 1")
    suspend fun getLinuxConfigOnce(): LinuxConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLinuxConfig(config: LinuxConfigEntity)
}

@Dao
interface CaptureDao {
    @Query("SELECT * FROM capture_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CaptureRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: CaptureRecordEntity)

    @Update
    suspend fun update(record: CaptureRecordEntity)

    @Query("DELETE FROM capture_records WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM file_bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FileBookmarkEntity>>

    @Query("SELECT * FROM file_bookmarks")
    suspend fun getAllOnce(): List<FileBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FileBookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FileBookmarkEntity>)

    @Query("DELETE FROM file_bookmarks WHERE id = :id")
    suspend fun deleteById(id: String)
}
