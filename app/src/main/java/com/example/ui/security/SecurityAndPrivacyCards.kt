package com.example.ui.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.AuthSessionState
import com.example.data.preferences.UserPreferences
import com.example.security.LockTimeoutOption
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.ButtonSecondaryBg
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

@Composable
fun SecurityDashboardCard(
    authSession: AuthSessionState,
    preferences: UserPreferences,
    onOpenAppLock: () -> Unit,
    onOpenActiveSessions: () -> Unit,
    onOpenSecurityActivity: () -> Unit,
    onToggleSecurityAlerts: (Boolean) -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val user = authSession.currentUser
    val isAuthenticated = authSession.isAuthenticated && user != null
    val lockTimeoutLabel = LockTimeoutOption.fromSeconds(preferences.appLockTimeoutSeconds).label

    val lastLoginSummary = if (isAuthenticated && (user?.lastLoginAtMs ?: 0L) > 0L) {
        val ts = Instant.ofEpochMilli(user!!.lastLoginAtMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, hh:mm a", Locale.getDefault()))
        val device = user.lastLoginDeviceName.ifBlank { "This device" }
        "$ts • $device"
    } else if (authSession.isGuest) {
        "Guest Mode • Local private workspace"
    } else {
        "Current session active on this device"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("security_dashboard_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GppGood,
                        contentDescription = null,
                        tint = SuccessGreen
                    )
                    Text(
                        text = "Account & Device Security",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLight) NavyHeadingText else Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "AES-256 Keystore",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(
                    1.dp,
                    if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EnhancedEncryption,
                            contentDescription = null,
                            tint = OceanBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Encrypted Local Storage & TLS Enforced",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Last verified login: $lastLoginSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!authSession.backendStatus.isCloudAuthConfigured) {
                        Text(
                            text = "Cloud email alerts, Google Sign-In, and cross-device revocation require Firebase configuration.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            SecurityActionRow(
                icon = Icons.Filled.Fingerprint,
                title = "App Lock & Biometrics",
                subtitle = if (preferences.appLockEnabled) {
                    "Active • Auto-lock: $lockTimeoutLabel"
                } else {
                    "Protect Adaptify with Fingerprint, Face, or PIN"
                },
                statusChip = if (preferences.appLockEnabled) "Enabled" else "Off",
                statusPositive = preferences.appLockEnabled,
                onClick = onOpenAppLock,
                testTag = "security_row_app_lock"
            )

            HorizontalDivider(color = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)

            SecurityActionRow(
                icon = Icons.Filled.Devices,
                title = "Active Sessions & Devices",
                subtitle = if (isAuthenticated) {
                    "${authSession.activeSessions.size} active device session(s) with 30m idle timeout"
                } else {
                    "Guest session stays isolated on this device"
                },
                statusChip = if (isAuthenticated) "${authSession.activeSessions.size} Active" else "Local",
                statusPositive = isAuthenticated,
                onClick = onOpenActiveSessions,
                testTag = "security_row_sessions"
            )

            HorizontalDivider(color = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)

            SecurityActionRow(
                icon = Icons.Filled.History,
                title = "Security & Login Activity",
                subtitle = "Inspect sign-ins, lock changes, and exports",
                statusChip = "${authSession.recentSecurityEvents.size} Events",
                statusPositive = false,
                onClick = onOpenSecurityActivity,
                testTag = "security_row_activity"
            )

            HorizontalDivider(color = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Security Alert Notifications",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Privacy-masked alerts for new logins and password updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = preferences.securityAlertsEnabled,
                    onCheckedChange = onToggleSecurityAlerts,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = OceanBluePrimary
                    ),
                    modifier = Modifier.testTag("security_alerts_toggle")
                )
            }
        }
    }
}

@Composable
fun PrivacyAndPermissionsCard(
    authSession: AuthSessionState,
    preferences: UserPreferences,
    onOpenPrivacyDocs: () -> Unit,
    onOpenPermissions: () -> Unit,
    onToggleAnalyticsSharing: (Boolean) -> Unit,
    onExportPersonalData: () -> Unit,
    onOpenClearLocalData: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenDeleteAccount: () -> Unit,
    onOpenLogout: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val isAuthenticated = authSession.isAuthenticated && authSession.currentUser != null

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("privacy_permissions_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PrivacyTip,
                    contentDescription = null,
                    tint = OceanBluePrimary
                )
                Text(
                    text = "Privacy, Permissions & Account Control",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else Color.White
                )
            }

            SecurityActionRow(
                icon = Icons.Filled.Policy,
                title = "Privacy Policy, Terms & Data Info",
                subtitle = "Read how Adaptify collects, encrypts, and protects your data",
                statusChip = "View",
                statusPositive = false,
                onClick = onOpenPrivacyDocs,
                testTag = "privacy_row_policy_terms"
            )

            HorizontalDivider(color = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)

            SecurityActionRow(
                icon = Icons.Filled.AdminPanelSettings,
                title = "Permission Manager",
                subtitle = "Notifications, zero-permission Photo Picker & export access",
                statusChip = "Manage",
                statusPositive = false,
                onClick = onOpenPermissions,
                testTag = "privacy_row_permissions"
            )

            HorizontalDivider(color = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share Diagnostics & Usage Stats",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Off by default. Personal routine titles and notes are never shared.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = preferences.analyticsSharingEnabled,
                    onCheckedChange = onToggleAnalyticsSharing,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = OceanBluePrimary
                    ),
                    modifier = Modifier.testTag("privacy_analytics_toggle")
                )
            }

            HorizontalDivider(color = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Account & Data Management",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = OceanBluePrimary
            )

            OutlinedButton(
                onClick = onExportPersonalData,
                shape = RoundedCornerShape(14.dp),
                contentPadding = AdaptifyButtonContentPadding,
                border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isLight) ButtonSecondaryBg else Color.Transparent,
                    contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("download_my_data_button")
            ) {
                AdaptifyActionButtonContent(
                    text = "Download My Data (JSON)",
                    icon = Icons.Filled.Download,
                    iconSize = 18.dp,
                    iconSpacing = 8.dp
                )
            }

            OutlinedButton(
                onClick = onOpenClearLocalData,
                shape = RoundedCornerShape(14.dp),
                contentPadding = AdaptifyButtonContentPadding,
                border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isLight) ButtonSecondaryBg else Color.Transparent,
                    contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("clear_local_data_button")
            ) {
                AdaptifyActionButtonContent(
                    text = if (authSession.isGuest) "Clear Guest Data" else "Clear Local Workspace Cache",
                    icon = Icons.Outlined.CleaningServices,
                    iconSize = 18.dp,
                    iconSpacing = 8.dp
                )
            }

            if (isAuthenticated) {
                AdaptifyResponsiveButtonRow(
                    sideBySideMinWidth = 260.dp,
                    horizontalSpacing = 8.dp,
                    firstButton = { btnModifier ->
                        OutlinedButton(
                            onClick = onOpenChangePassword,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) ButtonSecondaryBg else Color.Transparent,
                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = btnModifier.testTag("privacy_change_password_button")
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Password",
                                icon = Icons.Filled.Password,
                                iconSize = 16.dp
                            )
                        }
                    },
                    secondButton = { btnModifier ->
                        OutlinedButton(
                            onClick = onOpenLogout,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) ButtonSecondaryBg else Color.Transparent,
                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = btnModifier.testTag("privacy_logout_button")
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Log Out",
                                icon = Icons.Filled.Logout,
                                iconSize = 16.dp
                            )
                        }
                    }
                )

                OutlinedButton(
                    onClick = onOpenDeleteAccount,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = AdaptifyButtonContentPadding,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("delete_account_button")
                ) {
                    AdaptifyActionButtonContent(
                        text = "Delete My Account Permanently",
                        icon = Icons.Filled.DeleteForever,
                        iconSize = 18.dp,
                        iconSpacing = 8.dp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    statusChip: String,
    statusPositive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .heightIn(min = 48.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OceanBluePrimary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (statusPositive) {
                SuccessGreen.copy(alpha = 0.14f)
            } else if (isLight) {
                PillSurfaceLight
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ) {
            Text(
                text = statusChip,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (statusPositive) SuccessGreen else if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
