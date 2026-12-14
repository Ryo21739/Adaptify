package com.example.ui.routine

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.dao.RoutineWithDetails
import com.example.domain.model.CompletionStatus
import com.example.domain.model.FeaturedRoutineTemplate
import com.example.domain.model.RoutineVersionType
import com.example.domain.model.RoutinesTabFilter
import com.example.domain.model.SuggestedRoutineItem
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.viewmodel.RoutinesLibraryUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutinesScreen(
    uiState: RoutinesLibraryUiState,
    onSelectFilter: (RoutinesTabFilter) -> Unit,
    onSelectFeatured: (String) -> Unit,
    onOpenFeaturedDetails: (String) -> Unit,
    onAddFeaturedTemplate: (FeaturedRoutineTemplate) -> Unit,
    onStartFeaturedTemplate: (FeaturedRoutineTemplate) -> Unit,
    onAddSuggestedRoutine: (SuggestedRoutineItem) -> Unit,
    onStartSuggestedRoutine: (SuggestedRoutineItem) -> Unit,
    onOpenRoutine: (Long) -> Unit,
    onSetActiveToday: (Long) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onOpenAiBuilder: () -> Unit,
    onDismissFeedback: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val primaryRoutineToStart = uiState.allRoutines.firstOrNull { it.routine.isActiveToday }
        ?: uiState.allRoutines.firstOrNull()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 0. Routines Screen Header & Quick Start / Create Routine UI
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routines_screen_header")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Routines",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${uiState.allRoutines.size} saved • Start a flow or build a new one",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = OceanBluePrimary,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onOpenAiBuilder)
                                .testTag("routines_header_create_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Create new routine",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Create",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Quick Action Card: Start Routine or Create Routine
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routines_quick_actions_card")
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = OceanBluePrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (primaryRoutineToStart != null) "Ready to Start" else "Get Started",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = OceanBluePrimary
                                        )
                                        Text(
                                            text = primaryRoutineToStart?.routine?.name ?: uiState.selectedFeatured.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (primaryRoutineToStart != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = "${primaryRoutineToStart.routine.startTime} – ${primaryRoutineToStart.routine.endTime}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            AdaptifyResponsiveButtonRow(
                                sideBySideMinWidth = 285.dp,
                                firstButton = { btnModifier ->
                                    Button(
                                        onClick = {
                                            if (primaryRoutineToStart != null) {
                                                onSetActiveToday(primaryRoutineToStart.routine.id)
                                                onOpenRoutine(primaryRoutineToStart.routine.id)
                                            } else {
                                                onStartFeaturedTemplate(uiState.selectedFeatured)
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = OceanBluePrimary,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = AdaptifyCompactButtonContentPadding,
                                        modifier = btnModifier.testTag("routines_header_start_button")
                                    ) {
                                        AdaptifyActionButtonContent(
                                            text = "Start Routine",
                                            icon = Icons.Filled.PlayArrow,
                                            iconSize = 18.dp,
                                            iconSpacing = 6.dp
                                        )
                                    }
                                },
                                secondButton = { btnModifier ->
                                    OutlinedButton(
                                        onClick = onOpenAiBuilder,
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
                                        modifier = btnModifier.testTag("routines_header_create_card_button")
                                    ) {
                                        AdaptifyActionButtonContent(
                                            text = "Create Routine",
                                            icon = Icons.Filled.AutoAwesome,
                                            iconTint = OceanBluePrimary,
                                            iconSize = 17.dp,
                                            iconSpacing = 6.dp
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 1. Featured Routine Card (Top of Routines Screen)
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(animationSpec = tween(250)),
                    exit = fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeaturedRoutineHeroCard(
                            featured = uiState.selectedFeatured,
                            onOpenDetails = { onOpenFeaturedDetails(uiState.selectedFeatured.id) }
                        )

                        // Quick Featured Theme Switcher Strip
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(uiState.featuredRoutines, key = { it.id }) { featured ->
                                val selected = featured.id == uiState.selectedFeatured.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = when {
                                        selected -> OceanBluePrimary
                                        isLight -> PillSurfaceLight
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) OceanBluePrimary
                                        else if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectFeatured(featured.id) }
                                        .testTag("featured_theme_pill_${featured.id}")
                                ) {
                                    Text(
                                        text = featured.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = when {
                                            selected -> Color.White
                                            isLight -> NavyHeadingText
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Duplicate / Add feedback banner
            if (uiState.actionFeedback != null) {
                item {
                    ActionFeedbackBanner(
                        feedback = uiState.actionFeedback,
                        onOpenRoutine = uiState.actionFeedback.routineId?.let { id ->
                            { onOpenRoutine(id) }
                        },
                        onDismiss = onDismissFeedback
                    )
                }
            }

            // 2. Routines Filter Tabs: All, Today, Upcoming, Completed, Discover, Presets
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.testTag("routines_filter_row")
                ) {
                    items(RoutinesTabFilter.entries) { filter ->
                        val selected = uiState.selectedFilter == filter
                        val count = uiState.filterCounts[filter] ?: 0
                        val label = when (filter) {
                            RoutinesTabFilter.DISCOVER, RoutinesTabFilter.PRESETS -> filter.label
                            else -> "${filter.label} ($count)"
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when {
                                selected -> OceanBluePrimary
                                isLight -> SoftCardBg
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) OceanBluePrimary
                                else if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shadowElevation = if (selected && isLight) 2.dp else 0.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectFilter(filter) }
                                .testTag("routines_filter_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    selected -> Color.White
                                    isLight -> NavyHeadingText
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            when (uiState.selectedFilter) {
                RoutinesTabFilter.DISCOVER -> {
                    item {
                        SectionHeader(
                            title = "Discover Routines",
                            subtitle = "Dynamic suggestions tailored around ${uiState.selectedFeatured.title}",
                            actionLabel = "Details",
                            onActionClick = { onOpenFeaturedDetails(uiState.selectedFeatured.id) }
                        )
                    }

                    // Dynamic Suggested Routines for the selected Featured Routine
                    items(uiState.selectedFeaturedSuggestions, key = { "disc_${it.id}" }) { suggestion ->
                        val isAdded = suggestion.title.trim().lowercase(Locale.ROOT) in uiState.existingRoutineTitlesLower
                        DiscoverSuggestedCard(
                            item = suggestion,
                            isAdded = isAdded,
                            onAdd = { onAddSuggestedRoutine(suggestion) },
                            onStart = { onStartSuggestedRoutine(suggestion) }
                        )
                    }

                    item {
                        SectionHeader(
                            title = "Featured Collections",
                            subtitle = "Tap Details to explore suggested sub-routines for each theme",
                            actionLabel = "Presets",
                            onActionClick = { onSelectFilter(RoutinesTabFilter.PRESETS) }
                        )
                    }

                    items(uiState.featuredRoutines, key = { "col_${it.id}" }) { featured ->
                        val isAdded = featured.title.trim().lowercase(Locale.ROOT) in uiState.existingRoutineTitlesLower
                        TemplatePresetCard(
                            template = featured,
                            isAdded = isAdded,
                            primaryButtonLabel = "Start",
                            onOpenDetails = { onOpenFeaturedDetails(featured.id) },
                            onAdd = { onAddFeaturedTemplate(featured) },
                            onStart = { onStartFeaturedTemplate(featured) }
                        )
                    }
                }

                RoutinesTabFilter.PRESETS -> {
                    item {
                        SectionHeader(
                            title = "Preset Routines",
                            subtitle = "Ready-to-use adaptive templates with Normal, Shorter & Minimum flows",
                            actionLabel = "AI Builder",
                            onActionClick = onOpenAiBuilder
                        )
                    }

                    items(uiState.presetRoutines, key = { "preset_${it.id}" }) { preset ->
                        val isAdded = preset.title.trim().lowercase(Locale.ROOT) in uiState.existingRoutineTitlesLower
                        TemplatePresetCard(
                            template = preset,
                            isAdded = isAdded,
                            primaryButtonLabel = "Use Preset",
                            onOpenDetails = { onOpenFeaturedDetails(preset.id) },
                            onAdd = { onAddFeaturedTemplate(preset) },
                            onStart = { onStartFeaturedTemplate(preset) }
                        )
                    }
                }

                RoutinesTabFilter.ALL,
                RoutinesTabFilter.TODAY,
                RoutinesTabFilter.UPCOMING,
                RoutinesTabFilter.COMPLETED -> {
                    val headerTitle = when (uiState.selectedFilter) {
                        RoutinesTabFilter.ALL -> "My Flexible Routines"
                        RoutinesTabFilter.TODAY -> "Today's Routines"
                        RoutinesTabFilter.UPCOMING -> "Upcoming Routines"
                        RoutinesTabFilter.COMPLETED -> "Completed Routines"
                        else -> "My Flexible Routines"
                    }
                    item {
                        SectionHeader(
                            title = headerTitle,
                            subtitle = "Each routine adapts across Normal, Shorter, and Minimum versions",
                            actionLabel = "AI Builder",
                            onActionClick = onOpenAiBuilder
                        )
                    }

                    if (uiState.filteredRoutines.isEmpty()) {
                        item {
                            FilteredEmptyStateCard(
                                filter = uiState.selectedFilter,
                                onViewAll = { onSelectFilter(RoutinesTabFilter.ALL) },
                                onExplorePresets = { onSelectFilter(RoutinesTabFilter.PRESETS) },
                                onOpenAiBuilder = onOpenAiBuilder
                            )
                        }
                    } else {
                        items(uiState.filteredRoutines, key = { it.routine.id }) { details ->
                            PersonalRoutineCard(
                                details = details,
                                canDelete = uiState.allRoutines.size > 1,
                                onOpenRoutine = { onOpenRoutine(details.routine.id) },
                                onSetActiveToday = { onSetActiveToday(details.routine.id) },
                                onDeleteRoutine = { onDeleteRoutine(details.routine.id) }
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenAiBuilder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("routines_open_builder_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OceanBluePrimary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Build New Routine with AI",
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalRoutineCard(
    details: RoutineWithDetails,
    canDelete: Boolean,
    onOpenRoutine: () -> Unit,
    onSetActiveToday: () -> Unit,
    onDeleteRoutine: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val r = details.routine
    val activeVer = RoutineVersionType.fromString(r.activeVersionType)
    val normalDur = details.versions.firstOrNull { it.versionType == "NORMAL" }?.totalDurationMinutes ?: 0
    val shorterDur = details.versions.firstOrNull { it.versionType == "SHORTER" }?.totalDurationMinutes ?: 0
    val minDur = details.versions.firstOrNull { it.versionType == "MINIMUM" }?.totalDurationMinutes ?: 0

    val activeActs = details.activities.filter { it.versionType == activeVer.name }
    val doneCount = activeActs.count { CompletionStatus.fromString(it.status).isDone }
    val totalCount = activeActs.size
    val allDone = totalCount > 0 && doneCount == totalCount

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenRoutine)
            .testTag("routine_library_card_${r.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (r.isActiveToday) 2.dp else 1.dp)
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = r.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (r.isActiveToday) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "Active Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OceanBluePrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (totalCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (allDone) OceanBluePrimary
                                else if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (!allDone) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                            ) {
                                Text(
                                    text = if (allDone) "Completed" else "$doneCount/$totalCount done",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (allDone) Color.White else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = r.goal,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDeleteRoutine) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete routine",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${r.startTime} – ${r.endTime} • Active mode: ${activeVer.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VersionDurationPill("Normal", normalDur, activeVer == RoutineVersionType.NORMAL)
                VersionDurationPill("Shorter", shorterDur, activeVer == RoutineVersionType.SHORTER)
                VersionDurationPill("Minimum", minDur, activeVer == RoutineVersionType.MINIMUM)
            }

            if (!r.isActiveToday) {
                AdaptifyResponsiveButtonRow(
                    sideBySideMinWidth = 305.dp,
                    firstWeight = 1.15f,
                    secondWeight = 0.85f,
                    firstButton = { btnModifier ->
                        OutlinedButton(
                            onClick = onOpenRoutine,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            modifier = btnModifier
                        ) {
                            AdaptifyActionButtonContent(text = "Customize & Simulate")
                        }
                    },
                    secondButton = { btnModifier ->
                        Button(
                            onClick = onSetActiveToday,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBluePrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            modifier = btnModifier
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Use Today",
                                icon = Icons.Filled.CheckCircle,
                                iconSize = 16.dp,
                                iconSpacing = 5.dp
                            )
                        }
                    }
                )
            } else {
                OutlinedButton(
                    onClick = onOpenRoutine,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                        contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = AdaptifyButtonContentPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    AdaptifyActionButtonContent(text = "Customize & Simulate")
                }
            }
        }
    }
}

@Composable
private fun DiscoverSuggestedCard(
    item: SuggestedRoutineItem,
    isAdded: Boolean,
    onAdd: () -> Unit,
    onStart: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("discover_suggested_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 88.dp, height = 100.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = item.themeVisual.drawableRes()),
                    contentDescription = "${item.title} preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x22041226), Color(0xBB041226))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xAA08203E),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "${item.durationMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = item.categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OceanBluePrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                AdaptifyResponsiveButtonRow(
                    sideBySideMinWidth = 185.dp,
                    horizontalSpacing = 8.dp,
                    verticalSpacing = 6.dp,
                    firstButton = { btnModifier ->
                        OutlinedButton(
                            onClick = onAdd,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isAdded) OceanBluePrimary
                                else if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                contentColor = if (isAdded) OceanBluePrimary else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = btnModifier
                        ) {
                            AdaptifyActionButtonContent(
                                text = if (isAdded) "Added" else "Add",
                                icon = if (isAdded) Icons.Filled.Check else Icons.Filled.Add,
                                iconSize = 14.dp,
                                iconSpacing = 4.dp,
                                textStyle = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
                                maxLines = 1
                            )
                        }
                    },
                    secondButton = { btnModifier ->
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBluePrimary,
                                contentColor = Color.White
                            ),
                            modifier = btnModifier
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Start",
                                icon = Icons.Filled.PlayArrow,
                                iconSize = 15.dp,
                                iconSpacing = 4.dp,
                                textStyle = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
                                maxLines = 1
                            )
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplatePresetCard(
    template: FeaturedRoutineTemplate,
    isAdded: Boolean,
    primaryButtonLabel: String,
    onOpenDetails: () -> Unit,
    onAdd: () -> Unit,
    onStart: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .testTag("preset_card_${template.id}")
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
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = template.categoryMode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = OceanBluePrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${template.durationBadge} • ${template.timeRangeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                IconButton(
                    onClick = onOpenDetails
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "View suggested routines for ${template.title}",
                        tint = OceanBluePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = template.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = template.description,
                style = MaterialTheme.typography.bodySmall,
                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VersionDurationPill("Normal", template.durationMinutes, selected = false)
                VersionDurationPill("Shorter", (template.durationMinutes * 0.55f).toInt().coerceAtLeast(25), selected = false)
                VersionDurationPill("Minimum", 15, selected = false)
            }

            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val effectiveWidth = maxWidth / fontScale
                if (effectiveWidth >= 325.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onOpenDetails,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                        ) {
                            AdaptifyActionButtonContent(text = "Details", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onAdd,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            border = BorderStroke(
                                1.dp,
                                if (isAdded) OceanBluePrimary
                                else if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                contentColor = if (isAdded) OceanBluePrimary else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                        ) {
                            AdaptifyActionButtonContent(
                                text = if (isAdded) "Added" else "Add",
                                icon = if (isAdded) Icons.Filled.Check else Icons.Filled.Add,
                                iconSize = 15.dp,
                                iconSpacing = 4.dp,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBluePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                        ) {
                            AdaptifyActionButtonContent(text = primaryButtonLabel, maxLines = 1)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdaptifyResponsiveButtonRow(
                            sideBySideMinWidth = 210.dp,
                            horizontalSpacing = 8.dp,
                            firstButton = { btnModifier ->
                                OutlinedButton(
                                    onClick = onOpenDetails,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                    border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                        contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = btnModifier
                                ) {
                                    AdaptifyActionButtonContent(text = "Details", maxLines = 1)
                                }
                            },
                            secondButton = { btnModifier ->
                                OutlinedButton(
                                    onClick = onAdd,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = AdaptifyCompactButtonContentPadding,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAdded) OceanBluePrimary
                                        else if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                        contentColor = if (isAdded) OceanBluePrimary else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = btnModifier
                                ) {
                                    AdaptifyActionButtonContent(
                                        text = if (isAdded) "Added" else "Add",
                                        icon = if (isAdded) Icons.Filled.Check else Icons.Filled.Add,
                                        iconSize = 15.dp,
                                        iconSpacing = 4.dp,
                                        maxLines = 1
                                    )
                                }
                            }
                        )
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = AdaptifyButtonContentPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBluePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            AdaptifyActionButtonContent(text = primaryButtonLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilteredEmptyStateCard(
    filter: RoutinesTabFilter,
    onViewAll: () -> Unit,
    onExplorePresets: () -> Unit,
    onOpenAiBuilder: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val title: String
    val body: String
    val primaryLabel: String
    val primaryAction: () -> Unit

    when (filter) {
        RoutinesTabFilter.COMPLETED -> {
            title = "No completed routines yet today"
            body = "Check off activities inside Today's Timeline or a routine's details screen to see completed routines here."
            primaryLabel = "View All Routines"
            primaryAction = onViewAll
        }
        RoutinesTabFilter.TODAY -> {
            title = "Nothing scheduled for today"
            body = "Pick an adaptive preset or build a flexible routine suited to today's schedule."
            primaryLabel = "Browse Presets"
            primaryAction = onExplorePresets
        }
        RoutinesTabFilter.UPCOMING -> {
            title = "All caught up!"
            body = "Every scheduled block is completed. Explore Discover or build a new routine whenever you're ready."
            primaryLabel = "Explore Presets"
            primaryAction = onExplorePresets
        }
        else -> {
            title = "No routines yet"
            body = "Use the AI Routine Builder or Presets to create a realistic routine with Normal, Shorter, and Minimum versions."
            primaryLabel = "Create Routine"
            primaryAction = onOpenAiBuilder
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)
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
                tint = OceanBluePrimary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = primaryAction,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OceanBluePrimary, contentColor = Color.White)
            ) {
                Text(primaryLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun VersionDurationPill(label: String, minutes: Int, selected: Boolean) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            selected -> OceanBluePrimary
            isLight -> PillSurfaceLight
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (!selected && isLight) BorderStroke(1.dp, BorderIceBlue) else null
    ) {
        Text(
            text = "$label: ${minutes}m",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = when {
                selected -> Color.White
                isLight -> NavyHeadingText
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
