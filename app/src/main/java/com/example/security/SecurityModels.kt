package com.example.security

enum class LockTimeoutOption(val seconds: Long, val label: String) {
    IMMEDIATE(0L, "Immediately"),
    THIRTY_SECONDS(30L, "30 seconds"),
    ONE_MINUTE(60L, "1 minute"),
    FIVE_MINUTES(300L, "5 minutes");

    companion object {
        fun fromSeconds(seconds: Long): LockTimeoutOption =
            entries.minByOrNull { kotlin.math.abs(it.seconds - seconds) } ?: ONE_MINUTE
    }
}

enum class SecurityEventType {
    ACCOUNT_CREATED,
    EMAIL_VERIFIED,
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGIN_RATE_LIMITED,
    LOGOUT,
    SESSION_EXPIRED,
    SESSION_REVOKED,
    ALL_SESSIONS_REVOKED,
    PASSWORD_CHANGED,
    PASSWORD_RESET,
    APP_LOCK_CHANGED,
    DATA_EXPORTED,
    GUEST_DATA_CLEARED,
    ACCOUNT_DELETED
}

data class SecurityEvent(
    val id: String,
    val accountUid: String,
    val type: SecurityEventType,
    val title: String,
    val detail: String,
    val deviceName: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ActiveSessionRecord(
    val sessionId: String,
    val accountUid: String,
    val tokenHash: String,
    val deviceId: String,
    val deviceName: String,
    val createdAtMs: Long,
    val lastActiveAtMs: Long,
    val expiresAtMs: Long,
    val rememberMe: Boolean
)

data class LoginRateLimitRecord(
    val normalizedEmail: String,
    val failedAttempts: Int = 0,
    val windowStartedAtMs: Long = 0L,
    val lockedUntilMs: Long = 0L
)

data class PendingEmailVerification(
    val normalizedEmail: String,
    val displayEmail: String,
    val codeHash: String,
    val expiresAtMs: Long,
    val localChallengePreviewCode: String
)

enum class BiometricCapabilityStatus {
    AVAILABLE_BIOMETRIC_AND_CREDENTIAL,
    DEVICE_CREDENTIAL_ONLY,
    NOT_ENROLLED,
    HARDWARE_UNAVAILABLE
}

data class BiometricAvailability(
    val status: BiometricCapabilityStatus,
    val summary: String,
    val canUseBiometric: Boolean,
    val canUseDeviceCredential: Boolean
) {
    val canUnlock: Boolean get() = canUseBiometric || canUseDeviceCredential
}
