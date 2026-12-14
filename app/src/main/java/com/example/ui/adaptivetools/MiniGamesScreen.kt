package com.example.ui.adaptivetools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.LocalAdaptifyColors
import com.example.viewmodel.AdaptiveToolsUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private enum class MiniGameTab(val title: String) {
    CALM_TAP_REFLEX("Calm Tap Reflex"),
    MEMORY_ECHO("Memory Echo")
}

private data class EchoPad(
    val index: Int,
    val label: String,
    val baseColor: Color,
    val highlightColor: Color
)

private val EchoPads = listOf(
    EchoPad(0, "Oceanic", Color(0xFF2563EB), Color(0xFF60A5FA)),
    EchoPad(1, "Deep Blue", Color(0xFF0F3460), Color(0xFF3B82F6)),
    EchoPad(2, "Muted Blue", Color(0xFF5C85B8), Color(0xFF93C5FD)),
    EchoPad(3, "Steel Mist", Color(0xFF90AACB), Color(0xFFDBEAFE))
)

@Composable
fun MiniGamesScreen(
    uiState: AdaptiveToolsUiState,
    onBack: () -> Unit,
    onRecordCalmTapScore: (Int) -> Unit,
    onRecordMemoryEchoLevel: (Int) -> Unit
) {
    var selectedTab by remember { mutableStateOf(MiniGameTab.CALM_TAP_REFLEX) }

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
                    title = "Quick Break Mini-Games",
                    subtitle = "Light, soothing focus games to refresh your mind",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val stackChips = (maxWidth / fontScale) < 290.dp
                            if (stackChips) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdaptiveSelectChip(
                                        label = MiniGameTab.CALM_TAP_REFLEX.title,
                                        icon = Icons.Filled.TouchApp,
                                        selected = selectedTab == MiniGameTab.CALM_TAP_REFLEX,
                                        onClick = { selectedTab = MiniGameTab.CALM_TAP_REFLEX },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tab_calm_tap_reflex")
                                    )
                                    AdaptiveSelectChip(
                                        label = MiniGameTab.MEMORY_ECHO.title,
                                        icon = Icons.Filled.Psychology,
                                        selected = selectedTab == MiniGameTab.MEMORY_ECHO,
                                        onClick = { selectedTab = MiniGameTab.MEMORY_ECHO },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tab_memory_echo")
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdaptiveSelectChip(
                                        label = MiniGameTab.CALM_TAP_REFLEX.title,
                                        icon = Icons.Filled.TouchApp,
                                        selected = selectedTab == MiniGameTab.CALM_TAP_REFLEX,
                                        onClick = { selectedTab = MiniGameTab.CALM_TAP_REFLEX },
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .fillMaxHeight()
                                            .testTag("tab_calm_tap_reflex")
                                    )
                                    AdaptiveSelectChip(
                                        label = MiniGameTab.MEMORY_ECHO.title,
                                        icon = Icons.Filled.Psychology,
                                        selected = selectedTab == MiniGameTab.MEMORY_ECHO,
                                        onClick = { selectedTab = MiniGameTab.MEMORY_ECHO },
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .fillMaxHeight()
                                            .testTag("tab_memory_echo")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        when (selectedTab) {
                            MiniGameTab.CALM_TAP_REFLEX -> CalmTapReflexGame(
                                bestScore = uiState.calmTapBestScore,
                                onGameEnd = onRecordCalmTapScore
                            )
                            MiniGameTab.MEMORY_ECHO -> MemoryEchoGame(
                                bestLevel = uiState.memoryEchoBestLevel,
                                onLevelCleared = onRecordMemoryEchoLevel
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CalmTapReflexGame(
    bestScore: Int,
    onGameEnd: (Int) -> Unit
) {
    var score by remember { mutableIntStateOf(0) }
    var timeRemaining by remember { mutableIntStateOf(30) }
    var activeTileIndex by remember { mutableIntStateOf(Random.nextInt(9)) }
    var gameRunning by remember { mutableStateOf(true) }
    var gameFinished by remember { mutableStateOf(false) }
    var gameSessionId by remember { mutableIntStateOf(0) }

    val accentColor = adaptiveAccentColor()
    val subtitleColor = adaptiveSubtitleColor()
    val fieldColor = adaptiveFieldColor()
    val borderColor = adaptiveBorderColor()
    val onAccent = if (isAdaptiveLightTheme()) Color.White else MaterialTheme.colorScheme.onPrimary

    fun restartGame() {
        score = 0
        timeRemaining = 30
        activeTileIndex = Random.nextInt(9)
        gameRunning = true
        gameFinished = false
        gameSessionId += 1
    }

    LaunchedEffect(gameRunning, gameSessionId) {
        if (gameRunning) {
            while (timeRemaining > 0 && gameRunning) {
                delay(1000L)
                timeRemaining -= 1
            }
            if (timeRemaining <= 0) {
                gameRunning = false
                gameFinished = true
                onGameEnd(score)
            }
        }
    }

    AdaptiveCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatBadge(label = "Score", value = "$score", modifier = Modifier.weight(1f).fillMaxHeight())
            StatBadge(label = "Time Left", value = "${timeRemaining}s", modifier = Modifier.weight(1f).fillMaxHeight())
            StatBadge(label = "Best Score", value = "${maxOf(bestScore, score)}", modifier = Modifier.weight(1f).fillMaxHeight())
        }

        Text(
            text = if (gameFinished) {
                "Time's up! You scored $score gentle taps."
            } else {
                "Tap the bright blue TAP tile as smoothly as you can."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (gameFinished) accentColor else subtitleColor,
            fontWeight = if (gameFinished) FontWeight.SemiBold else FontWeight.Normal
        )

        // 3x3 Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val isActive = gameRunning && idx == activeTileIndex
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isActive) accentColor else fieldColor,
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (isActive) accentColor else borderColor
                            ),
                            shadowElevation = if (isActive) 4.dp else 1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = gameRunning) {
                                    if (idx == activeTileIndex) {
                                        score += 1
                                        if (score > bestScore) {
                                            onGameEnd(score)
                                        }
                                        var next = Random.nextInt(9)
                                        while (next == activeTileIndex) {
                                            next = Random.nextInt(9)
                                        }
                                        activeTileIndex = next
                                    }
                                }
                                .testTag("calm_tap_tile_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isActive) {
                                    Text(
                                        text = "TAP",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = onAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AdaptiveSecondaryButton(
            text = "Restart Game",
            onClick = { restartGame() },
            icon = Icons.Filled.Refresh,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calm_tap_restart_button")
        )
    }
}

@Composable
private fun MemoryEchoGame(
    bestLevel: Int,
    onLevelCleared: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    var level by remember { mutableIntStateOf(1) }
    var sequence by remember { mutableStateOf(listOf(Random.nextInt(4))) }
    var userStepIndex by remember { mutableIntStateOf(0) }
    var highlightedPad by remember { mutableIntStateOf(-1) }
    var isPlayingBack by remember { mutableStateOf(true) }
    var turnMessage by remember { mutableStateOf("Watch Pattern...") }
    var hasMistake by remember { mutableStateOf(false) }

    val isLight = isAdaptiveLightTheme()
    val semantic = LocalAdaptifyColors.current
    val accentColor = adaptiveAccentColor()
    val subtitleColor = adaptiveSubtitleColor()
    val chipBg = adaptiveChipBg()
    val borderColor = adaptiveBorderColor()

    LaunchedEffect(sequence) {
        isPlayingBack = true
        hasMistake = false
        turnMessage = "Watch Pattern..."
        delay(450L)
        for (padIndex in sequence) {
            highlightedPad = padIndex
            delay(460L)
            highlightedPad = -1
            delay(180L)
        }
        isPlayingBack = false
        turnMessage = "Your Turn"
    }

    fun restartSequence() {
        level = 1
        userStepIndex = 0
        hasMistake = false
        sequence = listOf(Random.nextInt(4))
    }

    AdaptiveCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatBadge(label = "Level", value = "$level")
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    hasMistake -> MaterialTheme.colorScheme.errorContainer
                    !isPlayingBack -> if (isLight) Color(0xFFDCFCE7) else semantic.successContainer
                    else -> chipBg
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = turnMessage,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        hasMistake -> if (isLight) Color(0xFFB91C1C) else MaterialTheme.colorScheme.error
                        !isPlayingBack -> if (isLight) Color(0xFF166534) else semantic.success
                        else -> accentColor
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            StatBadge(label = "Best Score", value = "Lv ${maxOf(bestLevel, level - 1)}")
        }

        Text(
            text = "Watch the soothing blue tones light up, then repeat the sequence.",
            style = MaterialTheme.typography.bodySmall,
            color = subtitleColor
        )

        // 2x2 Grid
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (col in 0 until 2) {
                        val pad = EchoPads[row * 2 + col]
                        val isLit = highlightedPad == pad.index
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (isLit) pad.highlightColor else pad.baseColor,
                            border = BorderStroke(
                                width = if (isLit) 3.dp else 1.dp,
                                color = if (isLit) Color.White else borderColor
                            ),
                            shadowElevation = if (isLit) 8.dp else 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.1f)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(enabled = !isPlayingBack && !hasMistake) {
                                    scope.launch {
                                        highlightedPad = pad.index
                                        delay(180L)
                                        highlightedPad = -1
                                    }

                                    if (sequence[userStepIndex] == pad.index) {
                                        val nextStep = userStepIndex + 1
                                        if (nextStep >= sequence.size) {
                                            onLevelCleared(level)
                                            level += 1
                                            userStepIndex = 0
                                            sequence = sequence + Random.nextInt(4)
                                        } else {
                                            userStepIndex = nextStep
                                        }
                                    } else {
                                        hasMistake = true
                                        turnMessage = "Oops! Try Restart Sequence"
                                    }
                                }
                                .testTag("memory_echo_pad_${pad.index}")
                        ) {
                            Box(
                                contentAlignment = Alignment.BottomStart,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = pad.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pad.index == 3) DeepNavyText else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        AdaptiveSecondaryButton(
            text = "Restart Sequence",
            onClick = { restartSequence() },
            icon = Icons.Filled.Refresh,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("memory_echo_restart_button")
        )
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = adaptiveFieldColor(),
        border = BorderStroke(1.dp, adaptiveBorderColor())
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = adaptiveSubtitleColor(),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = adaptiveTitleColor(),
                textAlign = TextAlign.Center
            )
        }
    }
}
