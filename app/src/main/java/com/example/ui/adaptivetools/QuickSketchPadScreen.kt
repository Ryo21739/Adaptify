package com.example.ui.adaptivetools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.SketchPromptResponse
import com.example.ui.theme.BlueGrayText
import com.example.viewmodel.AdaptiveToolsUiState
import com.example.viewmodel.AsyncToolState

private data class SketchStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidthPx: Float
)

private enum class SketchTool(val label: String, val widthPx: Float) {
    FINE_PEN("Fine Pen", 5f),
    BOLD_MARKER("Bold Marker", 16f)
}

private val SketchPalette = listOf(
    "Midnight Navy" to Color(0xFF0B1F3A),
    "Bright Blue" to Color(0xFF1D6CE0),
    "Ocean Blue" to Color(0xFF3B82F6),
    "Sky Cyan" to Color(0xFF38BDF8),
    "Slate Mist" to Color(0xFF64748B)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSketchPadScreen(
    uiState: AdaptiveToolsUiState,
    onBack: () -> Unit,
    onEnsurePromptLoaded: () -> Unit,
    onNewPrompt: () -> Unit
) {
    LaunchedEffect(Unit) {
        onEnsurePromptLoaded()
    }

    val strokes = remember { mutableStateListOf<SketchStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColorIndex by remember { mutableStateOf(1) }
    var selectedTool by remember { mutableStateOf(SketchTool.FINE_PEN) }

    val activeColor = SketchPalette[selectedColorIndex].second
    val titleColor = adaptiveTitleColor()
    val subtitleColor = adaptiveSubtitleColor()
    val accentColor = adaptiveAccentColor()
    val fieldColor = adaptiveFieldColor()
    val borderColor = adaptiveBorderColor()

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
                    title = "Quick Sketch Pad",
                    subtitle = "Relax with a light creative break",
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Prompt Card
                    AdaptiveCard {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                                AdaptiveBadge(text = "Drawing Prompt")
                            }
                            AdaptiveSecondaryButton(
                                text = "New Prompt",
                                onClick = onNewPrompt,
                                icon = Icons.Filled.Refresh,
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .testTag("sketch_new_prompt_button")
                            )
                        }

                        when (val promptState = uiState.sketchPromptState) {
                            is AsyncToolState.Loading, AsyncToolState.Idle -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = accentColor
                                    )
                                    Text("Loading drawing prompt...", color = subtitleColor)
                                }
                            }

                            is AsyncToolState.Error -> {
                                Text(promptState.message, color = titleColor)
                            }

                            is AsyncToolState.Success<SketchPromptResponse> -> {
                                Text(
                                    text = promptState.data.prompt,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor
                                )
                                Text(
                                    text = promptState.data.tip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subtitleColor
                                )
                                if (promptState.isDemoMode) {
                                    AdaptiveNoticeBanner(notice = promptState.notice)
                                }
                            }
                        }
                    }

                    // Drawing Canvas (kept crisp white for blue-ink contrast)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, borderColor),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                            .testTag("sketch_canvas_surface")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(22.dp))
                                    .pointerInput(selectedColorIndex, selectedTool) {
                                        detectTapGestures { pos ->
                                            strokes.add(
                                                SketchStroke(
                                                    points = listOf(pos, Offset(pos.x + 0.5f, pos.y + 0.5f)),
                                                    color = activeColor,
                                                    strokeWidthPx = selectedTool.widthPx
                                                )
                                            )
                                        }
                                    }
                                    .pointerInput(selectedColorIndex, selectedTool) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                currentPoints = listOf(start)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                currentPoints = currentPoints + change.position
                                            },
                                            onDragEnd = {
                                                if (currentPoints.isNotEmpty()) {
                                                    strokes.add(
                                                        SketchStroke(
                                                            points = currentPoints,
                                                            color = activeColor,
                                                            strokeWidthPx = selectedTool.widthPx
                                                        )
                                                    )
                                                    currentPoints = emptyList()
                                                }
                                            },
                                            onDragCancel = {
                                                currentPoints = emptyList()
                                            }
                                        )
                                    }
                            ) {
                                strokes.forEach { stroke ->
                                    if (stroke.points.size >= 2) {
                                        val path = Path().apply {
                                            moveTo(stroke.points.first().x, stroke.points.first().y)
                                            stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                                        }
                                        drawPath(
                                            path = path,
                                            color = stroke.color,
                                            style = Stroke(
                                                width = stroke.strokeWidthPx,
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }
                                }
                                if (currentPoints.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(currentPoints.first().x, currentPoints.first().y)
                                        currentPoints.drop(1).forEach { lineTo(it.x, it.y) }
                                    }
                                    drawPath(
                                        path = path,
                                        color = activeColor,
                                        style = Stroke(
                                            width = selectedTool.widthPx,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }

                            if (strokes.isEmpty() && currentPoints.isEmpty()) {
                                Text(
                                    text = "Draw here with your finger",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BlueGrayText.copy(alpha = 0.65f),
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }

                    // Tools & Color Swatches Card
                    AdaptiveCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Blue Palette",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor,
                                modifier = Modifier.weight(1f)
                            )
                            AdaptiveSecondaryButton(
                                text = "Clear",
                                onClick = {
                                    strokes.clear()
                                    currentPoints = emptyList()
                                },
                                icon = Icons.Filled.DeleteOutline,
                                modifier = Modifier.testTag("sketch_clear_button")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SketchPalette.forEachIndexed { idx, (_, color) ->
                                val isSelected = idx == selectedColorIndex
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) fieldColor else Color.Transparent)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) accentColor else borderColor,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColorIndex = idx }
                                        .padding(6.dp)
                                        .testTag("sketch_color_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdaptiveSelectChip(
                                label = SketchTool.FINE_PEN.label,
                                icon = Icons.Filled.Edit,
                                selected = selectedTool == SketchTool.FINE_PEN,
                                onClick = { selectedTool = SketchTool.FINE_PEN },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("sketch_tool_fine_pen")
                            )
                            AdaptiveSelectChip(
                                label = SketchTool.BOLD_MARKER.label,
                                icon = Icons.Filled.Brush,
                                selected = selectedTool == SketchTool.BOLD_MARKER,
                                onClick = { selectedTool = SketchTool.BOLD_MARKER },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("sketch_tool_bold_marker")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
