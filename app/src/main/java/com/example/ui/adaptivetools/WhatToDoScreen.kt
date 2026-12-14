package com.example.ui.adaptivetools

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
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.WhatToDoResponse
import com.example.ai.WhatToDoSuggestionDto
import com.example.viewmodel.AdaptiveToolsUiState
import com.example.viewmodel.AsyncToolState

private val WhatToDoPreferences = listOf(
    "Productive",
    "Relaxing",
    "Learning Something New",
    "Creative",
    "Surprise Me"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatToDoScreen(
    uiState: AdaptiveToolsUiState,
    onBack: () -> Unit,
    onMinutesChange: (String) -> Unit,
    onMinutesPreset: (Int) -> Unit,
    onSelectPreference: (String) -> Unit,
    onSuggestClick: () -> Unit,
    onTryAnotherClick: () -> Unit,
    onStartActivity: (WhatToDoSuggestionDto) -> Unit,
    onToggleTimerPause: () -> Unit,
    onStopTimer: () -> Unit
) {
    val accentColor = adaptiveAccentColor()
    val titleColor = adaptiveTitleColor()
    val subtitleColor = adaptiveSubtitleColor()
    val fieldColor = adaptiveFieldColor()
    val borderColor = adaptiveBorderColor()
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
                    title = "What To Do?",
                    subtitle = "Got some free time but don't know what to do?",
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
                                            imageVector = Icons.Filled.Lightbulb,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Shape your open minutes intentionally",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor
                                )
                            }

                            OutlinedTextField(
                                value = uiState.whatToDoMinutesText,
                                onValueChange = onMinutesChange,
                                label = { Text("How much free time do you have?") },
                                suffix = { Text("min", color = subtitleColor) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("what_to_do_minutes_input"),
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

                            val currentMins = uiState.whatToDoMinutesText.toIntOrNull() ?: 0
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(10, 15, 20, 30, 45).forEach { mins ->
                                    AdaptiveSelectChip(
                                        label = "${mins}m",
                                        selected = currentMins == mins,
                                        onClick = { onMinutesPreset(mins) }
                                    )
                                }
                            }

                            Text(
                                text = "What kind of vibe sounds right?",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WhatToDoPreferences.forEach { pref ->
                                    AdaptiveSelectChip(
                                        label = pref,
                                        selected = uiState.selectedWhatToDoPreference == pref,
                                        onClick = { onSelectPreference(pref) },
                                        modifier = Modifier.testTag("what_to_do_pref_${pref.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }

                            val isLoading = uiState.whatToDoState is AsyncToolState.Loading
                            AdaptivePrimaryButton(
                                text = if (isLoading) "Finding Ideas..." else "Suggest Something",
                                onClick = onSuggestClick,
                                enabled = !isLoading,
                                icon = if (isLoading) null else Icons.Filled.AutoAwesome,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("suggest_something_button")
                            )
                        }
                    }

                    uiState.activeWhatToDoTask?.let { activeTask ->
                        item {
                            AdaptiveActiveTimerCard(
                                activeTask = activeTask,
                                onTogglePause = onToggleTimerPause,
                                onStop = onStopTimer
                            )
                        }
                    }

                    when (val state = uiState.whatToDoState) {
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
                                            text = "Curating 2–3 realistic ideas for your window...",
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
                                    Text(text = state.message, color = titleColor)
                                    AdaptiveSecondaryButton(
                                        text = "Try Again",
                                        onClick = onSuggestClick
                                    )
                                }
                            }
                        }

                        is AsyncToolState.Success<WhatToDoResponse> -> {
                            if (state.isDemoMode) {
                                item { AdaptiveNoticeBanner(notice = state.notice) }
                            }

                            itemsIndexed(state.data.suggestions) { idx, suggestion ->
                                AdaptiveCard {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AdaptiveBadge(text = "${suggestion.durationMinutes} min")
                                        AdaptiveBadge(text = state.data.preference)
                                    }

                                    Text(
                                        text = suggestion.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = titleColor
                                    )

                                    Text(
                                        text = suggestion.explanation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = subtitleColor
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = fieldColor,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "First step: ${suggestion.firstStep}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = titleColor,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }

                                    AdaptivePrimaryButton(
                                        text = "Start Activity",
                                        onClick = { onStartActivity(suggestion) },
                                        icon = Icons.Filled.PlayArrow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("start_what_to_do_button_$idx")
                                    )
                                }
                            }

                            item {
                                AdaptiveSecondaryButton(
                                    text = "Try Another Suggestion",
                                    onClick = onTryAnotherClick,
                                    icon = Icons.Filled.Refresh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("try_another_suggestion_button")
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
