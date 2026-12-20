package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.ui.theme.LocalWeatherColors

private data class GuideStep(
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserGuideSheet(
    strings: LocalizedStrings,
    activeSpeechId: String?,
    isSpeaking: Boolean,
    onSpeakToggle: (id: String, text: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val weatherColors = LocalWeatherColors.current

    val steps = listOf(
        GuideStep(strings.guideStepHomeTitle, strings.guideStepHomeBody, Icons.Rounded.CloudQueue, weatherColors.oceanBlue),
        GuideStep(strings.guideStepForecastTitle, strings.guideStepForecastBody, Icons.Rounded.DateRange, weatherColors.voiceButtonBg),
        GuideStep(strings.guideStepMapTitle, strings.guideStepMapBody, Icons.Rounded.Map, weatherColors.forestGreen),
        GuideStep(strings.guideStepGpsTitle, strings.guideStepGpsBody, Icons.Rounded.MyLocation, weatherColors.oceanBlue),
        GuideStep(strings.guideStepNoticesTitle, strings.guideStepNoticesBody, Icons.Rounded.Campaign, weatherColors.earthBrown),
        GuideStep(strings.guideStepVoiceTitle, strings.guideStepVoiceBody, Icons.Rounded.Language, weatherColors.forestGreen)
    )

    val fullGuideSpeech = buildString {
        append(strings.userGuideTitle).append(". ")
        append(strings.userGuideIntro).append(" ")
        steps.forEach { step ->
            append(step.title).append(". ").append(step.body).append(" ")
        }
    }
    val isFullGuideSpeaking = isSpeaking && activeSpeechId == "guide_all"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = strings.userGuideTitle,
                        tint = weatherColors.forestGreen
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.userGuideTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_user_guide_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                }
            }

            Text(
                text = strings.userGuideIntro,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { onSpeakToggle("guide_all", fullGuideSpeech) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = weatherColors.voiceButtonBg,
                    contentColor = weatherColors.voiceButtonFg
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("user_guide_listen_all_button")
            ) {
                Icon(
                    imageVector = if (isFullGuideSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (isFullGuideSpeaking) strings.stopVoiceLabel else strings.listenLabel,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isFullGuideSpeaking) strings.stopVoiceLabel else strings.listenLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(steps) { index, step ->
                    val speechId = "guide_step_$index"
                    val isStepSpeaking = isSpeaking && activeSpeechId == speechId
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = step.accent.copy(alpha = 0.09f)
                        ),
                        border = BorderStroke(1.dp, step.accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = step.accent.copy(alpha = 0.18f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = step.icon,
                                            contentDescription = step.title,
                                            tint = step.accent,
                                            modifier = Modifier.padding(7.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { onSpeakToggle(speechId, "${step.title}. ${step.body}") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isStepSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (isStepSpeaking) strings.stopVoiceLabel else strings.listenLabel,
                                        tint = step.accent
                                    )
                                }
                            }
                            Text(
                                text = step.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
