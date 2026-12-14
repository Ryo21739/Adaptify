package com.example.ui.routine

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.SwapSuggestionDto
import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.example.domain.model.RoutineVersionType
import com.example.domain.usecase.BalanceIssueSeverity
import com.example.domain.usecase.PersonalizedRoutineRecommender
import com.example.notifications.RoutineTimerManager
import com.example.ui.components.ActivityTimelineCard
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.components.DemoModeNoticeBanner
import com.example.ui.components.ProgressRing
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.LocalAdaptifyColors
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SoftFieldBg
import com.example.ui.theme.SurfaceFrostedWhite
import com.example.viewmodel.RoutineDetailUiState
import com.example.viewmodel.SimulatorState
import com.example.viewmodel.SwapState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineDetailScreen(
    uiState: RoutineDetailUiState,
    onBack: () -> Unit,
    onStartRoutine: () -> Unit,
    onToggleTimerPause: () -> Unit,
    onCompleteStep: (RoutineActivityEntity, EnergyLevel) -> Unit,
    onCheckTimerExpired: () -> Unit,
    onEditRoutineMeta: (name: String, goal: String, startTime: String, endTime: String) -> Unit,
    onSelectVersion: (RoutineVersionType) -> Unit,
    onToggleComplete: (RoutineActivityEntity, EnergyLevel) -> Unit,
    onSkip: (RoutineActivityEntity, EnergyLevel) -> Unit,
    onMoveActivity: (Long, Boolean) -> Unit,
    onEditActivity: (RoutineActivityEntity, String, Int, ActivityPriority, ActivityCategory, String) -> Unit,
    onAddActivity: (String, ActivityCategory, ActivityPriority, Int, String) -> Unit,
    onDeleteActivity: (RoutineActivityEntity) -> Unit,
    onRequestSmartSwap: (RoutineActivityEntity) -> Unit,
    onApplySmartSwap: (RoutineActivityEntity, SwapSuggestionDto) -> Unit,
    onDismissSwap: () -> Unit,
    onRunWhatIf: (Int) -> Unit,
    onApplySimulation: () -> Unit,
    onDismissSimulation: () -> Unit
) {
    val details = uiState.routineDetails
    val context = LocalContext.current
    var editingActivity by remember { mutableStateOf<RoutineActivityEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditRoutineDialog by remember { mutableStateOf(false) }
    var showBalanceDetails by remember { mutableStateOf(false) }
    var showSimulatorSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = details?.routine?.name ?: "Routine Details",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isLight) SurfaceFrostedWhite else MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_activity_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add activity")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (details == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val nextPendingActivity = remember(uiState.activities) {
            uiState.activities.firstOrNull { !CompletionStatus.fromString(it.status).isDone }
        }
        val activeRoutineTimer = remember(uiState.timerState, details.routine.id) {
            uiState.timerState?.takeIf { it.routineId == details.routine.id }
        }
        val isStepTimerActive = activeRoutineTimer != null &&
            nextPendingActivity != null &&
            activeRoutineTimer.activityId == nextPendingActivity.id
        val isSessionStarted = activeRoutineTimer != null && !activeRoutineTimer.isCompleted

        var displayedRemainingSeconds by remember(
            activeRoutineTimer?.timerKey,
            activeRoutineTimer?.pausedRemainingSeconds,
            activeRoutineTimer?.endEpochMillis,
            activeRoutineTimer?.isRunning,
            activeRoutineTimer?.isCompleted,
            nextPendingActivity?.id
        ) {
            mutableIntStateOf(
                when {
                    isStepTimerActive -> activeRoutineTimer.computeRemainingSeconds()
                    nextPendingActivity != null -> nextPendingActivity.durationMinutes * 60
                    else -> 0
                }
            )
        }

        LaunchedEffect(
            activeRoutineTimer?.timerKey,
            activeRoutineTimer?.isRunning,
            activeRoutineTimer?.endEpochMillis,
            activeRoutineTimer?.isCompleted,
            isStepTimerActive
        ) {
            val timer = activeRoutineTimer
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

        val displayMeta = remember(details, isSessionStarted) {
            PersonalizedRoutineRecommender.resolveUpcomingDisplayMeta(
                details = details,
                isSessionStarted = isSessionStarted
            )
        }
        val activeTotalMins = uiState.activities.sumOf { it.durationMinutes }.coerceAtLeast(1)
        val activeDurationLabel = PersonalizedRoutineRecommender.formatDurationBadge(activeTotalMins)
        val versions = RoutineVersionType.entries
        val selectedIdx = versions.indexOf(uiState.selectedVersion).coerceAtLeast(0)
        val versionSummary = details.versions
            .firstOrNull { it.versionType == uiState.selectedVersion.name }
            ?.summary ?: uiState.selectedVersion.subtitle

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
                // Visual Routine Overview Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routine_detail_overview_card")
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(168.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = displayMeta.themeVisual.drawableRes()),
                                    contentDescription = "${details.routine.name} cover image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0x44031020),
                                                    Color(0xE8041226)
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = when (displayMeta.statusLabel) {
                                                    "In Progress" -> OceanBluePrimary
                                                    "Starting Soon" -> Color(0xFF0A66C2)
                                                    "Completed" -> Color(0xFF1D7E5B)
                                                    else -> Color(0xAA08203E)
                                                },
                                                border = BorderStroke(1.dp, Color(0x55FFFFFF))
                                            ) {
                                                Text(
                                                    text = displayMeta.statusLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color(0xAA08203E),
                                                border = BorderStroke(1.dp, Color(0x55B5CDDA))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Schedule,
                                                        contentDescription = null,
                                                        tint = Color(0xFFB5CDDA),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = activeDurationLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0x55FFFFFF),
                                            border = BorderStroke(1.dp, Color(0x44FFFFFF))
                                        ) {
                                            Text(
                                                text = displayMeta.categoryLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = displayMeta.scheduledDateTimeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFCDE2F6),
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = details.routine.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = details.routine.goal.ifBlank {
                                        "Adaptive routine structured to help you stay balanced and steady."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Flag,
                                                contentDescription = null,
                                                tint = OceanBluePrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = displayMeta.priorityLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = "${uiState.activities.size} ${if (uiState.activities.size == 1) "activity" else "activities"} • $activeDurationLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    if (details.routine.isActiveToday) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = OceanBluePrimary.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, OceanBluePrimary.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Active Today",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = OceanBluePrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                AdaptifyResponsiveButtonRow(
                                    sideBySideMinWidth = 280.dp,
                                    firstButton = { btnModifier ->
                                        OutlinedButton(
                                            onClick = { showEditRoutineDialog = true },
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                                            ),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                            ),
                                            contentPadding = AdaptifyCompactButtonContentPadding,
                                            modifier = btnModifier.testTag("edit_routine_meta_button")
                                        ) {
                                            AdaptifyActionButtonContent(
                                                text = "Edit Routine",
                                                icon = Icons.Filled.Edit,
                                                iconTint = OceanBluePrimary,
                                                iconSize = 16.dp,
                                                iconSpacing = 6.dp
                                            )
                                        }
                                    },
                                    secondButton = { btnModifier ->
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
                                                onStartRoutine()
                                            },
                                            enabled = nextPendingActivity != null,
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = OceanBluePrimary,
                                                contentColor = Color.White,
                                                disabledContainerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                                disabledContentColor = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            contentPadding = AdaptifyCompactButtonContentPadding,
                                            modifier = btnModifier.testTag("start_routine_detail_button")
                                        ) {
                                            AdaptifyActionButtonContent(
                                                text = if (nextPendingActivity == null) "Completed" else "Start Routine",
                                                icon = if (nextPendingActivity == null) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
                                                iconSize = 18.dp,
                                                iconSpacing = 5.dp
                                            )
                                        }
                                    }
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, OceanBluePrimary.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("guided_routine_session_banner")
                                ) {
                                    if (nextPendingActivity != null) {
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
                                                    val focusStatusLabel = when {
                                                        !isStepTimerActive -> "Now Focusing"
                                                        activeRoutineTimer.isCompleted -> "Now Focusing • Time's Up"
                                                        activeRoutineTimer.isRunning -> "Now Focusing • In Progress"
                                                        else -> "Now Focusing • Paused"
                                                    }
                                                    Text(
                                                        text = focusStatusLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = OceanBluePrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = nextPendingActivity.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                if (!isStepTimerActive) {
                                                    Column(horizontalAlignment = Alignment.End) {
                                                        Text(
                                                            text = "Not Started",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            textAlign = TextAlign.End,
                                                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.testTag("now_focusing_not_started_label")
                                                        )
                                                        Text(
                                                            text = "Planned: ${RoutineTimerManager.formatTimer(nextPendingActivity.durationMinutes * 60)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            textAlign = TextAlign.End,
                                                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = RoutineTimerManager.formatTimer(displayedRemainingSeconds),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = OceanBluePrimary,
                                                        maxLines = 1,
                                                        modifier = Modifier.testTag("now_focusing_countdown_text")
                                                    )
                                                }
                                            }
                                            if (isStepTimerActive) {
                                                val isRunningNow = activeRoutineTimer.isRunning
                                                val isExpiredNow = activeRoutineTimer.isCompleted
                                                if (!isExpiredNow) {
                                                    AdaptifyResponsiveButtonRow(
                                                        sideBySideMinWidth = 250.dp,
                                                        horizontalSpacing = 8.dp,
                                                        firstWeight = 0.78f,
                                                        secondWeight = 1.22f,
                                                        firstButton = { btnModifier ->
                                                            OutlinedButton(
                                                                onClick = onToggleTimerPause,
                                                                shape = RoundedCornerShape(12.dp),
                                                                contentPadding = AdaptifyCompactButtonContentPadding,
                                                                modifier = btnModifier.testTag("pause_resume_timer_button")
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
                                                                onClick = {
                                                                    onCompleteStep(nextPendingActivity, uiState.energyLevel)
                                                                },
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = OceanBluePrimary,
                                                                    contentColor = Color.White
                                                                ),
                                                                shape = RoundedCornerShape(12.dp),
                                                                contentPadding = AdaptifyCompactButtonContentPadding,
                                                                modifier = btnModifier.testTag("complete_step_timer_button")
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
                                                } else {
                                                    Button(
                                                        onClick = {
                                                            onCompleteStep(nextPendingActivity, uiState.energyLevel)
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = OceanBluePrimary,
                                                            contentColor = Color.White
                                                        ),
                                                        shape = RoundedCornerShape(12.dp),
                                                        contentPadding = AdaptifyButtonContentPadding,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .testTag("complete_step_timer_button")
                                                    ) {
                                                        AdaptifyActionButtonContent(
                                                            text = "Complete Step",
                                                            icon = Icons.Filled.CheckCircle,
                                                            iconSize = 16.dp,
                                                            iconSpacing = 5.dp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Now Focusing",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OceanBluePrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "All steps in this version are completed!",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Version Switcher Tabs (Normal / Shorter / Minimum)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TabRow(
                            selectedTabIndex = selectedIdx,
                            containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surface,
                            contentColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                            indicator = { tabPositions ->
                                if (selectedIdx < tabPositions.size) {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIdx]),
                                        color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            modifier = Modifier.clip(RoundedCornerShape(16.dp))
                        ) {
                            versions.forEach { ver ->
                                val selected = uiState.selectedVersion == ver
                                Tab(
                                    selected = selected,
                                    onClick = { onSelectVersion(ver) },
                                    selectedContentColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                    unselectedContentColor = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    text = {
                                        Text(
                                            text = ver.label,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("version_tab_${ver.name.lowercase()}")
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "${uiState.selectedVersion.label} Version • ${uiState.activities.sumOf { it.durationMinutes }} min total",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = versionSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Feature D: Routine Balance Checker & Feature B: What-If Simulator Triggers
                item {
                    val report = uiState.balanceReport
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (report != null) {
                            val semantic = LocalAdaptifyColors.current
                            val scoreColor = when {
                                report.score >= 85 -> semantic.success
                                report.score >= 65 -> semantic.warning
                                else -> MaterialTheme.colorScheme.error
                            }
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        ProgressRing(
                                            fraction = report.score / 100f,
                                            size = 64.dp,
                                            strokeWidth = 7.dp,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            progressColor = scoreColor,
                                            centerLabel = "${report.score}"
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.HealthAndSafety,
                                                    contentDescription = null,
                                                    tint = scoreColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Balance Checker: ${report.statusLabel}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = "${report.totalActivityMinutes}m booked • ${report.freeBufferMinutes}m buffer",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = { showBalanceDetails = !showBalanceDetails },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("toggle_balance_details")
                                        ) {
                                            Text(if (showBalanceDetails) "Hide" else "Details")
                                        }
                                    }

                                    AnimatedVisibility(visible = showBalanceDetails) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            report.strengths.forEach { s ->
                                                Text(
                                                    text = "• $s",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = semantic.success
                                                )
                                            }
                                            report.issues.forEach { issue ->
                                                val bg = when (issue.severity) {
                                                    BalanceIssueSeverity.CRITICAL -> MaterialTheme.colorScheme.errorContainer
                                                    BalanceIssueSeverity.WARNING -> semantic.warningContainer
                                                    BalanceIssueSeverity.INFO -> MaterialTheme.colorScheme.surfaceVariant
                                                }
                                                Surface(
                                                    shape = MaterialTheme.shapes.small,
                                                    color = bg,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(10.dp)) {
                                                        Text(
                                                            text = issue.title,
                                                            style = MaterialTheme.typography.labelLarge
                                                        )
                                                        Text(
                                                            text = "${issue.detail} ${issue.recommendation}",
                                                            style = MaterialTheme.typography.bodySmall
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // What-If Simulator Launch Button
                        FilledTonalButton(
                            onClick = { showSimulatorSheet = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            border = if (isLight) BorderStroke(1.dp, BorderChipBlue) else null,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = AdaptifyButtonContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_what_if_simulator_button")
                        ) {
                            AdaptifyActionButtonContent(
                                text = "What-If Routine Simulator (15m / 30m / 60m)",
                                icon = Icons.Filled.Science,
                                iconTint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                iconSize = 18.dp,
                                iconSpacing = 8.dp
                            )
                        }
                    }
                }

                // Activity Cards with Full Controls (Complete, Skip, Move, Edit, Smart Swap, Delete)
                itemsIndexed(uiState.activities, key = { _, a -> a.id }) { index, activity ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActivityTimelineCard(
                            activity = activity,
                            onToggleComplete = { onToggleComplete(activity, uiState.energyLevel) },
                            onSkip = { onSkip(activity, uiState.energyLevel) }
                        )
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRequestSmartSwap(activity) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                    contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .heightIn(min = 48.dp)
                                    .testTag("smart_swap_${activity.id}"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                AdaptifyActionButtonContent(
                                    text = "Smart Swap",
                                    icon = Icons.Filled.SwapHoriz,
                                    iconTint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                    iconSize = 16.dp,
                                    iconSpacing = 5.dp,
                                    textStyle = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { editingActivity = activity },
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .testTag("edit_activity_${activity.id}")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit duration or title", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onMoveActivity(activity.id, true) },
                                enabled = index > 0
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move activity earlier", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { onMoveActivity(activity.id, false) },
                                enabled = index < uiState.activities.lastIndex
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move activity later", modifier = Modifier.size(20.dp))
                            }
                            if (uiState.activities.size > 1) {
                                IconButton(onClick = { onDeleteActivity(activity) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete activity", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    // Edit Activity Dialog
    editingActivity?.let { act ->
        var title by remember(act.id) { mutableStateOf(act.title) }
        var duration by remember(act.id) { mutableIntStateOf(act.durationMinutes) }
        var priority by remember(act.id) { mutableStateOf(ActivityPriority.fromString(act.priority)) }
        var category by remember(act.id) { mutableStateOf(ActivityCategory.fromString(act.category)) }
        var instructions by remember(act.id) { mutableStateOf(act.instructions) }

        AlertDialog(
            onDismissRequest = { editingActivity = null },
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
            title = { Text("Edit Activity") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Activity Name") },
                        singleLine = true
                    )
                    Text("Duration: $duration min", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = duration.toFloat(),
                        onValueChange = { duration = it.roundToInt() },
                        valueRange = 1f..120f
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActivityCategory.entries.forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c.label) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActivityPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Instructions") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditActivity(act, title.trim(), duration, priority, category, instructions)
                        editingActivity = null
                    },
                    enabled = title.trim().isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingActivity = null }) { Text("Cancel") }
            }
        )
    }

    // Add Activity Dialog
    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var duration by remember { mutableIntStateOf(20) }
        var category by remember { mutableStateOf(ActivityCategory.STUDY) }
        var priority by remember { mutableStateOf(ActivityPriority.MEDIUM) }
        var instructions by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
            title = { Text("Add Activity to ${uiState.selectedVersion.label}") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Activity Title") },
                        singleLine = true
                    )
                    Text("Duration: $duration min")
                    Slider(
                        value = duration.toFloat(),
                        onValueChange = { duration = it.roundToInt() },
                        valueRange = 1f..120f
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActivityCategory.entries.forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c.label) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActivityPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Short Instructions") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddActivity(title.trim(), category, priority, duration, instructions)
                        showAddDialog = false
                    },
                    enabled = title.trim().isNotBlank()
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Feature C: Smart Activity Swap Bottom Sheet
    if (uiState.swapState !is SwapState.Idle) {
        ModalBottomSheet(
            onDismissRequest = onDismissSwap,
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (val swap = uiState.swapState) {
                    is SwapState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Finding goal-aligned alternatives for ${swap.activity.title}...")
                        }
                    }
                    is SwapState.Error -> {
                        Text(swap.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { onRequestSmartSwap(swap.activity) }) { Text("Retry") }
                    }
                    is SwapState.Ready -> {
                        Text(
                            text = "Smart Swap for \"${swap.response.originalTitle}\"",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (swap.isDemoMode) {
                            DemoModeNoticeBanner(notice = swap.notice)
                        }
                        swap.response.suggestions.forEach { sug ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isLight) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sug.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${sug.durationMinutes}m",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = sug.description,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Why it fits: ${sug.reason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Button(
                                        onClick = { onApplySmartSwap(swap.activity, sug) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Replace With This Alternative")
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    // Feature B: What-If Routine Simulator Sheet
    if (showSimulatorSheet) {
        var customMinutes by remember(uiState.simulatorMinutes) { mutableIntStateOf(uiState.simulatorMinutes) }
        ModalBottomSheet(
            onDismissRequest = {
                showSimulatorSheet = false
                onDismissSimulation()
            },
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "What-If Routine Simulator",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Preview how your schedule adapts before changing your saved routine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60, 90).forEach { mins ->
                        FilterChip(
                            selected = customMinutes == mins,
                            onClick = {
                                customMinutes = mins
                                onRunWhatIf(mins)
                            },
                            label = { Text("${mins} min") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                selectedLabelColor = if (isLight) Color.White else MaterialTheme.colorScheme.onPrimary,
                                containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("what_if_${mins}m")
                        )
                    }
                }

                Text("Custom window: $customMinutes minutes")
                Slider(
                    value = customMinutes.toFloat(),
                    onValueChange = { customMinutes = it.roundToInt() },
                    valueRange = 15f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                        activeTrackColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = if (isLight) BorderChipBlue else MaterialTheme.colorScheme.surfaceVariant
                    )
                )
                OutlinedButton(
                    onClick = { onRunWhatIf(customMinutes) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                        contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.primary
                    ),
                    border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simulate ${customMinutes}-Min Schedule")
                }

                when (val sim = uiState.simulatorState) {
                    is SimulatorState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Simulating schedule...")
                        }
                    }
                    is SimulatorState.Error -> {
                        Text(sim.message, color = MaterialTheme.colorScheme.error)
                    }
                    is SimulatorState.Ready -> {
                        if (sim.isDemoMode) {
                            DemoModeNoticeBanner(notice = sim.notice)
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Total Used: ${sim.response.totalMinutesUsed} / ${sim.response.availableMinutes} min",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(sim.response.summary, style = MaterialTheme.typography.bodySmall)
                                if (sim.response.remainingActivities.isNotEmpty()) {
                                    Text(
                                        text = "Preserved: ${sim.response.remainingActivities.joinToString()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LocalAdaptifyColors.current.success
                                    )
                                }
                                if (sim.response.shortenedActivities.isNotEmpty()) {
                                    Text(
                                        text = "Adapted: ${sim.response.shortenedActivities.joinToString { "${it.title} (${it.detail})" }}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (sim.response.postponedActivities.isNotEmpty()) {
                                    Text(
                                        text = "Postponed: ${sim.response.postponedActivities.joinToString()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onApplySimulation()
                                showSimulatorSheet = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_simulation_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apply This Routine")
                        }
                    }
                    SimulatorState.Idle -> Unit
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEditRoutineDialog && details != null) {
        var editName by remember(details.routine.id) { mutableStateOf(details.routine.name) }
        var editGoal by remember(details.routine.id) { mutableStateOf(details.routine.goal) }
        var editStart by remember(details.routine.id) { mutableStateOf(details.routine.startTime) }
        var editEnd by remember(details.routine.id) { mutableStateOf(details.routine.endTime) }

        AlertDialog(
            onDismissRequest = { showEditRoutineDialog = false },
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
            title = { Text("Edit Routine", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Routine Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editGoal,
                        onValueChange = { editGoal = it },
                        label = { Text("Description / Purpose") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if ((maxWidth / fontScale) < 250.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = editStart,
                                    onValueChange = { editStart = it },
                                    label = { Text("Start (HH:mm)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = editEnd,
                                    onValueChange = { editEnd = it },
                                    label = { Text("End (HH:mm)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = editStart,
                                    onValueChange = { editStart = it },
                                    label = { Text("Start (HH:mm)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = editEnd,
                                    onValueChange = { editEnd = it },
                                    label = { Text("End (HH:mm)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditRoutineMeta(editName, editGoal, editStart, editEnd)
                        showEditRoutineDialog = false
                    },
                    enabled = editName.isNotBlank()
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditRoutineDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
