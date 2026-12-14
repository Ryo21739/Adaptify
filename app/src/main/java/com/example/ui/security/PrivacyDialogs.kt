package com.example.ui.security

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyPolicyAndTermsDialog(
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Privacy Policy", "Terms", "Data Collection")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Privacy & Legal Information",
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = selectedTab == idx
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTab = idx },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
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

                when (selectedTab) {
                    0 -> Text(
                        text = "Adaptify Privacy Policy\n\n" +
                            "• Encryption at Rest: Account credentials, session tokens, security logs, and account backups are encrypted on your device using Android Keystore AES-256-GCM.\n" +
                            "• Passwords & Verification: Passwords are never stored in plain text and are verified using salted PBKDF2-HMAC-SHA256 (120,000 iterations).\n" +
                            "• Guest Mode Privacy: Guest routines stay isolated in local storage and are never uploaded without your explicit account registration.\n" +
                            "• Backups Excluded: Sensitive local vaults, preferences, and databases are excluded from unencrypted Android cloud backups.\n" +
                            "• Full User Control: You can export all your personal data to JSON or permanently delete your account at any time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    1 -> Text(
                        text = "Adaptify Terms & Conditions\n\n" +
                            "• Adaptify provides flexible routine planning and wellness scheduling assistance for personal productivity.\n" +
                            "• You retain full ownership of all routines, rules, and completion records you create.\n" +
                            "• Keep your account password and device lock credentials secure to protect your saved routines.\n" +
                            "• Account deletion permanently removes your local account credentials, encrypted vault, active sessions, and local routine workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> Text(
                        text = "What Adaptify Collects & Why\n\n" +
                            "• Account Identity (Registered Users Only): Display name, email address, verification status, and salted password hash — used exclusively to authenticate and isolate your account.\n" +
                            "• Routine Workspace Data: Your routines, activity durations, completion history, and My Life Rules — used solely to render and adapt your daily schedule.\n" +
                            "• Security Telemetry (On-Device): Failed attempt counters, active device sessions, and recent security events — stored encrypted to protect your account against unauthorized access.\n" +
                            "• Zero Background Tracking: Adaptify never accesses contacts, location, microphone, camera, or external storage media.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

@Composable
fun PermissionsManagerDialog(
    onRequestNotificationsPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Permissions Manager",
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Adaptify strictly follows least-privilege access and only requests permissions required for active features.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )

                PermissionInfoRow(
                    title = "Notifications",
                    status = if (notificationsGranted) "Allowed" else "Not Allowed",
                    positive = notificationsGranted,
                    detail = "Used for optional routine reminders and privacy-masked security alerts.",
                    actionLabel = if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "Allow Notifications"
                    } else {
                        "Open App Settings"
                    },
                    onAction = {
                        if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            onRequestNotificationsPermission()
                        } else {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    }
                )

                PermissionInfoRow(
                    title = "Files & JSON Export",
                    status = "Zero-Permission (SAF)",
                    positive = true,
                    detail = "Uses Android Storage Access Framework only when you tap Download My Data. No broad storage access is ever requested."
                )

                PermissionInfoRow(
                    title = "Photos, Camera & Calendar",
                    status = "Not Requested",
                    positive = true,
                    detail = "Adaptify does not request broad media, camera, or calendar read permissions. Media selections (if used) use Android's zero-permission Photo Picker."
                )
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
private fun PermissionInfoRow(
    title: String,
    status: String,
    positive: Boolean,
    detail: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else Color.White
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (positive) SuccessGreen else OceanBluePrimary
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ClearLocalDataDialog(
    isGuest: Boolean,
    onConfirmClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (isGuest) "Clear Guest Data?" else "Clear Local Workspace?",
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else Color.White
            )
        },
        text = {
            Text(
                text = if (isGuest) {
                    "This removes all guest routines, completion history, experiments, and check-ins stored locally on this device and resets Guest Mode."
                } else {
                    "This clears your current local routine workspace cache on this device. Your encrypted account vault remains until synced or deleted."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmClear,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_clear_local_data_button")
            ) {
                Text("Clear Data", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DeleteAccountDialog(
    accountEmail: String,
    isGoogleAccount: Boolean = false,
    isWorking: Boolean,
    errorMessage: String?,
    onConfirmDelete: (password: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var passwordConfirmation by rememberSaveable { mutableStateOf("") }
    val canDelete = if (isGoogleAccount) {
        passwordConfirmation.trim().equals("DELETE", ignoreCase = true)
    } else {
        passwordConfirmation.isNotEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Delete Account Permanently?",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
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
                    text = if (isGoogleAccount) {
                        "This permanently deletes $accountEmail from Adaptify, removes your synced cloud routines and preferences, invalidates all active sessions, and wipes local data. Type DELETE below to confirm."
                    } else {
                        "This permanently deletes $accountEmail, invalidates all active sessions, shreds your encrypted vault, and wipes all local routines and preferences. This cannot be undone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passwordConfirmation,
                    onValueChange = { passwordConfirmation = it },
                    label = {
                        Text(if (isGoogleAccount) "Type DELETE to Confirm" else "Enter Current Password to Confirm")
                    },
                    singleLine = true,
                    visualTransformation = if (isGoogleAccount) VisualTransformation.None else PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_password_input")
                )
                errorMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmDelete(passwordConfirmation) },
                enabled = !isWorking && canDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_account_button")
            ) {
                Text(if (isWorking) "Deleting..." else "Delete Permanently", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
