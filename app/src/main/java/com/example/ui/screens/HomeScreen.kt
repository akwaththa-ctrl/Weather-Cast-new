package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalizedStrings
import com.example.localization.WeatherFormatters
import com.example.model.HourlyForecast
import com.example.model.UserSettings
import com.example.model.WeatherAlertItem
import com.example.model.WeatherBundle
import com.example.ui.WeatherUiState
import com.example.ui.components.AdMobBannerCard
import com.example.ui.components.WeatherConditionGraphic
import com.example.ui.components.WindDirectionArrow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWeatherColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    weatherState: WeatherUiState,
    settings: UserSettings,
    strings: LocalizedStrings,
    alerts: List<WeatherAlertItem>,
    isSpeakingCurrent: Boolean,
    onRefresh: () -> Unit,
    onOpenMenu: () -> Unit,
    onSpeakCurrentWeather: () -> Unit,
    onOpenLocationSearch: () -> Unit,
    onOpenStormMonitor: () -> Unit,
    onOpenWindFlow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weatherColors = LocalWeatherColors.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        when (weatherState) {
            is WeatherUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.loadingWeather,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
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
                    Icon(
                        imageVector = Icons.Rounded.CloudQueue,
                        contentDescription = strings.errorLoadingWeather,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.errorLoadingWeather,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("retry_weather_button")
                    ) {
                        Text(strings.retryLabel)
                    }
                }
            }

            is WeatherUiState.Success -> {
                val bundle = weatherState.bundle
                val today = bundle.daily.firstOrNull()
                val next24h = bundle.hourly.take(24)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Location & Action Bar
                    item {
                        HomeTopBar(
                            bundle = bundle,
                            strings = strings,
                            alertCount = alerts.size,
                            onOpenMenu = onOpenMenu,
                            onOpenLocationSearch = onOpenLocationSearch,
                            onOpenStormMonitor = onOpenStormMonitor,
                            onRefresh = onRefresh
                        )
                    }

                    // Offline warning notice if showing cached data
                    if (bundle.isFromCache) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = weatherColors.watchColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, weatherColors.watchColor.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${strings.offlineCachedBadge}: ${strings.offlineFallbackNotice}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    // Hero Current Weather Card
                    item {
                        HeroWeatherCard(
                            bundle = bundle,
                            settings = settings,
                            strings = strings,
                            minTempC = today?.tempMinC ?: bundle.current.temperatureC,
                            maxTempC = today?.tempMaxC ?: bundle.current.temperatureC
                        )
                    }

                    // Prominent Distinct-Colored Forecast Speaker Button
                    item {
                        Button(
                            onClick = onSpeakCurrentWeather,
                            shape = RoundedCornerShape(18.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = weatherColors.voiceButtonBg,
                                contentColor = weatherColors.voiceButtonFg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("home_voice_readout_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeakingCurrent) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isSpeakingCurrent) strings.stopForecastBigButton else strings.listenForecastBigButton,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isSpeakingCurrent) strings.stopForecastBigButton else strings.listenForecastBigButton,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Active Alert Banner if any warnings exist
                    if (alerts.isNotEmpty()) {
                        item {
                            val topAlert = alerts.first()
                            Card(
                                onClick = onOpenStormMonitor,
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = weatherColors.warningColor.copy(alpha = 0.16f)
                                ),
                                border = BorderStroke(1.dp, weatherColors.warningColor.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_alert_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Thunderstorm,
                                        contentDescription = topAlert.title,
                                        tint = weatherColors.warningColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${topAlert.title} (${alerts.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = topAlert.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick Shortcuts Row (Storm Monitor, Wind Flow, Cities)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionPill(
                                icon = Icons.Rounded.Thunderstorm,
                                label = strings.quickStormMonitor,
                                onClick = onOpenStormMonitor,
                                testTag = "quick_storm_monitor_button",
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionPill(
                                icon = Icons.Rounded.Air,
                                label = strings.quickWindFlow,
                                onClick = onOpenWindFlow,
                                testTag = "quick_wind_flow_button",
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionPill(
                                icon = Icons.Rounded.Search,
                                label = strings.quickSearchCities,
                                onClick = onOpenLocationSearch,
                                testTag = "quick_search_cities_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 24-Hour Outlook Strip
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.hourlyForecastTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = strings.forecastBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(next24h) { hour ->
                                    HourlyChip(
                                        hour = hour,
                                        settings = settings,
                                        strings = strings
                                    )
                                }
                            }
                        }
                    }

                    // Core Meteorological Telemetry Grid (2-column pairs)
                    item {
                        val c = bundle.current
                        val windCompass = WeatherFormatters.compassDirection(c.windDirectionDeg, strings)
                        val rainProbToday = today?.precipitationProbabilityMax ?: next24h.firstOrNull()?.precipitationProbability ?: 0

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(
                                    icon = Icons.Rounded.WaterDrop,
                                    title = strings.humidity,
                                    value = "${c.humidityPercent}%",
                                    subtitle = "${strings.cloudCover}: ${c.cloudCoverPercent}%",
                                    modifier = Modifier.weight(1f)
                                )
                                WindMetricCard(
                                    title = strings.wind,
                                    speedText = WeatherFormatters.formatWindSpeed(c.windSpeedKmh, settings.windSpeedUnit),
                                    directionText = "$windCompass (${c.windDirectionDeg}°)",
                                    gustsText = "${strings.windGusts}: ${WeatherFormatters.formatWindSpeed(c.windGustsKmh, settings.windSpeedUnit)}",
                                    degrees = c.windDirectionDeg,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(
                                    icon = Icons.Rounded.Compress,
                                    title = strings.pressure,
                                    value = "${c.pressureMslHpa.toInt()} hPa",
                                    subtitle = strings.observationBadge,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricCard(
                                    icon = Icons.Rounded.Visibility,
                                    title = strings.visibility,
                                    value = WeatherFormatters.formatVisibility(c.visibilityMeters),
                                    subtitle = "${strings.feelsLike}: ${WeatherFormatters.formatTemperature(c.apparentTemperatureC, settings.temperatureUnit)}",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(
                                    icon = Icons.Rounded.WaterDrop,
                                    title = strings.currentRainfall,
                                    value = "${String.format(Locale.US, "%.1f", c.precipitationMm)} mm",
                                    subtitle = "${strings.rainProbability}: $rainProbToday%",
                                    modifier = Modifier.weight(1f)
                                )
                                SunriseSunsetCard(
                                    sunriseLabel = strings.sunrise,
                                    sunsetLabel = strings.sunset,
                                    sunriseTime = today?.let { WeatherFormatters.formatTimeFromIso(it.sunriseIso) } ?: "--:--",
                                    sunsetTime = today?.let { WeatherFormatters.formatTimeFromIso(it.sunsetIso) } ?: "--:--",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Google AdMob Adaptive Banner
                    item {
                        AdMobBannerCard(testTag = "home_admob_banner")
                    }

                    // Data Reliability & Attribution Footer
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${strings.sourceLabel}: ${bundle.sourceName} (ECMWF/GFS)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${strings.lastUpdatedLabel}: ${WeatherFormatters.formatTimestamp(bundle.fetchedAtMillis)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    bundle: WeatherBundle,
    strings: LocalizedStrings,
    alertCount: Int,
    onOpenMenu: () -> Unit,
    onOpenLocationSearch: () -> Unit,
    onOpenStormMonitor: () -> Unit,
    onRefresh: () -> Unit
) {
    val dateFmt = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.ENGLISH)
    val todayText = dateFmt.format(Date())

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("open_side_menu_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = strings.menuButtonDesc,
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenLocationSearch)
                .padding(vertical = 4.dp, horizontal = 4.dp)
                .testTag("home_location_selector"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (bundle.location.isCurrentGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                contentDescription = strings.locationSearchTitle,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = listOfNotNull(
                        bundle.location.name,
                        bundle.location.country.takeIf { it.isNotBlank() }
                    ).joinToString(", "),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = todayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenStormMonitor,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_alerts_button")
            ) {
                BadgedBox(
                    badge = {
                        if (alertCount > 0) {
                            Badge(containerColor = MaterialTheme.colorScheme.error) {
                                Text(alertCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = strings.stormMonitorTitle,
                        tint = if (alertCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = strings.refreshLabel,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroWeatherCard(
    bundle: WeatherBundle,
    settings: UserSettings,
    strings: LocalizedStrings,
    minTempC: Double,
    maxTempC: Double
) {
    val weatherColors = LocalWeatherColors.current
    val c = bundle.current
    val conditionText = WeatherFormatters.wmoConditionLabel(c.weatherCode, strings)

    Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, weatherColors.glassBorder),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(weatherColors.heroTop, weatherColors.heroMid, weatherColors.heroBottom)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (bundle.isFromCache) strings.offlineCachedBadge else strings.observationBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Text(
                        text = WeatherFormatters.formatTimeFromIso(c.observationTimeIso),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = WeatherFormatters.formatTemperature(c.temperatureC, settings.temperatureUnit),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 56.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = conditionText,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White.copy(alpha = 0.95f)
                        )
                    }

                    WeatherConditionGraphic(
                        weatherCode = c.weatherCode,
                        isDay = c.isDay,
                        size = 86.dp,
                        contentDesc = conditionText
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${strings.feelsLike}: ${WeatherFormatters.formatTemperature(c.apparentTemperatureC, settings.temperatureUnit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Text(
                        text = "${strings.lowLabel} ${WeatherFormatters.formatTemperature(minTempC, settings.temperatureUnit)}  •  ${strings.highLabel} ${WeatherFormatters.formatTemperature(maxTempC, settings.temperatureUnit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HourlyChip(
    hour: HourlyForecast,
    settings: UserSettings,
    strings: LocalizedStrings
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.width(78.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = WeatherFormatters.formatTimeFromIso(hour.timeIso),
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            WeatherConditionGraphic(
                weatherCode = hour.weatherCode,
                isDay = true,
                size = 30.dp,
                contentDesc = WeatherFormatters.wmoConditionLabel(hour.weatherCode, strings)
            )
            Text(
                text = WeatherFormatters.formatTemperature(hour.temperatureC, settings.temperatureUnit, includeUnit = false),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${hour.precipitationProbability}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun MetricCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WindMetricCard(
    title: String,
    speedText: String,
    directionText: String,
    gustsText: String,
    degrees: Int,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                WindDirectionArrow(degrees = degrees, size = 24.dp)
            }
            Text(
                text = speedText,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = directionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = gustsText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SunriseSunsetCard(
    sunriseLabel: String,
    sunsetLabel: String,
    sunriseTime: String,
    sunsetTime: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = sunriseLabel,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = sunriseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sunriseTime,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WbTwilight,
                    contentDescription = sunsetLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = sunsetLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sunsetTime,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
