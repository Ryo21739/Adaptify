package com.example.ui.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.auth.AuthSessionState
import com.example.data.preferences.UserPreferences
import com.example.security.ActiveSessionRecord
import com.example.security.BiometricLockHelper
import com.example.security.LockTimeoutOption
import com.example.security.SecurityEvent
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SuccessGreen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppLockSettingsDialog(
    preferences: UserPreferences,
    onToggleAppLock: (Boolean) -> Unit,
    onSelectTimeoutSeconds: (Long) -> Unit,
    onToggleBiometricPreferred: (Boolean) -> Unit,
    onVerifyBiometricNow: (onResult: (Boolean, String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val availability = remember(context) { BiometricLockHelper.checkAvailability(context) }
    var testStatusMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "App Lock & Biometrics",
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = availability.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Require App Lock",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Lock routines after leaving Adaptify",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.appLockEnabled,
                        enabled = availability.canUnlock || preferences.appLockEnabled,
                        onCheckedChange = onToggleAppLock,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = OceanBluePrimary
                        ),
                        modifier = Modifier.testTag("dialog_app_lock_switch")
                    )
                }

                if (availability.canUseBiometric) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Prefer Fingerprint / Face Unlock",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Device PIN/pattern stays ready as fallback",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.biometricPreferred,
                            onCheckedChange = onToggleBiometricPreferred,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = OceanBluePrimary
                            )
                        )
                    }
                }

                Text(
                    text = "Auto-Lock Timeout",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockTimeoutOption.entries.forEach { opt ->
                        val selected = LockTimeoutOption.fromSeconds(preferences.appLockTimeoutSeconds) == opt
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTimeoutSeconds(opt.seconds) },
                            label = { Text(opt.label, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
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

                OutlinedButton(
                    onClick = {
                        onVerifyBiometricNow { ok, msg ->
                            testStatusMessage = if (ok) "Biometric/device lock verified successfully." else msg
                        }
                    },
                    enabled = availability.canUnlock,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = AdaptifyButtonContentPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("test_biometric_lock_button")
                ) {
                    AdaptifyActionButtonContent(
                        text = "Test Biometric / Device Lock",
                        icon = Icons.Filled.Fingerprint,
                        iconSize = 18.dp,
                        iconSpacing = 8.dp
                    )
                }

                testStatusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = OceanBluePrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = OceanBluePrimary, contentColor = Color.White)
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
fun ActiveSessionsDialog(
    sessions: List<ActiveSessionRecord>,
    currentSessionId: String?,
    isAuthenticated: Boolean,
    isCloudConfigured: Boolean,
    onRevokeSession: (String) -> Unit,
    onLogoutAllDevices: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val fmt = remember {
        DateTimeFormatter.ofPattern("MMM d, hh:mm a", Locale.getDefault())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Active Sessions & Devices",
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isAuthenticated || sessions.isEmpty()) {
                    Text(
                        text = "You are currently using Adaptify in local mode on this device. Registered sessions expire automatically after 30 minutes of inactivity or 7 days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    sessions.forEach { sess ->
                        val isCurrent = sess.sessionId == currentSessionId
                        val lastActive = Instant.ofEpochMilli(sess.lastActiveAtMs)
                            .atZone(ZoneId.systemDefault())
                            .format(fmt)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) OceanBluePrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isCurrent) "${sess.deviceName} (This Device)" else sess.deviceName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Last active: $lastActive",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { onRevokeSession(sess.sessionId) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = if (isCurrent) "Sign Out" else "Revoke",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    OutlinedButton(
                        onClick = onLogoutAllDevices,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("logout_all_devices_button")
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Log Out of All Devices", fontWeight = FontWeight.Bold)
                    }

                    if (!isCloudConfigured) {
                        Text(
                            text = "Revokes all active sessions encrypted on this device. Cross-device remote revocation requires Firebase backend configuration.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
fun SecurityActivityDialog(
    events: List<SecurityEvent>,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val fmt = remember {
        DateTimeFormatter.ofPattern("MMM d, hh:mm a", Locale.getDefault())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Recent Security Activity",
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (events.isEmpty()) {
                    Text(
                        text = "No security events recorded yet for this workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    events.forEach { evt ->
                        val ts = Instant.ofEpochMilli(evt.timestampMs)
                            .atZone(ZoneId.systemDefault())
                            .format(fmt)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = evt.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLight) NavyHeadingText else Color.White
                                )
                                Text(
                                    text = evt.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$ts • ${evt.deviceName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OceanBluePrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}
