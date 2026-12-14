package com.example.ui.routinebuilder

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiActivityDto
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityPriority
import com.example.domain.model.EnergyLevel
import com.example.ui.components.AdaptifyActionButtonContent
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.components.AdaptifyCompactButtonContentPadding
import com.example.ui.components.AdaptifyResponsiveButtonRow
import com.example.ui.components.CategoryPill
import com.example.ui.components.DemoModeNoticeBanner
import com.example.ui.components.EnergySelectorRow
import com.example.ui.components.PriorityPill
import com.example.ui.theme.BorderChipBlue
import com.example.ui.theme.BorderIceBlue
import com.example.ui.theme.NavyHeadingText
import com.example.ui.theme.OceanBluePrimary
import com.example.ui.theme.PillSurfaceLight
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SoftFieldBg
import com.example.ui.theme.SurfaceFrostedWhite
import com.example.viewmodel.BuilderGenerationState
import com.example.viewmodel.RoutineBuilderUiState
import com.example.viewmodel.formatBuilderTime
import com.example.viewmodel.parseBuilderTimeOrNull
import java.time.Duration
import java.time.LocalTime
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineBuilderScreen(
    uiState: RoutineBuilderUiState,
    onBack: () -> Unit,
    onRoutineNameChange: (String) -> Unit,
    onGoalsChange: (String) -> Unit,
    onStartTimeChange: (String) -> Unit,
    onEndTimeChange: (String) -> Unit,
    onTargetDurationChange: (Int) -> Unit,
    onPreferredActivitiesChange: (String) -> Unit,
    onCommitmentsChange: (String) -> Unit,
    onToggleCategory: (ActivityCategory) -> Unit,
    onToggleDay: (String) -> Unit,
    onSelectEnergy: (EnergyLevel) -> Unit,
    onGenerate: () -> Unit,
    onUpdateActivity: (Int, AiActivityDto) -> Unit,
    onRemoveActivity: (Int) -> Unit,
    onSaveRoutine: () -> Unit,
    onRoutineSavedNavigate: (Long) -> Unit
) {
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    val context = LocalContext.current
    var exactMinutesText by remember { mutableStateOf(uiState.targetDurationMinutes.toString()) }

    LaunchedEffect(uiState.targetDurationMinutes) {
        if (exactMinutesText.toIntOrNull() != uiState.targetDurationMinutes) {
            exactMinutesText = uiState.targetDurationMinutes.toString()
        }
    }

    LaunchedEffect(uiState.savedRoutineId) {
        uiState.savedRoutineId?.let { id ->
            onRoutineSavedNavigate(id)
        }
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = if (isLight) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        unfocusedContainerColor = if (isLight) SoftFieldBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        focusedBorderColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant
    )
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
        selectedLabelColor = Color.White,
        containerColor = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.surfaceVariant,
        labelColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurfaceVariant
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("AI Routine Builder", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isLight) SurfaceFrostedWhite else MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 1.dp else 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Describe Your Ideal Flexible Window",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = uiState.routineName,
                                onValueChange = onRoutineNameChange,
                                label = { Text("Routine Name") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("builder_name_input")
                            )

                            OutlinedTextField(
                                value = uiState.goals,
                                onValueChange = onGoalsChange,
                                label = { Text("Main Goals") },
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("builder_goals_input")
                            )

                            Text(
                                text = "Available Time or Exact Minutes",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                            )

                            val parsedStart = parseBuilderTimeOrNull(uiState.startTime)
                            val parsedEnd = parseBuilderTimeOrNull(uiState.endTime)
                            val windowError = if (parsedStart != null && parsedEnd != null) {
                                val mins = Duration.between(parsedStart, parsedEnd).toMinutes().toInt()
                                if (mins < 10) "End time must be at least 10 minutes after start time." else null
                            } else null

                            val builderFontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val useRow = (maxWidth / builderFontScale) >= 290.dp
                                val startField: @Composable (Modifier) -> Unit = { fieldMod ->
                                    OutlinedTextField(
                                        value = uiState.startTime,
                                        onValueChange = onStartTimeChange,
                                        label = {
                                            Text(
                                                text = "Start (HH:mm)",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        singleLine = true,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    val init = parsedStart ?: LocalTime.of(18, 0)
                                                    TimePickerDialog(
                                                        context,
                                                        { _, hour, minute ->
                                                            onStartTimeChange(formatBuilderTime(LocalTime.of(hour, minute)))
                                                        },
                                                        init.hour,
                                                        init.minute,
                                                        true
                                                    ).show()
                                                },
                                                modifier = Modifier.testTag("builder_start_time_picker")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Schedule,
                                                    contentDescription = "Pick start time"
                                                )
                                            }
                                        },
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = fieldMod.testTag("builder_start_time_input")
                                    )
                                }
                                val endField: @Composable (Modifier) -> Unit = { fieldMod ->
                                    OutlinedTextField(
                                        value = uiState.endTime,
                                        onValueChange = onEndTimeChange,
                                        label = {
                                            Text(
                                                text = "End (HH:mm)",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        singleLine = true,
                                        isError = windowError != null,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    val init = parsedEnd ?: LocalTime.of(19, 30)
                                                    TimePickerDialog(
                                                        context,
                                                        { _, hour, minute ->
                                                            onEndTimeChange(formatBuilderTime(LocalTime.of(hour, minute)))
                                                        },
                                                        init.hour,
                                                        init.minute,
                                                        true
                                                    ).show()
                                                },
                                                modifier = Modifier.testTag("builder_end_time_picker")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Schedule,
                                                    contentDescription = "Pick end time"
                                                )
                                            }
                                        },
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = fieldMod.testTag("builder_end_time_input")
                                    )
                                }

                                if (useRow) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        startField(Modifier.weight(1f))
                                        endField(Modifier.weight(1f))
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        startField(Modifier.fillMaxWidth())
                                        endField(Modifier.fillMaxWidth())
                                    }
                                }
                            }
                            if (windowError != null) {
                                Text(
                                    text = windowError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Target Routine Duration",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isLight) PillSurfaceLight else MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Text(
                                        text = "${uiState.targetDurationMinutes} min",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val typedMinutes = exactMinutesText.toIntOrNull()
                            val exactMinutesError = when {
                                exactMinutesText.isBlank() -> "Enter exact minutes (10–360)"
                                typedMinutes == null || typedMinutes < 10 -> "Minimum duration is 10 minutes"
                                typedMinutes > 360 -> "Maximum duration is 360 minutes"
                                else -> null
                            }

                            OutlinedTextField(
                                value = exactMinutesText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(3)
                                    exactMinutesText = digits
                                    val parsed = digits.toIntOrNull()
                                    if (parsed != null && parsed >= 10) {
                                        onTargetDurationChange(parsed.coerceAtMost(360))
                                    }
                                },
                                label = { Text("Exact Minutes You Have (min 10)") },
                                placeholder = { Text("e.g., 10, 25, 45, 90") },
                                suffix = { Text("min") },
                                singleLine = true,
                                isError = exactMinutesError != null,
                                supportingText = exactMinutesError?.let { msg -> { Text(msg) } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("builder_exact_minutes_input")
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(10, 15, 20, 30, 45, 60, 90, 120).forEach { mins ->
                                    FilterChip(
                                        selected = uiState.targetDurationMinutes == mins,
                                        onClick = {
                                            exactMinutesText = mins.toString()
                                            onTargetDurationChange(mins)
                                        },
                                        label = { Text("${mins}m") },
                                        colors = chipColors,
                                        modifier = Modifier.testTag("builder_duration_chip_$mins")
                                    )
                                }
                            }

                            Slider(
                                value = uiState.targetDurationMinutes.coerceIn(10, 240).toFloat(),
                                onValueChange = {
                                    val snapped = it.roundToInt().coerceAtLeast(10)
                                    exactMinutesText = snapped.toString()
                                    onTargetDurationChange(snapped)
                                },
                                valueRange = 10f..240f,
                                colors = SliderDefaults.colors(
                                    thumbColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                    activeTrackColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = if (isLight) BorderChipBlue else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("builder_duration_slider")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Starts at 10 min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text(
                                    text = "Up to 240 min (slider) or 360 min (exact)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLight) SlateMutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }

                            OutlinedTextField(
                                value = uiState.preferredActivities,
                                onValueChange = onPreferredActivitiesChange,
                                label = { Text("Preferred Activities (comma-separated)") },
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = uiState.commitments,
                                onValueChange = onCommitmentsChange,
                                label = { Text("Fixed Daily Commitments (optional)") },
                                placeholder = { Text("e.g., Team standup, Dinner prep") },
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Categories", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ActivityCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = cat in uiState.selectedCategories,
                                        onClick = { onToggleCategory(cat) },
                                        label = { Text(cat.label) },
                                        colors = chipColors
                                    )
                                }
                            }

                            Text("Preferred Days", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { day ->
                                    FilterChip(
                                        selected = day in uiState.preferredDays,
                                        onClick = { onToggleDay(day) },
                                        label = { Text(day) },
                                        colors = chipColors
                                    )
                                }
                            }

                            Text("Current Energy Level", style = MaterialTheme.typography.labelLarge)
                            EnergySelectorRow(
                                selected = uiState.energyLevel,
                                onSelect = onSelectEnergy
                            )

                            val isLoading = uiState.generationState is BuilderGenerationState.Loading
                            val hasValidationError = windowError != null || exactMinutesError != null
                            Button(
                                onClick = {
                                    if (!hasValidationError) {
                                        onGenerate()
                                    }
                                },
                                enabled = !isLoading && !hasValidationError,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                    contentColor = if (isLight) Color.White else MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = AdaptifyButtonContentPadding,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("generate_routine_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (isLoading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Crafting Balanced Routine...",
                                            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    AdaptifyActionButtonContent(
                                        text = "Generate My Routine",
                                        icon = Icons.Filled.AutoAwesome,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                when (val genState = uiState.generationState) {
                    is BuilderGenerationState.Error -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Could not generate valid schedule",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = genState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    OutlinedButton(onClick = onGenerate) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }

                    is BuilderGenerationState.Review -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (genState.isDemoMode) {
                                    DemoModeNoticeBanner(notice = genState.notice)
                                }
                                Text(
                                    text = "Review Generated Routine (${genState.editableActivities.sumOf { it.durationMinutes }} min)",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = genState.response.summary + " Review, edit, or regenerate before saving.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        itemsIndexed(genState.editableActivities) { index, act ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.dp, if (isLight) BorderIceBlue else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${act.startTime}–${act.endTime} • ${act.durationMinutes}m",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = act.title,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        IconButton(onClick = { editingIndex = index }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit generated activity")
                                        }
                                        if (genState.editableActivities.size > 1) {
                                            IconButton(onClick = { onRemoveActivity(index) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove generated activity")
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CategoryPill(ActivityCategory.fromString(act.category))
                                        PriorityPill(ActivityPriority.fromString(act.priority))
                                    }
                                    Text(
                                        text = act.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Tip: ${act.instructions}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        item {
                            AdaptifyResponsiveButtonRow(
                                sideBySideMinWidth = 276.dp,
                                firstWeight = 0.95f,
                                secondWeight = 1.05f,
                                firstButton = { btnModifier ->
                                    OutlinedButton(
                                        onClick = onGenerate,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isLight) PillSurfaceLight else Color.Transparent,
                                            contentColor = if (isLight) NavyHeadingText else MaterialTheme.colorScheme.primary
                                        ),
                                        border = BorderStroke(1.dp, if (isLight) BorderChipBlue else MaterialTheme.colorScheme.outline),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = AdaptifyCompactButtonContentPadding,
                                        modifier = btnModifier
                                    ) {
                                        AdaptifyActionButtonContent(
                                            text = "Regenerate",
                                            icon = Icons.Filled.Refresh
                                        )
                                    }
                                },
                                secondButton = { btnModifier ->
                                    Button(
                                        onClick = onSaveRoutine,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isLight) OceanBluePrimary else MaterialTheme.colorScheme.primary,
                                            contentColor = if (isLight) Color.White else MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = AdaptifyCompactButtonContentPadding,
                                        modifier = btnModifier.testTag("save_generated_routine_button")
                                    ) {
                                        AdaptifyActionButtonContent(
                                            text = "Save Routine",
                                            icon = Icons.Filled.Check
                                        )
                                    }
                                }
                            )
                        }
                    }

                    else -> Unit
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    val reviewState = uiState.generationState as? BuilderGenerationState.Review
    val idx = editingIndex
    if (reviewState != null && idx != null && idx in reviewState.editableActivities.indices) {
        val currentDto = reviewState.editableActivities[idx]
        var editTitle by remember(idx) { mutableStateOf(currentDto.title) }
        var editDuration by remember(idx) { mutableIntStateOf(currentDto.durationMinutes) }
        var editPriority by remember(idx) { mutableStateOf(ActivityPriority.fromString(currentDto.priority)) }
        var editInstructions by remember(idx) { mutableStateOf(currentDto.instructions) }

        AlertDialog(
            onDismissRequest = { editingIndex = null },
            containerColor = if (isLight) SoftCardBg else MaterialTheme.colorScheme.surface,
            title = { Text("Edit Activity Before Saving") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Title") },
                        singleLine = true
                    )
                    Text("Duration: $editDuration min")
                    Slider(
                        value = editDuration.toFloat(),
                        onValueChange = { editDuration = it.roundToInt() },
                        valueRange = 5f..120f
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ActivityPriority.entries.forEach { p ->
                            FilterChip(
                                selected = editPriority == p,
                                onClick = { editPriority = p },
                                label = { Text(p.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = editInstructions,
                        onValueChange = { editInstructions = it },
                        label = { Text("Instructions") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateActivity(
                            idx,
                            currentDto.copy(
                                title = editTitle.trim(),
                                durationMinutes = editDuration,
                                priority = editPriority.name,
                                instructions = editInstructions
                            )
                        )
                        editingIndex = null
                    },
                    enabled = editTitle.trim().isNotBlank()
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { editingIndex = null }) { Text("Cancel") }
            }
        )
    }
}
