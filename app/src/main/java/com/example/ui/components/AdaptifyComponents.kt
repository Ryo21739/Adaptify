package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entity.RoutineActivityEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.CompletionStatus
import com.example.domain.model.EnergyLevel
import com.example.domain.usecase.DailyTrendPoint
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.ButtonSecondaryBg
import com.example.ui.theme.CompletedTileBlue
import com.example.ui.theme.LocalAdaptifyColors
import com.example.ui.theme.MetaSlateText
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SoftFieldBg
import com.example.ui.theme.SurfaceFrostedWhite

val AdaptifyButtonContentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
val AdaptifyCompactButtonContentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)

@Composable
fun AdaptifyResponsiveButtonRow(
    modifier: Modifier = Modifier,
    sideBySideMinWidth: Dp = 276.dp,
    horizontalSpacing: Dp = 10.dp,
    verticalSpacing: Dp = 8.dp,
    firstWeight: Float = 1f,
    secondWeight: Float = 1f,
    firstButton: @Composable (Modifier) -> Unit,
    secondButton: @Composable (Modifier) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val effectiveWidth = maxWidth / fontScale
        if (effectiveWidth >= sideBySideMinWidth) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                firstButton(
                    Modifier
                        .weight(firstWeight)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                )
                secondButton(
                    Modifier
                        .weight(secondWeight)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing)
            ) {
                firstButton(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                )
                secondButton(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                )
            }
        }
    }
}

@Composable
fun AdaptifyActionButtonContent(
    text: String,
    icon: ImageVector? = null,
    iconTint: Color = LocalContentColor.current,
    iconSize: Dp = 17.dp,
    iconSpacing: Dp = 6.dp,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp),
    fontWeight: FontWeight = FontWeight.SemiBold,
    maxLines: Int = 2
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(iconSpacing, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
        Text(
            text = text,
            style = textStyle,
            fontWeight = fontWeight,
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(22.dp),
    containerColor: Color = LocalAdaptifyColors.current.glassCardBackground,
    borderColor: Color = LocalAdaptifyColors.current.glassBorder,
    content: @Composable () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 2.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!isLight) {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
fun DemoModeNoticeBanner(
    notice: String? = null,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("demo_mode_notice"),
        shape = RoundedCornerShape(14.dp),
        color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = "Demo mode notice",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = notice ?: stringResource(R.string.demo_mode_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun LiveGeminiStatusBanner(
    modifier: Modifier = Modifier
) {
    val semantic = LocalAdaptifyColors.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_gemini_notice"),
        shape = RoundedCornerShape(14.dp),
        color = if (isLight) semantic.successContainer else semantic.successContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, semantic.success.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Live Gemini AI active",
                tint = semantic.success,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Live Gemini AI active via Firebase AI Logic & App Check (structured JSON + schedule validation).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnergySelectorRow(
    selected: EnergyLevel,
    onSelect: (EnergyLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        EnergyLevel.entries.forEach { level ->
            val isSelected = level == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(level) },
                label = {
                    Text(
                        text = level.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("energy_chip_${level.name.lowercase()}"),
                shape = RoundedCornerShape(14.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outline,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun CategoryPill(category: ActivityCategory) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val bgColor = if (isLight) PillSurfaceLight else when (category) {
        ActivityCategory.STUDY -> MaterialTheme.colorScheme.primaryContainer
        ActivityCategory.WORK -> MaterialTheme.colorScheme.secondaryContainer
        ActivityCategory.FITNESS -> LocalAdaptifyColors.current.successContainer
        ActivityCategory.RELAXATION -> MaterialTheme.colorScheme.tertiaryContainer
        ActivityCategory.HOUSEHOLD -> MaterialTheme.colorScheme.surfaceVariant
        ActivityCategory.PERSONAL -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    }
    val textColor = if (isLight) OceanBluePrimary else when (category) {
        ActivityCategory.STUDY -> MaterialTheme.colorScheme.onPrimaryContainer
        ActivityCategory.WORK -> MaterialTheme.colorScheme.onSecondaryContainer
        ActivityCategory.FITNESS -> LocalAdaptifyColors.current.success
        ActivityCategory.RELAXATION -> MaterialTheme.colorScheme.onTertiaryContainer
        ActivityCategory.HOUSEHOLD -> MaterialTheme.colorScheme.onSurfaceVariant
        ActivityCategory.PERSONAL -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = if (isLight) BorderStroke(1.dp, BorderIceBlue) else null
    ) {
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PriorityPill(priority: ActivityPriority) {
    val semantic = LocalAdaptifyColors.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val (bg, fg) = when (priority) {
        ActivityPriority.HIGH -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
        ActivityPriority.MEDIUM -> semantic.warningContainer to semantic.warning
        ActivityPriority.LOW -> if (isLight) ButtonSecondaryBg to SlateMutedText else MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = "${priority.label} Priority",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ProgressRing(
    fraction: Float,
    size: Dp = 76.dp,
    strokeWidth: Dp = 8.dp,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    centerLabel: String? = null
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500),
        label = "ring_progress"
    )
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = centerLabel ?: "${(animated * 100).toInt()}%",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isLight) NavyHeadingText else progressColor
        )
    }
}

@Composable
fun ReferenceMetricRing(
    percentage: Int,
    label: String,
    ringColor: Color,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(62.dp)) {
            Canvas(modifier = Modifier.size(62.dp)) {
                val strokePx = 4.5.dp.toPx()
                drawArc(
                    color = if (isLight) BorderIceBlue else Color(0x336495AE),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * (percentage / 100f).coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "$percentage%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ReferenceAiCoachCard(
    coachName: String = "RecoveryCoach",
    message: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLight) SoftCardBg else Color(0xFF063B6A)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isLight) BorderIceBlue else Color(0xFF8B5CF6).copy(alpha = 0.65f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isLight) OceanBluePrimary else Color(0xFF281C4F),
                    border = if (isLight) null else BorderStroke(1.dp, Color(0xFF8B5CF6)),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (isLight) Color.White else Color(0xFFC4B5FD),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "Chat to $coachName",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isLight) NavyHeadingText else Color(0xFFEADBFF)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (isLight) SlateMutedText else Color(0xFFB5CDDA)
            )
        }
    }
}

@Composable
fun ActivityTimelineCard(
    activity: RoutineActivityEntity,
    onToggleComplete: () -> Unit,
    onSkip: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val status = CompletionStatus.fromString(activity.status)
    val category = ActivityCategory.fromString(activity.category)
    val priority = ActivityPriority.fromString(activity.priority)
    val semantic = LocalAdaptifyColors.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    val cardColor = when (status) {
        CompletionStatus.COMPLETED_NORMAL,
        CompletionStatus.COMPLETED_MINIMUM -> if (isLight) SoftCardBg else semantic.successContainer.copy(alpha = 0.35f)
        CompletionStatus.SKIPPED -> if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        CompletionStatus.PENDING -> if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier
            )
            .testTag("activity_card_${activity.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else semantic.glassBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (status == CompletionStatus.PENDING) 1.dp else 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Rounded-square completion checkbox matching screenshot
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_complete_${activity.id}")
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleComplete)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    status.isDone -> if (isLight) CompletedTileBlue else semantic.success
                                    isLight -> SoftFieldBg
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .border(
                                width = if (status.isDone) 0.dp else 1.5.dp,
                                color = if (status.isDone) Color.Transparent else if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        if (status.isDone) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Mark pending",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val statusTag = when (status) {
                        CompletionStatus.COMPLETED_MINIMUM -> "Minimum done"
                        CompletionStatus.COMPLETED_NORMAL -> "Done"
                        CompletionStatus.SKIPPED -> "Skipped"
                        CompletionStatus.PENDING -> "Next up"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (status == CompletionStatus.PENDING) {
                            Text(
                                text = statusTag,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${activity.startTime} - ${activity.endTime} · ${activity.durationMinutes} min · ${priority.label} · ${category.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLight) MetaSlateText else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    if (status != CompletionStatus.PENDING) {
                        Text(
                            text = statusTag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (status.isDone) {
                                if (isLight) OceanBluePrimary else semantic.success
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (status.isDone || status == CompletionStatus.SKIPPED) TextDecoration.LineThrough else null,
                        color = if (status.isDone || status == CompletionStatus.SKIPPED) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val summaryText = activity.description.ifBlank { activity.instructions }
                    if (summaryText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (expanded) 4 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isLight) ButtonSecondaryBg else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onSkip)
                        .testTag("skip_button_${activity.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Skip activity",
                            tint = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (status == CompletionStatus.SKIPPED) "Undo skip" else "Skip",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { expanded = !expanded }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isLight) ButtonSecondaryBg else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle instructions",
                                tint = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CategoryPill(category)
                        PriorityPill(priority)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tip: ${activity.instructions.ifBlank { "Take this block one step at a time." }}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyCompletionChart(
    points: List<DailyTrendPoint>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val skippedColor = MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val maxCount = (points.maxOfOrNull { it.totalLogged } ?: 1).coerceAtLeast(3)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val barSlotWidth = size.width / points.size
            val barWidth = (barSlotWidth * 0.48f).coerceAtMost(36.dp.toPx())
            val maxBarHeight = size.height - 10.dp.toPx()

            points.forEachIndexed { idx, pt ->
                val x = idx * barSlotWidth + (barSlotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 6.dp.toPx()),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )

                val normalH = (pt.completedCount.toFloat() / maxCount) * maxBarHeight
                val minH = (pt.minimumCount.toFloat() / maxCount) * maxBarHeight
                val skipH = (pt.skippedCount.toFloat() / maxCount) * maxBarHeight

                var currentBottom = size.height - 4.dp.toPx()
                if (normalH > 0f) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(x, currentBottom - normalH),
                        size = Size(barWidth, normalH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    currentBottom -= normalH
                }
                if (minH > 0f) {
                    drawRoundRect(
                        color = secondary,
                        topLeft = Offset(x, currentBottom - minH),
                        size = Size(barWidth, minH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    currentBottom -= minH
                }
                if (skipH > 0f) {
                    drawRoundRect(
                        color = skippedColor,
                        topLeft = Offset(x, currentBottom - skipH),
                        size = Size(barWidth, skipH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pt.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${pt.completedCount + pt.minimumCount}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = primary, label = "Normal")
            LegendDot(color = secondary, label = "Minimum")
            LegendDot(color = skippedColor, label = "Skipped")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onActionClick)
                    .minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}
