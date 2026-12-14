package com.example.ui.minimum

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.CompletionStatus
import com.example.domain.model.RoutineVersionType
import com.example.notifications.RoutineTimerManager
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.components.DemoModeNoticeBanner
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.LocalAdaptifyColors
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SurfaceFrostedWhite
import com.example.viewmodel.AdjustmentUiState
import com.example.viewmodel.MinimumModeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinimumEffortScreen(
    uiState: AdjustmentUiState,
    onBack: () -> Unit,
    onPrepareMinimumPlan: (forceRefresh: Boolean) -> Unit,
    onStartMinimumRoutine: () -> Unit,
    onStartOrResumeStep: () -> Unit,
    onToggleTimerPause: () -> Unit,
    onCompleteStep: (RoutineActivityEntity) -> Unit,
    onCheckTimerExpired: () -> Unit,
    onToggleMinimumComplete: (RoutineActivityEntity) -> Unit,
    onOpenRoutineDetails: (Long) -> Unit,
    onGoHome: () -> Unit
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val routineId = uiState.activeRoutine?.routine?.id
    val isMinimumVersionSelected = uiState.activeRoutine?.routine?.activeVersionType == RoutineVersionType.MINIMUM.name
    val nextPendingMin = remember(uiState.minimumActiveActivities) {
        uiState.minimumActiveActivities.firstOrNull { !CompletionStatus.fromString(it.status).isDone }
    }
    val allMinDone = uiState.minimumActiveActivities.isNotEmpty() && nextPendingMin == null
    val activeMinTimer = remember(uiState.activeTimerState, routineId, uiState.minimumActiveActivities) {
        uiState.activeTimerState?.takeIf { timer ->
            routineId != null &&
                timer.routineId == routineId &&
                uiState.minimumActiveActivities.any { it.id == timer.activityId }
        }
    }
    val isStepTimerActive = activeMinTimer != null &&
        nextPendingMin != null &&
        activeMinTimer.activityId == nextPendingMin.id
    val isSessionActive = isMinimumVersionSelected && (
        uiState.minimumStarted ||
            activeMinTimer != null
        )

    var displayedRemainingSeconds by remember(
        activeMinTimer?.timerKey,
        activeMinTimer?.pausedRemainingSeconds,
        activeMinTimer?.endEpochMillis,
        activeMinTimer?.isRunning,
        activeMinTimer?.isCompleted,
        nextPendingMin?.id
    ) {
        mutableIntStateOf(
            when {
                isStepTimerActive -> activeMinTimer.computeRemainingSeconds()
                nextPendingMin != null -> nextPendingMin.durationMinutes * 60
                else -> 0
            }
        )
    }

    LaunchedEffect(
        activeMinTimer?.timerKey,
        activeMinTimer?.isRunning,
        activeMinTimer?.endEpochMillis,
        activeMinTimer?.isCompleted,
        isStepTimerActive
    ) {
        val timer = activeMinTimer
        if (timer != null && isStepTimerActive && timer.isRunning && !timer.isCompleted) {
            while (isActive) {
                val nowMs = System.currentTimeMillis()
                displayedRemainingSeconds = timer.computeRemainingSeconds(nowMs)
                if (timer.isExpiredNow(nowMs)) {
                    onCheckTimerExpired()
                    break
                }
                delay(250L)
            }
        } else if (timer != null && isStepTimerActive) {
            displayedRemainingSeconds = timer.computeRemainingSeconds()
        }
    }

    LaunchedEffect(routineId, isSessionActive) {
        if (!isSessionActive && uiState.minimumModeState is MinimumModeState.Idle && routineId != null) {
            onPrepareMinimumPlan(false)
        }
    }

    val semantic = LocalAdaptifyColors.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Minimum Effort Mode", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isLight) SurfaceFrostedWhite else MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_minimum_calm_1796223589642),
                        contentDescription = "Calm botanical illustration representing gentle daily progress",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp)
                            .clip(MaterialTheme.shapes.large)
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Spa,
                                    contentDescription = null,
                                    tint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Minimum effort still counts as progress.",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = "On tired, busy, or overwhelming days, shrinking a 60-minute block to 10–15 minutes keeps your rhythm intact with zero guilt.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (routineId == null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No active routine selected yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Pick or create a routine on Home first, then open Minimum Effort Mode to shrink it for low-energy days.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onGoHome,
                                    contentPadding = AdaptifyButtonContentPadding,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    AdaptifyActionButtonContent(
                                        text = "Go to Home",
                                        icon = Icons.Filled.Home
                                    )
                                }
                            }
                        }
                    }
                } else if (isSessionActive) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (allMinDone) {
                                    semantic.successContainer.copy(alpha = 0.65f)
                                } else if (isLight) {
                                    PillSurfaceLight
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (allMinDone) semantic.success.copy(alpha = 0.5f) else OceanBluePrimary.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("minimum_active_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (allMinDone) Icons.Filled.CheckCircle else Icons.Filled.Spa,
                                        contentDescription = null,
                                        tint = if (allMinDone) semantic.success else OceanBluePrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (allMinDone) {
                                            "Minimum Effort Complete!"
                                        } else {
                                            "Minimum Effort Active Now"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (allMinDone) semantic.success else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = if (allMinDone) {
                                        "Every gentle step is checked off! You kept your momentum today. Open Routine Details or return to Home to review your progress."
                                    } else {
                                        "Your Minimum Effort session is live. Follow the timer and check off wins right here, or visit Routine Details or Home anytime — your countdown stays synced."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AdaptifyResponsiveButtonRow(
                                    sideBySideMinWidth = 260.dp,
                                    firstButton = { btnModifier ->
                                        Button(
                                            onClick = { onOpenRoutineDetails(routineId) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = OceanBluePrimary,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = AdaptifyCompactButtonContentPadding,
                                            modifier = btnModifier.testTag("minimum_open_routine_details_button")
                                        ) {
                                            AdaptifyActionButtonContent(
                                                text = "Open Routine Details",
                                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                                iconSize = 16.dp,
                                                iconSpacing = 5.dp
                                            )
                                        }
                                    },
                                    secondButton = { btnModifier ->
                                        OutlinedButton(
                                            onClick = onGoHome,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                                            ),
                                            contentPadding = AdaptifyCompactButtonContentPadding,
                                            modifier = btnModifier.testTag("minimum_go_home_button")
                                        ) {
                                            AdaptifyActionButtonContent(
                                                text = "Go to Home",
                                                icon = Icons.Filled.Home,
                                                iconSize = 16.dp,
                                                iconSpacing = 5.dp
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (nextPendingMin != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, OceanBluePrimary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("minimum_now_focusing_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val focusLabel = when {
                                                !isStepTimerActive -> "Now Focusing • Ready"
                                                activeMinTimer.isCompleted -> "Now Focusing • Time's Up"
                                                activeMinTimer.isRunning -> "Now Focusing • In Progress"
                                                else -> "Now Focusing • Paused"
                                            }
                                            Text(
                                                text = focusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = OceanBluePrimary
                                            )
                                            Text(
                                                text = nextPendingMin.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = RoutineTimerManager.formatTimer(displayedRemainingSeconds),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = OceanBluePrimary,
                                            maxLines = 1,
                                            modifier = Modifier.testTag("minimum_now_focusing_countdown")
                                        )
                                    }

                                    if (nextPendingMin.instructions.isNotBlank()) {
                                        Text(
                                            text = nextPendingMin.instructions,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (!isStepTimerActive) {
                                        AdaptifyResponsiveButtonRow(
                                            sideBySideMinWidth = 250.dp,
                                            firstButton = { btnModifier ->
                                                Button(
                                                    onClick = onStartOrResumeStep,
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = OceanBluePrimary,
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                                    modifier = btnModifier.testTag("minimum_start_step_timer_button")
                                                ) {
                                                    AdaptifyActionButtonContent(
                                                        text = "Start Step Timer",
                                                        icon = Icons.Filled.PlayArrow,
                                                        iconSize = 16.dp,
                                                        iconSpacing = 5.dp
                                                    )
                                                }
                                            },
                                            secondButton = { btnModifier ->
                                                OutlinedButton(
                                                    onClick = { onCompleteStep(nextPendingMin) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                                    modifier = btnModifier.testTag("minimum_complete_step_button")
                                                ) {
                                                    AdaptifyActionButtonContent(
                                                        text = "Complete Step",
                                                        icon = Icons.Filled.CheckCircle,
                                                        iconSize = 16.dp,
                                                        iconSpacing = 5.dp
                                                    )
                                                }
                                            }
                                        )
                                    } else if (activeMinTimer.isCompleted) {
                                        Button(
                                            onClick = { onCompleteStep(nextPendingMin) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = OceanBluePrimary,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = AdaptifyButtonContentPadding,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("minimum_complete_step_button")
                                        ) {
                                            AdaptifyActionButtonContent(
                                                text = "Complete Step",
                                                icon = Icons.Filled.CheckCircle,
                                                iconSize = 18.dp,
                                                iconSpacing = 6.dp
                                            )
                                        }
                                    } else {
                                        val isRunningNow = activeMinTimer.isRunning
                                        AdaptifyResponsiveButtonRow(
                                            sideBySideMinWidth = 250.dp,
                                            horizontalSpacing = 8.dp,
                                            firstWeight = 0.78f,
                                            secondWeight = 1.22f,
                                            firstButton = { btnModifier ->
                                                OutlinedButton(
                                                    onClick = onToggleTimerPause,
                                                    shape = RoundedCornerShape(14.dp),
                                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                                    modifier = btnModifier.testTag("minimum_pause_resume_button")
                                                ) {
                                                    AdaptifyActionButtonContent(
                                                        text = if (isRunningNow) "Pause" else "Resume",
                                                        icon = if (isRunningNow) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                        iconSize = 16.dp,
                                                        iconSpacing = 5.dp
                                                    )
                                                }
                                            },
                                            secondButton = { btnModifier ->
                                                Button(
                                                    onClick = { onCompleteStep(nextPendingMin) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = OceanBluePrimary,
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                                    modifier = btnModifier.testTag("minimum_complete_step_button")
                                                ) {
                                                    AdaptifyActionButtonContent(
                                                        text = "Complete Step",
                                                        icon = Icons.Filled.CheckCircle,
                                                        iconSize = 16.dp,
                                                        iconSpacing = 5.dp
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.minimumActiveActivities.isNotEmpty()) {
                        item {
                            Text(
                                text = "Check Off Minimum Wins",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(uiState.minimumActiveActivities, key = { it.id }) { act ->
                            val isDone = CompletionStatus.fromString(act.status) == CompletionStatus.COMPLETED_MINIMUM
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDone) semantic.successContainer.copy(alpha = 0.55f)
                                    else if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDone) semantic.success.copy(alpha = 0.45f)
                                    else if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onToggleMinimumComplete(act) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = act.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (isDone) {
                                                "Recorded as Minimum Effort win"
                                            } else {
                                                "${act.durationMinutes}m gentle step • ${act.startTime}–${act.endTime}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDone) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleMinimumComplete(act) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("minimum_check_${act.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = if (isDone) "Mark minimum activity pending" else "Mark minimum activity complete",
                                            tint = if (isDone) semantic.success else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { onPrepareMinimumPlan(true) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = AdaptifyButtonContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("minimum_regenerate_plan_button")
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Build a Fresh Minimum Plan",
                                icon = Icons.Filled.Refresh,
                                iconSize = 18.dp,
                                iconSpacing = 6.dp
                            )
                        }
                    }
                } else {
                    when (val minState = uiState.minimumModeState) {
                        is MinimumModeState.Loading -> {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Preparing your gentle minimum version...")
                                }
                            }
                        }

                        is MinimumModeState.Error -> {
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(minState.message)
                                        OutlinedButton(
                                            onClick = { onPrepareMinimumPlan(false) },
                                            contentPadding = AdaptifyButtonContentPadding,
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            AdaptifyActionButtonContent(text = "Retry")
                                        }
                                    }
                                }
                            }
                        }

                        is MinimumModeState.Ready -> {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (minState.isDemoMode) {
                                        DemoModeNoticeBanner(notice = minState.notice)
                                    }
                                    Text(
                                        text = "Smallest Realistic Routine (${minState.response.totalDurationMinutes} min total)",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = minState.response.encouragement,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            items(minState.response.activities) { dto ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${dto.durationMinutes} min • ${dto.startTime}–${dto.endTime}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.secondary
                                        )
                                        Text(dto.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = dto.instructions,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                ) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            onStartMinimumRoutine()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                            contentColor = if (isLight) Color.White else MaterialTheme.colorScheme.onPrimary
                                        ),
                                        contentPadding = AdaptifyButtonContentPadding,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("start_minimum_routine_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        AdaptifyActionButtonContent(
                                            text = "Start Minimum Routine",
                                            icon = Icons.Filled.Spa,
                                            iconSize = 18.dp,
                                            iconSpacing = 8.dp
                                        )
                                    }
                                    Text(
                                        text = "Starts the first gentle step countdown right here and activates Minimum Effort on Home and Routine Details.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        MinimumModeState.Idle -> Unit
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
