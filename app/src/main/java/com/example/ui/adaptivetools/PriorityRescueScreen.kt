package com.example.ui.adaptivetools

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.PriorityRescueItemDto
import com.example.ai.PriorityRescueResponse
import com.example.ui.theme.LocalAdaptifyColors
import com.example.viewmodel.AdaptiveToolsUiState
import com.example.viewmodel.AsyncToolState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PriorityRescueScreen(
    uiState: AdaptiveToolsUiState,
    onBack: () -> Unit,
    onMinutesChange: (String) -> Unit,
    onMinutesPreset: (Int) -> Unit,
    onCustomTasksChange: (String) -> Unit,
    onRescueClick: () -> Unit,
    onStartTask: (PriorityRescueItemDto) -> Unit,
    onMarkCompleted: (PriorityRescueItemDto) -> Unit,
    onToggleTimerPause: () -> Unit,
    onStopTimer: () -> Unit
) {
    val accentColor = adaptiveAccentColor()
    val titleColor = adaptiveTitleColor()
    val subtitleColor = adaptiveSubtitleColor()
    val fieldColor = adaptiveFieldColor()
    val borderColor = adaptiveBorderColor()
    val chipBg = adaptiveChipBg()
    val iconBadgeBg = adaptiveIconBadgeBg()

    AdaptiveLightBackground {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
            ) {
                AdaptiveTopBar(
                    title = "Priority Rescue",
                    subtitle = "When everything feels important, let Adaptify help you choose.",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        AdaptiveCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = iconBadgeBg,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "How many exact minutes do you have right now?",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor
                                )
                            }

                            OutlinedTextField(
                                value = uiState.rescueMinutesText,
                                onValueChange = onMinutesChange,
                                label = { Text("Exact minutes available") },
                                suffix = { Text("min", color = subtitleColor) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("priority_rescue_minutes_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentColor,
                                    unfocusedBorderColor = borderColor,
                                    focusedContainerColor = fieldColor,
                                    unfocusedContainerColor = fieldColor,
                                    focusedTextColor = titleColor,
                                    unfocusedTextColor = titleColor,
                                    focusedLabelColor = accentColor,
                                    unfocusedLabelColor = subtitleColor
                                )
                            )

                            val currentMins = uiState.rescueMinutesText.toIntOrNull() ?: 0
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(10, 15, 25, 45, 60).forEach { mins ->
                                    AdaptiveSelectChip(
                                        label = "${mins}m",
                                        selected = currentMins == mins,
                                        onClick = { onMinutesPreset(mins) }
                                    )
                                }
                            }

                            if (uiState.pendingAppTasks.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = chipBg,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Loaded ${uiState.pendingAppTasks.size} pending task(s) from your active routines",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor
                                        )
                                        uiState.pendingAppTasks.take(3).forEach { task ->
                                            Text(
                                                text = "• ${task.title} (${task.priority.lowercase()} priority • ${task.durationMinutes}m)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = titleColor
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No pending routine tasks found right now. What do you need to accomplish?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subtitleColor
                                )
                            }

                            OutlinedTextField(
                                value = uiState.rescueCustomTasks,
                                onValueChange = onCustomTasksChange,
                                label = {
                                    Text(
                                        if (uiState.pendingAppTasks.isNotEmpty()) {
                                            "Add extra urgent tasks (optional, comma separated)"
                                        } else {
                                            "List 2–4 things on your mind (comma separated)"
                                        }
                                    )
                                },
                                placeholder = { Text("e.g. Finish lab summary, Reply to advisor, Tidy desk") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("priority_rescue_custom_tasks_input"),
                                minLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentColor,
                                    unfocusedBorderColor = borderColor,
                                    focusedContainerColor = fieldColor,
                                    unfocusedContainerColor = fieldColor,
                                    focusedTextColor = titleColor,
                                    unfocusedTextColor = titleColor,
                                    focusedLabelColor = accentColor,
                                    unfocusedLabelColor = subtitleColor
                                )
                            )

                            val isLoading = uiState.priorityRescueState is AsyncToolState.Loading
                            AdaptivePrimaryButton(
                                text = if (isLoading) "Analyzing Priorities..." else "Rescue My Priorities",
                                onClick = onRescueClick,
                                enabled = !isLoading,
                                icon = if (isLoading) null else Icons.Filled.AutoAwesome,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("priority_rescue_submit_button")
                            )
                        }
                    }

                    uiState.activeRescueTask?.let { activeTask ->
                        item {
                            AdaptiveActiveTimerCard(
                                activeTask = activeTask,
                                onTogglePause = onToggleTimerPause,
                                onStop = onStopTimer
                            )
                        }
                    }

                    when (val resState = uiState.priorityRescueState) {
                        is AsyncToolState.Loading -> {
                            item {
                                AdaptiveCard {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.5.dp,
                                            color = accentColor
                                        )
                                        Text(
                                            text = "Selecting the 1–2 highest-impact actions that fit cleanly...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = titleColor
                                        )
                                    }
                                }
                            }
                        }

                        is AsyncToolState.Error -> {
                            item {
                                AdaptiveCard(borderColor = MaterialTheme.colorScheme.error) {
                                    Text(
                                        text = resState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = titleColor
                                    )
                                    AdaptiveSecondaryButton(text = "Try Again", onClick = onRescueClick)
                                }
                            }
                        }

                        is AsyncToolState.Success<PriorityRescueResponse> -> {
                            val data = resState.data
                            if (resState.isDemoMode) {
                                item { AdaptiveNoticeBanner(notice = resState.notice) }
                            }

                            item {
                                AdaptiveCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = data.headline,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        AdaptiveBadge(text = "${data.availableMinutes}m budget")
                                    }
                                    Text(
                                        text = data.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subtitleColor
                                    )
                                }
                            }

                            itemsIndexed(data.selectedTasks) { idx, task ->
                                val isDone = task.title in uiState.completedRescueTitles
                                PriorityRescueTaskCard(
                                    index = idx,
                                    task = task,
                                    isCompleted = isDone,
                                    onStartTask = { onStartTask(task) },
                                    onMarkCompleted = { onMarkCompleted(task) }
                                )
                            }
                        }

                        AsyncToolState.Idle -> Unit
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun PriorityRescueTaskCard(
    index: Int,
    task: PriorityRescueItemDto,
    isCompleted: Boolean,
    onStartTask: () -> Unit,
    onMarkCompleted: () -> Unit
) {
    val isLight = isAdaptiveLightTheme()
    val semantic = LocalAdaptifyColors.current
    val surfaceColor = adaptiveSurfaceColor()
    val fieldColor = adaptiveFieldColor()
    val borderColor = adaptiveBorderColor()
    val titleColor = adaptiveTitleColor()
    val subtitleColor = adaptiveSubtitleColor()
    val accentColor = adaptiveAccentColor()
    val chipBg = adaptiveChipBg()

    val completedBg = if (isLight) Color(0xFFF0FDF4) else MaterialTheme.colorScheme.secondaryContainer
    val completedBorder = semantic.success.copy(alpha = 0.55f)

    AdaptiveCard(
        containerColor = if (isCompleted) completedBg else surfaceColor,
        borderColor = if (isCompleted) completedBorder else borderColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdaptiveBadge(text = task.timeAllocation)
            AdaptiveBadge(
                text = "${task.priority.lowercase().replaceFirstChar { it.uppercase() }} priority",
                backgroundColor = chipBg,
                textColor = subtitleColor
            )
        }

        Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = titleColor
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = fieldColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Why this matters right now",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = task.whyItMatters,
                    style = MaterialTheme.typography.bodySmall,
                    color = titleColor
                )
                Text(
                    text = "First step: ${task.instructions}",
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor
                )
            }
        }

        AdaptiveResponsiveButtonRow(
            sideBySideMinWidth = 300.dp,
            firstWeight = 0.85f,
            secondWeight = 1.15f,
            firstButton = { btnModifier ->
                AdaptivePrimaryButton(
                    text = "Start Task",
                    onClick = onStartTask,
                    enabled = !isCompleted,
                    icon = Icons.Filled.PlayArrow,
                    modifier = btnModifier.testTag("start_rescue_task_button_$index")
                )
            },
            secondButton = { btnModifier ->
                AdaptiveSecondaryButton(
                    text = if (isCompleted) "Completed" else "Mark as Completed",
                    onClick = onMarkCompleted,
                    enabled = !isCompleted,
                    icon = Icons.Filled.CheckCircle,
                    modifier = btnModifier.testTag("complete_rescue_task_button_$index")
                )
            }
        )
    }
}
