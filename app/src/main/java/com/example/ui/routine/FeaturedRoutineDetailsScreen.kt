package com.example.ui.routine

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.DynamicSuggestedRoutineEngine
import com.example.domain.model.FeaturedRoutineTemplate
import com.example.domain.model.SuggestedRoutineItem
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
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
import com.example.viewmodel.RoutineActionFeedback
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeaturedRoutineDetailsScreen(
    featured: FeaturedRoutineTemplate,
    existingTitlesLower: Set<String>,
    actionFeedback: RoutineActionFeedback?,
    onBack: () -> Unit,
    onAddFeaturedRoutine: (FeaturedRoutineTemplate) -> Unit,
    onStartFeaturedRoutine: (FeaturedRoutineTemplate) -> Unit,
    onAddSuggestedRoutine: (SuggestedRoutineItem) -> Unit,
    onStartSuggestedRoutine: (SuggestedRoutineItem) -> Unit,
    onOpenRoutineById: (Long) -> Unit,
    onDismissFeedback: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val suggestions = remember(featured.id, featured.title, featured.categoryMode, featured.purpose) {
        DynamicSuggestedRoutineEngine.generateForFeatured(featured)
    }
    val includedActivities = remember(featured.id, featured.title, featured.startTime) {
        DynamicSuggestedRoutineEngine.buildRoutineBundleFromTemplate(featured).normalActivities
    }
    val benefitsList = remember(featured.id, featured.benefits, featured.purpose) {
        featured.benefits.ifEmpty {
            listOf(
                featured.purpose,
                "Adapts smoothly across Normal, Shorter, and Minimum Effort versions",
                "Balances focus blocks with realistic breathing room"
            )
        }
    }
    val featuredAlreadyAdded = featured.title.trim().lowercase(Locale.ROOT) in existingTitlesLower

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Routine Details",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isLight) SurfaceFrostedWhite else MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("featured_details_back_button")
                    ) {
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
                // Action feedback banner (added confirmation or duplicate prevention notice)
                if (actionFeedback != null) {
                    item {
                        ActionFeedbackBanner(
                            feedback = actionFeedback,
                            onOpenRoutine = actionFeedback.routineId?.let { id ->
                                { onOpenRoutineById(id) }
                            },
                            onDismiss = onDismissFeedback
                        )
                    }
                }

                // Hero overview card for the selected Featured Routine
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = if (isLight) 2.dp else 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = featured.themeVisual.drawableRes()),
                                    contentDescription = "${featured.title} header visual",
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
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0x99092242),
                                            border = BorderStroke(1.dp, Color(0x66B5CDDA))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Schedule,
                                                    contentDescription = null,
                                                    tint = Color(0xFFB5CDDA),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = featured.durationBadge,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0x66FFFFFF),
                                            border = BorderStroke(1.dp, Color(0x44FFFFFF))
                                        ) {
                                            Text(
                                                text = featured.categoryMode,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = featured.timeRangeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFCDE2F6),
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = featured.title,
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
                                    text = featured.description.ifBlank { featured.purpose },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                AdaptifyResponsiveButtonRow(
                                    sideBySideMinWidth = 305.dp,
                                    firstWeight = 1.18f,
                                    secondWeight = 0.82f,
                                    firstButton = { btnModifier ->
                                        OutlinedButton(
                                            onClick = { onAddFeaturedRoutine(featured) },
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (featuredAlreadyAdded) OceanBluePrimary
                                                else if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                                            ),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                                contentColor = if (featuredAlreadyAdded) OceanBluePrimary
                                                else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                            ),
                                            contentPadding = AdaptifyCompactButtonContentPadding,
                                            modifier = btnModifier.testTag("add_featured_routine_button")
                                        ) {
                                            AdaptifyActionButtonContent(
                                                text = if (featuredAlreadyAdded) "Added" else "Add to My Routines",
                                                icon = if (featuredAlreadyAdded) Icons.Filled.Check else Icons.Filled.Add,
                                                iconSize = 16.dp,
                                                iconSpacing = 5.dp,
                                                textStyle = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp)
                                            )
                                        }
                                    },
                                    secondButton = { btnModifier ->
                                        Button(
                                            onClick = { onStartFeaturedRoutine(featured) },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = OceanBluePrimary,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = AdaptifyCompactButtonContentPadding,
                                            modifier = btnModifier.testTag("start_featured_routine_button")
                                        ) {
                                            AdaptifyActionButtonContent(
                                                text = "Start Now",
                                                icon = Icons.Filled.PlayArrow,
                                                iconSize = 18.dp,
                                                iconSpacing = 4.dp,
                                                textStyle = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Benefits & Purpose card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("featured_benefits_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = OceanBluePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Purpose & Benefits",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = featured.purpose,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            benefitsList.forEach { benefit ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = OceanBluePrimary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(15.dp)
                                    )
                                    Text(
                                        text = benefit,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Included Activities & Steps
                if (includedActivities.isNotEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FormatListNumbered,
                                contentDescription = null,
                                tint = OceanBluePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Activities & Steps Included",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    itemsIndexed(includedActivities, key = { idx, step -> "${featured.id}_step_$idx" }) { idx, step ->
                        IncludedStepPreviewCard(
                            stepNumber = idx + 1,
                            step = step,
                            isLight = isLight
                        )
                    }
                }

                // Section header for dynamic Suggested Routines
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = OceanBluePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Suggested Routines",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "Tailored dynamically for ${featured.title} (${featured.categoryMode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(suggestions, key = { it.id }) { suggestion ->
                    val isAdded = suggestion.title.trim().lowercase(Locale.ROOT) in existingTitlesLower
                    SuggestedRoutineDetailCard(
                        item = suggestion,
                        isAdded = isAdded,
                        onAdd = { onAddSuggestedRoutine(suggestion) },
                        onStart = { onStartSuggestedRoutine(suggestion) }
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SuggestedRoutineDetailCard(
    item: SuggestedRoutineItem,
    isAdded: Boolean,
    onAdd: () -> Unit,
    onStart: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("suggested_routine_card_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            ) {
                Image(
                    painter = painterResource(id = item.themeVisual.drawableRes()),
                    contentDescription = "${item.title} visual",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x33041226),
                                    Color(0xD8041226)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xAA08203E),
                        border = BorderStroke(1.dp, Color(0x66B5CDDA))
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
                                text = "${item.durationMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x881976B8),
                        border = BorderStroke(1.dp, Color(0x66D0E6F7))
                    ) {
                        Text(
                            text = item.categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = item.reason,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary
                )

                AdaptifyResponsiveButtonRow(
                    modifier = Modifier.padding(top = 4.dp),
                    sideBySideMinWidth = 285.dp,
                    firstButton = { btnModifier ->
                        OutlinedButton(
                            onClick = onAdd,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isAdded) OceanBluePrimary
                                else if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isLight) PillSurfaceLight
                                else if (isAdded) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                contentColor = if (isAdded) {
                                    if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary
                                } else if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            modifier = btnModifier.testTag("add_suggested_${item.id}")
                        ) {
                            AdaptifyActionButtonContent(
                                text = if (isAdded) "Added" else "Add Routine",
                                icon = if (isAdded) Icons.Filled.CheckCircle else Icons.Filled.Add,
                                iconSize = 16.dp,
                                iconSpacing = 5.dp,
                                textStyle = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp)
                            )
                        }
                    },
                    secondButton = { btnModifier ->
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBluePrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = AdaptifyCompactButtonContentPadding,
                            modifier = btnModifier.testTag("start_suggested_${item.id}")
                        ) {
                            AdaptifyActionButtonContent(
                                text = "Start Routine",
                                icon = Icons.Filled.PlayArrow,
                                iconSize = 17.dp,
                                iconSpacing = 4.dp,
                                textStyle = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ActionFeedbackBanner(
    feedback: RoutineActionFeedback,
    onOpenRoutine: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val semantic = LocalAdaptifyColors.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut()
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (feedback.isDuplicate) semantic.warningContainer
            else if (isLight) PillSurfaceLight else semantic.successContainer,
            border = BorderStroke(
                1.dp,
                if (feedback.isDuplicate) semantic.warning.copy(alpha = 0.45f)
                else OceanBluePrimary.copy(alpha = 0.35f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("routine_action_feedback_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (feedback.isDuplicate) semantic.warning else OceanBluePrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = feedback.message,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (isLight) NavyHeadingText else Color.White,
                    modifier = Modifier.weight(1f)
                )
                if (onOpenRoutine != null) {
                    TextButton(onClick = onOpenRoutine) {
                        Text("Open", color = OceanBluePrimary, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss notification",
                        tint = if (isLight) SlateMutedText else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun IncludedStepPreviewCard(
    stepNumber: Int,
    step: RoutineActivityEntity,
    isLight: Boolean
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("featured_included_step_$stepNumber")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, OceanBluePrimary.copy(alpha = 0.35f)),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = OceanBluePrimary
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isLight) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${step.durationMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OceanBluePrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "${ActivityCategory.fromString(step.category).label} • ${ActivityPriority.fromString(step.priority).label} priority • ${step.startTime}–${step.endTime}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = step.instructions.ifBlank { step.description },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLight) NavyHeadingText.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
