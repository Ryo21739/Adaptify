package com.example.ui.onboarding

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.domain.model.EnergyLevel
import com.example.ui.components.AdaptifyButtonContentPadding
import com.example.ui.theme.BlueGrayText
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BrightBlueAccent
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.HeroOverlayBottom
import com.example.ui.theme.HeroOverlayMid
import com.example.ui.theme.IconBadgeBg
import com.example.ui.theme.NavyLogoBg
import com.example.ui.theme.PaleBlueBgBottom
import com.example.ui.theme.PaleBlueBgMid
import com.example.ui.theme.PaleBlueBgTop
import com.example.ui.theme.QuickChipBg
import com.example.ui.theme.QuickChipSelectedBg
import com.example.ui.theme.SkyBlueIcon
import com.example.ui.theme.SoftCardBg
import com.example.ui.theme.SoftFieldBg
import com.example.ui.theme.SubtleBlueBorder
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val quickGoalOptions = listOf(
    "Study consistency",
    "Mobility & fitness",
    "Calm evening wind-down",
    "Focused deep work"
)

private val orderedEnergyOptions = listOf(
    EnergyLevel.HIGH,
    EnergyLevel.MODERATE,
    EnergyLevel.LOW,
    EnergyLevel.VERY_LOW
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    initialPrefs: UserPreferences = UserPreferences(),
    initialName: String = "",
    initialGoal: String = "",
    onGetStarted: (
        name: String,
        currentFocus: String,
        quickGoalFocus: String,
        goal: String,
        startTime: String,
        endTime: String,
        energy: EnergyLevel,
        availableMinutes: Int
    ) -> Unit
) {
    var firstName by remember(initialName) {
        mutableStateOf(initialName.ifBlank { "Friend" })
    }
    var currentFocus by remember { mutableStateOf(initialPrefs.currentFocus.ifBlank { "Student" }) }
    var selectedQuickGoal by remember { mutableStateOf(initialPrefs.quickGoalFocus.ifBlank { "Study consistency" }) }
    var mainRoutineGoal by remember(initialGoal) {
        mutableStateOf(
            initialGoal.ifBlank {
                "Stay consistent with study, movement, and rest even on unpredictable days."
            }
        )
    }
    var usualStartTime by remember { mutableStateOf(initialPrefs.usualStartTime.ifBlank { "05:30 PM" }) }
    var usualEndTime by remember { mutableStateOf(initialPrefs.usualEndTime.ifBlank { "09:30 PM" }) }
    var selectedEnergy by remember { mutableStateOf(initialPrefs.currentEnergyLevel) }
    var availableMinutes by remember { mutableFloatStateOf(initialPrefs.defaultAvailableMinutes.toFloat()) }

    var editingStartTime by remember { mutableStateOf(false) }
    var editingEndTime by remember { mutableStateOf(false) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val previousLightStatus = controller?.isAppearanceLightStatusBars ?: false
            val previousLightNav = controller?.isAppearanceLightNavigationBars ?: false
            controller?.isAppearanceLightStatusBars = true
            controller?.isAppearanceLightNavigationBars = true
            onDispose {
                controller?.isAppearanceLightStatusBars = previousLightStatus
                controller?.isAppearanceLightNavigationBars = previousLightNav
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        PaleBlueBgTop,
                        PaleBlueBgMid,
                        PaleBlueBgBottom
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // A. Compact Header
            AdaptifyHeaderRow()

            // B. Hero Image Card
            HeroAdaptationCard()

            // C. Main Heading & Description
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.tagline),
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-0.4).sp,
                        color = DeepNavyText
                    )
                )
                Text(
                    text = "Unexpected delays happen. Adaptify reshapes your remaining hours in seconds so you keep moving forward with calm, realistic steps.",
                    style = TextStyle(
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = BlueGrayText
                    )
                )
            }

            // D. Three Feature Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 1: Three Flexible Versions
                AdaptifyFeatureCard(
                    icon = Icons.Filled.Refresh,
                    iconDescription = "Flexible versions icon",
                    title = "Three Flexible Versions",
                    description = "Normal, Shorter, and Minimum Effort versions built into every routine."
                )

                // Card 2: Guilt-Free Recovery
                AdaptifyFeatureCard(
                    icon = Icons.Filled.Shield,
                    iconDescription = "Guilt-free recovery shield icon",
                    title = "Guilt-Free Recovery",
                    description = "Gemini protects top priorities and fits them safely into the minutes you have left."
                )

                // Card 3: Personalize your baseline
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftCardBg),
                    border = BorderStroke(1.dp, SubtleBlueBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Personalize your baseline",
                                style = TextStyle(
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    lineHeight = 24.sp,
                                    color = DeepNavyText
                                )
                            )
                            Text(
                                text = "Saved locally on your device so Adaptify starts with your real schedule.",
                                style = TextStyle(
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = BlueGrayText
                                )
                            )
                        }

                        // 1. First name
                        BaselineTextField(
                            label = "First name",
                            value = firstName,
                            onValueChange = { firstName = it },
                            placeholder = "Gian",
                            singleLine = true,
                            testTag = "onboarding_name_input"
                        )

                        // 2. Current focus
                        BaselineTextField(
                            label = "Current focus",
                            value = currentFocus,
                            onValueChange = { currentFocus = it },
                            placeholder = "Student",
                            singleLine = true,
                            testTag = "onboarding_focus_input"
                        )

                        // 3. Quick goal focus (2-column grid)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormFieldLabel("Quick goal focus")
                            QuickGoalGrid(
                                options = quickGoalOptions,
                                selectedOption = selectedQuickGoal,
                                onSelect = { selected ->
                                    selectedQuickGoal = selected
                                }
                            )
                        }

                        // 4. Main routine goal
                        BaselineTextField(
                            label = "Main routine goal",
                            value = mainRoutineGoal,
                            onValueChange = { mainRoutineGoal = it },
                            placeholder = "Stay consistent with study, movement, and rest even on unpredictable days.",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 5,
                            testTag = "onboarding_goal_input"
                        )

                        // 5. Usual start time and usual end time (side-by-side)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth >= 280.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    TimePickerField(
                                        label = "Usual start time",
                                        value = usualStartTime,
                                        onClick = { editingStartTime = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_start_time")
                                    )
                                    TimePickerField(
                                        label = "Usual end time",
                                        value = usualEndTime,
                                        onClick = { editingEndTime = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_end_time")
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    TimePickerField(
                                        label = "Usual start time",
                                        value = usualStartTime,
                                        onClick = { editingStartTime = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_start_time")
                                    )
                                    TimePickerField(
                                        label = "Usual end time",
                                        value = usualEndTime,
                                        onClick = { editingEndTime = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_end_time")
                                    )
                                }
                            }
                        }

                        // 6. Typical baseline energy
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormFieldLabel("Typical baseline energy")
                            BaselineEnergyGrid(
                                options = orderedEnergyOptions,
                                selectedEnergy = selectedEnergy,
                                onSelect = { selectedEnergy = it }
                            )
                        }

                        // Preserved existing control: Usual free window slider
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FormFieldLabel("Usual free window: ${availableMinutes.roundToInt()} minutes")
                            Slider(
                                value = availableMinutes,
                                onValueChange = { availableMinutes = it },
                                valueRange = 30f..240f,
                                steps = 13,
                                colors = SliderDefaults.colors(
                                    thumbColor = BrightBlueAccent,
                                    activeTrackColor = BrightBlueAccent,
                                    inactiveTrackColor = SubtleBlueBorder,
                                    activeTickColor = Color.White.copy(alpha = 0.6f),
                                    inactiveTickColor = BlueGrayText.copy(alpha = 0.35f)
                                )
                            )
                        }
                    }
                }
            }

            // Primary Continue CTA
            Button(
                onClick = {
                    onGetStarted(
                        firstName.trim(),
                        currentFocus.trim(),
                        selectedQuickGoal,
                        mainRoutineGoal.trim(),
                        usualStartTime,
                        usualEndTime,
                        selectedEnergy,
                        availableMinutes.roundToInt()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("get_started_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrightBlueAccent,
                    contentColor = Color.White
                ),
                contentPadding = AdaptifyButtonContentPadding,
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Get Started",
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            lineHeight = 20.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (editingStartTime) {
        AdaptifyTimePickerDialog(
            title = "Usual start time",
            initialTime12h = usualStartTime,
            onDismiss = { editingStartTime = false },
            onConfirm = { formatted ->
                usualStartTime = formatted
                editingStartTime = false
            }
        )
    }

    if (editingEndTime) {
        AdaptifyTimePickerDialog(
            title = "Usual end time",
            initialTime12h = usualEndTime,
            onDismiss = { editingEndTime = false },
            onConfirm = { formatted ->
                usualEndTime = formatted
                editingEndTime = false
            }
        )
    }
}

@Composable
private fun AdaptifyHeaderRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.adaptify_brand_logo),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = TextStyle(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    letterSpacing = (-0.2).sp,
                    color = DeepNavyText
                )
            )
            Text(
                text = "Adaptive Daily Routine Platform",
                style = TextStyle(
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = BlueGrayText
                )
            )
        }
    }
}

@Composable
private fun HeroAdaptationCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = DeepNavyText.copy(alpha = 0.18f),
                spotColor = DeepNavyText.copy(alpha = 0.18f)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(NavyLogoBg)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_onboarding_adaptive_photo_1796564508323),
            contentDescription = "Person calmly organizing a flexible daily schedule with a planner and tablet",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Dark navy gradient overlay near bottom for text readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.38f to HeroOverlayMid,
                        1.0f to HeroOverlayBottom
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = SkyBlueIcon,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "AI-POWERED ADAPTATION",
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 1.0.sp,
                        color = SkyBlueIcon
                    )
                )
            }

            Text(
                text = "Routines built to bend with real life, never break.",
                style = TextStyle(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    lineHeight = 25.sp,
                    color = Color.White
                )
            )
        }
    }
}

@Composable
private fun AdaptifyFeatureCard(
    icon: ImageVector,
    iconDescription: String,
    title: String,
    description: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SoftCardBg),
        border = BorderStroke(1.dp, SubtleBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IconBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = iconDescription,
                        tint = BrightBlueAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = DeepNavyText
                    )
                )
            }
            Text(
                text = description,
                style = TextStyle(
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = BlueGrayText
                )
            )
        }
    }
}

@Composable
private fun FormFieldLabel(text: String) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            color = DeepNavyText
        )
    )
}

@Composable
private fun BaselineTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    minLines: Int = 1,
    maxLines: Int = 1,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FormFieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        fontFamily = BodyFontFamily,
                        fontSize = 14.5.sp,
                        color = BlueGrayText.copy(alpha = 0.65f)
                    )
                )
            },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            shape = RoundedCornerShape(12.dp),
            textStyle = TextStyle(
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                color = DeepNavyText
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SoftFieldBg,
                unfocusedContainerColor = SoftFieldBg,
                focusedBorderColor = BrightBlueAccent,
                unfocusedBorderColor = SubtleBlueBorder,
                focusedTextColor = DeepNavyText,
                unfocusedTextColor = DeepNavyText,
                cursorColor = BrightBlueAccent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun QuickGoalGrid(
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit
) {
    val rows = remember(options) { options.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { option ->
                    val isSelected = option == selectedOption
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) QuickChipSelectedBg else QuickChipBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) BrightBlueAccent else SubtleBlueBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(option) }
                            .testTag("quick_goal_${option.lowercase().replace(" ", "_")}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = option,
                                style = TextStyle(
                                    fontFamily = BodyFontFamily,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    color = DeepNavyText
                                )
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TimePickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FormFieldLabel(label)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SoftFieldBg,
            border = BorderStroke(1.dp, SubtleBlueBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = DeepNavyText
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = "Select $label",
                    tint = BlueGrayText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun BaselineEnergyGrid(
    options: List<EnergyLevel>,
    selectedEnergy: EnergyLevel,
    onSelect: (EnergyLevel) -> Unit
) {
    val rows = remember(options) { options.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { level ->
                    val isSelected = level == selectedEnergy
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) QuickChipSelectedBg else QuickChipBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) BrightBlueAccent else SubtleBlueBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(level) }
                            .testTag("energy_chip_${level.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = level.label,
                                style = TextStyle(
                                    fontFamily = BodyFontFamily,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = DeepNavyText
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(end = 6.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (isSelected) BrightBlueAccent
                                        else SubtleBlueBorder
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptifyTimePickerDialog(
    title: String,
    initialTime12h: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parsedInitial = remember(initialTime12h) { parseTime12h(initialTime12h) }
    val timePickerState = rememberTimePickerState(
        initialHour = parsedInitial.hour,
        initialMinute = parsedInitial.minute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoftCardBg,
        titleContentColor = DeepNavyText,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DeepNavyText
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = QuickChipBg,
                        selectorColor = BrightBlueAccent,
                        containerColor = SoftCardBg,
                        periodSelectorBorderColor = SubtleBlueBorder,
                        periodSelectorSelectedContainerColor = QuickChipSelectedBg,
                        periodSelectorSelectedContentColor = DeepNavyText,
                        periodSelectorUnselectedContainerColor = SoftFieldBg,
                        periodSelectorUnselectedContentColor = BlueGrayText,
                        timeSelectorSelectedContainerColor = QuickChipSelectedBg,
                        timeSelectorSelectedContentColor = DeepNavyText,
                        timeSelectorUnselectedContainerColor = SoftFieldBg,
                        timeSelectorUnselectedContentColor = BlueGrayText
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val formatted = formatTime12h(timePickerState.hour, timePickerState.minute)
                    onConfirm(formatted)
                }
            ) {
                Text("Confirm", color = BrightBlueAccent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = BlueGrayText)
            }
        }
    )
}

private fun parseTime12h(timeStr: String): LocalTime {
    return try {
        val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
        LocalTime.parse(timeStr.trim().uppercase(Locale.US), formatter)
    } catch (_: Exception) {
        LocalTime.of(17, 30)
    }
}

private fun formatTime12h(hour24: Int, minute: Int): String {
    val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
    return LocalTime.of(hour24, minute).format(formatter)
}
