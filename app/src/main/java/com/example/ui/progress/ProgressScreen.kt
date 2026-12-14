package com.example.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.dao.ExperimentWithResults
import com.example.data.local.entity.RoutineExperimentEntity
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.EnergyLevel
import com.example.domain.model.ExperimentStatus
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.DemoModeNoticeBanner
import com.example.ui.components.EnergySelectorRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklyCompletionChart
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.ButtonSecondaryBg
import com.example.ui.theme.LocalAdaptifyColors
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.viewmodel.DnaAiAdviceState
import com.example.viewmodel.ProgressUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    uiState: ProgressUiState,
    onRefreshDnaAi: () -> Unit,
    onCreateExperiment: (title: String, hypothesis: String, versionA: String, versionB: String) -> Unit,
    onUpdateExperimentStatus: (RoutineExperimentEntity, ExperimentStatus) -> Unit,
    onSwitchExperimentVersion: (RoutineExperimentEntity, String) -> Unit,
    onLogExperimentDay: (experimentId: Long, version: String, completed: Boolean, energy: EnergyLevel, notes: String) -> Unit
) {
    val analytics = uiState.analytics
    val semantic = LocalAdaptifyColors.current
    var showCreateExperimentDialog by remember { mutableStateOf(false) }
    var logTargetExperiment by remember { mutableStateOf<ExperimentWithResults?>(null) }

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
            item {
                SectionHeader(
                    title = "Progress & Routine DNA",
                    subtitle = "Calculated directly from your real local activity & adjustment history"
                )
            }

            if (analytics != null) {
                // Summary Metrics Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Daily Rate",
                                value = "${(analytics.dailyCompletionRate * 100).toInt()}%",
                                detail = "${analytics.todayCompletedCount}/${analytics.todayPlannedCount} today",
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Weekly Rate",
                                value = "${(analytics.weeklyCompletionRate * 100).toInt()}%",
                                detail = "Last 7 days logged",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Normal Wins",
                                value = "${analytics.normalCompletionsCount}",
                                detail = "Total: ${analytics.totalCompletedAllTime}",
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Minimum Wins",
                                value = "${analytics.minimumCompletionsCount}",
                                detail = "Skipped: ${analytics.skippedCount}",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        analytics.mostConsistentRoutineName?.let { name ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) PillSurfaceLight else semantic.successContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isLightBanner = MaterialTheme.colorScheme.background.luminance() > 0.5f
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isLightBanner) OceanBluePrimary else MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Most Consistent Routine: $name",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Weekly Chart Card
                item {
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("7-Day Completion Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            WeeklyCompletionChart(points = analytics.weeklyTrend)
                        }
                    }
                }

                // Supportive Insights
                item {
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Supportive Insights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            analytics.supportiveInsights.forEach { insight ->
                                Text(
                                    text = "• $insight",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Feature A: Routine DNA Profile Card
                item {
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Biotech,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Your Routine DNA", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            DnaRow("Preferred Time Slot", analytics.preferredTimeSlot ?: "Log more completions")
                            DnaRow(
                                "Most Successful Energy",
                                analytics.mostSuccessfulEnergyLevel?.label ?: "Log more completions"
                            )
                            DnaRow(
                                "Average Completed Block",
                                if (analytics.averageCompletionMinutes > 0) "${analytics.averageCompletionMinutes} min" else "—"
                            )
                            DnaRow(
                                "Preferred Block Length",
                                if (analytics.preferredDurationMinutes > 0) "~${analytics.preferredDurationMinutes} min" else "—"
                            )
                            DnaRow(
                                "Top Completed",
                                analytics.topCompletedActivities.joinToString { "${it.first} (${it.second}x)" }.ifBlank { "None yet" }
                            )
                            DnaRow(
                                "Frequently Skipped",
                                analytics.frequentlySkippedActivities.joinToString { "${it.first} (${it.second}x)" }.ifBlank { "None yet" }
                            )
                            DnaRow(
                                "Common Adaptation Trigger",
                                analytics.mostCommonAdjustmentReason?.label ?: "No adjustments yet"
                            )

                            OutlinedButton(
                                onClick = onRefreshDnaAi,
                                enabled = uiState.dnaAiState !is DnaAiAdviceState.Loading,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = AdaptifyButtonContentPadding,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("refresh_dna_ai_button")
                            ) {
                                if (uiState.dnaAiState is DnaAiAdviceState.Loading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = "Analyzing Local Patterns...",
                                            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    AdaptifyActionButtonContent(
                                        text = "Generate Personalized DNA Suggestions",
                                        icon = Icons.Filled.AutoAwesome
                                    )
                                }
                            }

                            when (val ai = uiState.dnaAiState) {
                                is DnaAiAdviceState.Ready -> {
                                    if (ai.isDemoMode) DemoModeNoticeBanner(notice = ai.notice)
                                    ai.response.recommendations.forEach { rec ->
                                        Text(
                                            text = "→ $rec",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                is DnaAiAdviceState.Error -> {
                                    Text(ai.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }

            // Feature E: Routine Experiments (7-Day A/B)
            item {
                SectionHeader(
                    title = "Routine Experiments",
                    subtitle = "Test Version A vs Version B over 7 days and compare actual completion rates",
                    actionLabel = "New Test",
                    onActionClick = { showCreateExperimentDialog = true }
                )
            }

            items(uiState.experiments, key = { it.experiment.id }) { expWithResults ->
                ExperimentCard(
                    item = expWithResults,
                    onSwitchVersion = { v -> onSwitchExperimentVersion(expWithResults.experiment, v) },
                    onUpdateStatus = { st -> onUpdateExperimentStatus(expWithResults.experiment, st) },
                    onOpenLogDialog = { logTargetExperiment = expWithResults }
                )
            }

            // Recent Adjustment History
            if (uiState.adjustmentHistory.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent Schedule Adaptations",
                        subtitle = "Saved Adjust My Day decisions"
                    )
                }
                items(uiState.adjustmentHistory.take(5), key = { it.id }) { hist ->
                    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${hist.routineName} • ${AdjustmentReason.fromString(hist.reason).label}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = hist.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Preserved: ${hist.preservedCount} • Shortened: ${hist.shortenedCount} • Replaced: ${hist.replacedCount} • Postponed: ${hist.postponedCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showCreateExperimentDialog) {
        var title by remember { mutableStateOf("") }
        var hypothesis by remember { mutableStateOf("") }
        var versionA by remember { mutableStateOf("Morning 7:00 AM – 8:00 AM") }
        var versionB by remember { mutableStateOf("Evening 8:00 PM – 9:00 PM") }

        AlertDialog(
            onDismissRequest = { showCreateExperimentDialog = false },
            title = { Text("Start 7-Day Routine Experiment") },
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
                        label = { Text("Experiment Name") },
                        placeholder = { Text("e.g., Morning Study vs Evening Study") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = hypothesis,
                        onValueChange = { hypothesis = it },
                        label = { Text("What are you testing?") },
                        placeholder = { Text("Which time leads to higher consistency?") }
                    )
                    OutlinedTextField(
                        value = versionA,
                        onValueChange = { versionA = it },
                        label = { Text("Version A") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = versionB,
                        onValueChange = { versionB = it },
                        label = { Text("Version B") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateExperiment(title.trim(), hypothesis.trim(), versionA.trim(), versionB.trim())
                        showCreateExperimentDialog = false
                    },
                    enabled = title.trim().isNotBlank() && versionA.trim().isNotBlank() && versionB.trim().isNotBlank()
                ) { Text("Start Experiment") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateExperimentDialog = false }) { Text("Cancel") }
            }
        )
    }

    logTargetExperiment?.let { target ->
        var chosenVersion by remember(target.experiment.id, target.experiment.currentActiveVersion) {
            mutableStateOf(target.experiment.currentActiveVersion)
        }
        var completed by remember(target.experiment.id) { mutableStateOf(true) }
        var energyAfter by remember(target.experiment.id) { mutableStateOf(EnergyLevel.MODERATE) }
        var notes by remember(target.experiment.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { logTargetExperiment = null },
            title = { Text("Log Experiment Check-In") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(target.experiment.title, style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = chosenVersion == "A",
                            onClick = { chosenVersion = "A" },
                            label = { Text("Version A") }
                        )
                        FilterChip(
                            selected = chosenVersion == "B",
                            onClick = { chosenVersion = "B" },
                            label = { Text("Version B") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Completed session today?")
                        Switch(checked = completed, onCheckedChange = { completed = it })
                    }
                    Text("Energy after session", style = MaterialTheme.typography.labelLarge)
                    EnergySelectorRow(selected = energyAfter, onSelect = { energyAfter = it })
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Optional reflection") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onLogExperimentDay(target.experiment.id, chosenVersion, completed, energyAfter, notes)
                    logTargetExperiment = null
                }) { Text("Save Check-In") }
            },
            dismissButton = {
                TextButton(onClick = { logTargetExperiment = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier,
    accentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = accentColor)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DnaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExperimentCard(
    item: ExperimentWithResults,
    onSwitchVersion: (String) -> Unit,
    onUpdateStatus: (ExperimentStatus) -> Unit,
    onOpenLogDialog: () -> Unit
) {
    val exp = item.experiment
    val status = ExperimentStatus.fromString(exp.status)
    val aResults = item.results.filter { it.versionChoice == "A" }
    val bResults = item.results.filter { it.versionChoice == "B" }
    val aRate = if (aResults.isEmpty()) 0 else (aResults.count { it.completed } * 100) / aResults.size
    val bRate = if (bResults.isEmpty()) 0 else (bResults.count { it.completed } * 100) / bResults.size

    val recommendation = when {
        item.results.isEmpty() -> "Log daily check-ins for Version A and B to compare real consistency."
        aResults.isEmpty() || bResults.isEmpty() -> "Try logging at least one day on both Version A and B."
        aRate > bRate -> "Version A (${exp.versionALabel}) leads with $aRate% vs $bRate% completion."
        bRate > aRate -> "Version B (${exp.versionBLabel}) leads with $bRate% vs $aRate% completion."
        else -> "Both versions are tied at $aRate% completion so far."
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = exp.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "${status.label} • ${item.results.size}/${exp.targetDays}d",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(exp.hypothesis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val canSwitchVersion = status != ExperimentStatus.COMPLETED
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isVersionAActive = exp.currentActiveVersion == "A"
                Surface(
                    onClick = {
                        if (canSwitchVersion && !isVersionAActive) {
                            onSwitchVersion("A")
                        }
                    },
                    enabled = canSwitchVersion,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("experiment_${exp.id}_version_a"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isLight) {
                        if (isVersionAActive) PillSurfaceLight else ButtonSecondaryBg
                    } else {
                        if (isVersionAActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    border = BorderStroke(
                        if (isVersionAActive) 1.5.dp else 1.dp,
                        if (isVersionAActive) {
                            if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary
                        } else {
                            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Version A",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (isVersionAActive) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Version A active",
                                    tint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = exp.versionALabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$aRate% (${aResults.size} logs)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val isVersionBActive = exp.currentActiveVersion == "B"
                Surface(
                    onClick = {
                        if (canSwitchVersion && !isVersionBActive) {
                            onSwitchVersion("B")
                        }
                    },
                    enabled = canSwitchVersion,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("experiment_${exp.id}_version_b"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isLight) {
                        if (isVersionBActive) PillSurfaceLight else ButtonSecondaryBg
                    } else {
                        if (isVersionBActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    border = BorderStroke(
                        if (isVersionBActive) 1.5.dp else 1.dp,
                        if (isVersionBActive) {
                            if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary
                        } else {
                            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Version B",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (isVersionBActive) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Version B active",
                                    tint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = exp.versionBLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$bRate% (${bResults.size} logs)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = recommendation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status == ExperimentStatus.ACTIVE) {
                    Button(
                        onClick = onOpenLogDialog,
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("log_experiment_${exp.id}")
                    ) {
                        AdaptifyActionButtonContent(
                            text = "Log Today",
                            icon = Icons.Filled.Add,
                            iconSize = 16.dp,
                            iconSpacing = 4.dp
                        )
                    }
                    OutlinedButton(
                        onClick = { onSwitchVersion(if (exp.currentActiveVersion == "A") "B" else "A") },
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        AdaptifyActionButtonContent(
                            text = "Try Version ${if (exp.currentActiveVersion == "A") "B" else "A"}"
                        )
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(ExperimentStatus.PAUSED) },
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        AdaptifyActionButtonContent(
                            text = "Pause",
                            icon = Icons.Filled.Pause,
                            iconSize = 16.dp,
                            iconSpacing = 4.dp
                        )
                    }
                    TextButton(
                        onClick = { onUpdateStatus(ExperimentStatus.COMPLETED) },
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Finish",
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (status == ExperimentStatus.PAUSED) {
                    Button(
                        onClick = { onUpdateStatus(ExperimentStatus.ACTIVE) },
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        AdaptifyActionButtonContent(
                            text = "Resume",
                            icon = Icons.Filled.PlayArrow,
                            iconSize = 16.dp,
                            iconSpacing = 4.dp
                        )
                    }
                    TextButton(
                        onClick = { onUpdateStatus(ExperimentStatus.COMPLETED) },
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Finish",
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { onUpdateStatus(ExperimentStatus.ACTIVE) },
                        contentPadding = AdaptifyCompactButtonContentPadding,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        AdaptifyActionButtonContent(text = "Re-open")
                    }
                }
            }
        }
    }
}
