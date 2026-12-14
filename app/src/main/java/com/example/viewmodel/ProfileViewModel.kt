package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthRepository
import com.example.auth.AuthSessionState
import com.example.data.local.entity.UserProfileEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RoutineRepository
import com.example.domain.model.EnergyLevel
import com.example.domain.model.ThemeMode
import com.example.notifications.RoutineReminderScheduler
import com.example.security.LockTimeoutOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: UserProfileEntity? = null,
    val preferences: UserPreferences = UserPreferences(),
    val activeRoutineName: String = "your routine",
    val authSession: AuthSessionState = AuthSessionState(),
    val accountFeedbackMessage: String? = null,
    val accountErrorMessage: String? = null,
    val isWorkingSecurityAction: Boolean = false,
    val isLiveGeminiEnabled: Boolean = false
)

class ProfileViewModel(
    private val routineRepository: RoutineRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: RoutineReminderScheduler,
    private val authRepository: AuthRepository? = null,
    private val isLiveGeminiEnabled: Boolean = false
) : ViewModel() {

    private data class SecurityDialogState(
        val feedback: String? = null,
        val error: String? = null,
        val isWorking: Boolean = false
    )

    private val securityStateFlow = MutableStateFlow(SecurityDialogState())

    val uiState: StateFlow<ProfileUiState> = combine(
        routineRepository.profileFlow,
        preferencesRepository.preferencesFlow,
        routineRepository.activeRoutineFlow,
        authRepository?.sessionState ?: kotlinx.coroutines.flow.flowOf(AuthSessionState()),
        securityStateFlow
    ) { profile, prefs, active, authSession, sec ->
        ProfileUiState(
            profile = profile,
            preferences = prefs,
            activeRoutineName = active?.routine?.name ?: "your routine",
            authSession = authSession,
            accountFeedbackMessage = sec.feedback,
            accountErrorMessage = sec.error,
            isWorkingSecurityAction = sec.isWorking,
            isLiveGeminiEnabled = isLiveGeminiEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProfileUiState(isLiveGeminiEnabled = isLiveGeminiEnabled)
    )

    fun saveOnboarding(
        displayName: String,
        primaryGoal: String,
        energyLevel: EnergyLevel,
        availableMinutes: Int,
        currentFocus: String = "Student",
        quickGoalFocus: String = "Study consistency",
        usualStartTime: String = "05:30 PM",
        usualEndTime: String = "09:30 PM"
    ) {
        viewModelScope.launch {
            val start24 = convertTo24Hour(usualStartTime, fallback = "17:30")
            val end24 = convertTo24Hour(usualEndTime, fallback = "21:30")
            val resolvedName = displayName.trim().ifBlank {
                uiState.value.authSession.currentUser?.fullName?.ifBlank { null }
                    ?: if (uiState.value.authSession.isGuest) "Guest" else "Friend"
            }
            routineRepository.saveProfile(
                UserProfileEntity(
                    id = 1,
                    displayName = resolvedName,
                    primaryGoal = primaryGoal.ifBlank { "Stay consistent with study, movement, and rest even on unpredictable days." },
                    preferredStartTime = start24,
                    preferredEndTime = end24,
                    defaultEnergyLevel = energyLevel.name
                )
            )
            preferencesRepository.setEnergyLevel(energyLevel)
            preferencesRepository.setDefaultAvailableMinutes(availableMinutes)
            preferencesRepository.setCurrentFocus(currentFocus.ifBlank { "Student" })
            preferencesRepository.setQuickGoalFocus(quickGoalFocus)
            preferencesRepository.setUsualTimes(usualStartTime, usualEndTime)
            preferencesRepository.setOnboardingCompleted(true)
            authRepository?.updateAccountDisplayName(resolvedName)
            if (uiState.value.authSession.currentUser?.authProvider == "GOOGLE") {
                authRepository?.syncCurrentAccountNow()
            }
        }
    }

    private fun convertTo24Hour(time12h: String, fallback: String): String {
        return try {
            val inputFmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm a", java.util.Locale.US)
            val outputFmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.US)
            java.time.LocalTime.parse(time12h.trim().uppercase(java.util.Locale.US), inputFmt).format(outputFmt)
        } catch (_: Exception) {
            if (time12h.matches(Regex("^\\d{2}:\\d{2}$"))) time12h else fallback
        }
    }

    fun updateProfile(
        displayName: String,
        primaryGoal: String,
        preferredStart: String,
        preferredEnd: String
    ) {
        viewModelScope.launch {
            val current = uiState.value.profile
            val fallback = if (uiState.value.authSession.isGuest) "Guest" else "Friend"
            val resolvedName = displayName.trim().ifBlank { fallback }
            routineRepository.saveProfile(
                UserProfileEntity(
                    id = 1,
                    displayName = resolvedName,
                    primaryGoal = primaryGoal.trim().ifBlank { "Flexible progress every day" },
                    preferredStartTime = preferredStart,
                    preferredEndTime = preferredEnd,
                    defaultEnergyLevel = current?.defaultEnergyLevel ?: EnergyLevel.MODERATE.name
                )
            )
            authRepository?.updateAccountDisplayName(resolvedName)
            if (uiState.value.authSession.currentUser?.authProvider == "GOOGLE") {
                authRepository?.syncCurrentAccountNow()
            }
            securityStateFlow.value = SecurityDialogState(feedback = "Profile details updated.")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setEnergyLevel(energy: EnergyLevel) {
        viewModelScope.launch { preferencesRepository.setEnergyLevel(energy) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRemindersEnabled(enabled)
            if (enabled) {
                reminderScheduler.scheduleDailyReminder(
                    timeHhMm = uiState.value.preferences.routineReminderTime,
                    routineName = uiState.value.activeRoutineName
                )
            } else {
                reminderScheduler.cancelReminders()
            }
        }
    }

    fun setReminderTime(timeHhMm: String) {
        viewModelScope.launch {
            preferencesRepository.setRoutineReminderTime(timeHhMm)
            if (uiState.value.preferences.remindersEnabled) {
                reminderScheduler.scheduleDailyReminder(
                    timeHhMm = timeHhMm,
                    routineName = uiState.value.activeRoutineName
                )
            }
        }
    }

    fun setActivityRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setActivityRemindersEnabled(enabled) }
    }

    fun setAutoSuggestMinimumMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoSuggestMinimumMode(enabled) }
    }

    fun sendTestNotification() {
        reminderScheduler.sendPreviewNotification(uiState.value.activeRoutineName)
    }

    fun addLifeRule(ruleText: String) {
        viewModelScope.launch { preferencesRepository.addLifeRule(ruleText) }
    }

    fun toggleLifeRule(ruleId: String) {
        viewModelScope.launch { preferencesRepository.toggleLifeRule(ruleId) }
    }

    fun deleteLifeRule(ruleId: String) {
        viewModelScope.launch { preferencesRepository.deleteLifeRule(ruleId) }
    }

    fun syncAccountNow() {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.syncCurrentAccountNow().fold(
                onSuccess = { msg -> securityStateFlow.value = securityStateFlow.value.copy(feedback = msg, error = null) },
                onFailure = { e -> securityStateFlow.value = securityStateFlow.value.copy(feedback = null, error = e.localizedMessage ?: "Sync failed.") }
            )
        }
    }

    fun updateRememberMe(enabled: Boolean) {
        viewModelScope.launch {
            authRepository?.updateRememberMe(enabled)
            securityStateFlow.value = securityStateFlow.value.copy(
                feedback = if (enabled) {
                    "Session persistence enabled (Remember Me on)."
                } else {
                    "Remember Me turned off for next launch."
                },
                error = null
            )
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, confirmPassword: String) {
        if (newPassword != confirmPassword) {
            securityStateFlow.value = securityStateFlow.value.copy(feedback = null, error = "New passwords do not match.")
            return
        }
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.changePasswordForActiveUser(currentPassword, newPassword).fold(
                onSuccess = { msg -> securityStateFlow.value = securityStateFlow.value.copy(feedback = msg, error = null) },
                onFailure = { e -> securityStateFlow.value = securityStateFlow.value.copy(feedback = null, error = e.localizedMessage ?: "Could not update password.") }
            )
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAppLockEnabled(enabled)
            authRepository?.recordSecurityPreferenceChange(
                title = if (enabled) "App Lock Enabled" else "App Lock Disabled",
                detail = if (enabled) "Biometric or device credential lock required after timeout." else "App lock requirement turned off."
            )
            securityStateFlow.value = securityStateFlow.value.copy(
                feedback = if (enabled) "App Lock enabled." else "App Lock disabled.",
                error = null
            )
        }
    }

    fun setAppLockTimeout(seconds: Long) {
        viewModelScope.launch {
            preferencesRepository.setAppLockTimeoutSeconds(seconds)
            val label = LockTimeoutOption.fromSeconds(seconds).label
            authRepository?.recordSecurityPreferenceChange(
                title = "Auto-Lock Timeout Updated",
                detail = "Auto-lock timer set to $label."
            )
            securityStateFlow.value = securityStateFlow.value.copy(
                feedback = "Auto-lock timer set to $label.",
                error = null
            )
        }
    }

    fun setBiometricPreferred(preferred: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricPreferred(preferred)
        }
    }

    fun setSecurityAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSecurityAlertsEnabled(enabled)
            authRepository?.recordSecurityPreferenceChange(
                title = if (enabled) "Security Alerts Enabled" else "Security Alerts Muted",
                detail = if (enabled) "Privacy-safe lock-screen security alerts active." else "Security alert notifications turned off."
            )
        }
    }

    fun setAnalyticsSharingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAnalyticsSharingEnabled(enabled)
        }
    }

    fun revokeSession(sessionId: String, onCurrentSessionRevoked: () -> Unit) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.revokeSession(sessionId).fold(
                onSuccess = { wasCurrent ->
                    if (wasCurrent) {
                        onCurrentSessionRevoked()
                    } else {
                        securityStateFlow.value = securityStateFlow.value.copy(
                            feedback = "Session signed out.",
                            error = null
                        )
                    }
                },
                onFailure = { e ->
                    securityStateFlow.value = securityStateFlow.value.copy(
                        error = e.localizedMessage ?: "Unable to revoke session."
                    )
                }
            )
        }
    }

    fun logoutAllDevices(onAllLoggedOut: () -> Unit) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            repo.logoutAllDevices().fold(
                onSuccess = {
                    securityStateFlow.value = SecurityDialogState()
                    onAllLoggedOut()
                },
                onFailure = { e ->
                    securityStateFlow.value = securityStateFlow.value.copy(
                        error = e.localizedMessage ?: "Failed to sign out all devices."
                    )
                }
            )
        }
    }

    fun preparePersonalDataExport(onReady: (String) -> Unit) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            securityStateFlow.value = securityStateFlow.value.copy(isWorking = true, error = null)
            repo.exportPersonalDataJson().fold(
                onSuccess = { json ->
                    securityStateFlow.value = securityStateFlow.value.copy(
                        isWorking = false,
                        feedback = "Prepared sanitized JSON export."
                    )
                    onReady(json)
                },
                onFailure = { e ->
                    securityStateFlow.value = securityStateFlow.value.copy(
                        isWorking = false,
                        error = e.localizedMessage ?: "Could not prepare export."
                    )
                }
            )
        }
    }

    fun clearLocalGuestData(onCleared: () -> Unit = {}) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            securityStateFlow.value = securityStateFlow.value.copy(isWorking = true, error = null)
            repo.clearLocalOrGuestData().fold(
                onSuccess = { msg ->
                    securityStateFlow.value = SecurityDialogState(feedback = msg)
                    onCleared()
                },
                onFailure = { e ->
                    securityStateFlow.value = securityStateFlow.value.copy(
                        isWorking = false,
                        error = e.localizedMessage ?: "Could not clear local workspace."
                    )
                }
            )
        }
    }

    fun deleteActiveAccount(passwordConfirmation: String, onDeleted: () -> Unit) {
        val repo = authRepository ?: return
        viewModelScope.launch {
            securityStateFlow.value = securityStateFlow.value.copy(isWorking = true, error = null)
            repo.deleteActiveAccount(passwordConfirmation).fold(
                onSuccess = {
                    securityStateFlow.value = SecurityDialogState()
                    onDeleted()
                },
                onFailure = { e ->
                    securityStateFlow.value = securityStateFlow.value.copy(
                        isWorking = false,
                        error = e.localizedMessage ?: "Unable to delete account."
                    )
                }
            )
        }
    }

    fun clearAccountFeedback() {
        securityStateFlow.value = securityStateFlow.value.copy(feedback = null, error = null)
    }

    class Factory(
        private val routineRepository: RoutineRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val reminderScheduler: RoutineReminderScheduler,
        private val authRepository: AuthRepository? = null,
        private val isLiveGeminiEnabled: Boolean = false
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProfileViewModel(
                routineRepository,
                preferencesRepository,
                reminderScheduler,
                authRepository,
                isLiveGeminiEnabled
            ) as T
    }
}
