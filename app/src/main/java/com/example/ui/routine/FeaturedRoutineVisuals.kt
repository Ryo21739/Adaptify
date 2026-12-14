package com.example.ui.routine

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.FeaturedRoutineTemplate
import com.example.domain.model.RoutineThemeVisual
import com.example.ui.theme.BorderChipBlue

@DrawableRes
fun RoutineThemeVisual.drawableRes(): Int = when (this) {
    RoutineThemeVisual.EVENING_STUDY -> R.drawable.img_routine_evening_study_1796389973362
    RoutineThemeVisual.MORNING_FOCUS -> R.drawable.img_routine_morning_focus_1796389974610
    RoutineThemeVisual.FITNESS_ENERGY -> R.drawable.img_routine_fitness_energy_1796389974070
    RoutineThemeVisual.RELAX_RECHARGE -> R.drawable.img_hero_night_outdoors_1796312565050
    RoutineThemeVisual.WEEKEND_RESET -> R.drawable.img_onboarding_hero_1796223589730
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeaturedRoutineHeroCard(
    featured: FeaturedRoutineTemplate,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    AnimatedContent(
        targetState = featured,
        transitionSpec = {
            (fadeIn(animationSpec = tween(260))) togetherWith (fadeOut(animationSpec = tween(200)))
        },
        label = "featured_routine_transition",
        modifier = modifier
    ) { item ->
        Surface(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (isLight) BorderChipBlue else Color(0x55B5CDDA)
            ),
            shadowElevation = if (isLight) 4.dp else 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 248.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onOpenDetails)
                .testTag("featured_routine_card_${item.id}")
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(252.dp)) {
                Image(
                    painter = painterResource(id = item.themeVisual.drawableRes()),
                    contentDescription = "${item.title} featured backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Multi-stop dark translucent overlay for crisp contrast over photography
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x66041225),
                                    Color(0x8805152D),
                                    Color(0xED030F21)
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
                    // Upper corners: Duration badge (left) and Details button with Info icon (right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x99092242),
                            border = BorderStroke(1.dp, Color(0x66B5CDDA))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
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
                                    text = item.durationBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xAA1976B8),
                            border = BorderStroke(1.dp, Color(0x88D0E6F7)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenDetails)
                                .testTag("featured_routine_details_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Routine details",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Details",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Bottom content: Scheduled time range, category mode, bold title, short description
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x55FFFFFF),
                                border = BorderStroke(1.dp, Color(0x44FFFFFF))
                            ) {
                                Text(
                                    text = item.categoryMode.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x7705172E),
                                border = BorderStroke(1.dp, Color(0x44B5CDDA))
                            ) {
                                Text(
                                    text = item.timeRangeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFE3EFFA),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD8E8F8),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
