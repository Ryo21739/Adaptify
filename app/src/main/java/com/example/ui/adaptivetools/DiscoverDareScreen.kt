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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.DareItemResponse
import com.example.ai.DiscoverItemResponse
import com.example.ui.theme.LocalAdaptifyColors
import com.example.viewmodel.AdaptiveToolsUiState
import com.example.viewmodel.AsyncToolState
import com.example.viewmodel.DiscoverDareMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverDareScreen(
    uiState: AdaptiveToolsUiState,
    onBack: () -> Unit,
    onEnsureLoaded: () -> Unit,
    onSelectMode: (DiscoverDareMode) -> Unit,
    onGenerateDiscover: () -> Unit,
    onGenerateDare: () -> Unit,
    onCompleteDare: () -> Unit
) {
    LaunchedEffect(Unit) {
        onEnsureLoaded()
    }

    val isLight = isAdaptiveLightTheme()
    val semantic = LocalAdaptifyColors.current
    val accentColor = adaptiveAccentColor()
    val titleColor = adaptiveTitleColor()
    val subtitleColor = adaptiveSubtitleColor()
    val fieldColor = adaptiveFieldColor()
    val borderColor = adaptiveBorderColor()
    val surfaceColor = adaptiveSurfaceColor()
    val iconBadgeBg = adaptiveIconBadgeBg()
    val completedDareCardBg = if (isLight) Color(0xFFF0FDF4) else MaterialTheme.colorScheme.secondaryContainer
    val dareCompletedBannerBg = if (isLight) Color(0xFFDCFCE7) else semantic.successContainer
    val dareCompletedTextColor = if (isLight) Color(0xFF166534) else MaterialTheme.colorScheme.onSurface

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
                    title = "Discover & Dare",
                    subtitle = "Discover something interesting or challenge yourself with something fun!",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Mode Switcher
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdaptiveSelectChip(
                                label = "Discover",
                                icon = Icons.Filled.Explore,
                                selected = uiState.discoverDareMode == DiscoverDareMode.DISCOVER,
                                onClick = { onSelectMode(DiscoverDareMode.DISCOVER) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("mode_discover_chip")
                            )
                            AdaptiveSelectChip(
                                label = "Dare",
                                icon = Icons.Filled.Bolt,
                                selected = uiState.discoverDareMode == DiscoverDareMode.DARE,
                                onClick = { onSelectMode(DiscoverDareMode.DARE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("mode_dare_chip")
                            )
                        }
                    }

                    if (uiState.discoverDareMode == DiscoverDareMode.DISCOVER) {
                        when (val state = uiState.discoverState) {
                            is AsyncToolState.Loading, AsyncToolState.Idle -> {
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
                                                text = "Curating an intriguing discovery...",
                                                color = titleColor
                                            )
                                        }
                                    }
                                }
                            }

                            is AsyncToolState.Error -> {
                                item {
                                    AdaptiveCard(borderColor = MaterialTheme.colorScheme.error) {
                                        Text(state.message, color = titleColor)
                                        AdaptiveSecondaryButton("Try Again", onClick = onGenerateDiscover)
                                    }
                                }
                            }

                            is AsyncToolState.Success<DiscoverItemResponse> -> {
                                val item = state.data
                                if (state.isDemoMode) {
                                    item { AdaptiveNoticeBanner(notice = state.notice) }
                                }
                                item {
                                    AdaptiveCard {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            AdaptiveBadge(text = "Discover")
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = iconBadgeBg,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = item.interestingFact,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = titleColor,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                        Text(
                                            text = item.explanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = subtitleColor
                                        )
                                        if (!item.followUpQuestion.isNullOrBlank()) {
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
                                                        text = "Reflect for a moment",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accentColor
                                                    )
                                                    Text(
                                                        text = item.followUpQuestion,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = titleColor
                                                    )
                                                }
                                            }
                                        }

                                        AdaptivePrimaryButton(
                                            text = "Generate Another",
                                            onClick = onGenerateDiscover,
                                            icon = Icons.Filled.Refresh,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("discover_generate_another_button")
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        when (val state = uiState.dareState) {
                            is AsyncToolState.Loading, AsyncToolState.Idle -> {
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
                                                text = "Preparing a fun quick dare...",
                                                color = titleColor
                                            )
                                        }
                                    }
                                }
                            }

                            is AsyncToolState.Error -> {
                                item {
                                    AdaptiveCard(borderColor = MaterialTheme.colorScheme.error) {
                                        Text(state.message, color = titleColor)
                                        AdaptiveSecondaryButton("Try Again", onClick = onGenerateDare)
                                    }
                                }
                            }

                            is AsyncToolState.Success<DareItemResponse> -> {
                                val dare = state.data
                                if (state.isDemoMode) {
                                    item { AdaptiveNoticeBanner(notice = state.notice) }
                                }
                                val dareCardBg = if (uiState.currentDareCompleted) {
                                    completedDareCardBg
                                } else {
                                    surfaceColor
                                }

                                item {
                                    AdaptiveCard(
                                        containerColor = dareCardBg,
                                        borderColor = if (uiState.currentDareCompleted) semantic.success.copy(alpha = 0.55f) else borderColor
                                    ) {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                AdaptiveBadge(text = "${dare.estimatedMinutes} min")
                                                AdaptiveBadge(text = dare.difficultyLevel)
                                            }
                                            if (uiState.dareCompletedCount > 0) {
                                                Text(
                                                    text = "${uiState.dareCompletedCount} done",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = semantic.success
                                                )
                                            }
                                        }

                                        Text(
                                            text = dare.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Text(
                                            text = dare.instructions,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = subtitleColor
                                        )

                                        if (uiState.currentDareCompleted) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = dareCompletedBannerBg,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = null,
                                                        tint = semantic.success
                                                    )
                                                    Text(
                                                        text = "Dare completed! Quick spark unlocked.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = dareCompletedTextColor
                                                    )
                                                }
                                            }
                                        }

                                        AdaptiveResponsiveButtonRow(
                                            sideBySideMinWidth = 295.dp,
                                            firstWeight = 0.88f,
                                            secondWeight = 1.12f,
                                            firstButton = { btnModifier ->
                                                AdaptivePrimaryButton(
                                                    text = if (uiState.currentDareCompleted) "Completed!" else "Complete",
                                                    onClick = onCompleteDare,
                                                    enabled = !uiState.currentDareCompleted,
                                                    icon = Icons.Filled.CheckCircle,
                                                    modifier = btnModifier.testTag("dare_complete_button")
                                                )
                                            },
                                            secondButton = { btnModifier ->
                                                AdaptiveSecondaryButton(
                                                    text = "Generate Another",
                                                    onClick = onGenerateDare,
                                                    icon = Icons.Filled.Refresh,
                                                    modifier = btnModifier.testTag("dare_generate_another_button")
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}
