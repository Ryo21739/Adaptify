package com.example.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.auth.AuthSessionState
import com.example.auth.SyncStatusType
import com.example.data.preferences.LifeRule
import com.example.data.preferences.suggestedLifeRulePresets
import com.example.domain.model.EnergyLevel
import com.example.domain.model.ThemeMode
import com.example.ui.auth.CloudSignInConfigDialog
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.components.DemoModeNoticeBanner
import com.example.ui.components.EnergySelectorRow
import com.example.ui.components.LiveGeminiStatusBanner
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.ButtonSecondaryBg
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SoftFieldBg
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.ProfileUiState
import com.example.ui.security.ActiveSessionsDialog
import com.example.ui.security.AppLockSettingsDialog
import com.example.ui.security.ClearLocalDataDialog
import com.example.ui.security.DeleteAccountDialog
import com.example.ui.security.PermissionsManagerDialog
import com.example.ui.security.PrivacyAndPermissionsCard
import com.example.ui.security.PrivacyPolicyAndTermsDialog
import com.example.ui.security.SecurityActivityDialog
import com.example.ui.security.SecurityDashboardCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onSaveProfile: (name: String, goal: String, start: String, end: String) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectEnergy: (EnergyLevel) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onSelectReminderTime: (String) -> Unit,
    onToggleActivityReminders: (Boolean) -> Unit,
    onToggleAutoMinimum: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onAddLifeRule: (String) -> Unit,
    onToggleLifeRule: (String) -> Unit,
    onDeleteLifeRule: (String) -> Unit,
    onCreateAccountClick: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onSyncNowClick: () -> Unit = {},
    onUpdateRememberMe: (Boolean) -> Unit = {},
    onChangePassword: (current: String, newPass: String, confirmPass: String) -> Unit = { _, _, _ -> },
    onClearAccountFeedback: () -> Unit = {},
    onSetAppLockEnabled: (Boolean) -> Unit = {},
    onSetAppLockTimeout: (Long) -> Unit = {},
    onSetBiometricPreferred: (Boolean) -> Unit = {},
    onVerifyBiometricNow: (onResult: (Boolean, String) -> Unit) -> Unit = { cb -> cb(false, "Biometric prompt requires activity host.") },
    onSetSecurityAlertsEnabled: (Boolean) -> Unit = {},
    onSetAnalyticsSharingEnabled: (Boolean) -> Unit = {},
    onRevokeSession: (String) -> Unit = {},
    onLogoutAllDevices: () -> Unit = {},
    onPreparePersonalDataExport: (onReady: (String) -> Unit) -> Unit = {},
    onClearLocalData: () -> Unit = {},
    onDeleteAccount: (password: String) -> Unit = {}
) {
    val context = LocalContext.current
    val defaultDisplayName = if (uiState.authSession.isGuest) "Guest" else "Friend"
    var name by remember(uiState.profile?.displayName, uiState.authSession.isGuest) {
        mutableStateOf(uiState.profile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName)
    }
    var goal by remember(uiState.profile?.primaryGoal) { mutableStateOf(uiState.profile?.primaryGoal ?: "") }
    var startTime by remember(uiState.profile?.preferredStartTime) { mutableStateOf(uiState.profile?.preferredStartTime ?: "18:00") }
    var endTime by remember(uiState.profile?.preferredEndTime) { mutableStateOf(uiState.profile?.preferredEndTime ?: "21:30") }
    var permissionDeniedNotice by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAccountSettingsDialog by remember { mutableStateOf(false) }
    var showBackendConfigDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }
    var showSessionsDialog by remember { mutableStateOf(false) }
    var showSecurityActivityDialog by remember { mutableStateOf(false) }
    var showPrivacyDocsDialog by remember { mutableStateOf(false) }
    var showPermissionsDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var exportStatusNotice by remember { mutableStateOf<String?>(null) }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingExportJson
        pendingExportJson = null
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                exportStatusNotice = "Personal data exported safely as JSON."
            }.onFailure {
                exportStatusNotice = "Unable to write export file. Please try again."
            }
        }
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val cardBg = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = OceanBluePrimary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedContainerColor = if (isLight) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = if (isLight) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
    )
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = OceanBluePrimary,
        uncheckedThumbColor = if (isLight) SlateMutedText else MaterialTheme.colorScheme.outline,
        uncheckedTrackColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
        uncheckedBorderColor = MaterialTheme.colorScheme.outline
    )

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNotice = false
            onToggleReminders(true)
        } else {
            permissionDeniedNotice = true
            onToggleReminders(false)
        }
    }

    val handleReminderToggle: (Boolean) -> Unit = { enable ->
        if (!enable) {
            onToggleReminders(false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                permissionDeniedNotice = false
                onToggleReminders(true)
            } else {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onToggleReminders(true)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(
                    title = "Profile & Security",
                    subtitle = "Manage your account, security protections, privacy, and preferences"
                )
            }

            // Account & Sync Management Card
            item {
                AccountManagementCard(
                    authSession = uiState.authSession,
                    profileName = uiState.profile?.displayName ?: "Friend",
                    feedbackMessage = exportStatusNotice ?: uiState.accountFeedbackMessage,
                    errorMessage = uiState.accountErrorMessage,
                    onCreateAccount = onCreateAccountClick,
                    onLogin = onLoginClick,
                    onEditProfile = { showEditProfileDialog = true },
                    onAccountSettings = {
                        onClearAccountFeedback()
                        showAccountSettingsDialog = true
                    },
                    onSyncNow = onSyncNowClick,
                    onOpenSyncInfo = { showBackendConfigDialog = true },
                    onLogout = { showLogoutDialog = true }
                )
            }

            // Personal Profile Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = cardBorder
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Personal Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = goal,
                            onValueChange = { goal = it },
                            label = { Text("Primary Routine Goal") },
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val profileTimeFontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val useRow = (maxWidth / profileTimeFontScale) >= 270.dp
                            val startField: @Composable (Modifier) -> Unit = { fieldMod ->
                                OutlinedTextField(
                                    value = startTime,
                                    onValueChange = { startTime = it },
                                    label = {
                                        Text(
                                            text = "Preferred Start",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = fieldMod
                                )
                            }
                            val endField: @Composable (Modifier) -> Unit = { fieldMod ->
                                OutlinedTextField(
                                    value = endTime,
                                    onValueChange = { endTime = it },
                                    label = {
                                        Text(
                                            text = "Preferred End",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = fieldMod
                                )
                            }
                            if (useRow) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    startField(Modifier.weight(1f))
                                    endField(Modifier.weight(1f))
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    startField(Modifier.fillMaxWidth())
                                    endField(Modifier.fillMaxWidth())
                                }
                            }
                        }
                        Button(
                            onClick = { onSaveProfile(name, goal, startTime, endTime) },
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = AdaptifyButtonContentPadding,
                            colors = ButtonDefaults.buttonColors(containerColor = OceanBluePrimary, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_profile_button")
                        ) {
                            AdaptifyActionButtonContent(text = "Save Profile")
                        }
                    }
                }
            }

            // Personal Boundaries: My Life Rules Card (matching uploaded screenshot)
            item {
                MyLifeRulesCard(
                    rules = uiState.preferences.lifeRules,
                    onAddRule = onAddLifeRule,
                    onToggleRule = onToggleLifeRule,
                    onDeleteRule = onDeleteLifeRule
                )
            }

            // Theme & Energy Settings
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = cardBorder
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Appearance & Defaults", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = uiState.preferences.themeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectTheme(mode) },
                                    label = { Text(mode.label, fontWeight = FontWeight.SemiBold) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = MaterialTheme.colorScheme.onSurface,
                                        selectedContainerColor = OceanBluePrimary,
                                        selectedLabelColor = Color.White
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline,
                                        selectedBorderColor = OceanBluePrimary
                                    ),
                                    modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Text("Default Energy Level", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        EnergySelectorRow(
                            selected = uiState.preferences.currentEnergyLevel,
                            onSelect = onSelectEnergy
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-suggest Minimum Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Offer Minimum Effort Mode when energy is Very Low",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.preferences.autoSuggestMinimumMode,
                                onCheckedChange = onToggleAutoMinimum,
                                colors = switchColors
                            )
                        }
                    }
                }
            }

            // Notifications & Reminders
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = cardBorder
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Optional Routine Reminders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Daily Routine Reminder", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Gentle check-in at your chosen time—never spammy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.preferences.remindersEnabled,
                                onCheckedChange = handleReminderToggle,
                                colors = switchColors,
                                modifier = Modifier.testTag("reminders_toggle")
                            )
                        }

                        if (permissionDeniedNotice) {
                            Text(
                                text = "Notification permission was declined. You can enable it in Android Settings anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Text(
                            text = "Preferred Reminder Time: ${uiState.preferences.routineReminderTime}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("07:30", "08:30", "12:30", "18:00", "20:00").forEach { time ->
                                val selected = uiState.preferences.routineReminderTime == time
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectReminderTime(time) },
                                    label = { Text(time, fontWeight = FontWeight.SemiBold) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = MaterialTheme.colorScheme.onSurface,
                                        selectedContainerColor = OceanBluePrimary,
                                        selectedLabelColor = Color.White
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline,
                                        selectedBorderColor = OceanBluePrimary
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Activity Transition Nudges", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Remind when moving to the next routine block",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.preferences.activityRemindersEnabled,
                                onCheckedChange = onToggleActivityReminders,
                                colors = switchColors
                            )
                        }

                        if (uiState.preferences.remindersEnabled) {
                            OutlinedButton(
                                onClick = onSendTestNotification,
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = AdaptifyButtonContentPadding,
                                border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                    contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                AdaptifyActionButtonContent(text = "Send Test Reminder Notification")
                            }
                        }
                    }
                }
            }

            // Account & Device Security Section
            item {
                SecurityDashboardCard(
                    authSession = uiState.authSession,
                    preferences = uiState.preferences,
                    onOpenAppLock = { showAppLockDialog = true },
                    onOpenActiveSessions = { showSessionsDialog = true },
                    onOpenSecurityActivity = { showSecurityActivityDialog = true },
                    onToggleSecurityAlerts = onSetSecurityAlertsEnabled
                )
            }

            // Privacy, Permissions & Account Management Section
            item {
                PrivacyAndPermissionsCard(
                    authSession = uiState.authSession,
                    preferences = uiState.preferences,
                    onOpenPrivacyDocs = { showPrivacyDocsDialog = true },
                    onOpenPermissions = { showPermissionsDialog = true },
                    onToggleAnalyticsSharing = onSetAnalyticsSharingEnabled,
                    onExportPersonalData = {
                        onPreparePersonalDataExport { json ->
                            pendingExportJson = json
                            exportDocumentLauncher.launch("adaptify-personal-data.json")
                        }
                    },
                    onOpenClearLocalData = { showClearDataDialog = true },
                    onOpenChangePassword = {
                        onClearAccountFeedback()
                        showAccountSettingsDialog = true
                    },
                    onOpenDeleteAccount = {
                        onClearAccountFeedback()
                        showDeleteAccountDialog = true
                    },
                    onOpenLogout = { showLogoutDialog = true }
                )
            }

            // AI Engine Status Notice
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = cardBorder
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Engine Transparency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (uiState.isLiveGeminiEnabled) {
                            LiveGeminiStatusBanner()
                        } else {
                            DemoModeNoticeBanner()
                        }
                        Text(
                            text = "No personal credentials or API keys are hardcoded in this APK. Gemini requests are authenticated with Firebase App Check, and local vaults are encrypted at rest.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            initialName = name,
            initialGoal = goal,
            initialStart = startTime,
            initialEnd = endTime,
            onSave = { newName, newGoal, newStart, newEnd ->
                name = newName
                goal = newGoal
                startTime = newStart
                endTime = newEnd
                onSaveProfile(newName, newGoal, newStart, newEnd)
                showEditProfileDialog = false
            },
            onDismiss = { showEditProfileDialog = false }
        )
    }

    if (showAccountSettingsDialog) {
        AccountSettingsDialog(
            authSession = uiState.authSession,
            feedbackMessage = uiState.accountFeedbackMessage,
            errorMessage = uiState.accountErrorMessage,
            onToggleRememberMe = onUpdateRememberMe,
            onChangePassword = onChangePassword,
            onDismiss = {
                onClearAccountFeedback()
                showAccountSettingsDialog = false
            }
        )
    }

    if (showBackendConfigDialog) {
        CloudSignInConfigDialog(
            backendStatus = uiState.authSession.backendStatus,
            onDismiss = { showBackendConfigDialog = false }
        )
    }

    if (showAppLockDialog) {
        AppLockSettingsDialog(
            preferences = uiState.preferences,
            onToggleAppLock = onSetAppLockEnabled,
            onSelectTimeoutSeconds = onSetAppLockTimeout,
            onToggleBiometricPreferred = onSetBiometricPreferred,
            onVerifyBiometricNow = onVerifyBiometricNow,
            onDismiss = { showAppLockDialog = false }
        )
    }

    if (showSessionsDialog) {
        ActiveSessionsDialog(
            sessions = uiState.authSession.activeSessions,
            currentSessionId = uiState.authSession.currentSessionId,
            isAuthenticated = uiState.authSession.isAuthenticated,
            isCloudConfigured = uiState.authSession.backendStatus.isCloudAuthConfigured,
            onRevokeSession = { sessionId ->
                showSessionsDialog = false
                onRevokeSession(sessionId)
            },
            onLogoutAllDevices = {
                showSessionsDialog = false
                onLogoutAllDevices()
            },
            onDismiss = { showSessionsDialog = false }
        )
    }

    if (showSecurityActivityDialog) {
        SecurityActivityDialog(
            events = uiState.authSession.recentSecurityEvents,
            onDismiss = { showSecurityActivityDialog = false }
        )
    }

    if (showPrivacyDocsDialog) {
        PrivacyPolicyAndTermsDialog(
            onDismiss = { showPrivacyDocsDialog = false }
        )
    }

    if (showPermissionsDialog) {
        PermissionsManagerDialog(
            onRequestNotificationsPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onDismiss = { showPermissionsDialog = false }
        )
    }

    if (showClearDataDialog) {
        ClearLocalDataDialog(
            isGuest = uiState.authSession.isGuest,
            onConfirmClear = {
                showClearDataDialog = false
                onClearLocalData()
            },
            onDismiss = { showClearDataDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            accountEmail = uiState.authSession.currentUser?.email ?: "your account",
            isGoogleAccount = uiState.authSession.currentUser?.authProvider == "GOOGLE",
            isWorking = uiState.isWorkingSecurityAction,
            errorMessage = uiState.accountErrorMessage,
            onConfirmDelete = { pass ->
                onDeleteAccount(pass)
            },
            onDismiss = {
                onClearAccountFeedback()
                showDeleteAccountDialog = false
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Log Out of Adaptify?",
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else Color.White
                )
            },
            text = {
                Text(
                    text = "Your active session will be invalidated immediately. Your encrypted account vault remains safely stored for ${uiState.authSession.currentUser?.email ?: "your account"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text("Log Out", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AccountManagementCard(
    authSession: AuthSessionState,
    profileName: String,
    feedbackMessage: String?,
    errorMessage: String?,
    onCreateAccount: () -> Unit,
    onLogin: () -> Unit,
    onEditProfile: () -> Unit,
    onAccountSettings: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenSyncInfo: () -> Unit,
    onLogout: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val user = authSession.currentUser
    val isAuthenticated = authSession.isAuthenticated && user != null
    val displayTitle = if (isAuthenticated) user!!.fullName else profileName.ifBlank { "Guest" }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_account_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(OceanBluePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayTitle.firstOrNull()?.uppercaseChar()?.toString() ?: "G",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isLight) NavyHeadingText else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAuthenticated) {
                                if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            border = BorderStroke(1.dp, OceanBluePrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.testTag("account_status_badge")
                        ) {
                            Text(
                                text = if (isAuthenticated) "Registered" else "Guest Account",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = OceanBluePrimary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isAuthenticated) {
                            user!!.email
                        } else {
                            "Guest data is stored locally on this device"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("account_email_label")
                    )
                }
            }

            // Sync Status Row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(
                    1.dp,
                    if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSyncInfo)
                    .testTag("account_sync_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when (authSession.syncStatusType) {
                            SyncStatusType.SYNCED_CLOUD -> Icons.Filled.CloudDone
                            SyncStatusType.SYNCED_LOCAL_CLOUD_UNCONFIGURED -> Icons.Filled.Sync
                            SyncStatusType.GUEST_LOCAL -> Icons.Filled.CloudOff
                        },
                        contentDescription = "Sync status",
                        tint = when (authSession.syncStatusType) {
                            SyncStatusType.SYNCED_CLOUD -> SuccessGreen
                            SyncStatusType.SYNCED_LOCAL_CLOUD_UNCONFIGURED -> OceanBluePrimary
                            SyncStatusType.GUEST_LOCAL -> if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val syncTitle = when (authSession.syncStatusType) {
                            SyncStatusType.SYNCED_CLOUD -> "Cloud Sync Active"
                            SyncStatusType.SYNCED_LOCAL_CLOUD_UNCONFIGURED -> if (authSession.backendStatus.isCloudAuthConfigured) {
                                "Encrypted Device Vault • Sign in with Google for Cloud"
                            } else {
                                "Backed Up on Device • Cloud Setup Needed"
                            }
                            SyncStatusType.GUEST_LOCAL -> "Local Guest Storage Only"
                        }
                        val lastSyncStr = user?.lastSyncedAtMs?.let { ts ->
                            Instant.ofEpochMilli(ts)
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("MMM d, hh:mm a", Locale.getDefault()))
                        }
                        Text(
                            text = syncTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isAuthenticated && lastSyncStr != null) {
                                "Last saved: $lastSyncStr • Tap for sync details"
                            } else {
                                "Create a free account to back up and migrate routines"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isAuthenticated) {
                        TextButton(
                            onClick = onSyncNow,
                            modifier = Modifier.testTag("sync_now_button")
                        ) {
                            Text("Sync Now", fontWeight = FontWeight.Bold, color = OceanBluePrimary)
                        }
                    }
                }
            }

            feedbackMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = OceanBluePrimary,
                    fontWeight = FontWeight.Medium
                )
            }
            errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            if (isAuthenticated) {
                AdaptifyResponsiveButtonRow(
                    sideBySideMinWidth = 285.dp,
                    horizontalSpacing = 8.dp,
                    firstWeight = 0.9f,
                    secondWeight = 1.1f,
                    firstButton = { btnModifier ->
                        OutlinedButton(
                            onClick = onEditProfile,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) ButtonSecondaryBg else Color.Transparent,
                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = btnModifier.testTag("edit_profile_button")
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Edit Profile",
                                icon = Icons.Filled.Edit,
                                iconSize = 16.dp
                            )
                        }
                    },
                    secondButton = { btnModifier ->
                        OutlinedButton(
                            onClick = onAccountSettings,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) ButtonSecondaryBg else Color.Transparent,
                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = btnModifier.testTag("account_settings_button")
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Account Settings",
                                icon = Icons.Filled.ManageAccounts,
                                iconSize = 16.dp
                            )
                        }
                    }
                )

                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = AdaptifyButtonContentPadding,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("logout_button")
                ) {
                    AdaptifyActionButtonContent(
                        text = "Log Out",
                        icon = Icons.Filled.Logout,
                        iconSize = 18.dp,
                        iconSpacing = 8.dp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                AdaptifyResponsiveButtonRow(
                    sideBySideMinWidth = 285.dp,
                    firstWeight = 0.85f,
                    secondWeight = 1.15f,
                    firstButton = { btnModifier ->
                        OutlinedButton(
                            onClick = onLogin,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) ButtonSecondaryBg else Color.Transparent,
                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = btnModifier.testTag("profile_login_button")
                        ) {
                            AdaptifyActionButtonContent(text = "Log In")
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
                            modifier = btnModifier.testTag("profile_create_account_button")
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
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialGoal: String,
    initialStart: String,
    initialEnd: String,
    onSave: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var name by rememberSaveable { mutableStateOf(initialName) }
    var goal by rememberSaveable { mutableStateOf(initialGoal) }
    var start by rememberSaveable { mutableStateOf(initialStart) }
    var end by rememberSaveable { mutableStateOf(initialEnd) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Edit Profile",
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text("Primary Routine Goal") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                val dialogFontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if ((maxWidth / dialogFontScale) >= 220.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = start,
                                onValueChange = { start = it },
                                label = { Text("Start") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = end,
                                onValueChange = { end = it },
                                label = { Text("End") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = start,
                                onValueChange = { start = it },
                                label = { Text("Start") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = end,
                                onValueChange = { end = it },
                                label = { Text("End") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), goal, start, end) },
                enabled = name.trim().isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = OceanBluePrimary, contentColor = Color.White)
            ) {
                Text("Save Changes")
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
private fun AccountSettingsDialog(
    authSession: AuthSessionState,
    feedbackMessage: String?,
    errorMessage: String?,
    onToggleRememberMe: (Boolean) -> Unit,
    onChangePassword: (current: String, newPass: String, confirmPass: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var currentPass by rememberSaveable { mutableStateOf("") }
    var newPass by rememberSaveable { mutableStateOf("") }
    var confirmPass by rememberSaveable { mutableStateOf("") }
    var showPasswords by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Account Settings",
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Remember Me",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Stay signed in across app launches",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = authSession.rememberMe,
                        onCheckedChange = onToggleRememberMe,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = OceanBluePrimary
                        )
                    )
                }

                HorizontalDivider()

                if (authSession.currentUser?.authProvider == "GOOGLE") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Google Sign-In Account",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isLight) NavyHeadingText else Color.White
                            )
                            Text(
                                text = "Your password and primary sign-in credentials are managed securely by your Google Account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Change Password",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = { currentPass = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPasswords = !showPasswords }) {
                                Icon(
                                    imageVector = if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPasswords) "Hide passwords" else "Show passwords"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("New Password") },
                        singleLine = true,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it },
                        label = { Text("Confirm New Password") },
                        singleLine = true,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onChangePassword(currentPass, newPass, confirmPass) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OceanBluePrimary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Update Password", fontWeight = FontWeight.SemiBold)
                    }
                }

                feedbackMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = OceanBluePrimary)
                }
                errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun MyLifeRulesCard(
    rules: List<LifeRule>,
    onAddRule: (String) -> Unit,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var ruleInput by remember { mutableStateOf("") }
    val existingLower = remember(rules) {
        rules.map { it.text.trim().lowercase(Locale.ROOT) }.toSet()
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_my_life_rules_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = OceanBluePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Personal Boundaries",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = OceanBluePrimary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "My Life Rules",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Adaptify automatically respects active rules whenever generating or adjusting schedules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = ruleInput,
                onValueChange = { ruleInput = it },
                placeholder = {
                    Text(
                        text = "e.g., Never schedule workouts after 9 PM",
                        color = if (isLight) SlateMutedText.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OceanBluePrimary,
                    unfocusedBorderColor = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = if (isLight) Color.White else MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = if (isLight) Color.White else MaterialTheme.colorScheme.surfaceVariant,
                    focusedTextColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("life_rule_input")
            )

            Button(
                onClick = {
                    val trimmed = ruleInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onAddRule(trimmed)
                        ruleInput = ""
                    }
                },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OceanBluePrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("add_life_rule_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Rule",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestedLifeRulePresets.forEachIndexed { idx, preset ->
                    val alreadyAdded = preset.trim().lowercase(Locale.ROOT) in existingLower
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (alreadyAdded) {
                            if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        } else {
                            if (isLight) Color.White else MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (alreadyAdded) OceanBluePrimary.copy(alpha = 0.5f)
                            else if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                if (!alreadyAdded) onAddRule(preset)
                            }
                            .testTag("life_rule_preset_$idx")
                    ) {
                        Text(
                            text = if (alreadyAdded) "✓ $preset" else "+ $preset",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (alreadyAdded) OceanBluePrimary
                            else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            if (rules.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rules.forEach { rule ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isLight) Color.White else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("life_rule_item_${rule.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Checkbox,
                                            onClickLabel = if (rule.isActive) "Pause rule" else "Activate rule",
                                            onClick = { onToggleRule(rule.id) }
                                        )
                                        .testTag("toggle_life_rule_${rule.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (rule.isActive) OceanBluePrimary
                                                else Color.Transparent
                                            )
                                            .then(
                                                if (!rule.isActive) {
                                                    Modifier.border(
                                                        2.dp,
                                                        if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline,
                                                        CircleShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (rule.isActive) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Rule active",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = rule.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (rule.isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    textDecoration = if (rule.isActive) TextDecoration.None else TextDecoration.LineThrough,
                                    color = if (rule.isActive) {
                                        if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                    } else {
                                        if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 8.dp)
                                )

                                IconButton(
                                    onClick = { onDeleteRule(rule.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_life_rule_${rule.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete rule",
                                        tint = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
