package com.example.security

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ByokSecretEntry(
    val id: String,
    val keyName: String,
    val provider: String = "Custom",
    val secretValue: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class ByokSecretsSnapshot(
    val googleWebClientId: String = "",
    val googleWebClientSecret: String = "",
    val primaryByokLabel: String = "Primary BYOK Secret",
    val primaryByokSecret: String = "",
    val customSecrets: List<ByokSecretEntry> = emptyList(),
    val lastSavedAt: Long = 0L
)

interface KeyValueStorage {
    fun getString(key: String): String?
    fun putStringPermanent(key: String, value: String): Boolean
    fun removePermanent(key: String): Boolean
}

class AndroidSharedPrefsStorage(private val prefs: SharedPreferences) : KeyValueStorage {
    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putStringPermanent(key: String, value: String): Boolean =
        prefs.edit().putString(key, value).commit()

    override fun removePermanent(key: String): Boolean =
        prefs.edit().remove(key).commit()
}

class InMemoryKeyValueStorage : KeyValueStorage {
    private val map = mutableMapOf<String, String>()
    override fun getString(key: String): String? = map[key]
    override fun putStringPermanent(key: String, value: String): Boolean {
        map[key] = value
        return true
    }

    override fun removePermanent(key: String): Boolean {
        map.remove(key)
        return true
    }
}

class ByokSecretStore(
    private val storage: KeyValueStorage
) {
    constructor(context: Context) : this(
        AndroidSharedPrefsStorage(
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        )
    )

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _snapshot = MutableStateFlow(loadDecryptedSnapshot())
    val snapshot: StateFlow<ByokSecretsSnapshot> = _snapshot.asStateFlow()

    private fun sanitizeCredentialInput(raw: String): String =
        raw.trim().trim('"', '\'', ' ')

    fun saveGoogleWebClientId(rawClientId: String): Result<ByokSecretsSnapshot> {
        val clean = sanitizeCredentialInput(rawClientId)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Google OAuth Web Client ID cannot be empty."))
        }
        if (clean.startsWith("GOCSPX-")) {
            return Result.failure(IllegalArgumentException("That looks like a Client Secret (GOCSPX-...). Enter your Web Client ID (.apps.googleusercontent.com) here."))
        }
        return persistSnapshot(_snapshot.value.copy(googleWebClientId = clean, lastSavedAt = System.currentTimeMillis()))
    }

    fun saveGoogleWebClientSecret(rawSecret: String): Result<ByokSecretsSnapshot> {
        val clean = sanitizeCredentialInput(rawSecret)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Google Web Client Secret cannot be empty."))
        }
        return persistSnapshot(_snapshot.value.copy(googleWebClientSecret = clean, lastSavedAt = System.currentTimeMillis()))
    }

    fun saveGoogleWebCredentials(rawClientId: String, rawClientSecret: String): Result<ByokSecretsSnapshot> {
        val cleanId = sanitizeCredentialInput(rawClientId)
        val cleanSecret = sanitizeCredentialInput(rawClientSecret)
        if (cleanId.isBlank() && cleanSecret.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a Google Web Client ID or Client Secret to save."))
        }
        if (cleanId.startsWith("GOCSPX-")) {
            return Result.failure(IllegalArgumentException("Client Secret (GOCSPX-...) was pasted in the Client ID field. Move it to Client Secret."))
        }
        val next = _snapshot.value.copy(
            googleWebClientId = if (cleanId.isNotBlank()) cleanId else _snapshot.value.googleWebClientId,
            googleWebClientSecret = if (cleanSecret.isNotBlank()) cleanSecret else _snapshot.value.googleWebClientSecret,
            lastSavedAt = System.currentTimeMillis()
        )
        return persistSnapshot(next)
    }

    fun clearGoogleWebClientId(): Result<ByokSecretsSnapshot> {
        return persistSnapshot(_snapshot.value.copy(googleWebClientId = "", lastSavedAt = System.currentTimeMillis()))
    }

    fun clearGoogleWebClientSecret(): Result<ByokSecretsSnapshot> {
        return persistSnapshot(_snapshot.value.copy(googleWebClientSecret = "", lastSavedAt = System.currentTimeMillis()))
    }

    fun savePrimaryByokSecret(label: String, rawSecret: String): Result<ByokSecretsSnapshot> {
        val cleanSecret = rawSecret.trim()
        if (cleanSecret.isBlank()) {
            return Result.failure(IllegalArgumentException("BYOK secret value is mandatory and cannot be blank."))
        }
        val cleanLabel = label.trim().ifBlank { "Primary BYOK Secret" }
        return persistSnapshot(
            _snapshot.value.copy(
                primaryByokLabel = cleanLabel,
                primaryByokSecret = cleanSecret,
                lastSavedAt = System.currentTimeMillis()
            )
        )
    }

    fun clearPrimaryByokSecret(): Result<ByokSecretsSnapshot> {
        return persistSnapshot(_snapshot.value.copy(primaryByokSecret = "", lastSavedAt = System.currentTimeMillis()))
    }

    fun upsertCustomSecret(
        id: String?,
        keyName: String,
        provider: String,
        secretValue: String
    ): Result<ByokSecretsSnapshot> {
        val cleanName = keyName.trim()
        val cleanValue = secretValue.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Secret name cannot be blank."))
        }
        if (cleanValue.isBlank()) {
            return Result.failure(IllegalArgumentException("Secret value is mandatory and cannot be blank."))
        }
        val cleanProvider = provider.trim().ifBlank { "Custom" }
        val entryId = id?.takeIf { it.isNotBlank() } ?: "byok_${System.currentTimeMillis()}_${cleanName.hashCode().and(0xffff)}"
        val updatedList = _snapshot.value.customSecrets
            .filterNot { it.id == entryId || it.keyName.equals(cleanName, ignoreCase = true) } +
            ByokSecretEntry(
                id = entryId,
                keyName = cleanName,
                provider = cleanProvider,
                secretValue = cleanValue,
                updatedAt = System.currentTimeMillis()
            )
        return persistSnapshot(
            _snapshot.value.copy(
                customSecrets = updatedList.sortedBy { it.keyName.lowercase() },
                lastSavedAt = System.currentTimeMillis()
            )
        )
    }

    fun deleteCustomSecret(id: String): Result<ByokSecretsSnapshot> {
        val updatedList = _snapshot.value.customSecrets.filterNot { it.id == id }
        return persistSnapshot(
            _snapshot.value.copy(
                customSecrets = updatedList,
                lastSavedAt = System.currentTimeMillis()
            )
        )
    }

    private fun persistSnapshot(next: ByokSecretsSnapshot): Result<ByokSecretsSnapshot> {
        return runCatching {
            val serialized = json.encodeToString(next)
            val encrypted = CryptoEngine.encryptBytes(serialized.toByteArray(Charsets.UTF_8))
            val encoded = encrypted.joinToString("") { "%02x".format(it) }
            val committed = storage.putStringPermanent(KEY_ENCRYPTED_BUNDLE, encoded)
            check(committed) { "Failed to commit permanent BYOK storage." }
            _snapshot.value = next
            next
        }
    }

    private fun loadDecryptedSnapshot(): ByokSecretsSnapshot {
        val raw = storage.getString(KEY_ENCRYPTED_BUNDLE) ?: return ByokSecretsSnapshot()
        return runCatching {
            val clean = raw.trim()
            val bytes = ByteArray(clean.length / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
            val decrypted = CryptoEngine.decryptBytes(bytes)
            json.decodeFromString<ByokSecretsSnapshot>(String(decrypted, Charsets.UTF_8))
        }.getOrDefault(ByokSecretsSnapshot())
    }

    companion object {
        private const val PREFS_NAME = "zacos_byok_keystore_vault"
        private const val KEY_ENCRYPTED_BUNDLE = "encrypted_byok_bundle_v1"

        fun maskSecret(secret: String): String {
            val trimmed = secret.trim()
            if (trimmed.isEmpty()) return "Not configured"
            if (trimmed.length <= 8) return "••••••••"
            return "${trimmed.take(4)}••••••••${trimmed.takeLast(4)}"
        }
    }
}
