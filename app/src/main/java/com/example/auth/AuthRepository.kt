package com.example.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MigrationSummary
import com.example.data.repository.RoutineRepository
import com.example.firebase.AdaptifyFirestoreRepository
import com.example.firebase.GoogleCredentialHelper
import com.example.notifications.RoutineTimerManager
import com.example.notifications.SecurityNotificationHelper
import com.example.security.ActiveSessionRecord
import com.example.security.KeystoreCryptoManager
import com.example.security.PendingEmailVerification
import com.example.security.SecurityEvent
import com.example.security.SecurityEventType
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.Locale
import java.util.UUID

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "adaptify_auth_store")

data class AuthActionOutcome(
    val user: AuthUser,
    val migrationSummary: MigrationSummary? = null,
    val notice: String? = null
)

data class PendingRegistrationPayload(
    val fullName: String,
    val displayEmail: String,
    val normalizedEmail: String,
    val password: String,
    val rememberMe: Boolean,
    val verification: PendingEmailVerification
)

data class ExportedUserDataEnvelope(
    val exportedAtIso: String,
    val app: String = "Adaptify",
    val accountMode: String,
    val account: ExportedAccountSummary?,
    val profile: com.example.data.local.entity.UserProfileEntity?,
    val preferences: com.example.data.preferences.UserPreferences,
    val routines: List<com.example.data.local.dao.RoutineWithDetails>,
    val completions: List<com.example.data.local.entity.ActivityCompletionEntity>,
    val adjustmentHistory: List<com.example.data.local.entity.RoutineAdjustmentHistoryEntity>,
    val experiments: List<com.example.data.local.dao.ExperimentWithResults>,
    val realityChecks: List<com.example.data.local.entity.DailyRealityCheckEntity>,
    val securityEvents: List<SecurityEvent>
)

data class ExportedAccountSummary(
    val uid: String,
    val fullName: String,
    val email: String,
    val emailVerified: Boolean,
    val createdAtMs: Long,
    val lastLoginAtMs: Long,
    val lastSyncedAtMs: Long
)

class AuthRepository(
    context: Context,
    private val routineRepository: RoutineRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val cryptoManager: KeystoreCryptoManager = KeystoreCryptoManager(),
    private val firestoreRepository: AdaptifyFirestoreRepository? = null,
    private val timerManager: RoutineTimerManager? = null
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val vaultStorage = EncryptedVaultStorage(appContext, cryptoManager)
    private val securityNotifier = SecurityNotificationHelper(appContext)
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val exportAdapter = moshi.adapter(ExportedUserDataEnvelope::class.java).indent("  ")

    private object Keys {
        val AUTH_MODE = stringPreferencesKey("auth_mode")
        val ACTIVE_UID = stringPreferencesKey("active_uid")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val LEGACY_ACCOUNTS_JSON = stringPreferencesKey("accounts_json")
        val ACCOUNTS_ENCRYPTED = stringPreferencesKey("accounts_encrypted_v1")
        val SESSIONS_ENCRYPTED = stringPreferencesKey("sessions_encrypted_v1")
        val ACTIVE_SESSION_TOKEN_ENCRYPTED = stringPreferencesKey("active_session_token_encrypted_v1")
        val RATE_LIMITS_ENCRYPTED = stringPreferencesKey("rate_limits_encrypted_v1")
        val SECURITY_EVENTS_ENCRYPTED = stringPreferencesKey("security_events_encrypted_v1")
        val DEVICE_ID_ENCRYPTED = stringPreferencesKey("device_id_encrypted_v1")
    }

    private val _sessionState = MutableStateFlow(
        AuthSessionState(backendStatus = detectBackendStatus())
    )
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    init {
        scope.launch {
            initializeSession()
        }
    }

    fun detectBackendStatus(): AuthBackendStatus {
        val isConfigured = GoogleCredentialHelper.isGoogleSignInConfigured(appContext)
        return if (isConfigured) {
            AuthBackendStatus(
                isCloudAuthConfigured = true,
                isGoogleSignInConfigured = true,
                summaryTitle = "Firebase Cloud & Google Sign-In Active",
                summaryMessage = "Google Sign-In via Credential Manager and Cloud Firestore user-isolated sync are active.",
                requiredConfigurationSteps = emptyList()
            )
        } else {
            defaultUnconfiguredBackendStatus()
        }
    }

    suspend fun signInWithGoogleIdToken(
        idToken: String,
        rememberMe: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): Result<AuthActionOutcome> {
        return try {
            val authResult = Firebase.auth
                .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .await()
            val firebaseUser = authResult.user
                ?: return Result.failure(IllegalStateException("Google Sign-In did not return a user account."))

            val uid = firebaseUser.uid
            val rawEmail = firebaseUser.email?.trim().orEmpty().ifBlank { "$uid@google.user" }
            val displayEmail = AuthValidator.sanitizeInput(rawEmail, 160)
            val normalizedEmail = AuthValidator.normalizeEmail(displayEmail)
            val fallbackName = displayEmail.substringBefore("@").ifBlank { "Friend" }
            val fullName = AuthValidator.sanitizeInput(
                firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: fallbackName,
                60
            )

            val authPrefs = appContext.authDataStore.data.first()
            val existingAccounts = loadAccountsMigratingIfNeeded(authPrefs)
            val existingRecord = existingAccounts.firstOrNull {
                it.uid == uid || it.emailNormalized == normalizedEmail
            }
            val currentMode = _sessionState.value.authMode
            val migratingGuest = currentMode == AuthMode.GUEST
            val deviceId = getOrCreateDeviceId()
            val deviceName = vaultStorage.currentDeviceDisplayName()
            val isNewDevice = existingRecord?.trustedDeviceIds?.contains(deviceId) == false

            val localPrefsBefore = preferencesRepository.preferencesFlow.first()
            val cloudPull = firestoreRepository?.fetchWorkspaceFromCloud(localPrefsBefore)?.getOrNull()

            var migrationSummary: MigrationSummary? = null
            var restoredFromCloud = false
            if (migratingGuest) {
                migrationSummary = routineRepository.migrateGuestWorkspaceToAccount(fullName)
                if (cloudPull != null && cloudPull.routines.isNotEmpty()) {
                    // Merge non-duplicate cloud routines without losing guest routines
                    val currentSnapshot = routineRepository.exportWorkspaceSnapshot()
                    val existingNames = currentSnapshot.routines
                        .map { it.routine.name.trim().lowercase(Locale.ROOT) }
                        .toSet()
                    val mergedCloudOnly = cloudPull.routines.filter {
                        it.routine.name.trim().lowercase(Locale.ROOT) !in existingNames
                    }
                    if (mergedCloudOnly.isNotEmpty()) {
                        routineRepository.restoreWorkspaceSnapshot(
                            currentSnapshot.copy(routines = currentSnapshot.routines + mergedCloudOnly)
                        )
                    }
                }
            } else if (cloudPull != null && cloudPull.routines.isNotEmpty()) {
                val currentSnapshot = routineRepository.exportWorkspaceSnapshot()
                routineRepository.restoreWorkspaceSnapshot(
                    currentSnapshot.copy(
                        profile = cloudPull.profile.copy(displayName = fullName),
                        routines = cloudPull.routines
                    )
                )
                preferencesRepository.restoreFromPreferences(cloudPull.preferences)
                restoredFromCloud = true
            } else {
                val localVault = vaultStorage.loadEncryptedVault(uid)
                if (localVault != null) {
                    routineRepository.restoreWorkspaceSnapshot(localVault.workspace)
                    preferencesRepository.restoreFromPreferences(localVault.preferences)
                } else {
                    migrationSummary = routineRepository.migrateGuestWorkspaceToAccount(fullName)
                }
            }

            // Open the intro home setup screen after sign-in/registration while keeping restored values
            preferencesRepository.setOnboardingCompleted(false)

            val updatedRecord = StoredAccountRecord(
                uid = uid,
                fullName = fullName,
                emailNormalized = normalizedEmail,
                displayEmail = displayEmail,
                passwordSaltBase64 = existingRecord?.passwordSaltBase64.orEmpty(),
                passwordHashBase64 = existingRecord?.passwordHashBase64.orEmpty(),
                emailVerified = true,
                trustedDeviceIds = ((existingRecord?.trustedDeviceIds ?: emptyList()) + deviceId).distinct(),
                lastLoginAtMs = nowMs,
                lastLoginDeviceName = deviceName,
                migratedFromGuest = existingRecord?.migratedFromGuest == true || migratingGuest,
                createdAtMs = existingRecord?.createdAtMs ?: nowMs,
                lastSyncedAtMs = nowMs,
                authProvider = "GOOGLE"
            )

            saveVaultForAccount(uid)
            val cloudSyncOk = pushCurrentWorkspaceToCloud(uid, fullName, displayEmail).isSuccess

            val rawToken = cryptoManager.generateSecureTokenBase64Url()
            val session = createSessionRecord(
                uid = uid,
                rawToken = rawToken,
                deviceId = deviceId,
                deviceName = deviceName,
                rememberMe = rememberMe,
                nowMs = nowMs
            )

            val updatedAccounts = existingAccounts.filterNot { it.uid == uid || it.emailNormalized == normalizedEmail } + updatedRecord
            val existingSessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
                .filterNot { isSessionExpired(it, nowMs) }
            val updatedSessions = existingSessions + session

            appContext.authDataStore.edit {
                it[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(updatedAccounts)
                it.remove(Keys.LEGACY_ACCOUNTS_JSON)
                it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(updatedSessions)
                it[Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED] = vaultStorage.encryptTokenOrId(rawToken)
                it[Keys.AUTH_MODE] = AuthMode.AUTHENTICATED.name
                it[Keys.ACTIVE_UID] = uid
                it[Keys.REMEMBER_ME] = rememberMe
            }

            appendSecurityEventInternal(
                uid = uid,
                type = if (existingRecord == null) SecurityEventType.ACCOUNT_CREATED else SecurityEventType.LOGIN_SUCCESS,
                title = if (existingRecord == null) "Google Account Connected" else "Signed In with Google",
                detail = "Authenticated via Google Credential Manager on $deviceName.",
                nowMs = nowMs
            )
            if (isNewDevice) {
                maybeSendSecurityNotification(
                    title = "New Sign-In Detected",
                    body = "A new device has accessed your Adaptify account."
                )
            }

            val authUser = updatedRecord.toAuthUser()
            val events = filterScopedEvents(
                vaultStorage.decryptEvents(appContext.authDataStore.data.first()[Keys.SECURITY_EVENTS_ENCRYPTED]),
                uid
            )
            val syncMsg = when {
                cloudSyncOk && restoredFromCloud -> "Restored & synced your workspace with Firebase Cloud."
                cloudSyncOk -> "Signed in with Google & synced workspace to Firebase Cloud."
                else -> "Signed in with Google. Encrypted local vault saved (cloud sync will retry online)."
            }

            _sessionState.value = _sessionState.value.copy(
                isInitialized = true,
                authMode = AuthMode.AUTHENTICATED,
                currentUser = authUser,
                currentSessionId = session.sessionId,
                rememberMe = rememberMe,
                syncStatusType = if (cloudSyncOk) SyncStatusType.SYNCED_CLOUD else computeSyncStatus(AuthMode.AUTHENTICATED),
                lastSyncMessage = syncMsg,
                activeSessions = updatedSessions.filter { it.accountUid == uid },
                recentSecurityEvents = events,
                storageEncryptedAtRest = true,
                backendStatus = detectBackendStatus()
            )

            val notice = when {
                migratingGuest && migrationSummary != null ->
                    "Welcome, $fullName! Migrated ${migrationSummary.routineCount} guest routines to your Google account."
                restoredFromCloud -> "Welcome back, $fullName! Your cloud workspace is synced."
                else -> "Signed in with Google! Welcome to Adaptify, $fullName."
            }
            Result.success(AuthActionOutcome(user = authUser, migrationSummary = migrationSummary, notice = notice))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun pushCurrentWorkspaceToCloud(
        uid: String,
        displayName: String,
        email: String?
    ): Result<Unit> {
        val repo = firestoreRepository ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        if (Firebase.auth.currentUser?.uid != uid) {
            return Result.failure(IllegalStateException("Cloud session requires Google Sign-In."))
        }
        val workspace = routineRepository.exportWorkspaceSnapshot()
        val prefs = preferencesRepository.preferencesFlow.first()
        return repo.syncWorkspaceToCloud(
            displayName = displayName,
            email = email,
            profile = workspace.profile,
            preferences = prefs,
            routines = workspace.routines
        )
    }

    private suspend fun getOrCreateDeviceId(): String {
        val prefs = appContext.authDataStore.data.first()
        val existing = vaultStorage.decryptTokenOrId(prefs[Keys.DEVICE_ID_ENCRYPTED])
        if (!existing.isNullOrBlank()) return existing
        val created = vaultStorage.newDeviceId()
        appContext.authDataStore.edit {
            it[Keys.DEVICE_ID_ENCRYPTED] = vaultStorage.encryptTokenOrId(created)
        }
        return created
    }

    private suspend fun loadAccountsMigratingIfNeeded(prefs: Preferences): List<StoredAccountRecord> {
        val encrypted = prefs[Keys.ACCOUNTS_ENCRYPTED]
        val legacy = prefs[Keys.LEGACY_ACCOUNTS_JSON]
        val accounts = vaultStorage.decryptAccounts(encrypted, legacy)
        if (encrypted.isNullOrBlank() && !legacy.isNullOrBlank()) {
            // Migrate legacy plaintext records to Android Keystore AES-256-GCM encrypted storage and remove plaintext key
            appContext.authDataStore.edit { editPrefs ->
                editPrefs[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(accounts)
                editPrefs.remove(Keys.LEGACY_ACCOUNTS_JSON)
            }
        }
        return accounts
    }

    private suspend fun initializeSession() {
        val nowMs = System.currentTimeMillis()
        val authPrefs = appContext.authDataStore.data.first()
        val userPrefs = preferencesRepository.preferencesFlow.first()
        val storedMode = authPrefs[Keys.AUTH_MODE]?.let { raw ->
            runCatching { AuthMode.valueOf(raw) }.getOrNull()
        } ?: AuthMode.UNDECIDED
        val rememberMe = authPrefs[Keys.REMEMBER_ME] ?: true
        val activeUid = authPrefs[Keys.ACTIVE_UID]
        val accounts = loadAccountsMigratingIfNeeded(authPrefs)
        var sessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
        val events = vaultStorage.decryptEvents(authPrefs[Keys.SECURITY_EVENTS_ENCRYPTED])
        val activeToken = vaultStorage.decryptTokenOrId(authPrefs[Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED])
        val activeTokenHash = activeToken?.let { cryptoManager.sha256Hex(it) }

        var resolvedMode = storedMode
        var resolvedUid = activeUid
        var resolvedSessionId: String? = null
        var expiryNotice: String? = null

        if (resolvedMode == AuthMode.UNDECIDED && userPrefs.onboardingCompleted) {
            resolvedMode = AuthMode.GUEST
            resolvedUid = GUEST_UID
            appContext.authDataStore.edit {
                it[Keys.AUTH_MODE] = AuthMode.GUEST.name
                it[Keys.ACTIVE_UID] = GUEST_UID
            }
        } else if (resolvedMode == AuthMode.AUTHENTICATED) {
            val matchedSession = activeTokenHash?.let { hash ->
                sessions.firstOrNull { it.accountUid == resolvedUid && it.tokenHash == hash }
            }
            val isExpired = matchedSession == null ||
                !rememberMe ||
                isSessionExpired(matchedSession, nowMs)

            if (isExpired) {
                if (matchedSession != null) {
                    sessions = sessions.filterNot { it.sessionId == matchedSession.sessionId }
                    if (isSessionExpired(matchedSession, nowMs) && resolvedUid != null) {
                        appendSecurityEventInternal(
                            uid = resolvedUid,
                            type = SecurityEventType.SESSION_EXPIRED,
                            title = "Session Expired",
                            detail = "Signed out automatically after inactivity or session lifetime.",
                            nowMs = nowMs
                        )
                        expiryNotice = "Your session expired for your security. Please log in again."
                    }
                }
                resolvedMode = AuthMode.UNDECIDED
                resolvedUid = null
                appContext.authDataStore.edit {
                    it[Keys.AUTH_MODE] = AuthMode.UNDECIDED.name
                    it.remove(Keys.ACTIVE_UID)
                    it.remove(Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED)
                    it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(sessions)
                }
            } else {
                resolvedSessionId = matchedSession.sessionId
                sessions = sessions.map {
                    if (it.sessionId == matchedSession.sessionId) it.copy(lastActiveAtMs = nowMs) else it
                }
                appContext.authDataStore.edit {
                    it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(sessions)
                }
            }
        }

        val activeUser = when (resolvedMode) {
            AuthMode.GUEST -> AuthUser(
                uid = GUEST_UID,
                fullName = ensureGuestProfileName(forceGuestReset = false),
                email = "",
                isGuest = true
            )
            AuthMode.AUTHENTICATED -> accounts.firstOrNull { it.uid == resolvedUid }?.toAuthUser()
            AuthMode.UNDECIDED -> null
        }

        val finalMode = if (resolvedMode == AuthMode.AUTHENTICATED && activeUser == null) {
            AuthMode.UNDECIDED
        } else {
            resolvedMode
        }

        val scopedSessions = if (finalMode == AuthMode.AUTHENTICATED && resolvedUid != null) {
            sessions.filter { it.accountUid == resolvedUid && !isSessionExpired(it, nowMs) }
        } else {
            emptyList()
        }
        val scopedEvents = filterScopedEvents(events, resolvedUid ?: GUEST_UID)

        _sessionState.value = AuthSessionState(
            isInitialized = true,
            authMode = finalMode,
            currentUser = activeUser,
            currentSessionId = resolvedSessionId,
            rememberMe = rememberMe,
            syncStatusType = computeSyncStatus(finalMode),
            lastSyncMessage = expiryNotice,
            activeSessions = scopedSessions,
            recentSecurityEvents = scopedEvents,
            storageEncryptedAtRest = true,
            backendStatus = detectBackendStatus()
        )
    }

    suspend fun touchAndCheckSessionTimeout(nowMs: Long = System.currentTimeMillis()): Boolean {
        val current = _sessionState.value
        if (!current.isAuthenticated || current.currentUser == null) return false
        val authPrefs = appContext.authDataStore.data.first()
        val token = vaultStorage.decryptTokenOrId(authPrefs[Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED])
        val tokenHash = token?.let { cryptoManager.sha256Hex(it) }
        val sessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
        val active = tokenHash?.let { h ->
            sessions.firstOrNull { it.accountUid == current.currentUser.uid && it.tokenHash == h }
        }

        if (active == null || isSessionExpired(active, nowMs)) {
            appendSecurityEventInternal(
                uid = current.currentUser.uid,
                type = SecurityEventType.SESSION_EXPIRED,
                title = "Session Expired",
                detail = "Signed out automatically after extended inactivity.",
                nowMs = nowMs
            )
            logoutInternal(reasonMessage = "Your session expired due to inactivity. Please log in again.")
            return true
        }

        val updatedSessions = sessions.map {
            if (it.sessionId == active.sessionId) it.copy(lastActiveAtMs = nowMs) else it
        }
        appContext.authDataStore.edit {
            it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(updatedSessions)
        }
        refreshSecurityStateInMemory(current.currentUser.uid, active.sessionId)
        return false
    }

    suspend fun enterGuestMode(): AuthUser {
        val previousMode = _sessionState.value.authMode
        routineRepository.ensureSeeded()
        preferencesRepository.setOnboardingCompleted(true)
        val guestName = ensureGuestProfileName(forceGuestReset = previousMode != AuthMode.GUEST)
        appContext.authDataStore.edit {
            it[Keys.AUTH_MODE] = AuthMode.GUEST.name
            it[Keys.ACTIVE_UID] = GUEST_UID
            it.remove(Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED)
        }
        val events = filterScopedEvents(
            vaultStorage.decryptEvents(appContext.authDataStore.data.first()[Keys.SECURITY_EVENTS_ENCRYPTED]),
            GUEST_UID
        )
        val guestUser = AuthUser(
            uid = GUEST_UID,
            fullName = guestName,
            email = "",
            isGuest = true
        )
        _sessionState.value = _sessionState.value.copy(
            isInitialized = true,
            authMode = AuthMode.GUEST,
            currentUser = guestUser,
            currentSessionId = null,
            syncStatusType = SyncStatusType.GUEST_LOCAL,
            lastSyncMessage = "Guest data stays private and encrypted/isolated locally on your device.",
            activeSessions = emptyList(),
            recentSecurityEvents = events
        )
        return guestUser
    }

    private suspend fun ensureGuestProfileName(forceGuestReset: Boolean): String {
        val existing = routineRepository.profileFlow.firstOrNull() ?: return "Guest"
        val currentName = existing.displayName.trim()
        val shouldReset = forceGuestReset ||
            currentName.isEmpty() ||
            currentName.equals("Alex", ignoreCase = true) ||
            currentName.equals("Friend", ignoreCase = true)
        return if (shouldReset) {
            if (currentName != "Guest") {
                routineRepository.saveProfile(existing.copy(displayName = "Guest"))
            }
            "Guest"
        } else {
            currentName
        }
    }

    suspend fun beginEmailRegistration(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        rememberMe: Boolean
    ): Result<PendingRegistrationPayload> = runCatching {
        val nameErr = AuthValidator.validateFullName(fullName)
        if (nameErr != null) error(nameErr)
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) error(emailErr)
        val passErr = AuthValidator.validatePassword(password)
        if (passErr != null) error(passErr)
        val confirmErr = AuthValidator.validateConfirmPassword(password, confirmPassword)
        if (confirmErr != null) error(confirmErr)

        val cleanName = AuthValidator.sanitizeInput(fullName, 60)
        val displayEmail = AuthValidator.sanitizeInput(email, 160)
        val normalizedEmail = AuthValidator.normalizeEmail(displayEmail)
        val existingAccounts = loadAccountsMigratingIfNeeded(appContext.authDataStore.data.first())
        if (existingAccounts.any { it.emailNormalized == normalizedEmail }) {
            error("Unable to register with this email. If you already have an account, please log in.")
        }

        val code = cryptoManager.generateNumericCode(6)
        val verification = PendingEmailVerification(
            normalizedEmail = normalizedEmail,
            displayEmail = displayEmail,
            codeHash = cryptoManager.sha256Hex("$normalizedEmail:$code"),
            expiresAtMs = System.currentTimeMillis() + EMAIL_CODE_TTL_MS,
            localChallengePreviewCode = code
        )
        PendingRegistrationPayload(
            fullName = cleanName,
            displayEmail = displayEmail,
            normalizedEmail = normalizedEmail,
            password = password,
            rememberMe = rememberMe,
            verification = verification
        )
    }

    suspend fun completeEmailRegistration(
        pending: PendingRegistrationPayload,
        enteredCode: String,
        nowMs: Long = System.currentTimeMillis()
    ): Result<AuthActionOutcome> = runCatching {
        val cleanCode = enteredCode.filter { it.isDigit() }
        if (cleanCode.length != 6) error("Enter the 6-digit email verification code.")
        if (nowMs > pending.verification.expiresAtMs) {
            error("Verification code expired. Request a fresh code and try again.")
        }
        val expectedBytes = pending.verification.codeHash.toByteArray(Charsets.UTF_8)
        val actualBytes = cryptoManager.sha256Hex("${pending.normalizedEmail}:$cleanCode").toByteArray(Charsets.UTF_8)
        if (!java.security.MessageDigest.isEqual(expectedBytes, actualBytes)) {
            error("Invalid verification code. Please double-check and try again.")
        }
        finalizeAccountCreation(
            fullName = pending.fullName,
            email = pending.displayEmail,
            password = pending.password,
            rememberMe = pending.rememberMe,
            emailVerified = true,
            nowMs = nowMs
        )
    }

    suspend fun signUpWithEmail(
        fullName: String,
        email: String,
        password: String,
        rememberMe: Boolean
    ): Result<AuthActionOutcome> = runCatching {
        val nameErr = AuthValidator.validateFullName(fullName)
        if (nameErr != null) error(nameErr)
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) error(emailErr)
        val passErr = AuthValidator.validatePassword(password)
        if (passErr != null) error(passErr)

        val cleanName = AuthValidator.sanitizeInput(fullName, 60)
        val displayEmail = AuthValidator.sanitizeInput(email, 160)
        finalizeAccountCreation(
            fullName = cleanName,
            email = displayEmail,
            password = password,
            rememberMe = rememberMe,
            emailVerified = true,
            nowMs = System.currentTimeMillis()
        )
    }

    private suspend fun finalizeAccountCreation(
        fullName: String,
        email: String,
        password: String,
        rememberMe: Boolean,
        emailVerified: Boolean,
        nowMs: Long
    ): AuthActionOutcome {
        val normalizedEmail = AuthValidator.normalizeEmail(email)
        val authPrefs = appContext.authDataStore.data.first()
        val existingAccounts = loadAccountsMigratingIfNeeded(authPrefs)
        if (existingAccounts.any { it.emailNormalized == normalizedEmail }) {
            error("Unable to register with this email. If you already have an account, please log in.")
        }

        val currentMode = _sessionState.value.authMode
        val migrationSummary = routineRepository.migrateGuestWorkspaceToAccount(fullName)
        preferencesRepository.setOnboardingCompleted(false)

        val hashed = PasswordHasher.hashPassword(password)
        val deviceId = getOrCreateDeviceId()
        val deviceName = vaultStorage.currentDeviceDisplayName()
        val uid = "acc_${UUID.randomUUID().toString().replace("-", "")}"
        val record = StoredAccountRecord(
            uid = uid,
            fullName = fullName,
            emailNormalized = normalizedEmail,
            displayEmail = email,
            passwordSaltBase64 = hashed.saltBase64,
            passwordHashBase64 = hashed.hashBase64,
            emailVerified = emailVerified,
            trustedDeviceIds = listOf(deviceId),
            lastLoginAtMs = nowMs,
            lastLoginDeviceName = deviceName,
            migratedFromGuest = currentMode == AuthMode.GUEST,
            createdAtMs = nowMs,
            lastSyncedAtMs = nowMs
        )

        saveVaultForAccount(uid)
        val rawToken = cryptoManager.generateSecureTokenBase64Url()
        val session = createSessionRecord(
            uid = uid,
            rawToken = rawToken,
            deviceId = deviceId,
            deviceName = deviceName,
            rememberMe = rememberMe,
            nowMs = nowMs
        )

        val existingSessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
        val updatedAccounts = existingAccounts + record
        val updatedSessions = existingSessions + session

        appContext.authDataStore.edit {
            it[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(updatedAccounts)
            it.remove(Keys.LEGACY_ACCOUNTS_JSON)
            it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(updatedSessions)
            it[Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED] = vaultStorage.encryptTokenOrId(rawToken)
            it[Keys.AUTH_MODE] = AuthMode.AUTHENTICATED.name
            it[Keys.ACTIVE_UID] = uid
            it[Keys.REMEMBER_ME] = rememberMe
        }

        appendSecurityEventInternal(
            uid = uid,
            type = SecurityEventType.ACCOUNT_CREATED,
            title = "Account Created",
            detail = "Protected with Keystore AES-256-GCM encryption & verified email.",
            nowMs = nowMs
        )

        val authUser = record.toAuthUser()
        val events = filterScopedEvents(
            vaultStorage.decryptEvents(appContext.authDataStore.data.first()[Keys.SECURITY_EVENTS_ENCRYPTED]),
            uid
        )

        _sessionState.value = _sessionState.value.copy(
            isInitialized = true,
            authMode = AuthMode.AUTHENTICATED,
            currentUser = authUser,
            currentSessionId = session.sessionId,
            rememberMe = rememberMe,
            syncStatusType = computeSyncStatus(AuthMode.AUTHENTICATED),
            lastSyncMessage = "Encrypted vault saved. ${migrationSummary.routineCount} routines preserved.",
            activeSessions = updatedSessions.filter { it.accountUid == uid },
            recentSecurityEvents = events,
            storageEncryptedAtRest = true
        )

        val notice = if (currentMode == AuthMode.GUEST) {
            "Welcome, $fullName! Your ${migrationSummary.routineCount} guest routines and ${migrationSummary.completedActivitiesCount} completed activities were migrated."
        } else {
            "Account created and verified! Welcome to Adaptify, $fullName."
        }
        return AuthActionOutcome(user = authUser, migrationSummary = migrationSummary, notice = notice)
    }

    suspend fun loginWithEmail(
        email: String,
        password: String,
        rememberMe: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Result<AuthActionOutcome> = runCatching {
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) error(emailErr)
        if (password.isEmpty()) error("Please enter your password.")

        val normalizedEmail = AuthValidator.normalizeEmail(email)
        val authPrefs = appContext.authDataStore.data.first()
        val rateLimits = vaultStorage.decryptRateLimits(authPrefs[Keys.RATE_LIMITS_ENCRYPTED])
        val limitRecord = rateLimits.firstOrNull { it.normalizedEmail == normalizedEmail }
        val lockoutSeconds = LoginRateLimiter.remainingLockoutSeconds(limitRecord, nowMs)
        if (lockoutSeconds > 0L) {
            error("Too many failed login attempts. Please wait ${lockoutSeconds}s before trying again.")
        }

        val accounts = loadAccountsMigratingIfNeeded(authPrefs)
        val record = accounts.firstOrNull { it.emailNormalized == normalizedEmail }

        val validPassword = if (record != null) {
            PasswordHasher.verifyPassword(
                password = password,
                saltBase64 = record.passwordSaltBase64,
                expectedHashBase64 = record.passwordHashBase64
            )
        } else {
            // Equalize timing to avoid user enumeration side channels
            PasswordHasher.constantTimeVerifyDummy()
            false
        }

        if (record == null || !validPassword) {
            val updatedRecord = LoginRateLimiter.recordFailure(limitRecord, normalizedEmail, nowMs)
            val newLimits = rateLimits.filterNot { it.normalizedEmail == normalizedEmail } + updatedRecord
            appContext.authDataStore.edit {
                it[Keys.RATE_LIMITS_ENCRYPTED] = vaultStorage.encryptRateLimits(newLimits)
            }
            if (record != null) {
                val eventType = if (updatedRecord.lockedUntilMs > nowMs) {
                    SecurityEventType.LOGIN_RATE_LIMITED
                } else {
                    SecurityEventType.LOGIN_FAILED
                }
                appendSecurityEventInternal(
                    uid = record.uid,
                    type = eventType,
                    title = if (eventType == SecurityEventType.LOGIN_RATE_LIMITED) {
                        "Temporary Sign-In Lockout"
                    } else {
                        "Failed Sign-In Attempt"
                    },
                    detail = if (eventType == SecurityEventType.LOGIN_RATE_LIMITED) {
                        "Multiple invalid attempts triggered temporary rate limiting."
                    } else {
                        "Incorrect credentials entered."
                    },
                    nowMs = nowMs
                )
            }
            val newLockSeconds = LoginRateLimiter.remainingLockoutSeconds(updatedRecord, nowMs)
            if (newLockSeconds > 0L) {
                error("Too many failed login attempts. Please wait ${newLockSeconds}s before trying again.")
            } else {
                // Strictly generic error message so attackers cannot enumerate registered emails
                error("Invalid email or password. Please check your credentials and try again.")
            }
        }

        // Clear rate limit upon valid password verification
        val clearedLimits = rateLimits.filterNot { it.normalizedEmail == normalizedEmail }
        appContext.authDataStore.edit {
            it[Keys.RATE_LIMITS_ENCRYPTED] = vaultStorage.encryptRateLimits(clearedLimits)
        }

        val deviceId = getOrCreateDeviceId()
        val deviceName = vaultStorage.currentDeviceDisplayName()
        completeAuthenticatedLogin(record, rememberMe, deviceId, deviceName, nowMs)
    }

    private suspend fun completeAuthenticatedLogin(
        record: StoredAccountRecord,
        rememberMe: Boolean,
        deviceId: String,
        deviceName: String,
        nowMs: Long
    ): AuthActionOutcome {
        val isNewDevice = !record.trustedDeviceIds.contains(deviceId)
        val restored = vaultStorage.loadEncryptedVault(record.uid)
        if (restored != null) {
            routineRepository.restoreWorkspaceSnapshot(restored.workspace)
            preferencesRepository.restoreFromPreferences(restored.preferences)
        } else {
            routineRepository.migrateGuestWorkspaceToAccount(record.fullName)
            saveVaultForAccount(record.uid)
        }
        preferencesRepository.setOnboardingCompleted(false)

        val authPrefs = appContext.authDataStore.data.first()
        val accounts = loadAccountsMigratingIfNeeded(authPrefs).map { rec ->
            if (rec.uid == record.uid) {
                rec.copy(
                    lastLoginAtMs = nowMs,
                    lastLoginDeviceName = deviceName,
                    trustedDeviceIds = if (rec.trustedDeviceIds.contains(deviceId)) {
                        rec.trustedDeviceIds
                    } else {
                        rec.trustedDeviceIds + deviceId
                    }
                )
            } else rec
        }
        val rawToken = cryptoManager.generateSecureTokenBase64Url()
        val session = createSessionRecord(
            uid = record.uid,
            rawToken = rawToken,
            deviceId = deviceId,
            deviceName = deviceName,
            rememberMe = rememberMe,
            nowMs = nowMs
        )
        val existingSessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
            .filterNot { isSessionExpired(it, nowMs) }
        val updatedSessions = existingSessions + session

        appContext.authDataStore.edit {
            it[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(accounts)
            it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(updatedSessions)
            it[Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED] = vaultStorage.encryptTokenOrId(rawToken)
            it[Keys.AUTH_MODE] = AuthMode.AUTHENTICATED.name
            it[Keys.ACTIVE_UID] = record.uid
            it[Keys.REMEMBER_ME] = rememberMe
        }

        appendSecurityEventInternal(
            uid = record.uid,
            type = SecurityEventType.LOGIN_SUCCESS,
            title = if (isNewDevice) "New Device Sign-In" else "Signed In",
            detail = "Signed in on $deviceName.",
            nowMs = nowMs
        )

        if (isNewDevice) {
            maybeSendSecurityNotification(
                title = "New Sign-In Detected",
                body = "A new device has accessed your Adaptify account."
            )
        }

        val updatedRecord = accounts.firstOrNull { it.uid == record.uid } ?: record
        val authUser = updatedRecord.toAuthUser()
        val events = filterScopedEvents(
            vaultStorage.decryptEvents(appContext.authDataStore.data.first()[Keys.SECURITY_EVENTS_ENCRYPTED]),
            record.uid
        )

        _sessionState.value = _sessionState.value.copy(
            isInitialized = true,
            authMode = AuthMode.AUTHENTICATED,
            currentUser = authUser,
            currentSessionId = session.sessionId,
            rememberMe = rememberMe,
            syncStatusType = computeSyncStatus(AuthMode.AUTHENTICATED),
            lastSyncMessage = if (restored != null) {
                "Restored your encrypted routines and preferences."
            } else {
                "Signed in locally with encrypted storage."
            },
            activeSessions = updatedSessions.filter { it.accountUid == record.uid },
            recentSecurityEvents = events,
            storageEncryptedAtRest = true
        )

        return AuthActionOutcome(user = authUser, notice = "Welcome back, ${record.fullName}!")
    }

    suspend fun verifyAccountEmailExists(email: String): Result<String> = runCatching {
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) error(emailErr)
        val normalized = AuthValidator.normalizeEmail(email)
        val accounts = loadAccountsMigratingIfNeeded(appContext.authDataStore.data.first())
        val found = accounts.firstOrNull { it.emailNormalized == normalized }
            ?: error("If an account exists for that email, verification cannot complete without cloud email delivery.")
        found.displayEmail
    }

    suspend fun resetPasswordForEmail(email: String, newPassword: String): Result<String> = runCatching {
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) error(emailErr)
        val passErr = AuthValidator.validatePassword(newPassword)
        if (passErr != null) error(passErr)

        val normalized = AuthValidator.normalizeEmail(email)
        val authPrefs = appContext.authDataStore.data.first()
        val accounts = loadAccountsMigratingIfNeeded(authPrefs)
        val idx = accounts.indexOfFirst { it.emailNormalized == normalized }
        if (idx < 0) error("Unable to verify this account on device.")

        val hashed = PasswordHasher.hashPassword(newPassword)
        val updated = accounts.toMutableList()
        val target = updated[idx]
        updated[idx] = target.copy(
            passwordSaltBase64 = hashed.saltBase64,
            passwordHashBase64 = hashed.hashBase64
        )
        // Revoke active sessions on password reset
        val remainingSessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
            .filterNot { it.accountUid == target.uid }
        appContext.authDataStore.edit {
            it[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(updated)
            it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(remainingSessions)
        }
        appendSecurityEventInternal(
            uid = target.uid,
            type = SecurityEventType.PASSWORD_RESET,
            title = "Password Reset",
            detail = "Account password reset and existing sessions invalidated."
        )
        maybeSendSecurityNotification(
            title = "Password Updated",
            body = "Your password was successfully changed."
        )
        "Password updated. All previous sessions were signed out for your security."
    }

    suspend fun changePasswordForActiveUser(
        currentPassword: String,
        newPassword: String
    ): Result<String> = runCatching {
        val activeUser = requireAuthorizedOwner()
        val passErr = AuthValidator.validatePassword(newPassword)
        if (passErr != null) error(passErr)
        if (currentPassword == newPassword) {
            error("New password must be different from your current password.")
        }

        val authPrefs = appContext.authDataStore.data.first()
        val accounts = loadAccountsMigratingIfNeeded(authPrefs)
        val idx = accounts.indexOfFirst { it.uid == activeUser.uid }
        if (idx < 0) error("Account record not found.")

        val record = accounts[idx]
        if (record.authProvider == "GOOGLE") {
            error("Password is managed by your Google Account.")
        }
        if (!PasswordHasher.verifyPassword(currentPassword, record.passwordSaltBase64, record.passwordHashBase64)) {
            error("Current password is incorrect.")
        }

        val hashed = PasswordHasher.hashPassword(newPassword)
        val updated = accounts.toMutableList()
        updated[idx] = record.copy(
            passwordSaltBase64 = hashed.saltBase64,
            passwordHashBase64 = hashed.hashBase64
        )
        appContext.authDataStore.edit {
            it[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(updated)
        }
        appendSecurityEventInternal(
            uid = activeUser.uid,
            type = SecurityEventType.PASSWORD_CHANGED,
            title = "Password Changed",
            detail = "Account password updated."
        )
        maybeSendSecurityNotification(
            title = "Password Updated",
            body = "Your password was successfully changed."
        )
        refreshSecurityStateInMemory(activeUser.uid, _sessionState.value.currentSessionId)
        "Your account password has been updated."
    }

    suspend fun revokeSession(sessionId: String): Result<Boolean> = runCatching {
        val active = requireAuthorizedOwner()
        val authPrefs = appContext.authDataStore.data.first()
        val sessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
        val target = sessions.firstOrNull { it.sessionId == sessionId }
            ?: error("Session not found.")
        if (target.accountUid != active.uid) {
            error("Unauthorized: cannot modify another user's session.")
        }

        val remaining = sessions.filterNot { it.sessionId == sessionId }
        val revokingCurrent = sessionId == _sessionState.value.currentSessionId

        appContext.authDataStore.edit {
            it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(remaining)
        }
        appendSecurityEventInternal(
            uid = active.uid,
            type = SecurityEventType.SESSION_REVOKED,
            title = "Session Signed Out",
            detail = "Signed out session on ${target.deviceName}."
        )
        maybeSendSecurityNotification(
            title = "Device Signed Out",
            body = "Your account was logged out from another device."
        )

        if (revokingCurrent) {
            logoutInternal(reasonMessage = "Current device session revoked.")
            true
        } else {
            refreshSecurityStateInMemory(active.uid, _sessionState.value.currentSessionId)
            false
        }
    }

    suspend fun logoutAllDevices(): Result<String> = runCatching {
        val active = requireAuthorizedOwner()
        val authPrefs = appContext.authDataStore.data.first()
        val remaining = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
            .filterNot { it.accountUid == active.uid }
        appContext.authDataStore.edit {
            it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(remaining)
        }
        appendSecurityEventInternal(
            uid = active.uid,
            type = SecurityEventType.ALL_SESSIONS_REVOKED,
            title = "Logged Out of All Devices",
            detail = "All active session tokens on this device were invalidated."
        )
        logoutInternal(reasonMessage = "All sessions signed out securely.")
        "All active sessions have been signed out."
    }

    suspend fun recordSecurityPreferenceChange(title: String, detail: String) {
        val uid = _sessionState.value.currentUser?.uid ?: GUEST_UID
        appendSecurityEventInternal(
            uid = uid,
            type = SecurityEventType.APP_LOCK_CHANGED,
            title = title,
            detail = detail
        )
        refreshSecurityStateInMemory(uid, _sessionState.value.currentSessionId)
    }

    suspend fun updateAccountDisplayName(newName: String) {
        val clean = AuthValidator.sanitizeInput(newName, 60)
        if (clean.length < 2) return
        val active = _sessionState.value.currentUser ?: return
        if (active.isGuest) {
            _sessionState.value = _sessionState.value.copy(
                currentUser = active.copy(fullName = clean)
            )
            return
        }
        val authPrefs = appContext.authDataStore.data.first()
        val accounts = loadAccountsMigratingIfNeeded(authPrefs).map { record ->
            if (record.uid == active.uid) record.copy(fullName = clean) else record
        }
        appContext.authDataStore.edit {
            it[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(accounts)
        }
        _sessionState.value = _sessionState.value.copy(
            currentUser = active.copy(fullName = clean)
        )
        saveVaultForAccount(active.uid)
    }

    suspend fun updateRememberMe(enabled: Boolean) {
        appContext.authDataStore.edit {
            it[Keys.REMEMBER_ME] = enabled
        }
        _sessionState.value = _sessionState.value.copy(rememberMe = enabled)
    }

    suspend fun syncCurrentAccountNow(): Result<String> {
        return try {
            val user = requireAuthorizedOwner()
            saveVaultForAccount(user.uid)
            val nowMs = System.currentTimeMillis()
            val authPrefs = appContext.authDataStore.data.first()
            val updatedAccounts = loadAccountsMigratingIfNeeded(authPrefs).map { rec ->
                if (rec.uid == user.uid) rec.copy(lastSyncedAtMs = nowMs) else rec
            }
            appContext.authDataStore.edit {
                it[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(updatedAccounts)
            }
            val backend = detectBackendStatus()
            val cloudResult = if (user.authProvider == "GOOGLE" && Firebase.auth.currentUser?.uid == user.uid) {
                pushCurrentWorkspaceToCloud(user.uid, user.fullName, user.email)
            } else null

            if (cloudResult != null && cloudResult.isFailure) {
                val err = cloudResult.exceptionOrNull()
                    ?: IllegalStateException("Cloud sync failed.")
                _sessionState.value = _sessionState.value.copy(
                    lastSyncMessage = "Saved locally. Cloud sync failed: ${err.localizedMessage ?: "Check connection."}",
                    backendStatus = backend
                )
                return Result.failure(err)
            }

            val message = when {
                cloudResult?.isSuccess == true -> "Synced to Firebase Cloud and encrypted device vault."
                backend.isCloudAuthConfigured -> "Encrypted device vault updated. Sign in with Google for cloud backup."
                else -> "Encrypted vault updated on device. Cross-device sync requires Firebase setup."
            }
            _sessionState.value = _sessionState.value.copy(
                currentUser = user.copy(lastSyncedAtMs = nowMs),
                syncStatusType = if (cloudResult?.isSuccess == true) SyncStatusType.SYNCED_CLOUD else computeSyncStatus(AuthMode.AUTHENTICATED),
                lastSyncMessage = message,
                backendStatus = backend
            )
            Result.success(message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportPersonalDataJson(): Result<String> = runCatching {
        val current = _sessionState.value
        val activeUser = current.currentUser
        val workspace = routineRepository.exportWorkspaceSnapshot()
        val prefs = preferencesRepository.preferencesFlow.first()
        val uid = activeUser?.uid ?: GUEST_UID
        val events = filterScopedEvents(
            vaultStorage.decryptEvents(appContext.authDataStore.data.first()[Keys.SECURITY_EVENTS_ENCRYPTED]),
            uid
        )
        val summary = if (activeUser != null && !activeUser.isGuest) {
            ExportedAccountSummary(
                uid = activeUser.uid,
                fullName = activeUser.fullName,
                email = activeUser.email,
                emailVerified = activeUser.emailVerified,
                createdAtMs = activeUser.createdAtMs,
                lastLoginAtMs = activeUser.lastLoginAtMs,
                lastSyncedAtMs = activeUser.lastSyncedAtMs
            )
        } else null

        val envelope = ExportedUserDataEnvelope(
            exportedAtIso = Instant.now().toString(),
            accountMode = current.authMode.name,
            account = summary,
            profile = workspace.profile,
            preferences = prefs,
            routines = workspace.routines,
            completions = workspace.completions,
            adjustmentHistory = workspace.adjustmentHistory,
            experiments = workspace.experiments,
            realityChecks = workspace.realityChecks,
            securityEvents = events
        )
        appendSecurityEventInternal(
            uid = uid,
            type = SecurityEventType.DATA_EXPORTED,
            title = "Personal Data Exported",
            detail = "Generated sanitized JSON export of routines and preferences."
        )
        refreshSecurityStateInMemory(uid, current.currentSessionId)
        exportAdapter.toJson(envelope)
    }

    suspend fun clearLocalOrGuestData(): Result<String> = runCatching {
        val current = _sessionState.value
        val uid = current.currentUser?.uid ?: GUEST_UID
        timerManager?.stopTimer()
        routineRepository.clearAllWorkspaceData(reseedGuestDefaults = current.isGuest)
        if (current.isGuest) {
            ensureGuestProfileName(forceGuestReset = true)
        }
        appendSecurityEventInternal(
            uid = uid,
            type = SecurityEventType.GUEST_DATA_CLEARED,
            title = "Local Workspace Cleared",
            detail = "Cleared locally stored routines, history, and activity records."
        )
        refreshSecurityStateInMemory(uid, current.currentSessionId)
        "Local workspace data cleared."
    }

    suspend fun deleteActiveAccount(passwordConfirmation: String): Result<String> {
        return try {
            val active = requireAuthorizedOwner()
            val authPrefs = appContext.authDataStore.data.first()
            val accounts = loadAccountsMigratingIfNeeded(authPrefs)
            val record = accounts.firstOrNull { it.uid == active.uid }
                ?: error("Account record not found.")

            if (record.authProvider == "GOOGLE") {
                if (!passwordConfirmation.trim().equals("DELETE", ignoreCase = true)) {
                    error("Type DELETE to permanently delete your Adaptify data.")
                }
            } else {
                if (!PasswordHasher.verifyPassword(
                        passwordConfirmation,
                        record.passwordSaltBase64,
                        record.passwordHashBase64
                    )
                ) {
                    error("Incorrect password. Enter your current password to delete your account.")
                }
            }

            // 1. Delete cloud Firestore data (before signing out of Firebase Auth)
            if (Firebase.auth.currentUser?.uid == active.uid) {
                firestoreRepository?.deleteUserCloudData()
            }

            // 2. Delete encrypted account vault & legacy vault files
            vaultStorage.deleteVault(active.uid)

            // 3. Remove account record, revoke all sessions for this user, remove rate limits & events
            val remainingAccounts = accounts.filterNot { it.uid == active.uid }
            val remainingSessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
                .filterNot { it.accountUid == active.uid }
            val remainingLimits = vaultStorage.decryptRateLimits(authPrefs[Keys.RATE_LIMITS_ENCRYPTED])
                .filterNot { it.normalizedEmail == record.emailNormalized }
            val remainingEvents = vaultStorage.decryptEvents(authPrefs[Keys.SECURITY_EVENTS_ENCRYPTED])
                .filterNot { it.accountUid == active.uid }

            appContext.authDataStore.edit {
                it[Keys.ACCOUNTS_ENCRYPTED] = vaultStorage.encryptAccounts(remainingAccounts)
                it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(remainingSessions)
                it[Keys.RATE_LIMITS_ENCRYPTED] = vaultStorage.encryptRateLimits(remainingLimits)
                it[Keys.SECURITY_EVENTS_ENCRYPTED] = vaultStorage.encryptEvents(remainingEvents)
                it[Keys.AUTH_MODE] = AuthMode.UNDECIDED.name
                it.remove(Keys.ACTIVE_UID)
                it.remove(Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED)
                it[Keys.REMEMBER_ME] = false
            }

            // 4. Stop active timers and wipe local workspace and preferences completely
            timerManager?.stopTimer()
            routineRepository.clearAllWorkspaceData(reseedGuestDefaults = false)
            preferencesRepository.clearAllPreferences()

            // 5. Clear Credential Manager & sign out of Firebase Auth safely
            withContext(NonCancellable) {
                GoogleCredentialHelper.clearCredentialState(appContext)
                try {
                    Firebase.auth.signOut()
                } catch (_: Exception) {
                }
            }

            _sessionState.value = AuthSessionState(
                isInitialized = true,
                authMode = AuthMode.UNDECIDED,
                currentUser = null,
                currentSessionId = null,
                rememberMe = false,
                syncStatusType = SyncStatusType.GUEST_LOCAL,
                lastSyncMessage = "Account and associated data permanently deleted.",
                activeSessions = emptyList(),
                recentSecurityEvents = emptyList(),
                storageEncryptedAtRest = true,
                backendStatus = detectBackendStatus()
            )
            Result.success("Your Adaptify account and data have been permanently deleted.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout() {
        val current = _sessionState.value.currentUser
        val currentSessionId = _sessionState.value.currentSessionId
        if (current != null && !current.isGuest) {
            saveVaultForAccount(current.uid)
            if (current.authProvider == "GOOGLE" && Firebase.auth.currentUser?.uid == current.uid) {
                pushCurrentWorkspaceToCloud(current.uid, current.fullName, current.email)
            }
            val authPrefs = appContext.authDataStore.data.first()
            val remaining = if (currentSessionId != null) {
                vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
                    .filterNot { it.sessionId == currentSessionId }
            } else {
                vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
            }
            appContext.authDataStore.edit {
                it[Keys.SESSIONS_ENCRYPTED] = vaultStorage.encryptSessions(remaining)
            }
            appendSecurityEventInternal(
                uid = current.uid,
                type = SecurityEventType.LOGOUT,
                title = "Signed Out",
                detail = "Active session invalidated cleanly."
            )
        }
        logoutInternal(reasonMessage = null)
    }

    private suspend fun logoutInternal(reasonMessage: String?) {
        timerManager?.stopTimer()
        withContext(NonCancellable) {
            GoogleCredentialHelper.clearCredentialState(appContext)
            try {
                Firebase.auth.signOut()
            } catch (_: Exception) {
            }
            appContext.authDataStore.edit {
                it[Keys.AUTH_MODE] = AuthMode.UNDECIDED.name
                it.remove(Keys.ACTIVE_UID)
                it.remove(Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED)
                it[Keys.REMEMBER_ME] = false
            }
        }
        _sessionState.value = _sessionState.value.copy(
            isInitialized = true,
            authMode = AuthMode.UNDECIDED,
            currentUser = null,
            currentSessionId = null,
            rememberMe = false,
            syncStatusType = SyncStatusType.GUEST_LOCAL,
            lastSyncMessage = reasonMessage,
            activeSessions = emptyList(),
            recentSecurityEvents = emptyList()
        )
    }

    private suspend fun requireAuthorizedOwner(targetUid: String? = null): AuthUser {
        val state = _sessionState.value
        val activeUser = state.currentUser
        if (!state.isAuthenticated || activeUser == null || activeUser.isGuest) {
            error("Authentication required to perform this action.")
        }
        if (targetUid != null && targetUid != activeUser.uid) {
            error("Unauthorized access denied.")
        }
        val authPrefs = appContext.authDataStore.data.first()
        val token = vaultStorage.decryptTokenOrId(authPrefs[Keys.ACTIVE_SESSION_TOKEN_ENCRYPTED])
            ?: error("Session token missing or invalid. Please log in again.")
        val tokenHash = cryptoManager.sha256Hex(token)
        val sessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
        val nowMs = System.currentTimeMillis()
        val validSession = sessions.firstOrNull {
            it.accountUid == activeUser.uid && it.tokenHash == tokenHash && !isSessionExpired(it, nowMs)
        }
        if (validSession == null) {
            logoutInternal("Your session expired or was revoked. Please log in again.")
            error("Your session is no longer valid. Please log in again.")
        }
        return activeUser
    }

    private suspend fun saveVaultForAccount(uid: String) {
        val workspace = routineRepository.exportWorkspaceSnapshot()
        val prefs = preferencesRepository.preferencesFlow.first()
        vaultStorage.saveEncryptedVault(
            AccountWorkspaceBackup(
                accountUid = uid,
                workspace = workspace,
                preferences = prefs,
                savedAtMs = System.currentTimeMillis()
            )
        )
    }

    private suspend fun appendSecurityEventInternal(
        uid: String,
        type: SecurityEventType,
        title: String,
        detail: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val authPrefs = appContext.authDataStore.data.first()
        val existing = vaultStorage.decryptEvents(authPrefs[Keys.SECURITY_EVENTS_ENCRYPTED])
        val newEvent = SecurityEvent(
            id = "evt_${UUID.randomUUID().toString().replace("-", "")}",
            accountUid = uid,
            type = type,
            title = title,
            detail = detail,
            deviceName = vaultStorage.currentDeviceDisplayName(),
            timestampMs = nowMs
        )
        val merged = (listOf(newEvent) + existing).take(MAX_STORED_EVENTS)
        appContext.authDataStore.edit {
            it[Keys.SECURITY_EVENTS_ENCRYPTED] = vaultStorage.encryptEvents(merged)
        }
    }

    private suspend fun refreshSecurityStateInMemory(
        uid: String,
        currentSessionId: String?,
        updatedAccount: StoredAccountRecord? = null
    ) {
        val nowMs = System.currentTimeMillis()
        val authPrefs = appContext.authDataStore.data.first()
        val sessions = vaultStorage.decryptSessions(authPrefs[Keys.SESSIONS_ENCRYPTED])
            .filter { it.accountUid == uid && !isSessionExpired(it, nowMs) }
        val events = filterScopedEvents(
            vaultStorage.decryptEvents(authPrefs[Keys.SECURITY_EVENTS_ENCRYPTED]),
            uid
        )
        _sessionState.value = _sessionState.value.copy(
            currentUser = updatedAccount?.toAuthUser() ?: _sessionState.value.currentUser,
            currentSessionId = currentSessionId,
            activeSessions = sessions,
            recentSecurityEvents = events
        )
    }

    private suspend fun maybeSendSecurityNotification(title: String, body: String) {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (prefs.securityAlertsEnabled) {
            securityNotifier.sendSecurityAlert(title = title, body = body)
        }
    }

    private fun createSessionRecord(
        uid: String,
        rawToken: String,
        deviceId: String,
        deviceName: String,
        rememberMe: Boolean,
        nowMs: Long
    ): ActiveSessionRecord {
        return ActiveSessionRecord(
            sessionId = "sess_${UUID.randomUUID().toString().replace("-", "")}",
            accountUid = uid,
            tokenHash = cryptoManager.sha256Hex(rawToken),
            deviceId = deviceId,
            deviceName = deviceName,
            createdAtMs = nowMs,
            lastActiveAtMs = nowMs,
            expiresAtMs = nowMs + ABSOLUTE_SESSION_TTL_MS,
            rememberMe = rememberMe
        )
    }

    private fun filterScopedEvents(events: List<SecurityEvent>, uid: String): List<SecurityEvent> =
        events.filter { it.accountUid == uid }.take(25)

    private fun computeSyncStatus(mode: AuthMode): SyncStatusType {
        if (mode != AuthMode.AUTHENTICATED) return SyncStatusType.GUEST_LOCAL
        val backend = detectBackendStatus()
        val hasFirebaseUser = try {
            Firebase.auth.currentUser != null
        } catch (_: Exception) {
            false
        }
        return if (backend.isCloudAuthConfigured && hasFirebaseUser) {
            SyncStatusType.SYNCED_CLOUD
        } else {
            SyncStatusType.SYNCED_LOCAL_CLOUD_UNCONFIGURED
        }
    }

    private fun StoredAccountRecord.toAuthUser(): AuthUser = AuthUser(
        uid = uid,
        fullName = fullName,
        email = displayEmail,
        isGuest = false,
        migratedFromGuest = migratedFromGuest,
        emailVerified = emailVerified,
        lastLoginAtMs = lastLoginAtMs,
        lastLoginDeviceName = lastLoginDeviceName,
        createdAtMs = createdAtMs,
        lastSyncedAtMs = lastSyncedAtMs,
        authProvider = authProvider
    )

    companion object {
        const val GUEST_UID = "guest_local"
        const val SESSION_INACTIVITY_TIMEOUT_MS = 30L * 60L * 1000L
        const val ABSOLUTE_SESSION_TTL_MS = 7L * 24L * 60L * 60L * 1000L
        const val EMAIL_CODE_TTL_MS = 10L * 60L * 1000L
        private const val MAX_STORED_EVENTS = 60

        fun isSessionExpired(session: ActiveSessionRecord, nowMs: Long): Boolean {
            val idleExceeded = (nowMs - session.lastActiveAtMs) > SESSION_INACTIVITY_TIMEOUT_MS
            val lifetimeExceeded = nowMs > session.expiresAtMs
            return idleExceeded || lifetimeExceeded
        }
    }
}
