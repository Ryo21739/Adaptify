package com.example.ui.breakwheel

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ai.BreakActivitySuggestionResponse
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
import com.example.ui.adaptivetools.adaptiveFieldColor
import com.example.ui.adaptivetools.adaptiveSubtitleColor
import com.example.ui.adaptivetools.adaptiveSurfaceColor
import com.example.ui.adaptivetools.adaptiveTitleColor
import com.example.viewmodel.AdaptiveToolsUiState
import com.example.viewmodel.AsyncToolState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class WheelCategory(
    val title: String,
    val shortLabel: String,
    val color: Color,
    val icon: ImageVector
)

private val WheelCategories = listOf(
    WheelCategory("Music", "Music", Color(0xFF1D6CE0), Icons.Filled.MusicNote),
    WheelCategory("Guided Stretching", "Stretch", Color(0xFF2563EB), Icons.Filled.AccessibilityNew),
    WheelCategory("Quick Drawing", "Draw", Color(0xFF3B82F6), Icons.Filled.Brush),
    WheelCategory("In-App Mini-Games", "Games", Color(0xFF0F3460), Icons.Filled.Games),
    WheelCategory("Silly Challenges", "Silly", Color(0xFF60A5FA), Icons.Filled.EmojiEmotions),
    WheelCategory("Curiosity Spark", "Spark", Color(0xFF1E40AF), Icons.Filled.Psychology)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreakWheelScreen(
    uiState: AdaptiveToolsUiState,
    onBack: () -> Unit,
    onLoadCategory: (String) -> Unit,
    onOpenQuickSketchPad: () -> Unit,
    onOpenMiniGames: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var hasSpun by remember { mutableStateOf(false) }
    var isSpinning by remember { mutableStateOf(false) }

    val titleColor = adaptiveTitleColor()
    val subtitleColor = adaptiveSubtitleColor()
    val accentColor = adaptiveAccentColor()
    val surfaceColor = adaptiveSurfaceColor()
    val fieldColor = adaptiveFieldColor()
    val borderColor = adaptiveBorderColor()

    val animatedRotation by animateFloatAsState(
        targetValue = rotationAngle,
        animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
        label = "break_wheel_spin"
    )

    fun triggerSpin() {
        if (isSpinning) return
        isSpinning = true
        val chosen = Random.nextInt(WheelCategories.size)
        val sliceAngle = 360f / WheelCategories.size
        // Rotate clockwise so chosen slice center aligns with top (-90 deg)
        val centerOffset = chosen * sliceAngle + sliceAngle / 2f
        val desiredMod = (270f - centerOffset + 360f) % 360f
        val currentMod = ((rotationAngle % 360f) + 360f) % 360f
        val delta = (desiredMod - currentMod + 360f) % 360f
        rotationAngle += 1440f + delta
        selectedIndex = chosen

        scope.launch {
            delay(1650L)
            isSpinning = false
            hasSpun = true
            val catTitle = WheelCategories[chosen].title
            if (catTitle != "Quick Drawing" && catTitle != "In-App Mini-Games") {
                onLoadCategory(catTitle)
            }
        }
    }

    val activeCategory = WheelCategories[selectedIndex]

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
                    title = "I'm Bored!",
                    subtitle = "Take a break. Refresh your mind.",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Blue Spinning Wheel Card
                    item {
                        AdaptiveCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Top Pointer
                                Canvas(modifier = Modifier.size(width = 24.dp, height = 16.dp)) {
                                    val path = Path().apply {
                                        moveTo(size.width / 2f, size.height)
                                        lineTo(0f, 0f)
                                        lineTo(size.width, 0f)
                                        close()
                                    }
                                    drawPath(path, color = titleColor)
                                }

                                Box(
                                    modifier = Modifier.size(250.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .rotate(animatedRotation)
                                    ) {
                                        val sliceAngle = 360f / WheelCategories.size
                                        WheelCategories.forEachIndexed { idx, cat ->
                                            rotate(idx * sliceAngle) {
                                                drawArc(
                                                    color = cat.color,
                                                    startAngle = 0f,
                                                    sweepAngle = sliceAngle,
                                                    useCenter = true
                                                )
                                                drawLine(
                                                    color = Color.White,
                                                    start = center,
                                                    end = Offset(size.width, center.y),
                                                    strokeWidth = 3f
                                                )
                                            }
                                        }
                                    }

                                    // Central SPIN Button
                                    Surface(
                                        shape = CircleShape,
                                        color = surfaceColor,
                                        border = BorderStroke(3.dp, titleColor),
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = !isSpinning) { triggerSpin() }
                                            .testTag("spin_wheel_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (isSpinning) "..." else "SPIN",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = accentColor
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Tap SPIN or pick a break category below",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subtitleColor,
                                    textAlign = TextAlign.Center
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    WheelCategories.forEachIndexed { idx, cat ->
                                        AdaptiveSelectChip(
                                            label = cat.title,
                                            icon = cat.icon,
                                            selected = hasSpun && selectedIndex == idx,
                                            onClick = {
                                                if (!isSpinning) {
                                                    selectedIndex = idx
                                                    hasSpun = true
                                                    when (cat.title) {
                                                        "Quick Drawing" -> onOpenQuickSketchPad()
                                                        "In-App Mini-Games" -> onOpenMiniGames()
                                                        else -> onLoadCategory(cat.title)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.testTag("wheel_category_${idx}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Selected Category Output
                    if (hasSpun) {
                        when (activeCategory.title) {
                            "Quick Drawing" -> {
                                item {
                                    AdaptiveCard {
                                        AdaptiveBadge(text = "Quick Drawing")
                                        Text(
                                            text = "Quick Sketch Pad",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Text(
                                            text = "Clear your head with a fresh drawing prompt, five soothing blue colors, and a touch canvas.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = subtitleColor
                                        )
                                        AdaptivePrimaryButton(
                                            text = "Open Quick Sketch Pad",
                                            onClick = onOpenQuickSketchPad,
                                            icon = Icons.Filled.Brush,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("open_quick_sketch_button")
                                        )
                                    }
                                }
                            }

                            "In-App Mini-Games" -> {
                                item {
                                    AdaptiveCard {
                                        AdaptiveBadge(text = "In-App Mini-Games")
                                        Text(
                                            text = "Quick Break Mini-Games",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = titleColor
                                        )
                                        Text(
                                            text = "Play Calm Tap Reflex or Memory Echo for a calm 30-second reset.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = subtitleColor
                                        )
                                        AdaptivePrimaryButton(
                                            text = "Open Mini-Games",
                                            onClick = onOpenMiniGames,
                                            icon = Icons.Filled.Games,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("open_mini_games_button")
                                        )
                                    }
                                }
                            }

                            else -> {
                                when (val breakState = uiState.breakActivityState) {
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
                                                        text = "Generating ${activeCategory.title} break idea...",
                                                        color = titleColor
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    is AsyncToolState.Error -> {
                                        item {
                                            AdaptiveCard(borderColor = MaterialTheme.colorScheme.error) {
                                                Text(breakState.message, color = titleColor)
                                                AdaptiveSecondaryButton(
                                                    text = "Try Again",
                                                    onClick = { onLoadCategory(activeCategory.title) }
                                                )
                                            }
                                        }
                                    }

                                    is AsyncToolState.Success<BreakActivitySuggestionResponse> -> {
                                        val act = breakState.data
                                        if (breakState.isDemoMode) {
                                            item { AdaptiveNoticeBanner(notice = breakState.notice) }
                                        }
                                        item {
                                            AdaptiveCard {
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    AdaptiveBadge(text = act.badgeLabel)
                                                    AdaptiveBadge(text = act.durationLabel)
                                                }
                                                Text(
                                                    text = act.title,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = titleColor
                                                )
                                                Text(
                                                    text = act.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = subtitleColor
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = fieldColor,
                                                    border = BorderStroke(1.dp, borderColor),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        act.instructions.forEachIndexed { i, step ->
                                                            Text(
                                                                text = "${i + 1}. $step",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = titleColor
                                                            )
                                                        }
                                                    }
                                                }
                                                AdaptiveResponsiveButtonRow(
                                                    sideBySideMinWidth = 285.dp,
                                                    firstWeight = 1.15f,
                                                    secondWeight = 0.85f,
                                                    firstButton = { btnModifier ->
                                                        AdaptivePrimaryButton(
                                                            text = "Generate Another",
                                                            onClick = { onLoadCategory(activeCategory.title) },
                                                            icon = Icons.Filled.Refresh,
                                                            modifier = btnModifier.testTag("break_generate_another_button")
                                                        )
                                                    },
                                                    secondButton = { btnModifier ->
                                                        AdaptiveSecondaryButton(
                                                            text = "Spin Again",
                                                            onClick = { triggerSpin() },
                                                            icon = Icons.Filled.AutoAwesome,
                                                            modifier = btnModifier
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    AsyncToolState.Idle -> Unit
                                }
                            }
                        }
                    }

                    // Quick Launch Cards for Drawing & Mini-Games anytime
                    item {
                        AdaptiveResponsiveButtonRow(
                            sideBySideMinWidth = 295.dp,
                            firstWeight = 1.15f,
                            secondWeight = 0.85f,
                            firstButton = { btnModifier ->
                                AdaptiveSecondaryButton(
                                    text = "Quick Sketch Pad",
                                    onClick = onOpenQuickSketchPad,
                                    icon = Icons.Filled.Brush,
                                    modifier = btnModifier.testTag("shortcut_quick_sketch")
                                )
                            },
                            secondButton = { btnModifier ->
                                AdaptiveSecondaryButton(
                                    text = "Mini-Games",
                                    onClick = onOpenMiniGames,
                                    icon = Icons.Filled.Games,
                                    modifier = btnModifier.testTag("shortcut_mini_games")
                                )
                            }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}
