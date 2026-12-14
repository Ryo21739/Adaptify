package com.example.auth

import com.example.security.LoginRateLimitRecord

object LoginRateLimiter {
    const val MAX_ATTEMPTS_BEFORE_LOCKOUT = 5
    const val WINDOW_MS = 15L * 60L * 1000L

    fun remainingLockoutSeconds(record: LoginRateLimitRecord?, nowMs: Long): Long {
        if (record == null) return 0L
        val remainingMs = record.lockedUntilMs - nowMs
        return if (remainingMs > 0L) (remainingMs + 999L) / 1000L else 0L
    }

    fun recordFailure(
        existing: LoginRateLimitRecord?,
        normalizedEmail: String,
        nowMs: Long
    ): LoginRateLimitRecord {
        val windowExpired = existing == null || (nowMs - existing.windowStartedAtMs) > WINDOW_MS
        val newAttempts = if (windowExpired) 1 else existing!!.failedAttempts + 1
        val newWindowStart = if (windowExpired) nowMs else existing!!.windowStartedAtMs
        val lockoutMs = when {
            newAttempts < MAX_ATTEMPTS_BEFORE_LOCKOUT -> 0L
            newAttempts == MAX_ATTEMPTS_BEFORE_LOCKOUT -> 30L * 1000L
            newAttempts == MAX_ATTEMPTS_BEFORE_LOCKOUT + 1 -> 120L * 1000L
            else -> 300L * 1000L
        }
        return LoginRateLimitRecord(
            normalizedEmail = normalizedEmail,
            failedAttempts = newAttempts,
            windowStartedAtMs = newWindowStart,
            lockedUntilMs = if (lockoutMs > 0L) nowMs + lockoutMs else 0L
        )
    }
}
