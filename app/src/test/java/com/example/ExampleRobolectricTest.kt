package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.authentication.AuthFlowHost
import com.example.authentication.AuthRepository
import com.example.authentication.AuthSessionState
import com.example.authentication.AuthStage
import com.example.database.ZacOsBackupManager
import com.example.database.ZacOsDatabase
import com.example.database.ZacOsDirectories
import com.example.database.ZacOsPreferences
import com.example.database.ZacOsSeeder
import com.example.filemanager.FileManagerEngine
import com.example.security.CryptoEngine
import com.example.ui.theme.ZacOSTheme
import com.example.windowmanager.stripTrackingParams
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun appName_andSeededWorkspacesAndDirectories_areInitialized() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ZacOS", context.getString(R.string.app_name))

        val db = ZacOsDatabase.getInstance(context)
        ZacOsSeeder.seedIfEmpty(context, db)
        val workspaces = db.workspaceDao().getAllOnce()
        assertTrue(workspaces.size >= 9)
        assertTrue(workspaces.any { it.name == "Debian Lab" })
        assertTrue(ZacOsDirectories.screenshotsDir(context).exists())
        assertTrue(ZacOsDirectories.recordingsDir(context).exists())
        assertTrue(ZacOsDirectories.editedCapturesDir(context).exists())
        assertTrue(ZacOsDirectories.tempCapturesDir(context).exists())
    }

    @Test
    fun authFlow_patternSetupLockoutDecoyAndRecovery() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ZacOsPreferences(context)
        prefs.clearAccountAndSecurity()
        val auth = AuthRepository(context, prefs)

        auth.signInOfflinePreviewIdentity("dev@zacos.local", "Zac Operator")
        assertEquals(AuthStage.PATTERN_CREATE, auth.session.value.stage)

        auth.submitInitialPattern(listOf(0, 1, 2, 5))
        assertEquals(AuthStage.PATTERN_CONFIRM, auth.session.value.stage)

        assertFalse(auth.confirmPattern(listOf(0, 1, 2, 4)))
        assertTrue(auth.confirmPattern(listOf(0, 1, 2, 5)))
        assertEquals(AuthStage.AUTHENTICATED, auth.session.value.stage)

        auth.lockSession()
        assertEquals(AuthStage.UNLOCK, auth.session.value.stage)

        assertFalse(auth.unlockWithPattern(listOf(0, 3, 6, 7)))
        assertTrue(auth.unlockWithPattern(listOf(0, 1, 2, 5)))
        assertEquals(AuthStage.AUTHENTICATED, auth.session.value.stage)

        auth.setDecoyPin("2468")
        auth.lockSession()
        assertTrue(auth.verifyDecoyPin("2468"))
        assertTrue(auth.session.value.isDecoySession)

        assertTrue(auth.recoverPatternWithAccountCheck("dev@zacos.local"))
        assertEquals(AuthStage.PATTERN_CREATE, auth.session.value.stage)
    }

    @Test
    fun vaultCrypto_zipArchive_isoMetadata_andEncryptedBackup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ZacOsDatabase.getInstance(context)
        ZacOsSeeder.seedIfEmpty(context, db)

        val tempDir = File(context.cacheDir, "zacos_test_files").apply {
            deleteRecursively()
            mkdirs()
        }
        val sample = File(tempDir, "secret.txt").apply { writeText("ZacOS Vault Payload 123") }
        val encFile = File(tempDir, "secret.zacvault")
        CryptoEngine.encryptFile(sample, encFile)
        val decrypted = CryptoEngine.decryptFileToBytes(encFile)
        assertEquals("ZacOS Vault Payload 123", String(decrypted, Charsets.UTF_8))

        val zipOut = File(tempDir, "bundle.zip")
        FileManagerEngine.createZip(listOf(sample), zipOut)
        val unzipDir = File(tempDir, "unzipped")
        val count = FileManagerEngine.extractZip(zipOut, unzipDir)
        assertEquals(1, count)
        assertTrue(File(unzipDir, "secret.txt").exists())

        val isoSample = File(tempDir, "debian-12-arm64-netinst.iso").apply { writeBytes(ByteArray(128)) }
        val isoMeta = FileManagerEngine.inspectIsoMetadata(isoSample)
        assertEquals("arm64", isoMeta.arch)
        assertEquals("Debian Linux", isoMeta.osFamily)

        val backupMgr = ZacOsBackupManager(context, db)
        val backupFile = backupMgr.createEncryptedBackup("Passphrase!99")
        val restored = backupMgr.restoreFromEncryptedText(backupFile.readText(), "Passphrase!99")
        assertTrue(restored.workspaces.size >= 9)

        assertEquals(
            "https://example.com/page?q=zacos",
            stripTrackingParams("https://example.com/page?q=zacos&utm_source=test&fbclid=xyz")
        )
    }

    @Test
    fun welcomeScreen_rendersContinueButton() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ZacOsPreferences(context)
        val auth = AuthRepository(context, prefs)
        composeTestRule.setContent {
            ZacOSTheme {
                AuthFlowHost(
                    authRepository = auth,
                    session = AuthSessionState(stage = AuthStage.WELCOME),
                    biometricEnabled = false,
                    hasDecoyPin = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("welcome_continue_button").assertIsDisplayed()
    }
}
