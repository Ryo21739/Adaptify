package com.example.auth

import com.example.data.preferences.UserPreferences
import com.example.data.repository.WorkspaceDataSnapshot
import com.example.security.ActiveSessionRecord
import com.example.security.SecurityEvent
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AuthMode {
    UNDECIDED,
    GUEST,
    AUTHENTICATED
}

enum class SyncStatusType {
    GUEST_LOCAL,
    SYNCED_LOCAL_CLOUD_UNCONFIGURED,
    SYNCED_CLOUD
}

data class AuthUser(
    val uid: String,
    val fullName: String,
    val email: String,
    val isGuest: Boolean,
    val migratedFromGuest: Boolean = false,
    val emailVerified: Boolean = false,
    val lastLoginAtMs: Long = 0L,
    val lastLoginDeviceName: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val lastSyncedAtMs: Long = System.currentTimeMillis(),
    val authProvider: String = "LOCAL"
)

data class StoredAccountRecord(
    val uid: String,
    val fullName: String,
    val emailNormalized: String,
    val displayEmail: String,
    val passwordSaltBase64: String,
    val passwordHashBase64: String,
    val emailVerified: Boolean = false,
    val trustedDeviceIds: List<String> = emptyList(),
    val lastLoginAtMs: Long = 0L,
    val lastLoginDeviceName: String = "",
    val migratedFromGuest: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val lastSyncedAtMs: Long = System.currentTimeMillis(),
    val authProvider: String = "LOCAL"
)

data class AuthBackendStatus(
    val isCloudAuthConfigured: Boolean,
    val isGoogleSignInConfigured: Boolean,
    val summaryTitle: String,
    val summaryMessage: String,
    val requiredConfigurationSteps: List<String>
)

data class AuthSessionState(
    val isInitialized: Boolean = false,
    val authMode: AuthMode = AuthMode.UNDECIDED,
    val currentUser: AuthUser? = null,
    val currentSessionId: String? = null,
    val rememberMe: Boolean = true,
    val syncStatusType: SyncStatusType = SyncStatusType.GUEST_LOCAL,
    val lastSyncMessage: String? = null,
    val activeSessions: List<ActiveSessionRecord> = emptyList(),
    val recentSecurityEvents: List<SecurityEvent> = emptyList(),
    val storageEncryptedAtRest: Boolean = true,
    val backendStatus: AuthBackendStatus = defaultUnconfiguredBackendStatus()
) {
    val isGuest: Boolean get() = authMode == AuthMode.GUEST
    val isAuthenticated: Boolean get() = authMode == AuthMode.AUTHENTICATED && currentUser != null
}

data class AccountWorkspaceBackup(
    val accountUid: String,
    val workspace: WorkspaceDataSnapshot,
    val preferences: UserPreferences,
    val savedAtMs: Long = System.currentTimeMillis()
)

data class PasswordValidationChecks(
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasLetter: Boolean,
    val hasDigit: Boolean,
    val hasSymbol: Boolean = false
) {
    val isValid: Boolean get() = hasMinLength && hasUppercase && hasLowercase && hasDigit
}

object AuthValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val BLOCKED_COMMON_PASSWORDS = setOf(
        "password1", "password123", "adaptify1", "12345678a", "qwerty123"
    )

    fun sanitizeInput(input: String, maxLength: Int = 120): String {
        val cleaned = input
            .filterNot { it.isISOControl() }
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.take(maxLength)
    }

    fun normalizeEmail(email: String): String =
        sanitizeInput(email, 160).lowercase(Locale.ROOT)

    fun validateFullName(name: String): String? {
        val clean = sanitizeInput(name, 64)
        return when {
            clean.isEmpty() -> "Please enter your full name."
            clean.length < 2 -> "Full name must be at least 2 characters."
            clean.length > 60 -> "Full name must be 60 characters or fewer."
            clean.any { it == '<' || it == '>' } -> "Full name contains unsupported characters."
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val clean = sanitizeInput(email, 160)
        return when {
            clean.isEmpty() -> "Please enter your email address."
            !EMAIL_REGEX.matches(clean) -> "Please enter a valid email address."
            else -> null
        }
    }

    fun inspectPassword(password: String): PasswordValidationChecks {
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() && !it.isWhitespace() }
        return PasswordValidationChecks(
            hasMinLength = password.length in 8..128,
            hasUppercase = hasUpper,
            hasLowercase = hasLower,
            hasLetter = hasUpper || hasLower,
            hasDigit = hasDigit,
            hasSymbol = hasSymbol
        )
    }

    fun validatePassword(password: String): String? {
        val checks = inspectPassword(password)
        return when {
            password.isEmpty() -> "Please enter a password."
            password.length > 128 -> "Password must be 128 characters or fewer."
            !checks.hasMinLength -> "Password must be at least 8 characters."
            !checks.hasUppercase -> "Password must include at least one uppercase letter."
            !checks.hasLowercase -> "Password must include at least one lowercase letter."
            !checks.hasDigit -> "Password must include at least one number."
            password.lowercase(Locale.ROOT) in BLOCKED_COMMON_PASSWORDS ->
                "Please choose a stronger, less common password."
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isEmpty() -> "Please confirm your password."
            password != confirmPassword -> "Passwords do not match."
            else -> null
        }
    }
}

object PasswordHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()

    data class HashedPassword(
        val saltBase64: String,
        val hashBase64: String
    )

    fun hashPassword(password: String): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = deriveKey(password, salt)
        return HashedPassword(
            saltBase64 = Base64.getEncoder().encodeToString(salt),
            hashBase64 = Base64.getEncoder().encodeToString(hash)
        )
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        return try {
            val salt = Base64.getDecoder().decode(saltBase64)
            val expectedHash = Base64.getDecoder().decode(expectedHashBase64)
            val actualHash = deriveKey(password, salt)
            MessageDigest.isEqual(actualHash, expectedHash)
        } catch (_: Exception) {
            false
        }
    }

    fun constantTimeVerifyDummy() {
        val dummySalt = ByteArray(SALT_BYTES)
        deriveKey("dummy_constant_time_check_only", dummySalt)
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

fun defaultUnconfiguredBackendStatus(): AuthBackendStatus = AuthBackendStatus(
    isCloudAuthConfigured = false,
    isGoogleSignInConfigured = false,
    summaryTitle = "Hardware-Encrypted Device Mode",
    summaryMessage = "Credentials, session tokens, and account backups are encrypted on-device with Android Keystore AES-256-GCM. Cloud email verification, Google Sign-In, and cross-device revocation require Firebase Authentication & Cloud Firestore.",
    requiredConfigurationSteps = listOf(
        "Enable Firebase Authentication (Email/Password with email verification & Google Sign-In) and Cloud Firestore.",
        "Add google-services.json to app/ and enable the Google Services Gradle plugin.",
        "Configure OAuth Web Client ID in Credential Manager and deploy Firestore zero-trust user ownership rules."
    )
)
