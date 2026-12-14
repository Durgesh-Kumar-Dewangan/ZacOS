package com.example

import com.example.common.CommandCatalog
import com.example.database.WindowSessionEntity
import com.example.database.WorkspaceEntity
import com.example.database.ZacOsBackupBundle
import com.example.filemanager.FileManagerEngine
import com.example.security.ByokSecretStore
import com.example.security.CryptoEngine
import com.example.security.InMemoryKeyValueStorage
import com.example.windowmanager.WindowLayoutEngine
import com.example.windowmanager.evaluateBasicExpression
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files

class ExampleUnitTest {

    @Test
    fun pbkdf2PatternHash_verifiesCorrectAndRejectsWrong() {
        val salt = CryptoEngine.generateSaltHex()
        val pattern = "0-1-2-5-8"
        val hash = CryptoEngine.hashSecretWithSalt(pattern, salt)

        assertTrue(CryptoEngine.verifySecret("0-1-2-5-8", salt, hash))
        assertFalse(CryptoEngine.verifySecret("0-1-2-4-8", salt, hash))
        assertNotEquals(pattern, hash)
    }

    @Test
    fun aesGcmFileEncryptionAndChecksums_roundTripCorrectly() {
        val tempDir = Files.createTempDirectory("zacos_crypto_test").toFile()
        try {
            val plainFile = File(tempDir, "vault_note.txt").apply {
                writeText("Top Secret ZacOS Workspace Key Material")
            }
            val encryptedFile = File(tempDir, "vault_note.zacvault")
            val shaBefore = CryptoEngine.computeDigest(plainFile, "SHA-256")
            val md5Before = CryptoEngine.computeDigest(plainFile, "MD5")

            CryptoEngine.encryptFile(plainFile, encryptedFile)
            assertTrue(encryptedFile.exists())
            assertFalse(encryptedFile.readBytes().decodeToString().contains("Top Secret"))

            val decryptedBytes = CryptoEngine.decryptFileToBytes(encryptedFile)
            assertEquals("Top Secret ZacOS Workspace Key Material", String(decryptedBytes, Charsets.UTF_8))
            assertEquals(64, shaBefore.length)
            assertEquals(32, md5Before.length)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun fileManagerEngine_zipCopyMoveRenameAndIsoInspection() = runBlocking {
        val tempDir = Files.createTempDirectory("zacos_fm_test").toFile()
        try {
            val srcDir = File(tempDir, "src").apply { mkdirs() }
            val dstDir = File(tempDir, "dst").apply { mkdirs() }
            val f1 = File(srcDir, "alpha.txt").apply { writeText("hello zacos explorer") }

            val copied = FileManagerEngine.copyFileOrDir(f1, dstDir)
            assertTrue(copied.exists())
            assertTrue(f1.exists())

            val renamed = FileManagerEngine.renameFile(copied, "beta.txt")
            assertEquals("beta.txt", renamed.name)

            val zipFile = File(tempDir, "test.zip")
            FileManagerEngine.createZip(listOf(f1, renamed), zipFile)
            val extractDir = File(tempDir, "extracted")
            val extractedCount = FileManagerEngine.extractZip(zipFile, extractDir)
            assertEquals(2, extractedCount)
            assertTrue(File(extractDir, "alpha.txt").exists())
            assertTrue(File(extractDir, "beta.txt").exists())

            // Test ISO-9660 Primary Volume Descriptor parsing
            val isoFile = File(tempDir, "debian-12-arm64.iso")
            RandomAccessFile(isoFile, "rw").use { raf ->
                raf.setLength(32768L + 128L)
                raf.seek(32768L + 1L)
                raf.write("CD001".toByteArray(Charsets.US_ASCII))
                raf.seek(32768L + 40L)
                raf.write("DEBIAN_12_ARM64".padEnd(32, ' ').toByteArray(Charsets.US_ASCII))
            }
            val meta = FileManagerEngine.inspectIsoMetadata(isoFile)
            assertEquals("DEBIAN_12_ARM64", meta.volumeId)
            assertEquals("arm64", meta.arch)
            assertTrue(meta.isCompatible)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun backupBundleSerialization_roundTripsWithoutSecrets() {
        val bundle = ZacOsBackupBundle(
            workspaces = listOf(WorkspaceEntity(id = "personal", name = "Personal")),
            savedLayouts = emptyList(),
            notes = emptyList(),
            routines = emptyList(),
            people = emptyList(),
            vmConfigs = emptyList(),
            linuxConfig = null,
            bookmarks = emptyList()
        )
        val jsonText = Json.encodeToString(bundle)
        val decoded = Json.decodeFromString<ZacOsBackupBundle>(jsonText)
        assertEquals(1, decoded.workspaces.size)
        assertEquals("Personal", decoded.workspaces[0].name)
    }

    @Test
    fun windowLayoutEngine_snapTileCascadeAndHibernation() {
        val w1 = WindowSessionEntity(id = "1", workspaceId = "personal", appId = "notes", title = "Notes", zOrder = 1)
        val w2 = WindowSessionEntity(id = "2", workspaceId = "personal", appId = "calculator", title = "Calc", zOrder = 2)
        val w3 = WindowSessionEntity(id = "3", workspaceId = "personal", appId = "clipboard", title = "Clip", zOrder = 3)
        val w4 = WindowSessionEntity(id = "4", workspaceId = "personal", appId = "web_reader", title = "Browser", zOrder = 4)

        val left = WindowLayoutEngine.snapLeft(w1)
        assertEquals(0.01f, left.xNorm, 0.001f)
        assertEquals(0.485f, left.widthNorm, 0.001f)

        val tiled = WindowLayoutEngine.tileGrid(listOf(w1, w2, w3, w4))
        assertEquals(4, tiled.size)
        assertTrue(tiled[1].xNorm > tiled[0].xNorm)

        val hibernated = WindowLayoutEngine.applyHibernationLimit(listOf(w1, w2, w3, w4), maxActive = 3)
        assertTrue(hibernated.first { it.id == "1" }.isHibernated)
        assertFalse(hibernated.first { it.id == "4" }.isHibernated)

        val serialized = WindowLayoutEngine.serializeWindows(listOf(w1, w2))
        val restored = WindowLayoutEngine.deserializeToSessions(serialized, "work")
        assertEquals(2, restored.size)
        assertEquals("work", restored[0].workspaceId)
        assertEquals("notes", restored[0].appId)
    }

    @Test
    fun calculatorAndCommandCatalog_workAccurately() {
        assertEquals("42", evaluateBasicExpression("6*7"))
        assertEquals("Div/0", evaluateBasicExpression("5/0"))
        assertTrue(CommandCatalog.match("Open Terminal").any { it.id == "open_terminal" })
        assertTrue(CommandCatalog.match("Search Files report").first().id == "search_files:report")
        assertTrue(CommandCatalog.match("BYOK").any { it.id == "open_byok_secrets" })
    }

    @Test
    fun byokSecretStore_enforcesMandatoryValueAndPersistsEncryptedPermanently() {
        val backingStorage = InMemoryKeyValueStorage()
        val store = ByokSecretStore(backingStorage)

        assertTrue(store.savePrimaryByokSecret("Gemini", "   ").isFailure)
        assertTrue(store.saveGoogleWebClientId("").isFailure)
        assertTrue(store.upsertCustomSecret(null, "MY_KEY", "Custom", "").isFailure)

        assertTrue(store.savePrimaryByokSecret("Custom AI", "sk-live-secret-987654321").isSuccess)
        assertTrue(store.saveGoogleWebCredentials("12345-abc.apps.googleusercontent.com", "GOCSPX-secret-value-7788").isSuccess)
        assertTrue(store.upsertCustomSecret(null, "WEBHOOK_TOKEN", "CI", "tok_xyz_9999").isSuccess)

        // Verify persisted value is encrypted in backing storage and NOT plaintext
        val rawStored = backingStorage.getString("encrypted_byok_bundle_v1") ?: ""
        assertTrue(rawStored.isNotBlank())
        assertFalse(rawStored.contains("sk-live-secret"))
        assertFalse(rawStored.contains("GOCSPX-secret"))
        assertFalse(rawStored.contains("tok_xyz_9999"))

        // Re-instantiate store from permanent backing storage (simulating cold restart / post-logout)
        val reloaded = ByokSecretStore(backingStorage)
        val snap = reloaded.snapshot.value
        assertEquals("Custom AI", snap.primaryByokLabel)
        assertEquals("sk-live-secret-987654321", snap.primaryByokSecret)
        assertEquals("12345-abc.apps.googleusercontent.com", snap.googleWebClientId)
        assertEquals("GOCSPX-secret-value-7788", snap.googleWebClientSecret)
        assertEquals(1, snap.customSecrets.size)
        assertEquals("WEBHOOK_TOKEN", snap.customSecrets.first().keyName)
        assertEquals("sk-l••••••••4321", ByokSecretStore.maskSecret(snap.primaryByokSecret))

        // Reject Client Secret accidentally pasted into Client ID and strip quotes/spaces cleanly
        assertTrue(store.saveGoogleWebClientId("GOCSPX-wrong-slot").isFailure)
        assertTrue(store.saveGoogleWebCredentials("  \"9999-trimmed.apps.googleusercontent.com\"  ", " \"GOCSPX-clean\" ").isSuccess)
        assertEquals("9999-trimmed.apps.googleusercontent.com", store.snapshot.value.googleWebClientId)
        assertEquals("GOCSPX-clean", store.snapshot.value.googleWebClientSecret)
    }
}
