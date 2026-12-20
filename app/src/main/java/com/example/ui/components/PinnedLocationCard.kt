package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.localization.WeatherFormatters
import com.example.model.SavedLocation
import com.example.model.UserSettings
import com.example.ui.PinnedLocationUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWeatherColors
import java.util.Locale

@Composable
fun PinnedLocationCard(
    pinState: PinnedLocationUiState?,
    settings: UserSettings,
    strings: LocalizedStrings,
    onClearPin: () -> Unit,
    onUseLocation: (SavedLocation) -> Unit,
    onRetryPin: (Double, Double) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val weatherColors = LocalWeatherColors.current
    val hasActivePin = pinState != null
    val borderColor = if (hasActivePin) {
        Color(0xFFEF4444).copy(alpha = 0.72f)
    } else {
        weatherColors.oceanBlue.copy(alpha = 0.45f)
    }
    val headerTint = if (hasActivePin) {
        Color(0xFFEF4444).copy(alpha = 0.12f)
    } else {
        weatherColors.oceanBlue.copy(alpha = 0.10f)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pinned_location_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Distinct Top Header Frame Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerTint)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasActivePin) Color(0xFFEF4444).copy(alpha = 0.18f)
                            else weatherColors.oceanBlue.copy(alpha = 0.18f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = strings.pinnedLocationTitle,
                        tint = if (hasActivePin) Color(0xFFEF4444) else weatherColors.oceanBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.pinnedLocationTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (hasActivePin) Color(0xFFEF4444) else weatherColors.oceanBlue,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (pinState != null) {
                        val countrySuffix = pinState.bundle?.location?.country
                            ?.takeIf { it.isNotBlank() && !pinState.placeLabel.contains(it, ignoreCase = true) }
                            ?.let { " • $it" }
                            .orEmpty()
                        Text(
                            text = "${pinState.placeLabel}$countrySuffix",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = String.format(Locale.US, "%.4f°, %.4f°", pinState.latitude, pinState.longitude),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (pinState != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onRetryPin(pinState.latitude, pinState.longitude) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_pinned_location")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.refreshLabel,
                                tint = weatherColors.oceanBlue
                            )
                        }
                        IconButton(
                            onClick = onClearPin,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_pinned_location")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.clearPinLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = borderColor.copy(alpha = 0.35f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    pinState == null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = weatherColors.oceanBlue.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.pinEmptyStateBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    pinState.isLoading && pinState.bundle == null -> {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFFEF4444)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = strings.loadingPinWeather,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    pinState.error && pinState.bundle == null -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.errorLoadingWeather,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onRetryPin(pinState.latitude, pinState.longitude) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(strings.retryLabel)
                            }
                        }
                    }

                    pinState.bundle != null -> {
                        val bundle = pinState.bundle
                        val cur = bundle.current
                        val today = bundle.daily.firstOrNull()
                        val rainVal = maxOf(cur.precipitationMm, today?.precipitationSumMm ?: 0.0)
                        val rainProb = today?.precipitationProbabilityMax ?: 0
                        val visKm = (cur.visibilityMeters / 1000.0).coerceAtLeast(0.0)

                        // Full-width condition row so condition text never gets squeezed into narrow vertical lines
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WeatherConditionGraphic(
                                weatherCode = cur.weatherCode,
                                isDay = cur.isDay,
                                size = 46.dp,
                                contentDesc = WeatherFormatters.wmoConditionLabel(cur.weatherCode, strings)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = WeatherFormatters.wmoConditionLabel(cur.weatherCode, strings),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = WeatherFormatters.formatTimestamp(bundle.fetchedAtMillis),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = weatherColors.oceanBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Spacious 2-column metric grid so Sinhala/Tamil/English labels never truncate
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PinMetricPill(
                                icon = Icons.Rounded.Thermostat,
                                label = strings.layerTemperature,
                                value = WeatherFormatters.formatTemperature(cur.temperatureC, settings.temperatureUnit, false),
                                accent = weatherColors.earthBrown,
                                modifier = Modifier.weight(1f)
                            )
                            PinMetricPill(
                                icon = Icons.Rounded.DeviceThermostat,
                                label = strings.feelsLike,
                                value = WeatherFormatters.formatTemperature(cur.apparentTemperatureC, settings.temperatureUnit, false),
                                accent = weatherColors.earthBrown,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PinMetricPill(
                                icon = Icons.Rounded.WaterDrop,
                                label = strings.currentRainfall,
                                value = "${String.format(Locale.US, "%.1f mm", rainVal)} ($rainProb%)",
                                accent = weatherColors.oceanBlue,
                                modifier = Modifier.weight(1f)
                            )
                            PinMetricPill(
                                icon = Icons.Rounded.Air,
                                label = strings.windSpeed,
                                value = "${WeatherFormatters.formatWindSpeed(cur.windSpeedKmh, settings.windSpeedUnit)} ${WeatherFormatters.compassShort(cur.windDirectionDeg)}",
                                accent = weatherColors.forestGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PinMetricPill(
                                icon = Icons.Rounded.WaterDrop,
                                label = strings.humidity,
                                value = "${cur.humidityPercent}%",
                                accent = weatherColors.oceanBlue,
                                modifier = Modifier.weight(1f)
                            )
                            PinMetricPill(
                                icon = Icons.Rounded.Cloud,
                                label = strings.cloudCover,
                                value = "${cur.cloudCoverPercent}%",
                                accent = weatherColors.oceanBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PinMetricPill(
                                icon = Icons.Rounded.Compress,
                                label = strings.pressure,
                                value = "${cur.pressureMslHpa.toInt()} hPa",
                                accent = weatherColors.earthBrown,
                                modifier = Modifier.weight(1f)
                            )
                            PinMetricPill(
                                icon = Icons.Rounded.Visibility,
                                label = strings.visibility,
                                value = String.format(Locale.US, "%.1f km", visKm),
                                accent = weatherColors.forestGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FilledTonalButton(
                            onClick = { onUseLocation(bundle.location) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("use_pinned_location_button")
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.setAsLocationLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinMetricPill(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
