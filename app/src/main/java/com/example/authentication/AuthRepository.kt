package com.example.authentication

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.database.ZacOsPreferences
import com.example.security.ByokSecretStore
import com.example.security.CryptoEngine
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.security.SecureRandom

enum class AuthStage {
    SPLASH,
    WELCOME,
    GOOGLE_LOGIN,
    PATTERN_CREATE,
    PATTERN_CONFIRM,
    UNLOCK,
    RECOVERY,
    AUTHENTICATED
}

data class AuthSessionState(
    val stage: AuthStage = AuthStage.SPLASH,
    val googleEmail: String = "",
    val googleName: String = "",
    val authMode: String = "UNAUTHENTICATED",
    val hasPatternConfigured: Boolean = false,
    val isDecoySession: Boolean = false,
    val pendingPattern: String = "",
    val errorMessage: String? = null,
    val statusNote: String? = null,
    val failedAttempts: Int = 0,
    val lockoutRemainingSec: Long = 0L,
    val isLoading: Boolean = false
)

class AuthRepository(
    private val context: Context,
    private val preferences: ZacOsPreferences,
    private val byokSecretStore: ByokSecretStore = ByokSecretStore(context)
) {
    private val credentialManager by lazy { CredentialManager.create(context) }

    private val _session = MutableStateFlow(AuthSessionState())
    val session: StateFlow<AuthSessionState> = _session.asStateFlow()
    val byokSecrets = byokSecretStore.snapshot

    suspend fun initializeStage() {
        val prefs = preferences.getSnapshot()
        val hasAccount = prefs.googleEmail.isNotBlank() && prefs.authMode != "UNAUTHENTICATED"
        val hasPattern = prefs.patternHash.isNotBlank() && prefs.patternSalt.isNotBlank()
        val now = System.currentTimeMillis()
        val rem = ((prefs.lockoutUntilMs - now).coerceAtLeast(0L) + 999L) / 1000L

        val targetStage = when {
            !hasAccount -> AuthStage.WELCOME
            !hasPattern && prefs.authMode == "LOCAL_QUICK_START" -> AuthStage.AUTHENTICATED
            !hasPattern -> AuthStage.PATTERN_CREATE
            else -> AuthStage.UNLOCK
        }
        _session.value = _session.value.copy(
            stage = targetStage,
            googleEmail = prefs.googleEmail,
            googleName = prefs.googleDisplayName,
            authMode = prefs.authMode,
            hasPatternConfigured = hasPattern,
            failedAttempts = prefs.failedAttempts,
            lockoutRemainingSec = rem,
            errorMessage = null
        )
    }

    fun goToStage(stage: AuthStage) {
        _session.value = _session.value.copy(stage = stage, errorMessage = null, statusNote = null)
    }

    fun effectiveGoogleWebClientId(): String {
        val byokId = byokSecretStore.snapshot.value.googleWebClientId.trim().trim('"', '\'')
        if (byokId.isNotBlank() && byokId != "UNCONFIGURED") return byokId
        val buildId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim().trim('"', '\'')
        return if (buildId.isNotBlank() && buildId != "UNCONFIGURED") buildId else ""
    }

    fun isGoogleOAuthConfigured(): Boolean = effectiveGoogleWebClientId().isNotBlank()

    fun saveByokGoogleCredentials(clientId: String, clientSecret: String = ""): Result<Unit> {
        val result = byokSecretStore.saveGoogleWebCredentials(clientId, clientSecret)
        result.onSuccess {
            _session.value = _session.value.copy(
                errorMessage = null,
                statusNote = "Google OAuth credentials saved permanently in encrypted Keystore vault."
            )
        }.onFailure { err ->
            _session.value = _session.value.copy(
                errorMessage = err.message ?: "Failed to save OAuth credentials."
            )
        }
        return result.map { }
    }

    private fun resolveActivityContext(context: Context): Context {
        var cur: Context? = context
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return context
    }

    suspend fun signInWithGoogle(activityContext: Context) {
        val webClientId = effectiveGoogleWebClientId()
        if (webClientId.isBlank()) {
            _session.value = _session.value.copy(
                errorMessage = null,
                statusNote = "Google Web Client ID is not configured yet. Add it below or tap 'Skip Google & Enter ZacOS Now' to use all features immediately."
            )
            return
        }
        if (webClientId.startsWith("GOCSPX-")) {
            _session.value = _session.value.copy(
                errorMessage = "Saved Web Client ID starts with 'GOCSPX-' (that is a Client Secret). Replace it with your OAuth 2.0 Web Client ID (.apps.googleusercontent.com) or skip for now."
            )
            return
        }

        _session.value = _session.value.copy(isLoading = true, errorMessage = null, statusNote = "Requesting Google credential...")
        val hostContext = resolveActivityContext(activityContext)

        try {
            val nonce = generateSecureRandomNonce()
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .setNonce(nonce)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = try {
                credentialManager.getCredential(request = request, context = hostContext)
            } catch (_: NoCredentialException) {
                val buttonOption = GetSignInWithGoogleOption.Builder(webClientId)
                    .setNonce(generateSecureRandomNonce())
                    .build()
                val fallbackReq = GetCredentialRequest.Builder()
                    .addCredentialOption(buttonOption)
                    .build()
                credentialManager.getCredential(request = fallbackReq, context = hostContext)
            }

            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val claims = decodeJwtClaims(googleCred.idToken)
                val email = claims.optString("email").ifBlank { googleCred.id }
                val name = claims.optString("name").ifBlank { googleCred.displayName ?: email }
                val sub = claims.optString("sub").ifBlank { CryptoEngine.sha256String(googleCred.id) }

                preferences.saveGoogleAccount(email, name, sub, "GOOGLE_OAUTH")
                val prefs = preferences.getSnapshot()
                val hasPattern = prefs.patternHash.isNotBlank()
                val nextStage = when {
                    _session.value.stage == AuthStage.AUTHENTICATED -> AuthStage.AUTHENTICATED
                    !hasPattern -> AuthStage.PATTERN_CREATE
                    else -> AuthStage.UNLOCK
                }
                _session.value = _session.value.copy(
                    isLoading = false,
                    googleEmail = email,
                    googleName = name,
                    authMode = "GOOGLE_OAUTH",
                    hasPatternConfigured = hasPattern,
                    stage = nextStage,
                    errorMessage = null,
                    statusNote = "Signed in as $email"
                )
            } else {
                _session.value = _session.value.copy(
                    isLoading = false,
                    errorMessage = "Unexpected credential response type. You can use 'Skip Google & Enter ZacOS Now' below."
                )
            }
        } catch (e: GetCredentialException) {
            val rawMsg = e.message.orEmpty()
            val friendly = when {
                rawMsg.contains("28444") || rawMsg.contains("Developer", ignoreCase = true) || rawMsg.contains("10") ->
                    "Google Play Services rejected this Web Client ID or debug APK SHA-1 signature (error 28444/10). Add your APK's SHA-1 in Google Cloud Console, or tap 'Skip Google & Enter ZacOS Now' below."
                rawMsg.contains("cancel", ignoreCase = true) ->
                    "Google Sign-In was cancelled. Tap again or use 'Skip Google & Enter ZacOS Now'."
                else ->
                    "Google Sign-In unavailable on this device ($rawMsg). Tap 'Skip Google & Enter ZacOS Now' to launch immediately."
            }
            _session.value = _session.value.copy(
                isLoading = false,
                errorMessage = friendly
            )
        } catch (t: Throwable) {
            _session.value = _session.value.copy(
                isLoading = false,
                errorMessage = "Google Sign-In unavailable: ${t.message ?: t::class.java.simpleName}. Tap 'Skip Google & Enter ZacOS Now' to continue."
            )
        }
    }

    suspend fun continueWithoutGoogleNow(skipPatternToo: Boolean = true) {
        val sub = CryptoEngine.sha256String("local:operator@zacos.local")
        preferences.saveGoogleAccount("operator@zacos.local", "ZacOS Operator", sub, "LOCAL_QUICK_START")
        val prefs = preferences.getSnapshot()
        val hasPattern = prefs.patternHash.isNotBlank()
        val nextStage = when {
            hasPattern -> AuthStage.UNLOCK
            skipPatternToo -> AuthStage.AUTHENTICATED
            else -> AuthStage.PATTERN_CREATE
        }
        _session.value = _session.value.copy(
            googleEmail = "operator@zacos.local",
            googleName = "ZacOS Operator",
            authMode = "LOCAL_QUICK_START",
            hasPatternConfigured = hasPattern,
            stage = nextStage,
            errorMessage = null,
            statusNote = "All features ready. Add Google Web Client ID & Secret or Pattern Lock anytime in Settings."
        )
    }

    suspend fun signInOfflinePreviewIdentity(email: String, displayName: String) {
        val cleanEmail = email.trim()
        require(cleanEmail.contains("@") && cleanEmail.length >= 5) { "Enter a valid email identifier" }
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        val sub = CryptoEngine.sha256String("local:$cleanEmail")
        preferences.saveGoogleAccount(cleanEmail, cleanName, sub, "LOCAL_OFFLINE_PROFILE")
        val prefs = preferences.getSnapshot()
        val nextStage = if (prefs.patternHash.isBlank()) AuthStage.PATTERN_CREATE else AuthStage.UNLOCK
        _session.value = _session.value.copy(
            googleEmail = cleanEmail,
            googleName = cleanName,
            authMode = "LOCAL_OFFLINE_PROFILE",
            stage = nextStage,
            errorMessage = null,
            statusNote = "Local profile bound (add Google OAuth credentials later in Settings)"
        )
    }

    fun submitInitialPattern(nodes: List<Int>) {
        if (nodes.size < 4) {
            _session.value = _session.value.copy(errorMessage = "Connect at least 4 nodes for minimum pattern security.")
            return
        }
        val encoded = nodes.joinToString("-")
        _session.value = _session.value.copy(
            pendingPattern = encoded,
            stage = AuthStage.PATTERN_CONFIRM,
            errorMessage = null
        )
    }

    suspend fun confirmPattern(nodes: List<Int>): Boolean {
        val encoded = nodes.joinToString("-")
        if (encoded != _session.value.pendingPattern) {
            _session.value = _session.value.copy(
                errorMessage = "Patterns do not match. Draw the same pattern again."
            )
            return false
        }
        val salt = CryptoEngine.generateSaltHex()
        val hash = CryptoEngine.hashSecretWithSalt(encoded, salt)
        preferences.savePatternHash(salt, hash)
        _session.value = _session.value.copy(
            pendingPattern = "",
            hasPatternConfigured = true,
            stage = AuthStage.AUTHENTICATED,
            isDecoySession = false,
            errorMessage = null,
            failedAttempts = 0,
            lockoutRemainingSec = 0L
        )
        return true
    }

    suspend fun setDecoyPin(pin: String) {
        require(pin.length >= 4) { "Decoy PIN must be at least 4 digits" }
        val salt = CryptoEngine.generateSaltHex()
        val hash = CryptoEngine.hashSecretWithSalt("decoy:$pin", salt)
        preferences.saveDecoyHash(salt, hash)
    }

    suspend fun verifyDecoyPin(pin: String): Boolean {
        val prefs = preferences.getSnapshot()
        if (prefs.decoyHash.isBlank()) return false
        val matched = CryptoEngine.verifySecret("decoy:$pin", prefs.decoySalt, prefs.decoyHash)
        if (matched) {
            _session.value = _session.value.copy(
                stage = AuthStage.AUTHENTICATED,
                isDecoySession = true,
                errorMessage = null
            )
        }
        return matched
    }

    suspend fun unlockWithPattern(nodes: List<Int>): Boolean {
        val prefs = preferences.getSnapshot()
        val now = System.currentTimeMillis()
        if (prefs.lockoutUntilMs > now) {
            val sec = ((prefs.lockoutUntilMs - now) + 999L) / 1000L
            _session.value = _session.value.copy(
                lockoutRemainingSec = sec,
                errorMessage = "Too many attempts. Wait ${sec}s before retrying."
            )
            return false
        }

        val encoded = nodes.joinToString("-")
        val ok = CryptoEngine.verifySecret(encoded, prefs.patternSalt, prefs.patternHash)
        if (ok) {
            preferences.clearAuthFailures()
            _session.value = _session.value.copy(
                stage = AuthStage.AUTHENTICATED,
                isDecoySession = false,
                failedAttempts = 0,
                lockoutRemainingSec = 0L,
                errorMessage = null
            )
            return true
        }

        val attempts = prefs.failedAttempts + 1
        val delaySec = when {
            attempts >= 7 -> 60L
            attempts >= 5 -> 30L
            attempts >= 3 -> 10L
            else -> 0L
        }
        val lockoutUntil = if (delaySec > 0L) now + delaySec * 1000L else 0L
        preferences.recordAuthFailure(attempts, lockoutUntil)
        _session.value = _session.value.copy(
            failedAttempts = attempts,
            lockoutRemainingSec = delaySec,
            errorMessage = if (delaySec > 0L) {
                "Incorrect pattern ($attempts failed). Locked for ${delaySec}s."
            } else {
                "Incorrect pattern. Attempt $attempts."
            }
        )
        return false
    }

    fun unlockViaBiometricSuccess() {
        _session.value = _session.value.copy(
            stage = AuthStage.AUTHENTICATED,
            isDecoySession = false,
            failedAttempts = 0,
            lockoutRemainingSec = 0L,
            errorMessage = null
        )
    }

    fun lockSession() {
        if (_session.value.stage == AuthStage.AUTHENTICATED) {
            if (_session.value.hasPatternConfigured) {
                _session.value = _session.value.copy(
                    stage = AuthStage.UNLOCK,
                    isDecoySession = false,
                    errorMessage = null
                )
            } else {
                _session.value = _session.value.copy(
                    stage = AuthStage.PATTERN_CREATE,
                    isDecoySession = false,
                    errorMessage = null,
                    statusNote = "Create an unlock pattern to enable ZacOS screen lock."
                )
            }
        }
    }

    suspend fun recoverPatternWithAccountCheck(emailInput: String): Boolean {
        val prefs = preferences.getSnapshot()
        return if (emailInput.trim().equals(prefs.googleEmail.trim(), ignoreCase = true) && prefs.googleEmail.isNotBlank()) {
            _session.value = _session.value.copy(
                stage = AuthStage.PATTERN_CREATE,
                pendingPattern = "",
                errorMessage = null,
                statusNote = "Identity verified for ${prefs.googleEmail}. Set a new unlock pattern."
            )
            true
        } else {
            _session.value = _session.value.copy(
                errorMessage = "Email does not match the linked ZacOS account (${prefs.googleEmail})."
            )
            false
        }
    }

    suspend fun logout() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Throwable) {
        }
        preferences.clearAccountAndSecurity()
        _session.value = AuthSessionState(stage = AuthStage.WELCOME)
    }

    private fun generateSecureRandomNonce(byteLength: Int = 32): String {
        val randomBytes = ByteArray(byteLength)
        SecureRandom().nextBytes(randomBytes)
        return Base64.encodeToString(randomBytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }

    private fun decodeJwtClaims(idToken: String): JSONObject {
        return try {
            val parts = idToken.split(".")
            if (parts.size < 2) return JSONObject()
            val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP)
            JSONObject(String(payloadBytes, Charsets.UTF_8))
        } catch (_: Throwable) {
            JSONObject()
        }
    }
}
