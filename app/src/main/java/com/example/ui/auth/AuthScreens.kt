package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.AuthBackendStatus
import com.example.auth.AuthValidator
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.ButtonSecondaryBg
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.NavyLogoBg
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SoftFieldBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceFrostedWhite
import com.example.viewmodel.AuthUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignUpScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onSignUp: (
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        rememberMe: Boolean
    ) -> Unit,
    onConfirmRegistrationCode: (String) -> Unit = {},
    onResendRegistrationCode: () -> Unit = {},
    onCancelRegistrationVerification: () -> Unit = {},
    onContinueWithGoogle: () -> Unit,
    onDismissGoogleDialog: () -> Unit,
    onGoToLogin: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showConfirmPassword by rememberSaveable { mutableStateOf(false) }
    var rememberMe by rememberSaveable { mutableStateOf(true) }

    val passwordChecks = remember(password) { AuthValidator.inspectPassword(password) }
    val passwordsMatch = confirmPassword.isNotEmpty() && password == confirmPassword
    val fieldColors = authTextFieldColors(isLight)
    val screenBackground = if (isLight) SurfaceFrostedWhite else MaterialTheme.colorScheme.background

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(min = viewportHeight)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AuthTopBar(
                onBack = onBack,
                isLight = isLight,
                backTestTag = "signup_back_button"
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (uiState.session.isGuest) {
                    "Save your progress!\nRegister to get started"
                } else {
                    "Hello! Register to get\nstarted"
                },
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )

            // Guest-to-Account Migration Callout
            if (uiState.session.isGuest) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, OceanBluePrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signup_guest_migration_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = null,
                            tint = OceanBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Your guest routines, completed tasks, and preferences will transfer automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                placeholder = { Text("Full name", color = SlateMutedText.copy(alpha = 0.78f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_name_input")
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = { Text("Email", color = SlateMutedText.copy(alpha = 0.78f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_email_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("Password", color = SlateMutedText.copy(alpha = 0.78f)) },
                trailingIcon = {
                    IconButton(
                        onClick = { showPassword = !showPassword },
                        modifier = Modifier.testTag("signup_password_visibility")
                    ) {
                        Icon(
                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password",
                            tint = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_password_input")
            )

            // Compact inline password requirements row
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PasswordRequirementChip(
                    label = "8+ chars",
                    met = passwordChecks.hasMinLength,
                    isLight = isLight
                )
                PasswordRequirementChip(
                    label = "Upper & lower",
                    met = passwordChecks.hasUppercase && passwordChecks.hasLowercase,
                    isLight = isLight
                )
                PasswordRequirementChip(
                    label = "Number",
                    met = passwordChecks.hasDigit,
                    isLight = isLight
                )
            }

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                placeholder = { Text("Confirm password", color = SlateMutedText.copy(alpha = 0.78f)) },
                trailingIcon = {
                    IconButton(
                        onClick = { showConfirmPassword = !showConfirmPassword },
                        modifier = Modifier.testTag("signup_confirm_visibility")
                    ) {
                        Icon(
                            imageVector = if (showConfirmPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showConfirmPassword) "Hide confirm password" else "Show confirm password",
                            tint = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                singleLine = true,
                isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                supportingText = if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                    { Text("Passwords do not match") }
                } else null,
                visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_confirm_password_input")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { rememberMe = !rememberMe }
                    .padding(end = 8.dp)
            ) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = if (isLight) NavyLogoBg else OceanBluePrimary,
                        checkmarkColor = Color.White
                    )
                )
                Text(
                    text = "Keep me signed in",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = uiState.errorMessage != null, enter = fadeIn(), exit = fadeOut()) {
                uiState.errorMessage?.let { err ->
                    AuthErrorBanner(message = err)
                }
            }

            Button(
                onClick = { onSignUp(fullName, email, password, confirmPassword, rememberMe) },
                enabled = !uiState.isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLight) NavyLogoBg else OceanBluePrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("signup_submit_button")
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = "Register",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            OrDividerRow(label = "Or Register with", isLight = isLight)

            GoogleContinueButton(
                onClick = onContinueWithGoogle,
                enabled = !uiState.isLoading,
                isLight = isLight,
                testTag = "signup_google_button"
            )

            Spacer(modifier = Modifier.weight(1f, fill = true))

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Already have an account?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                TextButton(
                    onClick = onGoToLogin,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .heightIn(min = 48.dp)
                        .testTag("signup_to_login_link")
                ) {
                    Text(
                        text = "Login Now",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = OceanBluePrimary
                    )
                }
            }
        }
    }

    uiState.pendingRegistration?.let { pending ->
        EmailVerificationDialog(
            email = pending.displayEmail,
            challengePreviewCode = pending.verification.localChallengePreviewCode,
            isCloudConfigured = uiState.session.backendStatus.isCloudAuthConfigured,
            isLoading = uiState.isLoading,
            error = uiState.errorMessage,
            onVerify = onConfirmRegistrationCode,
            onResend = onResendRegistrationCode,
            onDismiss = onCancelRegistrationVerification
        )
    }

    if (uiState.showGoogleConfigDialog) {
        CloudSignInConfigDialog(
            backendStatus = uiState.session.backendStatus,
            onDismiss = onDismissGoogleDialog
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onBack: () -> Unit,
    onLogin: (email: String, password: String, rememberMe: Boolean) -> Unit,
    onContinueWithGoogle: () -> Unit,
    onDismissGoogleDialog: () -> Unit,
    onVerifyForgotEmail: (String) -> Unit,
    onCompleteForgotPasswordReset: (email: String, newPassword: String, confirm: String, onDone: () -> Unit) -> Unit,
    onClearForgotPasswordState: () -> Unit,
    onGoToSignUp: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var rememberMe by rememberSaveable { mutableStateOf(uiState.session.rememberMe) }
    var showForgotDialog by remember { mutableStateOf(false) }

    val fieldColors = authTextFieldColors(isLight)
    val screenBackground = if (isLight) SurfaceFrostedWhite else MaterialTheme.colorScheme.background

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(min = viewportHeight)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AuthTopBar(
                onBack = onBack,
                isLight = isLight,
                backTestTag = "login_back_button"
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Welcome back! Glad\nto see you, Again!",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )

            uiState.infoMessage?.let { info ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, OceanBluePrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = OceanBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = info,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = { Text("Enter your email", color = SlateMutedText.copy(alpha = 0.78f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_email_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("Enter your password", color = SlateMutedText.copy(alpha = 0.78f)) },
                trailingIcon = {
                    IconButton(
                        onClick = { showPassword = !showPassword },
                        modifier = Modifier.testTag("login_password_visibility")
                    ) {
                        Icon(
                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password",
                            tint = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_password_input")
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { rememberMe = !rememberMe }
                        .padding(end = 8.dp)
                        .testTag("login_remember_me")
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = if (isLight) NavyLogoBg else OceanBluePrimary,
                            checkmarkColor = Color.White
                        )
                    )
                    Text(
                        text = "Remember Me",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = {
                        onClearForgotPasswordState()
                        showForgotDialog = true
                    },
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .heightIn(min = 48.dp)
                        .testTag("login_forgot_password_button")
                ) {
                    Text(
                        text = "Forgot Password?",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLight) SlateMutedText else OceanBluePrimary
                    )
                }
            }

            AnimatedVisibility(visible = uiState.errorMessage != null, enter = fadeIn(), exit = fadeOut()) {
                uiState.errorMessage?.let { err ->
                    AuthErrorBanner(message = err)
                }
            }

            Button(
                onClick = { onLogin(email, password, rememberMe) },
                enabled = !uiState.isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLight) NavyLogoBg else OceanBluePrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("login_submit_button")
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = "Login",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OrDividerRow(label = "Or Login with", isLight = isLight)

            GoogleContinueButton(
                onClick = onContinueWithGoogle,
                enabled = !uiState.isLoading,
                isLight = isLight,
                testTag = "login_google_button"
            )

            Spacer(modifier = Modifier.weight(1f, fill = true))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Don't have an account?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    TextButton(
                        onClick = onGoToSignUp,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .heightIn(min = 48.dp)
                            .testTag("login_to_signup_link")
                    ) {
                        Text(
                            text = "Register Now",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = OceanBluePrimary
                        )
                    }
                }

                if (!uiState.session.isGuest) {
                    TextButton(
                        onClick = onContinueAsGuest,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("login_explore_guest_link")
                    ) {
                        Text(
                            text = "Explore as Guest",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            verifiedEmail = uiState.forgotPasswordEmailVerified,
            message = uiState.forgotPasswordMessage,
            error = uiState.forgotPasswordError,
            isCloudConfigured = uiState.session.backendStatus.isCloudAuthConfigured,
            onVerifyEmail = onVerifyForgotEmail,
            onResetPassword = { targetEmail, newPass, confirmPass ->
                onCompleteForgotPasswordReset(targetEmail, newPass, confirmPass) {
                    email = targetEmail
                    password = ""
                    showForgotDialog = false
                }
            },
            onDismiss = {
                onClearForgotPasswordState()
                showForgotDialog = false
            }
        )
    }

    if (uiState.showGoogleConfigDialog) {
        CloudSignInConfigDialog(
            backendStatus = uiState.session.backendStatus,
            onDismiss = onDismissGoogleDialog
        )
    }
}

@Composable
fun SmartAccountReminderBanner(
    onCreateAccount: () -> Unit,
    onMaybeLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.2.dp,
            if (isLight) OceanBluePrimary.copy(alpha = 0.35f) else OceanBluePrimary.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_account_reminder_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint = OceanBluePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Keep your routines safe",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLight) NavyHeadingText else Color.White
                    )
                    Text(
                        text = "Guest progress migration included",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OceanBluePrimary
                    )
                }
            }

            Text(
                text = "Enjoying Adaptify? Create a free account to keep your routines safe and access them across your devices.",
                style = MaterialTheme.typography.bodySmall,
                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.sp
            )

            AdaptifyResponsiveButtonRow(
                sideBySideMinWidth = 285.dp,
                firstWeight = 0.85f,
                secondWeight = 1.15f,
                firstButton = { btnModifier ->
                    OutlinedButton(
                        onClick = onMaybeLater,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        border = BorderStroke(
                            1.dp,
                            if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isLight) ButtonSecondaryBg else Color.Transparent,
                            contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = btnModifier.testTag("reminder_maybe_later_button")
                    ) {
                        AdaptifyActionButtonContent(text = "Maybe Later")
                    }
                },
                secondButton = { btnModifier ->
                    Button(
                        onClick = onCreateAccount,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OceanBluePrimary,
                            contentColor = Color.White
                        ),
                        modifier = btnModifier.testTag("reminder_create_account_button")
                    ) {
                        AdaptifyActionButtonContent(
                            text = "Create Free Account",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun CloudSignInConfigDialog(
    backendStatus: AuthBackendStatus,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val configured = backendStatus.isGoogleSignInConfigured && backendStatus.isCloudAuthConfigured
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = if (configured) Icons.Filled.CheckCircle else Icons.Filled.Info,
                contentDescription = null,
                tint = if (configured) SuccessGreen else OceanBluePrimary
            )
        },
        title = {
            Text(
                text = if (configured) backendStatus.summaryTitle else "Google Sign-In Configuration Required",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = backendStatus.summaryMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
                backendStatus.requiredConfigurationSteps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (configured) {
                        "Sign in with Google to sync routines and preferences across devices. Email accounts remain encrypted on-device."
                    } else {
                        "You can continue right now with Email & Password sign-up/login or Guest Mode."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = OceanBluePrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OceanBluePrimary,
                    contentColor = Color.White
                )
            ) {
                Text("Got It")
            }
        }
    )
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    verifiedEmail: String?,
    message: String?,
    error: String?,
    isCloudConfigured: Boolean,
    onVerifyEmail: (String) -> Unit,
    onResetPassword: (email: String, newPassword: String, confirm: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var emailInput by rememberSaveable { mutableStateOf(initialEmail) }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showNewPass by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (verifiedEmail == null) "Reset Password" else "Choose New Password",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (verifiedEmail == null) {
                    Text(
                        text = "Enter your registered email address to verify your account and set a new password.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_email_input")
                    )
                } else {
                    message?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = OceanBluePrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Password") },
                        singleLine = true,
                        visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNewPass = !showNewPass }) {
                                Icon(
                                    imageVector = if (showNewPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showNewPass) "Hide password" else "Show password"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_new_password_input")
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm New Password") },
                        singleLine = true,
                        visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_confirm_password_input")
                    )
                }

                if (!isCloudConfigured) {
                    Text(
                        text = "Note: Resets your device account immediately. Email reset links require Firebase Authentication setup.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                error?.let { err ->
                    AuthErrorBanner(message = err)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (verifiedEmail == null) {
                        onVerifyEmail(emailInput)
                    } else {
                        onResetPassword(verifiedEmail, newPassword, confirmPassword)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OceanBluePrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("forgot_submit_button")
            ) {
                Text(if (verifiedEmail == null) "Verify Email" else "Update Password")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EmailVerificationDialog(
    email: String,
    challengePreviewCode: String,
    isCloudConfigured: Boolean,
    isLoading: Boolean,
    error: String?,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var codeInput by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Verify Your Email",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Confirm ownership of $email before creating your encrypted account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isCloudConfigured) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, OceanBluePrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Device Verification Code: $challengePreviewCode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = OceanBluePrimary
                            )
                            Text(
                                text = "Live email delivery requires Firebase Authentication / SMTP setup. Enter the 6-digit code above to complete registration.",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("6-Digit Verification Code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signup_email_code_input")
                )
                TextButton(
                    onClick = onResend,
                    enabled = !isLoading,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Generate New Code", color = OceanBluePrimary, fontWeight = FontWeight.SemiBold)
                }
                error?.let { AuthErrorBanner(message = it) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onVerify(codeInput) },
                enabled = !isLoading && codeInput.length == 6,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OceanBluePrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("signup_verify_code_button")
            ) {
                Text(if (isLoading) "Verifying..." else "Verify & Create")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AuthTopBar(
    onBack: () -> Unit,
    isLight: Boolean,
    backTestTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            onClick = onBack,
            shape = RoundedCornerShape(12.dp),
            color = if (isLight) Color.White else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .size(48.dp)
                .testTag(backTestTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = if (isLight) NavyHeadingText else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        AdaptifyMarkIcon(modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun PasswordRequirementChip(
    label: String,
    met: Boolean,
    isLight: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (met) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) SuccessGreen else if (isLight) SlateMutedText.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (met) {
                if (isLight) NavyHeadingText else Color.White
            } else {
                if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_error_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun OrDividerRow(
    label: String,
    isLight: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
private fun GoogleContinueButton(
    onClick: () -> Unit,
    enabled: Boolean,
    isLight: Boolean,
    testTag: String
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isLight) Color.White else MaterialTheme.colorScheme.surface,
            contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .testTag(testTag)
    ) {
        GoogleGMark(modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Continue with Google",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        val ringStroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        // Red (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 215f,
            sweepAngle = 103f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = ringStroke
        )
        // Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = ringStroke
        )
        // Green (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 98f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = ringStroke
        )
        // Blue (right lower arc)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -4f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = ringStroke
        )
        // Blue horizontal crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
private fun authTextFieldColors(isLight: Boolean) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = OceanBluePrimary,
    unfocusedBorderColor = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = if (isLight) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant,
    unfocusedContainerColor = if (isLight) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
)
