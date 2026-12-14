package com.example.ui.adjustment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AdjustmentReason
import com.example.domain.model.EnergyLevel
import com.example.ui.adaptivetools.AdaptiveBadge
import com.example.ui.adaptivetools.AdaptiveCard
import com.example.ui.adaptivetools.AdaptiveLightBackground
import com.example.ui.adaptivetools.AdaptiveNoticeBanner
import com.example.ui.adaptivetools.AdaptivePrimaryButton
import com.example.ui.adaptivetools.AdaptiveResponsiveButtonRow
import com.example.ui.adaptivetools.AdaptiveSecondaryButton
import com.example.ui.adaptivetools.AdaptiveSelectChip
import com.example.ui.adaptivetools.AdaptiveTopBar
import com.example.ui.adaptivetools.adaptiveAccentColor
import com.example.ui.adaptivetools.adaptiveBorderColor
import com.example.ui.adaptivetools.adaptiveChipBg
import com.example.ui.adaptivetools.adaptiveFieldColor
import com.example.ui.adaptivetools.adaptiveIconBadgeBg
import com.example.ui.adaptivetools.adaptiveSubtitleColor
import com.example.ui.adaptivetools.adaptiveSurfaceColor
import com.example.ui.adaptivetools.adaptiveTitleColor
import com.example.ui.adaptivetools.isAdaptiveLightTheme
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.viewmodel.AdjustmentAiState
import com.example.viewmodel.AdjustmentUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdjustDayScreen(
    uiState: AdjustmentUiState,
    onBack: () -> Unit,
    onSelectReason: (AdjustmentReason) -> Unit,
    onSituationDescriptionChange: (String) -> Unit,
    onRemainingMinutesChange: (Int) -> Unit,
    onSelectEnergy: (EnergyLevel) -> Unit,
    onGenerateAdjustment: () -> Unit,
    onAcceptAdjustment: () -> Unit,
    onRejectAdjustment: () -> Unit
) {
    var showApplyConfirmDialog by remember { mutableStateOf(false) }

    val accentColor = adaptiveAccentColor()
    val titleColor = adaptiveTitleColor()
    val subtitleColor = adaptiveSubtitleColor()
    val fieldColor = adaptiveFieldColor()
    val borderColor = adaptiveBorderColor()
    val chipBg = adaptiveChipBg()
    val iconBadgeBg = adaptiveIconBadgeBg()
    val surfaceColor = adaptiveSurfaceColor()
    val onAccent = if (isAdaptiveLightTheme()) Color.White else MaterialTheme.colorScheme.onPrimary

    LaunchedEffect(uiState.adjustmentAccepted) {
        if (uiState.adjustmentAccepted) {
            onBack()
        }
    }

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
                    title = "Adjust My Day",
                    subtitle = "Plans shift. Your schedule should too.",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Intro Banner Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = iconBadgeBg,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = accentColor
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Plans shift. Your schedule should too.",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor
                                    )
                                    Text(
                                        text = "Tell Adaptify what changed, and Gemini will reshape your remaining time around your priorities.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subtitleColor
                                    )
                                }
                            }
                        }
                    }

                    // Input Form Card
                    item {
                        AdaptiveCard {
                            Text(
                                text = "1. What changed in your day?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )

                            OutlinedTextField(
                                value = uiState.situationDescription,
                                onValueChange = onSituationDescriptionChange,
                                label = { Text("Describe what shifted") },
                                placeholder = {
                                    Text("e.g., I have an unexpected family activity this afternoon, and I won't be available for two hours.")
                                },
                                minLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("adjust_situation_input"),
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

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdjustmentReason.entries.forEach { reason ->
                                    AdaptiveSelectChip(
                                        label = reason.label,
                                        selected = uiState.selectedReason == reason,
                                        onClick = {
                                            onSelectReason(reason)
                                            if (uiState.situationDescription.isBlank()) {
                                                onSituationDescriptionChange(reason.helperText)
                                            }
                                        },
                                        modifier = Modifier.testTag("reason_${reason.name.lowercase()}")
                                    )
                                }
                            }

                            Text(
                                text = "2. Time remaining today: ${uiState.remainingMinutes} min",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(20, 30, 45, 60, 90, 120).forEach { mins ->
                                    AdaptiveSelectChip(
                                        label = "${mins}m",
                                        selected = uiState.remainingMinutes == mins,
                                        onClick = { onRemainingMinutesChange(mins) }
                                    )
                                }
                            }

                            Slider(
                                value = uiState.remainingMinutes.toFloat(),
                                onValueChange = { onRemainingMinutesChange(it.roundToInt()) },
                                valueRange = 15f..240f,
                                colors = SliderDefaults.colors(
                                    thumbColor = accentColor,
                                    activeTrackColor = accentColor,
                                    inactiveTrackColor = borderColor
                                )
                            )

                            Text(
                                text = "3. Current energy level",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EnergyLevel.entries.forEach { level ->
                                    AdaptiveSelectChip(
                                        label = level.label,
                                        selected = uiState.selectedEnergy == level,
                                        onClick = { onSelectEnergy(level) },
                                        modifier = Modifier.testTag("adjust_energy_${level.name.lowercase()}")
                                    )
                                }
                            }

                            if (uiState.originalActivities.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = fieldColor,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Current schedule (${uiState.activeRoutine?.routine?.name ?: "Routine"})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor
                                        )
                                        uiState.originalActivities.take(4).forEach { act ->
                                            Text(
                                                text = "• ${act.startTime}–${act.endTime} ${act.title} (${act.durationMinutes}m)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subtitleColor
                                            )
                                        }
                                    }
                                }
                            }

                            val isLoading = uiState.aiState is AdjustmentAiState.Loading
                            AdaptivePrimaryButton(
                                text = if (isLoading) "Reshaping Your Day..." else "Reshape My Day",
                                onClick = onGenerateAdjustment,
                                enabled = !isLoading && uiState.activeRoutine != null,
                                icon = if (isLoading) null else Icons.Filled.AutoAwesome,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_adjustment_button")
                            )
                        }
                    }

                    when (val aiState = uiState.aiState) {
                        is AdjustmentAiState.Loading -> {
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
                                            text = "Reorganizing priorities into non-overlapping blocks...",
                                            color = titleColor
                                        )
                                    }
                                }
                            }
                        }

                        is AdjustmentAiState.Error -> {
                            item {
                                AdaptiveCard(borderColor = MaterialTheme.colorScheme.error) {
                                    Text(
                                        text = "Unable to generate adjusted schedule",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor
                                    )
                                    Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = subtitleColor)
                                    AdaptiveSecondaryButton(text = "Try Again", onClick = onGenerateAdjustment)
                                }
                            }
                        }

                        is AdjustmentAiState.Comparison -> {
                            val res = aiState.response
                            if (aiState.isDemoMode) {
                                item { AdaptiveNoticeBanner(notice = aiState.notice) }
                            }

                            item {
                                AdaptiveCard {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = null,
                                            tint = accentColor
                                        )
                                        Text(
                                            text = "Updated Schedule Overview",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                    }

                                    Text(
                                        text = res.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = titleColor
                                    )

                                    if (res.explanation.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = fieldColor,
                                            border = BorderStroke(1.dp, borderColor),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Why this schedule makes sense",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentColor
                                                )
                                                Text(
                                                    text = res.explanation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = subtitleColor
                                                )
                                            }
                                        }
                                    }

                                    if (res.tasksToCompleteFirst.isNotEmpty()) {
                                        AdjustmentGroup("Complete First", res.tasksToCompleteFirst, accentColor, titleColor)
                                    }
                                    if (res.postponed.isNotEmpty()) {
                                        AdjustmentGroup("Move to Another Day", res.postponed, subtitleColor, titleColor)
                                    }
                                }
                            }

                            items(res.adjustedActivities) { act ->
                                AdaptiveCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AdaptiveBadge(text = "${act.startTime} – ${act.endTime}")
                                        AdaptiveBadge(text = "${act.durationMinutes}m")
                                    }
                                    Text(
                                        text = act.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor
                                    )
                                    Text(
                                        text = act.instructions,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subtitleColor
                                    )
                                }
                            }

                            item {
                                AdaptiveResponsiveButtonRow(
                                    sideBySideMinWidth = 295.dp,
                                    firstWeight = 0.85f,
                                    secondWeight = 1.15f,
                                    firstButton = { btnModifier ->
                                        AdaptiveSecondaryButton(
                                            text = "Try Again",
                                            onClick = onGenerateAdjustment,
                                            icon = Icons.Filled.Refresh,
                                            modifier = btnModifier.testTag("try_again_adjustment_button")
                                        )
                                    },
                                    secondButton = { btnModifier ->
                                        AdaptivePrimaryButton(
                                            text = "Apply New Schedule",
                                            onClick = { showApplyConfirmDialog = true },
                                            icon = Icons.Filled.Check,
                                            modifier = btnModifier.testTag("accept_adjustment_button")
                                        )
                                    }
                                )
                            }
                        }

                        AdjustmentAiState.Idle -> Unit
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }

    if (showApplyConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showApplyConfirmDialog = false },
            containerColor = surfaceColor,
            title = {
                Text(
                    text = "Apply New Schedule?",
                    color = titleColor,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This updates today's active routine blocks with the reshaped time schedule.",
                    color = subtitleColor
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showApplyConfirmDialog = false
                        onAcceptAdjustment()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccent
                    ),
                    contentPadding = AdaptifyButtonContentPadding,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_apply_schedule_button")
                ) {
                    Text(
                        text = "Confirm & Apply",
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showApplyConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = subtitleColor)
                }
            }
        )
    }
}

@Composable
private fun AdjustmentGroup(
    label: String,
    items: List<String>,
    accent: Color,
    textColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        items.forEach { line ->
            Text(
                text = "• $line",
                style = MaterialTheme.typography.bodySmall,
                color = textColor
            )
        }
    }
}
