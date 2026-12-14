package com.example.auth

import android.content.Context
import android.os.Build
import com.example.security.ActiveSessionRecord
import com.example.security.KeystoreCryptoManager
import com.example.security.LoginRateLimitRecord
import com.example.security.SecurityEvent
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class EncryptedVaultStorage(
    private val context: Context,
    private val cryptoManager: KeystoreCryptoManager
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val accountListAdapter = moshi.adapter<List<StoredAccountRecord>>(
        Types.newParameterizedType(List::class.java, StoredAccountRecord::class.java)
    )
    private val sessionListAdapter = moshi.adapter<List<ActiveSessionRecord>>(
        Types.newParameterizedType(List::class.java, ActiveSessionRecord::class.java)
    )
    private val rateLimitListAdapter = moshi.adapter<List<LoginRateLimitRecord>>(
        Types.newParameterizedType(List::class.java, LoginRateLimitRecord::class.java)
    )
    private val eventListAdapter = moshi.adapter<List<SecurityEvent>>(
        Types.newParameterizedType(List::class.java, SecurityEvent::class.java)
    )
    private val backupAdapter = moshi.adapter(AccountWorkspaceBackup::class.java)

    private val vaultDir: File by lazy {
        File(context.filesDir, "auth_vaults").apply { mkdirs() }
    }

    fun encryptAccounts(accounts: List<StoredAccountRecord>): String =
        cryptoManager.encryptString(accountListAdapter.toJson(accounts))

    fun decryptAccounts(encrypted: String?, legacyPlainJson: String?): List<StoredAccountRecord> {
        if (!encrypted.isNullOrBlank()) {
            val decrypted = cryptoManager.decryptString(encrypted) ?: return emptyList()
            return runCatching { accountListAdapter.fromJson(decrypted) }.getOrNull().orEmpty()
        }
        if (!legacyPlainJson.isNullOrBlank()) {
            return runCatching { accountListAdapter.fromJson(legacyPlainJson) }.getOrNull().orEmpty()
        }
        return emptyList()
    }

    fun encryptSessions(sessions: List<ActiveSessionRecord>): String =
        cryptoManager.encryptString(sessionListAdapter.toJson(sessions))

    fun decryptSessions(encrypted: String?): List<ActiveSessionRecord> {
        if (encrypted.isNullOrBlank()) return emptyList()
        val decrypted = cryptoManager.decryptString(encrypted) ?: return emptyList()
        return runCatching { sessionListAdapter.fromJson(decrypted) }.getOrNull().orEmpty()
    }

    fun encryptRateLimits(records: List<LoginRateLimitRecord>): String =
        cryptoManager.encryptString(rateLimitListAdapter.toJson(records))

    fun decryptRateLimits(encrypted: String?): List<LoginRateLimitRecord> {
        if (encrypted.isNullOrBlank()) return emptyList()
        val decrypted = cryptoManager.decryptString(encrypted) ?: return emptyList()
        return runCatching { rateLimitListAdapter.fromJson(decrypted) }.getOrNull().orEmpty()
    }

    fun encryptEvents(events: List<SecurityEvent>): String =
        cryptoManager.encryptString(eventListAdapter.toJson(events))

    fun decryptEvents(encrypted: String?): List<SecurityEvent> {
        if (encrypted.isNullOrBlank()) return emptyList()
        val decrypted = cryptoManager.decryptString(encrypted) ?: return emptyList()
        return runCatching { eventListAdapter.fromJson(decrypted) }.getOrNull().orEmpty()
    }

    fun encryptTokenOrId(rawValue: String): String =
        cryptoManager.encryptString(rawValue)

    fun decryptTokenOrId(encrypted: String?): String? {
        if (encrypted.isNullOrBlank()) return null
        return cryptoManager.decryptString(encrypted)
    }

    fun newDeviceId(): String = "dev_${UUID.randomUUID().toString().replace("-", "")}"

    fun currentDeviceDisplayName(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val combined = when {
            model.startsWith(manufacturer, ignoreCase = true) -> model
            manufacturer.isNotBlank() && model.isNotBlank() -> "$manufacturer $model"
            model.isNotBlank() -> model
            else -> "Android Device"
        }
        return combined.take(48)
    }

    suspend fun saveEncryptedVault(backup: AccountWorkspaceBackup) {
        val target = resolveSafeVaultFile(backup.accountUid, extension = "enc") ?: return
        val encryptedPayload = cryptoManager.encryptString(backupAdapter.toJson(backup))
        withContext(Dispatchers.IO) {
            target.writeText(encryptedPayload)
            // Shred any legacy unencrypted .json vault file if it existed
            resolveSafeVaultFile(backup.accountUid, extension = "json")?.let { legacy ->
                if (legacy.exists()) legacy.delete()
            }
        }
    }

    suspend fun loadEncryptedVault(uid: String): AccountWorkspaceBackup? {
        val encryptedFile = resolveSafeVaultFile(uid, extension = "enc")
        val legacyFile = resolveSafeVaultFile(uid, extension = "json")
        return withContext(Dispatchers.IO) {
            if (encryptedFile != null && encryptedFile.exists()) {
                val decrypted = cryptoManager.decryptString(encryptedFile.readText()) ?: return@withContext null
                return@withContext runCatching { backupAdapter.fromJson(decrypted) }.getOrNull()
            }
            if (legacyFile != null && legacyFile.exists()) {
                val parsed = runCatching { backupAdapter.fromJson(legacyFile.readText()) }.getOrNull()
                if (parsed != null && encryptedFile != null) {
                    val upgraded = cryptoManager.encryptString(backupAdapter.toJson(parsed))
                    encryptedFile.writeText(upgraded)
                    legacyFile.delete()
                }
                return@withContext parsed
            }
            null
        }
    }

    suspend fun deleteVault(uid: String) {
        withContext(Dispatchers.IO) {
            resolveSafeVaultFile(uid, extension = "enc")?.let { if (it.exists()) it.delete() }
            resolveSafeVaultFile(uid, extension = "json")?.let { if (it.exists()) it.delete() }
        }
    }

    private fun resolveSafeVaultFile(uid: String, extension: String): File? {
        val sanitized = uid.filter { it.isLetterOrDigit() || it == '_' }
        if (sanitized.isBlank() || sanitized != uid) return null
        val baseDir = vaultDir.canonicalFile
        val target = File(baseDir, "$sanitized.$extension").canonicalFile
        return if (target.path.startsWith(baseDir.path + File.separator)) target else null
    }
}
