package com.example.ui.home

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.example.domain.model.FeaturedRoutineTemplate
import com.example.domain.model.RoutineVersionType
import com.example.domain.model.ThemeMode
import com.example.domain.usecase.PersonalizedRoutineRecommender
import com.example.notifications.RoutineTimerManager
import com.example.notifications.RoutineTimerState
import com.example.ui.auth.AdaptifyMarkIcon
import com.example.ui.auth.SmartAccountReminderBanner
import com.example.ui.components.ActivityTimelineCard
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.components.EnergySelectorRow
import com.example.ui.components.ProgressRing
import com.example.ui.components.ReferenceAiCoachCard
import com.example.ui.components.ReferenceMetricRing
import com.example.ui.components.SectionHeader
import com.example.ui.routine.drawableRes
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.ButtonSecondaryBg
import com.example.ui.theme.CompletedTileBlue
import com.example.ui.theme.LocalAdaptifyColors
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.viewmodel.HomeUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onAdjustMyDay: () -> Unit,
    onOpenPriorityRescue: () -> Unit,
    onOpenWhatToDo: () -> Unit,
    onOpenBreakWheel: () -> Unit,
    onOpenDiscoverDare: () -> Unit,
    onOpenMinimumMode: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenRoutinesTab: () -> Unit,
    onOpenBuilder: () -> Unit,
    onOpenRoutineDetail: (Long) -> Unit,
    onOpenFeaturedDetails: (String) -> Unit,
    onToggleComplete: (RoutineActivityEntity) -> Unit,
    onSkipActivity: (RoutineActivityEntity) -> Unit,
    onStartGuidedRoutine: () -> Unit,
    onToggleGuidedTimerPause: () -> Unit,
    onCompleteGuidedStep: (RoutineActivityEntity) -> Unit,
    onCheckTimerExpired: () -> Unit,
    onChangeEnergy: (EnergyLevel) -> Unit,
    onChangeAvailableMinutes: (Int) -> Unit,
    onSwitchVersion: (RoutineVersionType) -> Unit,
    onResetToday: () -> Unit,
    onSaveRealityCheck: (String, String, String) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onSelectReminderTime: (String) -> Unit,
    onToggleActivityReminders: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onCreateAccountClick: () -> Unit = {},
    onDismissAccountReminder: () -> Unit = {}
) {
    var showTimeDialog by remember { mutableStateOf(false) }
    var showGuidedSession by remember { mutableStateOf(false) }
    var showRealityCheckSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val semantic = LocalAdaptifyColors.current
    val context = LocalContext.current
    val timerNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    val refreshClock: () -> Unit = remember {
        {
            val cal = Calendar.getInstance()
            currentHour = cal.get(Calendar.HOUR_OF_DAY)
            currentDate = LocalDate.of(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }

    DisposableEffect(context, lifecycleOwner) {
        refreshClock()
        val timeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshClock()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            timeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            runCatching { context.unregisterReceiver(timeReceiver) }
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            refreshClock()
            delay(30_000L)
        }
    }

    val greeting = resolveGreetingTitle(currentHour)
    val todayLabel = remember(currentDate) {
        currentDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))
    }
    val fallbackName = if (uiState.isGuest) "Guest" else "Friend"
    val userName = uiState.profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
    val activeRoutine = uiState.activeRoutine
    val currentVersion = activeRoutine?.routine?.activeVersionType
        ?.let { RoutineVersionType.fromString(it) }
        ?: RoutineVersionType.NORMAL

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar: Profile Icon (left) + Theme Toggle, Notifications, AI Coach (right)
            item {
                val hasActiveAlerts = uiState.remainingCount > 0 || !uiState.realityCheckedToday
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Functional Profile Avatar Button (48dp touch target)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Open profile",
                                    onClick = onOpenProfile
                                )
                                .testTag("home_top_profile_button"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (isLight) OceanBluePrimary else Color(0xFF063B6A))
                                    .border(
                                        width = 1.dp,
                                        color = if (isLight) BorderChipBlue else Color(0x55B5CDDA),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdaptifyMarkIcon(modifier = Modifier.size(32.dp))
                            Text(
                                text = "Adaptify",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLight) NavyHeadingText else Color.White
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Light & Dark Mode Toggle Button (right beside Notification icon)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = if (isLight) "Switch to dark mode" else "Switch to light mode",
                                    onClick = {
                                        onSelectTheme(if (isLight) ThemeMode.DARK else ThemeMode.LIGHT)
                                    }
                                )
                                .testTag("home_theme_toggle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (isLight) PillSurfaceLight else Color(0xFF063B6A))
                                    .border(1.dp, if (isLight) BorderChipBlue else Color(0x336495AE), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isLight) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                    contentDescription = if (isLight) "Switch to dark mode" else "Switch to light mode",
                                    tint = if (isLight) NavyHeadingText else Color(0xFFFDE68A),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Functional Notifications Center Circle Button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Open notifications and reminders",
                                    onClick = { showNotificationsSheet = true }
                                )
                                .testTag("home_notifications_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (isLight) PillSurfaceLight else Color(0xFF063B6A))
                                    .border(1.dp, if (isLight) BorderChipBlue else Color(0x336495AE), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications and reminders",
                                    tint = if (isLight) NavyHeadingText else Color(0xFFB5CDDA),
                                    modifier = Modifier.size(20.dp)
                                )
                                if (hasActiveAlerts) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 8.dp, end = 9.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(OceanBluePrimary)
                                    )
                                }
                            }
                        }

                        // Solid Ocean Blue AI Sparkle Button (Daily Reality Check)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = "Open daily reality check",
                                    onClick = { showRealityCheckSheet = true }
                                )
                                .testTag("home_ai_sparkle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (isLight) OceanBluePrimary else Color(0xFF1E1438))
                                    .then(
                                        if (!isLight) Modifier.border(2.dp, Color(0xFF8B5CF6), CircleShape) else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Daily Reality Check",
                                    tint = if (isLight) Color.White else Color(0xFFC4B5FD),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Date & Time-of-Day Greeting Header + Analytics Link
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                        .testTag("home_greeting_header"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { showTimeDialog = true }
                                .testTag("home_date_label")
                        )
                        Text(
                            text = "$greeting, $userName",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isLight) NavyHeadingText else Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_greeting_text")
                        )
                    }

                    TextButton(
                        onClick = onOpenProgress,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Routine Analytics >",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }

            // 4 Routine Analytics Circular Progress Rings in a Row
            item {
                val analytics = uiState.routineAnalytics
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Open routine analytics",
                            onClick = onOpenProgress
                        )
                        .padding(vertical = 6.dp)
                        .testTag("home_routine_analytics_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReferenceMetricRing(
                        percentage = analytics.todayCompletionPct,
                        label = "Today",
                        ringColor = OceanBluePrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("analytics_ring_today")
                    )
                    ReferenceMetricRing(
                        percentage = analytics.weeklyConsistencyPct,
                        label = "Weekly",
                        ringColor = CompletedTileBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("analytics_ring_weekly")
                    )
                    ReferenceMetricRing(
                        percentage = analytics.timeFitPct,
                        label = "Time Fit",
                        ringColor = Color(0xFF0E88D3),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("analytics_ring_time_fit")
                    )
                    ReferenceMetricRing(
                        percentage = analytics.energyReadinessPct,
                        label = "Energy",
                        ringColor = Color(0xFF2B6CB0),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("analytics_ring_energy")
                    )
                }
            }

            // AI Coach Card
            item {
                val analytics = uiState.routineAnalytics
                val coachMsg = if (uiState.priorityRescue != null && uiState.priorityRescue.selectedActivities.isNotEmpty()) {
                    uiState.priorityRescue.rescueMessage
                } else if (uiState.currentSpark != null) {
                    "Today's routine is ${analytics.todayCompletionPct}% complete (${analytics.timeFitPct}% time fit). Spark: ${uiState.currentSpark.title} — ${uiState.currentSpark.description}"
                } else {
                    "Your routine is ${analytics.todayCompletionPct}% complete with ${analytics.timeFitPct}% schedule fit. Adjust anytime to keep steady momentum."
                }

                ReferenceAiCoachCard(
                    coachName = "Adaptify Coach",
                    message = coachMsg,
                    onClick = onAdjustMyDay
                )
            }

            // Today's Routine Hero & Progress Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isLight) SoftCardBg else Color(0xFF063B6A),
                    border = BorderStroke(1.dp, if (isLight) BorderIceBlue else Color(0x336495AE)),
                    shadowElevation = if (isLight) 1.dp else 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeRoutine?.routine?.name ?: "Personal Routine",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLight) NavyHeadingText else Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${uiState.completedCount} of ${uiState.todayActivities.size} completed • ${uiState.remainingCount} left",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isLight) SlateMutedText else Color(0xFFB5CDDA)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (uiState.remainingMinutesNeeded > 0) {
                                        "Est. ${uiState.remainingMinutesNeeded} min remaining"
                                    } else if (uiState.todayActivities.isNotEmpty()) {
                                        "All planned activities wrapped for today!"
                                    } else {
                                        "Build or select a routine to begin"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isLight) OceanBluePrimary else Color(0xFF6495AE)
                                )
                            }

                            ProgressRing(
                                fraction = uiState.completionFraction,
                                size = 76.dp,
                                progressColor = OceanBluePrimary,
                                trackColor = if (isLight) BorderIceBlue else Color(0x336495AE)
                            )
                        }

                        // Primary Action: Adjust My Day
                        Button(
                            onClick = onAdjustMyDay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("adjust_my_day_button"),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = AdaptifyButtonContentPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBluePrimary,
                                contentColor = Color.White
                            )
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Adjust My Day",
                                icon = Icons.Filled.AutoAwesome,
                                iconSize = 20.dp,
                                iconSpacing = 8.dp,
                                textStyle = MaterialTheme.typography.titleMedium.copy(lineHeight = 20.sp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Priority Rescue Banner (When time is tight)
            item {
                val rescue = uiState.priorityRescue
                if (rescue != null && rescue.selectedActivities.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        ),
                        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = rescue.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text(
                                text = rescue.rescueMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Spark Ideas (When user has no idea what to do)
            item {
                val spark = uiState.currentSpark
                if (spark != null) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = OceanBluePrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Spark Idea: ${spark.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = OceanBluePrimary
                                ) {
                                    Text(
                                        text = "${spark.durationMinutes}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = spark.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Daily Reality Check Banner (If not checked today)
            item {
                if (!uiState.realityCheckedToday) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRealityCheckSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = OceanBluePrimary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Daily Reality Check",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "How did your day actually go? Tap to reflect calmly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Available Time & Energy Cards with consistent crisp borders
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showTimeDialog = true }
                            .testTag("available_time_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = "Available time",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Available Time",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${uiState.preferences.defaultAvailableMinutes} min",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap to adjust",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.BatteryChargingFull,
                                    contentDescription = "Current energy level",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Energy Level",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.preferences.currentEnergyLevel.label,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = uiState.preferences.currentEnergyLevel.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Quick Energy Switcher
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "How is your energy right now?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        EnergySelectorRow(
                            selected = uiState.preferences.currentEnergyLevel,
                            onSelect = onChangeEnergy
                        )
                    }
                }
            }

            // Quick Actions Row
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                timerNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onStartGuidedRoutine()
                            showGuidedSession = true
                        },
                        enabled = uiState.todayActivities.any { !CompletionStatus.fromString(it.status).isDone },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = AdaptifyButtonContentPadding,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OceanBluePrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("start_routine_button")
                    ) {
                        AdaptifyActionButtonContent(
                            text = "Start Routine",
                            icon = Icons.Filled.PlayArrow,
                            iconSize = 18.dp
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenMinimumMode,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = AdaptifyButtonContentPadding,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("minimum_effort_quick_button")
                    ) {
                        AdaptifyActionButtonContent(
                            text = "Minimum Effort Mode",
                            icon = Icons.Filled.Spa,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconSize = 18.dp
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenProgress,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = AdaptifyButtonContentPadding,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("view_progress_quick_button")
                    ) {
                        AdaptifyActionButtonContent(
                            text = "View Progress",
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconSize = 18.dp
                        )
                    }
                }
            }

            // Upcoming routines Section (Visual Image Cards synced to scheduled Room routines)
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(animationSpec = tween(250))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Upcoming routines",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onOpenRoutinesTab,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("View more >", color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        val routinesToDisplay = uiState.allRoutines
                        if (routinesToDisplay.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                modifier = Modifier.testTag("home_upcoming_routines_row")
                            ) {
                                items(routinesToDisplay, key = { it.routine.id }) { routineDetail ->
                                    UpcomingRoutineCard(
                                        routineWithDetails = routineDetail,
                                        isSessionStarted = uiState.activeTimerState?.let {
                                            it.routineId == routineDetail.routine.id && !it.isCompleted
                                        } == true,
                                        onClick = { onOpenRoutineDetail(routineDetail.routine.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Routines for you Section (Dynamic Personalized Suggestions)
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(animationSpec = tween(300))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val forYouFontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val sideBySide = (maxWidth / forYouFontScale) >= 310.dp
                            val createBtn: @Composable (Modifier) -> Unit = { btnMod ->
                                OutlinedButton(
                                    onClick = onOpenBuilder,
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = btnMod
                                        .heightIn(min = 48.dp)
                                        .testTag("create_ai_routine_button")
                                ) {
                                    AdaptifyActionButtonContent(
                                        text = "Create AI Routine",
                                        icon = Icons.Filled.AutoAwesome,
                                        iconTint = MaterialTheme.colorScheme.primary,
                                        iconSize = 16.dp
                                    )
                                }
                            }
                            if (sideBySide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Routines for you",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = "Personalized for your schedule & energy",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    createBtn(Modifier)
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Routines for you",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Personalized for your schedule & energy",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    createBtn(Modifier.fillMaxWidth())
                                }
                            }
                        }

                        val recs = uiState.recommendedRoutines
                        if (recs.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                modifier = Modifier.testTag("home_routines_for_you_row")
                            ) {
                                items(recs, key = { it.id }) { recommendation ->
                                    val isAlreadyAdded =
                                        recommendation.title.trim().lowercase(Locale.ROOT) in uiState.existingRoutineTitlesLower
                                    RoutineForYouCard(
                                        template = recommendation,
                                        isAlreadyAdded = isAlreadyAdded,
                                        onOpenDetails = { onOpenFeaturedDetails(recommendation.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Adaptify – Your Day, Your Way (Adaptive Tools Section under Routines for you)
            item {
                AdaptiveToolsSection(
                    onAdjustMyDay = onAdjustMyDay,
                    onOpenPriorityRescue = onOpenPriorityRescue,
                    onOpenWhatToDo = onOpenWhatToDo,
                    onOpenBreakWheel = onOpenBreakWheel,
                    onOpenMinimumMode = onOpenMinimumMode,
                    onOpenDiscoverDare = onOpenDiscoverDare
                )
            }

            // Version Switcher + Timeline Header (matching screenshot segmented track + refresh circle)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Today's Timeline · ${activeRoutine?.routine?.name ?: "Flexible"}",
                        subtitle = "${currentVersion.label} version • Tap card to customize",
                        actionLabel = if (activeRoutine != null) "Manage" else "AI Build",
                        onActionClick = {
                            if (activeRoutine != null) onOpenRoutineDetail(activeRoutine.routine.id)
                            else onOpenBuilder()
                        }
                    )

                    if (activeRoutine != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    RoutineVersionType.entries.forEach { ver ->
                                        val isSelected = currentVersion == ver
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (isSelected) OceanBluePrimary else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable { onSwitchVersion(ver) }
                                                .testTag("home_version_${ver.name.lowercase()}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 4.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = ver.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) Color.White
                                                    else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onResetToday)
                                    .testTag("reset_today_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Reset today's routine",
                                        tint = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.todayActivities.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Ready to shape your day",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Create a custom flexible routine tailored to your goals, energy, and time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onOpenBuilder) {
                                Text("Build Routine with AI")
                            }
                        }
                    }
                }
            } else {
                items(uiState.todayActivities, key = { it.id }) { activity ->
                    ActivityTimelineCard(
                        activity = activity,
                        onToggleComplete = { onToggleComplete(activity) },
                        onSkip = { onSkipActivity(activity) },
                        onCardClick = {
                            activeRoutine?.routine?.id?.let(onOpenRoutineDetail)
                        }
                    )
                }
            }

            item {
                AnimatedVisibility(visible = uiState.shouldShowAccountReminder) {
                    SmartAccountReminderBanner(
                        onCreateAccount = onCreateAccountClick,
                        onMaybeLater = onDismissAccountReminder
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showTimeDialog) {
        var sliderMinutes by remember(uiState.preferences.defaultAvailableMinutes) {
            mutableIntStateOf(uiState.preferences.defaultAvailableMinutes)
        }
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            title = { Text("Update Available Time") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "$sliderMinutes minutes available today",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = sliderMinutes.toFloat(),
                        onValueChange = { sliderMinutes = it.toInt() },
                        valueRange = 15f..240f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60, 90, 120).forEach { preset ->
                            FilterChip(
                                selected = sliderMinutes == preset,
                                onClick = { sliderMinutes = preset },
                                label = { Text("${preset}m") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onChangeAvailableMinutes(sliderMinutes)
                    showTimeDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimeDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showGuidedSession) {
        GuidedRoutineSheet(
            activities = uiState.todayActivities,
            activeTimerState = uiState.activeTimerState,
            onStartStep = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    timerNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onStartGuidedRoutine()
            },
            onTogglePause = onToggleGuidedTimerPause,
            onCheckTimerExpired = onCheckTimerExpired,
            onMarkDone = onCompleteGuidedStep,
            onSkip = onSkipActivity,
            onNeedMinimum = {
                showGuidedSession = false
                onOpenMinimumMode()
            },
            onDismiss = { showGuidedSession = false }
        )
    }

    if (showRealityCheckSheet) {
        RealityCheckSheet(
            onSave = { mood, energy, text ->
                onSaveRealityCheck(mood, energy, text)
                showRealityCheckSheet = false
            },
            onDismiss = { showRealityCheckSheet = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            uiState = uiState,
            onToggleReminders = onToggleReminders,
            onSelectReminderTime = onSelectReminderTime,
            onToggleActivityReminders = onToggleActivityReminders,
            onSendTestNotification = onSendTestNotification,
            onStartGuidedSession = {
                showNotificationsSheet = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    timerNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onStartGuidedRoutine()
                showGuidedSession = true
            },
            onOpenRealityCheck = {
                showNotificationsSheet = false
                showRealityCheckSheet = true
            },
            onOpenMinimumMode = {
                showNotificationsSheet = false
                onOpenMinimumMode()
            },
            onOpenRoutineDetails = {
                showNotificationsSheet = false
                activeRoutine?.routine?.id?.let(onOpenRoutineDetail)
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NotificationsSheet(
    uiState: HomeUiState,
    onToggleReminders: (Boolean) -> Unit,
    onSelectReminderTime: (String) -> Unit,
    onToggleActivityReminders: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onStartGuidedSession: () -> Unit,
    onOpenRealityCheck: () -> Unit,
    onOpenMinimumMode: () -> Unit,
    onOpenRoutineDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    var permissionDenied by remember { mutableStateOf(false) }
    var testSentBanner by remember { mutableStateOf(false) }

    val nextPending = remember(uiState.todayActivities) {
        uiState.todayActivities.firstOrNull {
            CompletionStatus.fromString(it.status) == CompletionStatus.PENDING
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            onToggleReminders(true)
        } else {
            permissionDenied = true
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
                permissionDenied = false
                onToggleReminders(true)
            } else {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onToggleReminders(true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("notifications_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = OceanBluePrimary
                    )
                    Text(
                        text = "Notifications & Reminders",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", fontWeight = FontWeight.SemiBold)
                }
            }

            // Live Routine Alerts Section
            if (nextPending != null) {
                NotificationFeedCard(
                    title = "Up Next: ${nextPending.title}",
                    subtitle = "${nextPending.startTime} – ${nextPending.endTime} • ${nextPending.durationMinutes} min",
                    actionLabel = "Focus",
                    onAction = onStartGuidedSession,
                    isLight = isLight
                )
            } else if (uiState.activeRoutine != null) {
                NotificationFeedCard(
                    title = "Today's Routine Complete",
                    subtitle = "All scheduled blocks in ${uiState.activeRoutine.routine.name} are done.",
                    actionLabel = "View",
                    onAction = onOpenRoutineDetails,
                    isLight = isLight
                )
            }

            if (!uiState.realityCheckedToday) {
                NotificationFeedCard(
                    title = "Daily Reality Check Waiting",
                    subtitle = "Take 30 seconds to log your energy and how today went.",
                    actionLabel = "Check In",
                    onAction = onOpenRealityCheck,
                    isLight = isLight
                )
            }

            if (uiState.preferences.currentEnergyLevel in setOf(EnergyLevel.VERY_LOW, EnergyLevel.LOW)) {
                NotificationFeedCard(
                    title = "Low Energy Support Ready",
                    subtitle = "Switch smoothly to Minimum Effort Mode to protect momentum.",
                    actionLabel = "Minimum",
                    onAction = onOpenMinimumMode,
                    isLight = isLight
                )
            }

            // Interactive Reminder Controls
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant
                ),
                border = BorderStroke(
                    1.dp,
                    if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Routine Reminder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.preferences.remindersEnabled) {
                                    "Scheduled at ${uiState.preferences.routineReminderTime}"
                                } else {
                                    "Turn on for gentle daily routine nudges"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.preferences.remindersEnabled,
                            onCheckedChange = handleReminderToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = OceanBluePrimary
                            ),
                            modifier = Modifier.testTag("sheet_reminders_toggle")
                        )
                    }

                    if (permissionDenied) {
                        Text(
                            text = "Notification permission was denied. Enable notifications in system settings to receive alerts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("07:30", "08:30", "12:30", "18:00", "20:00").forEach { time ->
                            val selected = uiState.preferences.routineReminderTime == time
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectReminderTime(time) },
                                label = { Text(time, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OceanBluePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Activity transition nudges",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = uiState.preferences.activityRemindersEnabled,
                            onCheckedChange = onToggleActivityReminders,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = OceanBluePrimary
                            )
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                                testSentBanner = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_send_test_notification")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = OceanBluePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (testSentBanner) "Test Notification Sent!" else "Send Test Reminder",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun NotificationFeedCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    isLight: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isLight) Color.White else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onAction) {
                Text(actionLabel, color = OceanBluePrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RealityCheckSheet(
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMood by remember { mutableStateOf("Balanced & Steady") }
    var selectedEnergy by remember { mutableStateOf("Moderate") }
    var reflection by remember { mutableStateOf("") }

    val moods = listOf("Energized", "Balanced & Steady", "Tired", "Overwhelmed", "Accomplished")
    val energies = listOf("Low", "Moderate", "High")

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Daily Reality Check",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Instead of judging your day, let's capture how it actually went.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("How did you feel today?", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                moods.forEach { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { selectedMood = mood },
                        label = { Text(mood) }
                    )
                }
            }

            Text("Energy experienced", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                energies.forEach { en ->
                    FilterChip(
                        selected = selectedEnergy == en,
                        onClick = { selectedEnergy = en },
                        label = { Text(en) }
                    )
                }
            }

            OutlinedTextField(
                value = reflection,
                onValueChange = { reflection = it },
                label = { Text("Brief reflection (optional)") },
                placeholder = { Text("e.g., Arrived home late, but 15m review kept momentum.") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(selectedMood, selectedEnergy, reflection) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_reality_check_button")
            ) {
                Text("Complete Daily Reflection")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GuidedRoutineSheet(
    activities: List<RoutineActivityEntity>,
    activeTimerState: RoutineTimerState?,
    onStartStep: () -> Unit,
    onTogglePause: () -> Unit,
    onCheckTimerExpired: () -> Unit,
    onMarkDone: (RoutineActivityEntity) -> Unit,
    onSkip: (RoutineActivityEntity) -> Unit,
    onNeedMinimum: () -> Unit,
    onDismiss: () -> Unit
) {
    val nextPending = activities.firstOrNull { !CompletionStatus.fromString(it.status).isDone }
    val matchingTimer = activeTimerState?.takeIf {
        nextPending != null && it.activityId == nextPending.id && it.routineId == nextPending.routineId
    }

    var displayedRemainingSeconds by remember(
        matchingTimer?.timerKey,
        matchingTimer?.pausedRemainingSeconds,
        matchingTimer?.endEpochMillis,
        matchingTimer?.isRunning,
        matchingTimer?.isCompleted,
        nextPending?.id
    ) {
        mutableIntStateOf(
            when {
                matchingTimer != null -> matchingTimer.computeRemainingSeconds()
                nextPending != null -> nextPending.durationMinutes * 60
                else -> 0
            }
        )
    }

    LaunchedEffect(
        matchingTimer?.timerKey,
        matchingTimer?.isRunning,
        matchingTimer?.endEpochMillis,
        matchingTimer?.isCompleted
    ) {
        val timer = matchingTimer
        if (timer != null && timer.isRunning && !timer.isCompleted) {
            while (isActive) {
                val nowMs = System.currentTimeMillis()
                displayedRemainingSeconds = timer.computeRemainingSeconds(nowMs)
                if (timer.isExpiredNow(nowMs)) {
                    onCheckTimerExpired()
                    break
                }
                delay(250L)
            }
        } else if (timer != null) {
            displayedRemainingSeconds = timer.computeRemainingSeconds()
        }
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (nextPending == null) {
                Text(
                    text = "Routine Complete!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = LocalAdaptifyColors.current.success
                )
                Text(
                    text = "You showed up for your routine today. Every completed or adapted step moves you forward.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Back to Dashboard") }
            } else {
                Text(
                    text = "Now Focusing",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = nextPending.title,
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = nextPending.instructions.ifBlank { nextPending.description },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (matchingTimer == null) {
                            Text(
                                text = "Not Started",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Planned duration: ${RoutineTimerManager.formatTimer(nextPending.durationMinutes * 60)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            Text(
                                text = RoutineTimerManager.formatTimer(displayedRemainingSeconds),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = when {
                                    matchingTimer.isCompleted -> "Time's up! Tap Complete Step below"
                                    matchingTimer.isRunning -> "Timer running in background"
                                    else -> "Timer paused"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                if (matchingTimer == null) {
                    Button(
                        onClick = onStartStep,
                        contentPadding = AdaptifyButtonContentPadding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        AdaptifyActionButtonContent(text = "Start Routine")
                    }
                } else {
                    if (!matchingTimer.isCompleted) {
                        AdaptifyResponsiveButtonRow(
                            sideBySideMinWidth = 250.dp,
                            horizontalSpacing = 8.dp,
                            firstWeight = 0.78f,
                            secondWeight = 1.22f,
                            firstButton = { btnModifier ->
                                OutlinedButton(
                                    onClick = onTogglePause,
                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                    modifier = btnModifier
                                ) {
                                    AdaptifyActionButtonContent(
                                        text = if (matchingTimer.isRunning) "Pause" else "Resume"
                                    )
                                }
                            },
                            secondButton = { btnModifier ->
                                Button(
                                    onClick = { onMarkDone(nextPending) },
                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                    modifier = btnModifier
                                ) {
                                    AdaptifyActionButtonContent(text = "Complete Step")
                                }
                            }
                        )
                    } else {
                        Button(
                            onClick = { onMarkDone(nextPending) },
                            contentPadding = AdaptifyButtonContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                        ) {
                            AdaptifyActionButtonContent(text = "Complete Step")
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = { onSkip(nextPending) },
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Skip this block",
                            textAlign = TextAlign.Center
                        )
                    }
                    TextButton(
                        onClick = onNeedMinimum,
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Too tired? Switch to Minimum",
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun UpcomingRoutineCard(
    routineWithDetails: com.example.data.local.dao.RoutineWithDetails,
    isSessionStarted: Boolean,
    onClick: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val meta = remember(routineWithDetails, isSessionStarted) {
        PersonalizedRoutineRecommender.resolveUpcomingDisplayMeta(
            details = routineWithDetails,
            isSessionStarted = isSessionStarted
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, if (isLight) BorderChipBlue else Color(0x446495AE)),
        shadowElevation = if (isLight) 3.dp else 5.dp,
        modifier = Modifier
            .width(300.dp)
            .height(206.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("upcoming_routine_card_${routineWithDetails.routine.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0A3260), Color(0xFF041731))
                    )
                )
        ) {
            Image(
                painter = painterResource(id = meta.themeVisual.drawableRes()),
                contentDescription = "${routineWithDetails.routine.name} routine backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Multi-stop dark translucent gradient overlay for guaranteed readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x55041226),
                                Color(0x88041328),
                                Color(0xEC030F21)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Upper row: status badge + duration badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusHighlight = meta.statusLabel == "In Progress" || meta.statusLabel == "Completed"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (statusHighlight) OceanBluePrimary else Color(0xAA08203E),
                        border = BorderStroke(1.dp, Color(0x66B5CDDA))
                    ) {
                        Text(
                            text = meta.statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x99071C36),
                        border = BorderStroke(1.dp, Color(0x55B5CDDA))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFC8E2FA),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = meta.durationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Bottom content: category, title, scheduled date/time, Details CTA
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x4DFFFFFF),
                            border = BorderStroke(1.dp, Color(0x44FFFFFF))
                        ) {
                            Text(
                                text = meta.categoryLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "${meta.stepCount} activities",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD0E3F5)
                        )
                    }

                    Text(
                        text = routineWithDetails.routine.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = meta.scheduledDateTimeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE3EFFA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC1976B8),
                            border = BorderStroke(1.dp, Color(0x88D0E6F7)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onClick)
                                .testTag("upcoming_routine_details_${routineWithDetails.routine.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "View routine details",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Details",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineForYouCard(
    template: FeaturedRoutineTemplate,
    isAlreadyAdded: Boolean,
    onOpenDetails: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        modifier = Modifier
            .width(264.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenDetails)
            .testTag("for_you_card_${template.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else Color(0xFF063B6A)),
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else Color(0x446495AE)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 4.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0D457C), Color(0xFF041D3D))
                        )
                    )
            ) {
                Image(
                    painter = painterResource(id = template.themeVisual.drawableRes()),
                    contentDescription = "${template.title} cover image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x40041225),
                                    Color(0xBB041225)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xAA08203E),
                        border = BorderStroke(1.dp, Color(0x55B5CDDA))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFCDE2F6),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = template.durationBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAlreadyAdded) Color(0xCC10B981) else Color(0xBB1976B8),
                        border = BorderStroke(1.dp, Color(0x66D0E6F7))
                    ) {
                        Text(
                            text = if (isAlreadyAdded) "Added" else template.categoryMode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = template.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isLight) NavyHeadingText else Color.White
                )

                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else Color(0xFFB5CDDA),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(36.dp)
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isLight) PillSurfaceLight else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isLight) BorderChipBlue else Color(0x44B5CDDA)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenDetails)
                        .testTag("for_you_view_details_${template.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View Details",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLight) OceanBluePrimary else Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = if (isLight) OceanBluePrimary else Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdaptiveToolsSection(
    onAdjustMyDay: () -> Unit,
    onOpenPriorityRescue: () -> Unit,
    onOpenWhatToDo: () -> Unit,
    onOpenBreakWheel: () -> Unit,
    onOpenMinimumMode: () -> Unit,
    onOpenDiscoverDare: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adaptify_tools_section")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Adaptive Tools",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Adaptify – Your Day, Your Way",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Plans change, priorities shift, and sometimes you just need a little direction. Let Adaptify help you make the most of your time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 4 Main Feature Cards (2x2 Grid on Compact screens)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdaptiveFeatureCard(
                    title = "Adjust My Day",
                    description = "Reshape remaining hours around unexpected changes.",
                    actionLabel = "Adjust",
                    icon = Icons.Filled.Schedule,
                    onClick = onAdjustMyDay,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("tool_card_adjust_day")
                )
                AdaptiveFeatureCard(
                    title = "Priority Rescue",
                    description = "Pick the 1–2 highest-impact tasks for your minutes.",
                    actionLabel = "Prioritize",
                    icon = Icons.Filled.Shield,
                    onClick = onOpenPriorityRescue,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("tool_card_priority_rescue")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdaptiveFeatureCard(
                    title = "What To Do?",
                    description = "Match your free time with personalized ideas.",
                    actionLabel = "Suggest",
                    icon = Icons.Filled.Lightbulb,
                    onClick = onOpenWhatToDo,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("tool_card_what_to_do")
                )
                AdaptiveFeatureCard(
                    title = "I'm Bored!",
                    description = "Spin the wheel for fun, games, sketch & breaks.",
                    actionLabel = "Refresh",
                    icon = Icons.Filled.AutoAwesome,
                    onClick = onOpenBreakWheel,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("tool_card_im_bored")
                )
            }

            // Compact Pill Row matching screenshot style for Discover & Dare + Minimum Mode
            val pillFontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySidePills = (maxWidth / pillFontScale) >= 295.dp
                if (sideBySidePills) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdaptivePillLink(
                            label = "Minimum Mode",
                            icon = Icons.Filled.Spa,
                            onClick = onOpenMinimumMode,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("tool_pill_minimum_mode")
                        )
                        AdaptivePillLink(
                            label = "Discover & Dare",
                            icon = Icons.Filled.PlayArrow,
                            onClick = onOpenDiscoverDare,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("tool_pill_discover_dare")
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdaptivePillLink(
                            label = "Minimum Mode",
                            icon = Icons.Filled.Spa,
                            onClick = onOpenMinimumMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tool_pill_minimum_mode")
                        )
                        AdaptivePillLink(
                            label = "Discover & Dare",
                            icon = Icons.Filled.PlayArrow,
                            onClick = onOpenDiscoverDare,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tool_pill_discover_dare")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdaptiveFeatureCard(
    title: String,
    description: String,
    actionLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isLight) com.example.ui.theme.CardSurfaceLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer)
                        .border(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OceanBluePrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AdaptivePillLink(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(lineHeight = 17.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

enum class TimeOfDayPeriod {
    MORNING,
    AFTERNOON,
    EVENING
}

fun resolveTimeOfDayPeriod(hour: Int): TimeOfDayPeriod = when (hour) {
    in 0..11 -> TimeOfDayPeriod.MORNING
    in 12..16 -> TimeOfDayPeriod.AFTERNOON
    else -> TimeOfDayPeriod.EVENING
}

fun resolveGreetingTitle(hour: Int): String = when (resolveTimeOfDayPeriod(hour)) {
    TimeOfDayPeriod.MORNING -> "Good morning"
    TimeOfDayPeriod.AFTERNOON -> "Good afternoon"
    TimeOfDayPeriod.EVENING -> "Good evening"
}

fun resolveGreetingSubtitle(hour: Int): String = when (resolveTimeOfDayPeriod(hour)) {
    TimeOfDayPeriod.MORNING -> "Ease into your day with a calm, adaptable plan."
    TimeOfDayPeriod.AFTERNOON -> "Keep your momentum steady through the afternoon."
    TimeOfDayPeriod.EVENING -> "Wrap up priorities gently and recharge tonight."
}
