package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthActionOutcome
import com.example.auth.AuthRepository
import com.example.auth.AuthSessionState
import com.example.auth.AuthValidator
import com.example.auth.PendingRegistrationPayload
import com.example.firebase.GoogleSignInAttempt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val session: AuthSessionState = AuthSessionState(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val forgotPasswordEmailVerified: String? = null,
    val forgotPasswordMessage: String? = null,
    val forgotPasswordError: String? = null,
    val showGoogleConfigDialog: Boolean = false,
    val pendingRegistration: PendingRegistrationPayload? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = authRepository.sessionState

    private val _uiState = MutableStateFlow(AuthUiState(session = authRepository.sessionState.value))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                _uiState.update { it.copy(session = session) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(
                errorMessage = null,
                infoMessage = null,
                forgotPasswordError = null,
                forgotPasswordMessage = null
            )
        }
    }

    fun showGoogleConfigurationNotice() {
        _uiState.update { it.copy(showGoogleConfigDialog = true) }
    }

    fun dismissGoogleConfigurationNotice() {
        _uiState.update { it.copy(showGoogleConfigDialog = false) }
    }

    fun setGoogleSignInStarting() {
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun handleGoogleSignInAttempt(
        attempt: GoogleSignInAttempt,
        rememberMe: Boolean = true,
        onSuccess: (AuthActionOutcome) -> Unit
    ) {
        when (attempt) {
            GoogleSignInAttempt.Cancelled -> {
                _uiState.update { it.copy(isLoading = false) }
            }
            is GoogleSignInAttempt.Error -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = attempt.message
                    )
                }
            }
            is GoogleSignInAttempt.Success -> {
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
                    authRepository.signInWithGoogleIdToken(
                        idToken = attempt.idToken,
                        rememberMe = rememberMe
                    ).fold(
                        onSuccess = { outcome ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    pendingRegistration = null,
                                    infoMessage = outcome.notice
                                )
                            }
                            onSuccess(outcome)
                        },
                        onFailure = { e ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = e.localizedMessage ?: "Unable to complete Google Sign-In."
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    fun exploreAsGuest(onEnteredGuest: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.enterGuestMode()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    pendingRegistration = null
                )
            }
            onEnteredGuest()
        }
    }

    fun startEmailVerificationRegistration(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        rememberMe: Boolean
    ) {
        val nameErr = AuthValidator.validateFullName(fullName)
        val emailErr = AuthValidator.validateEmail(email)
        val passErr = AuthValidator.validatePassword(password)
        val confirmErr = AuthValidator.validateConfirmPassword(password, confirmPassword)
        val firstErr = nameErr ?: emailErr ?: passErr ?: confirmErr
        if (firstErr != null) {
            _uiState.update { it.copy(errorMessage = firstErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.beginEmailRegistration(
                fullName = fullName,
                email = email,
                password = password,
                confirmPassword = confirmPassword,
                rememberMe = rememberMe
            ).fold(
                onSuccess = { pending ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingRegistration = pending,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.localizedMessage ?: "Unable to prepare registration."
                        )
                    }
                }
            )
        }
    }

    fun confirmRegistrationEmailCode(
        code: String,
        onSuccess: (AuthActionOutcome) -> Unit
    ) {
        val pending = _uiState.value.pendingRegistration ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.completeEmailRegistration(pending, code).fold(
                onSuccess = { outcome ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingRegistration = null,
                            infoMessage = outcome.notice
                        )
                    }
                    onSuccess(outcome)
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.localizedMessage ?: "Verification failed. Please check the code."
                        )
                    }
                }
            )
        }
    }

    fun resendRegistrationEmailCode() {
        val pending = _uiState.value.pendingRegistration ?: return
        startEmailVerificationRegistration(
            fullName = pending.fullName,
            email = pending.displayEmail,
            password = pending.password,
            confirmPassword = pending.password,
            rememberMe = pending.rememberMe
        )
    }

    fun cancelRegistrationVerification() {
        _uiState.update { it.copy(pendingRegistration = null, errorMessage = null) }
    }

    fun login(
        email: String,
        password: String,
        rememberMe: Boolean,
        onSuccess: (AuthActionOutcome) -> Unit
    ) {
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) {
            _uiState.update { it.copy(errorMessage = emailErr) }
            return
        }
        if (password.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter your password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.loginWithEmail(email, password, rememberMe).fold(
                onSuccess = { outcome ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = outcome.notice
                        )
                    }
                    onSuccess(outcome)
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.localizedMessage ?: "Invalid email or password."
                        )
                    }
                }
            )
        }
    }

    fun startForgotPasswordCheck(email: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(forgotPasswordError = null, forgotPasswordMessage = null)
            }
            authRepository.verifyAccountEmailExists(email).fold(
                onSuccess = { verifiedEmail ->
                    _uiState.update {
                        it.copy(
                            forgotPasswordEmailVerified = verifiedEmail,
                            forgotPasswordMessage = "Account verified for $verifiedEmail. Enter a new password below."
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            forgotPasswordEmailVerified = null,
                            forgotPasswordError = e.localizedMessage ?: "Unable to verify this account."
                        )
                    }
                }
            )
        }
    }

    fun completePasswordReset(
        email: String,
        newPassword: String,
        confirmPassword: String,
        onResetSuccess: () -> Unit
    ) {
        val passErr = AuthValidator.validatePassword(newPassword)
        val confirmErr = AuthValidator.validateConfirmPassword(newPassword, confirmPassword)
        val err = passErr ?: confirmErr
        if (err != null) {
            _uiState.update { it.copy(forgotPasswordError = err) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(forgotPasswordError = null) }
            authRepository.resetPasswordForEmail(email, newPassword).fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(
                            forgotPasswordEmailVerified = null,
                            forgotPasswordMessage = null,
                            infoMessage = msg
                        )
                    }
                    onResetSuccess()
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(forgotPasswordError = e.localizedMessage ?: "Unable to reset password.")
                    }
                }
            )
        }
    }

    fun clearForgotPasswordState() {
        _uiState.update {
            it.copy(
                forgotPasswordEmailVerified = null,
                forgotPasswordError = null,
                forgotPasswordMessage = null
            )
        }
    }

    suspend fun checkSessionInactivity(): Boolean =
        authRepository.touchAndCheckSessionTimeout()

    fun notifySessionExpired() {
        _uiState.update {
            it.copy(
                infoMessage = "Your session expired after extended inactivity. Please log in again."
            )
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.logout()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = null,
                    pendingRegistration = null,
                    infoMessage = "Signed out securely. Your encrypted routines remain saved for this account."
                )
            }
            onLoggedOut()
        }
    }

    class Factory(
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AuthViewModel(authRepository) as T
    }
}
