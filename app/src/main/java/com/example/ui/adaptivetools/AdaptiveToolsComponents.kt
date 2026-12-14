package com.example.ui.adaptivetools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BlueGrayText
import com.example.ui.theme.BrightBlueAccent
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.IconBadgeBg
import com.example.ui.theme.PaleBlueBgBottom
import com.example.ui.theme.PaleBlueBgMid
import com.example.ui.theme.PaleBlueBgTop
import com.example.ui.theme.QuickChipBg
import com.example.ui.theme.QuickChipSelectedBg
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SoftFieldBg
import com.example.ui.theme.SubtleBlueBorder
import com.example.viewmodel.ActiveTimedActivity

@Composable
fun isAdaptiveLightTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

@Composable
fun adaptiveSurfaceColor(): Color =
    if (isAdaptiveLightTheme()) SoftCardBg else MaterialTheme.colorScheme.surface

@Composable
fun adaptiveFieldColor(): Color =
    if (isAdaptiveLightTheme()) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant

@Composable
fun adaptiveChipBg(): Color =
    if (isAdaptiveLightTheme()) QuickChipBg else MaterialTheme.colorScheme.surfaceVariant

@Composable
fun adaptiveChipSelectedBg(): Color =
    if (isAdaptiveLightTheme()) QuickChipSelectedBg else MaterialTheme.colorScheme.primaryContainer

@Composable
fun adaptiveIconBadgeBg(): Color =
    if (isAdaptiveLightTheme()) IconBadgeBg else MaterialTheme.colorScheme.primaryContainer

@Composable
fun adaptiveBorderColor(): Color =
    if (isAdaptiveLightTheme()) SubtleBlueBorder else MaterialTheme.colorScheme.outlineVariant

@Composable
fun adaptiveTitleColor(): Color =
    if (isAdaptiveLightTheme()) DeepNavyText else MaterialTheme.colorScheme.onSurface

@Composable
fun adaptiveSubtitleColor(): Color =
    if (isAdaptiveLightTheme()) BlueGrayText else MaterialTheme.colorScheme.onSurfaceVariant

@Composable
fun adaptiveAccentColor(): Color =
    if (isAdaptiveLightTheme()) BrightBlueAccent else MaterialTheme.colorScheme.primary

@Composable
fun AdaptiveLightBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColors = if (isAdaptiveLightTheme()) {
        listOf(PaleBlueBgTop, PaleBlueBgMid, PaleBlueBgBottom)
    } else {
        listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.background
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = bgColors))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        content = content
    )
}

@Composable
fun AdaptiveTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val surfaceColor = adaptiveSurfaceColor()
    val borderColor = adaptiveBorderColor()
    val titleColor = adaptiveTitleColor()
    val subtitleColor = adaptiveSubtitleColor()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = surfaceColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 2.dp
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("adaptive_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = titleColor
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun AdaptiveCard(
    modifier: Modifier = Modifier,
    containerColor: Color = adaptiveSurfaceColor(),
    borderColor: Color = adaptiveBorderColor(),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun AdaptiveNoticeBanner(
    notice: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("adaptive_demo_notice"),
        shape = RoundedCornerShape(14.dp),
        color = adaptiveChipBg(),
        border = BorderStroke(1.dp, adaptiveBorderColor())
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = "Sample mode notice",
                tint = adaptiveAccentColor(),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = notice ?: "Sample AI Mode — Firebase AI Logic is required for live Gemini responses.",
                style = MaterialTheme.typography.bodySmall,
                color = adaptiveTitleColor()
            )
        }
    }
}

@Composable
fun AdaptiveBadge(
    text: String,
    backgroundColor: Color = adaptiveChipSelectedBg(),
    textColor: Color = adaptiveAccentColor()
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AdaptiveSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val accent = adaptiveAccentColor()
    val unselectedBg = adaptiveFieldColor()
    val border = adaptiveBorderColor()
    val onSelected = if (isAdaptiveLightTheme()) Color.White else MaterialTheme.colorScheme.onPrimary
    val unselectedText = adaptiveTitleColor()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else unselectedBg,
        border = BorderStroke(1.dp, if (selected) accent else border),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) onSelected else accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(lineHeight = 16.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (selected) onSelected else unselectedText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AdaptiveResponsiveButtonRow(
    modifier: Modifier = Modifier,
    sideBySideMinWidth: Dp = 280.dp,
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
                        .heightIn(min = 50.dp)
                )
                secondButton(
                    Modifier
                        .weight(secondWeight)
                        .fillMaxHeight()
                        .heightIn(min = 50.dp)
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
                        .heightIn(min = 50.dp)
                )
                secondButton(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                )
            }
        }
    }
}

@Composable
fun AdaptivePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val accent = adaptiveAccentColor()
    val onPrimary = if (isAdaptiveLightTheme()) Color.White else MaterialTheme.colorScheme.onPrimary
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = onPrimary,
            disabledContainerColor = adaptiveBorderColor(),
            disabledContentColor = adaptiveSubtitleColor()
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AdaptiveSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val surface = adaptiveSurfaceColor()
    val title = adaptiveTitleColor()
    val accent = adaptiveAccentColor()
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, adaptiveBorderColor()),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = surface,
            contentColor = title
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) accent else adaptiveSubtitleColor(),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) title else adaptiveSubtitleColor(),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AdaptiveActiveTimerCard(
    activeTask: ActiveTimedActivity,
    onTogglePause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mins = activeTask.remainingSeconds / 60
    val secs = activeTask.remainingSeconds % 60
    val isLight = isAdaptiveLightTheme()
    val cardBg = if (isLight) DeepNavyText else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (isLight) BrightBlueAccent else MaterialTheme.colorScheme.primary
    val accentColor = if (isLight) BrightBlueAccent else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.25f))
                    .border(1.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Active focus timer",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activeTask.isRunning) "In Progress" else "Paused",
                    style = MaterialTheme.typography.labelSmall,
                    color = IconBadgeBg
                )
                Text(
                    text = activeTask.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "%02d:%02d remaining".format(mins, secs),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF93C5FD)
                )
            }
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (activeTask.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (activeTask.isRunning) "Pause timer" else "Resume timer",
                    tint = Color.White
                )
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = "Stop timer",
                    tint = Color(0xFFCBD5E1)
                )
            }
        }
    }
}
