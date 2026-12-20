package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.ForecastNarrator
import com.example.localization.LocalizedStrings
import com.example.localization.WeatherFormatters
import com.example.model.DailyForecast
import com.example.model.HourlyForecast
import com.example.model.UserSettings
import com.example.ui.WeatherUiState
import com.example.ui.components.AdMobBannerCard
import com.example.ui.components.WeatherConditionGraphic
import com.example.ui.components.WindDirectionArrow
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForecastScreen(
    weatherState: WeatherUiState,
    settings: UserSettings,
    strings: LocalizedStrings,
    activeSpeechId: String?,
    isSpeaking: Boolean,
    onRefresh: () -> Unit,
    onOpenMenu: () -> Unit,
    onSpeakToggle: (id: String, text: String) -> Unit,
    onSpeakSevenDaySummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedDayIso by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        when (weatherState) {
            is WeatherUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.loadingWeather, color = MaterialTheme.colorScheme.onBackground)
                }
            }

            is WeatherUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(strings.errorLoadingWeather, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("forecast_retry_button")
                    ) {
                        Text(strings.retryLabel)
                    }
                }
            }

            is WeatherUiState.Success -> {
                val bundle = weatherState.bundle
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        val isSummarySpeaking = isSpeaking && activeSpeechId == "forecast_summary"
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = onOpenMenu,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("forecast_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = strings.menuButtonDesc,
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                Text(
                                    text = strings.sevenDayTitle,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onSpeakSevenDaySummary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("forecast_voice_summary_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSummarySpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (isSummarySpeaking) strings.stopVoiceLabel else strings.listenLabel,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${strings.forecastBadge} • ${bundle.sourceName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${bundle.location.name} — ${strings.sevenDaySubtitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val weatherColors = com.example.ui.theme.LocalWeatherColors.current
                            Button(
                                onClick = onSpeakSevenDaySummary,
                                shape = RoundedCornerShape(18.dp),
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = weatherColors.voiceButtonBg,
                                    contentColor = weatherColors.voiceButtonFg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("forecast_big_voice_button")
                            ) {
                                Icon(
                                    imageVector = if (isSummarySpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isSummarySpeaking) strings.stopForecastBigButton else strings.listenForecastBigButton,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (isSummarySpeaking) strings.stopForecastBigButton else strings.listenForecastBigButton,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    itemsIndexed(bundle.daily.take(7), key = { _, d -> d.dateIso }) { index, day ->
                        val isExpanded = expandedDayIso == day.dateIso
                        val dayHours = bundle.hourly.filter { it.timeIso.startsWith(day.dateIso) }
                        val speechId = "forecast_day_${day.dateIso}"
                        DailyForecastCard(
                            index = index,
                            day = day,
                            dayHours = dayHours,
                            settings = settings,
                            strings = strings,
                            isExpanded = isExpanded,
                            isThisSpeaking = isSpeaking && activeSpeechId == speechId,
                            onSpeakToggle = { text -> onSpeakToggle(speechId, text) },
                            onToggleExpand = {
                                expandedDayIso = if (isExpanded) null else day.dateIso
                            }
                        )
                    }

                    item {
                        AdMobBannerCard(testTag = "forecast_admob_banner")
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(
    index: Int,
    day: DailyForecast,
    dayHours: List<HourlyForecast>,
    settings: UserSettings,
    strings: LocalizedStrings,
    isExpanded: Boolean,
    isThisSpeaking: Boolean,
    onSpeakToggle: (String) -> Unit,
    onToggleExpand: () -> Unit
) {
    val narrative = remember(day, settings.language, settings.temperatureUnit, settings.windSpeedUnit) {
        ForecastNarrator.generateDailySummary(
            day = day,
            language = settings.language,
            tempUnit = settings.temperatureUnit,
            windUnit = settings.windSpeedUnit
        )
    }
    val dayHeader = WeatherFormatters.formatDayHeader(day.dateIso, index, settings.language, strings)
    val conditionText = WeatherFormatters.wmoConditionLabel(day.weatherCode, strings)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .testTag("forecast_day_card_$index")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    WeatherConditionGraphic(
                        weatherCode = day.weatherCode,
                        isDay = true,
                        size = 44.dp,
                        contentDesc = conditionText
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = dayHeader,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = conditionText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${WeatherFormatters.formatTemperature(day.tempMaxC, settings.temperatureUnit)} / ${WeatherFormatters.formatTemperature(day.tempMinC, settings.temperatureUnit)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = strings.rainProbability,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${day.precipitationProbabilityMax}% • ${String.format(Locale.US, "%.1f", day.precipitationSumMm)} mm",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Dynamic 3-4 sentence narrative forecast
            Text(
                text = narrative,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onSpeakToggle("$dayHeader. $narrative") },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("forecast_day_voice_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isThisSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isThisSpeaking) strings.stopVoiceLabel else strings.listenLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isThisSpeaking) strings.stopVoiceLabel else strings.listenLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isExpanded) strings.collapseDetails else strings.expandDetails,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) strings.collapseDetails else strings.expandDetails,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DetailMiniItem(
                            label = strings.expectedRainLabel,
                            value = "${String.format(Locale.US, "%.1f", day.precipitationSumMm)} mm"
                        )
                        DetailMiniItem(
                            label = strings.rainHoursLabel,
                            value = "${day.precipitationHours.toInt()} h"
                        )
                        DetailMiniItem(
                            label = strings.maxWindLabel,
                            value = WeatherFormatters.formatWindSpeed(day.windSpeedMaxKmh, settings.windSpeedUnit)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WindDirectionArrow(degrees = day.windDirectionDominantDeg, size = 20.dp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = WeatherFormatters.compassShort(day.windDirectionDominantDeg),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DetailMiniItem(
                            label = strings.windGusts,
                            value = WeatherFormatters.formatWindSpeed(day.windGustsMaxKmh, settings.windSpeedUnit)
                        )
                        DetailMiniItem(
                            label = strings.humidity,
                            value = "${day.avgHumidityPercent}%"
                        )
                        DetailMiniItem(
                            label = strings.sunrise,
                            value = WeatherFormatters.formatTimeFromIso(day.sunriseIso)
                        )
                        DetailMiniItem(
                            label = strings.sunset,
                            value = WeatherFormatters.formatTimeFromIso(day.sunsetIso)
                        )
                    }

                    if (dayHours.isNotEmpty()) {
                        Text(
                            text = strings.hourlyBreakdown,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(dayHours.filterIndexed { i, _ -> i % 3 == 0 }) { hr ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = WeatherFormatters.formatTimeFromIso(hr.timeIso),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = WeatherFormatters.formatTemperature(hr.temperatureC, settings.temperatureUnit, false),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${hr.precipitationProbability}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMiniItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
