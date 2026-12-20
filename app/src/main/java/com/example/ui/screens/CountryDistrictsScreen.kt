package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.PushPin
import com.example.localization.LocalizedStrings
import com.example.localization.WeatherFormatters
import com.example.model.AlertSeverity
import com.example.model.DistrictWeatherItem
import com.example.model.GlobalStormMarker
import com.example.model.MapBaseStyle
import com.example.model.SavedLocation
import com.example.model.UserSettings
import com.example.model.WeatherAlertType
import com.example.ui.DistrictsUiState
import com.example.ui.PinnedLocationUiState
import com.example.ui.components.AdMobBannerCard
import com.example.ui.components.MapViewportState
import com.example.ui.components.PinnedLocationCard
import com.example.ui.components.SlippyMapUtils
import com.example.ui.components.ViewportTileGridLayer
import com.example.ui.components.WeatherConditionGraphic
import com.example.ui.components.WindDirectionArrow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWeatherColors
import com.example.voice.WeatherSpeechManager
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.ln

private enum class DistrictSortMode {
    NAME,
    RAIN,
    TEMP,
    WIND
}

private enum class CountryMapMetric {
    ALL,
    STORM,
    TEMP,
    RAIN,
    WIND
}

internal fun isDistrictStormZone(district: DistrictWeatherItem): Boolean {
    return district.weatherCode in setOf(95, 96, 99) ||
        maxOf(district.precipitationMm, district.dailyRainSumMm) >= 10.0 ||
        district.windSpeedKmh >= 35.0
}

internal fun isSevereDistrictStormZone(district: DistrictWeatherItem): Boolean {
    return district.weatherCode in setOf(95, 96, 99) ||
        maxOf(district.precipitationMm, district.dailyRainSumMm) >= 25.0 ||
        district.windSpeedKmh >= 50.0
}

internal fun computeCountryViewport(
    countryName: String,
    districts: List<DistrictWeatherItem>
): MapViewportState {
    if (countryName.equals("Sri Lanka", ignoreCase = true)) {
        return MapViewportState(centerLat = 7.87, centerLon = 80.70, zoomFloat = 6.35f)
    }
    if (districts.isEmpty()) {
        return MapViewportState(centerLat = 7.87, centerLon = 80.70, zoomFloat = 6.0f)
    }
    val minLat = districts.minOf { it.latitude }
    val maxLat = districts.maxOf { it.latitude }
    val minLon = districts.minOf { it.longitude }
    val maxLon = districts.maxOf { it.longitude }
    val centerLat = (minLat + maxLat) / 2.0
    val centerLon = (minLon + maxLon) / 2.0
    val maxSpan = maxOf(maxLat - minLat, maxLon - minLon).coerceAtLeast(0.6)
    val zoom = (ln(110.0 / maxSpan) / ln(2.0)).toFloat().coerceIn(2.6f, 8.2f)
    return MapViewportState(centerLat = centerLat, centerLon = centerLon, zoomFloat = zoom)
}

@Composable
fun CountryDistrictsScreen(
    districtsState: DistrictsUiState,
    settings: UserSettings,
    strings: LocalizedStrings,
    onRefresh: () -> Unit,
    onSelectDistrict: (DistrictWeatherItem) -> Unit,
    onOpenMenu: () -> Unit,
    globalStorms: List<GlobalStormMarker> = emptyList(),
    pinnedLocation: PinnedLocationUiState? = null,
    onDropPin: (Double, Double) -> Unit = { _, _ -> },
    onClearPin: () -> Unit = {},
    onUsePinnedLocation: (SavedLocation) -> Unit = {},
    isSpeaking: Boolean = false,
    activeSpeechId: String? = null,
    onSpeakToggle: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val weatherColors = LocalWeatherColors.current
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(DistrictSortMode.NAME) }
    var selectedDistrictId by remember(districtsState.districts) {
        mutableStateOf(districtsState.districts.firstOrNull()?.id)
    }
    val selectedDistrict = remember(districtsState.districts, selectedDistrictId) {
        districtsState.districts.firstOrNull { it.id == selectedDistrictId } ?: districtsState.districts.firstOrNull()
    }

    val filteredDistricts = remember(districtsState.districts, searchQuery, sortMode) {
        val q = searchQuery.trim()
        val matching = if (q.isEmpty()) {
            districtsState.districts
        } else {
            districtsState.districts.filter {
                it.name.contains(q, ignoreCase = true) || it.region.contains(q, ignoreCase = true)
            }
        }
        when (sortMode) {
            DistrictSortMode.NAME -> matching.sortedBy { it.name }
            DistrictSortMode.RAIN -> matching.sortedByDescending { maxOf(it.dailyRainSumMm, it.precipitationMm) }
            DistrictSortMode.TEMP -> matching.sortedByDescending { it.temperatureC }
            DistrictSortMode.WIND -> matching.sortedByDescending { it.windSpeedKmh }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("districts_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = strings.menuButtonDesc,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${districtsState.countryName} • ${strings.districtsHeaderSuffix}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val districtsSub = if (districtsState.lastUpdatedMillis > 0L) {
                            "${strings.districtsSubtitle} • ${WeatherFormatters.formatTimestamp(districtsState.lastUpdatedMillis)}"
                        } else {
                            strings.districtsSubtitle
                        }
                        Text(
                            text = districtsSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val isDistrictsSpeaking = isSpeaking && activeSpeechId == "country_districts_summary"
                    IconButton(
                        onClick = {
                            val summary = WeatherSpeechManager.buildCountryDistrictsSpeech(
                                districtsState = districtsState,
                                globalStorms = globalStorms,
                                settings = settings,
                                strings = strings
                            )
                            onSpeakToggle("country_districts_summary", summary)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("districts_header_voice_button")
                    ) {
                        Icon(
                            imageVector = if (isDistrictsSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isDistrictsSpeaking) strings.stopMapAudioButton else strings.listenMapAudioButton,
                            tint = if (isDistrictsSpeaking) MaterialTheme.colorScheme.error else weatherColors.voiceButtonBg
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("districts_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.refreshLabel,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Nature-inspired Country Summary Card
            if (districtsState.districts.isNotEmpty()) {
                item {
                    val warmest = districtsState.districts.maxByOrNull { it.temperatureC }
                    val wettest = districtsState.districts.maxByOrNull { maxOf(it.dailyRainSumMm, it.precipitationMm) }
                    val windiest = districtsState.districts.maxByOrNull { it.windSpeedKmh }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(weatherColors.heroTop, weatherColors.heroMid, weatherColors.heroBottom)
                                    )
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = districtsState.countryName,
                                    tint = Color.White
                                )
                                Text(
                                    text = "${districtsState.countryName} (${districtsState.districts.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CountryHighlightPill(
                                    title = warmest?.name ?: "--",
                                    metric = warmest?.let {
                                        WeatherFormatters.formatTemperature(it.temperatureC, settings.temperatureUnit, false)
                                    } ?: "--",
                                    icon = Icons.Rounded.Thermostat,
                                    accent = Color(0xFFFBBF24),
                                    modifier = Modifier.weight(1f)
                                )
                                CountryHighlightPill(
                                    title = wettest?.name ?: "--",
                                    metric = wettest?.let {
                                        val r = maxOf(it.precipitationMm, it.dailyRainSumMm)
                                        String.format(Locale.US, "%.1f mm", r)
                                    } ?: "--",
                                    icon = Icons.Rounded.WaterDrop,
                                    accent = Color(0xFF38BDF8),
                                    modifier = Modifier.weight(1f)
                                )
                                CountryHighlightPill(
                                    title = windiest?.name ?: "--",
                                    metric = windiest?.let {
                                        WeatherFormatters.formatWindSpeed(it.windSpeedKmh, settings.windSpeedUnit)
                                    } ?: "--",
                                    icon = Icons.Rounded.Air,
                                    accent = Color(0xFF4ADE80),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = strings.districtTapHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )

                            val isDistrictsSpeaking = isSpeaking && activeSpeechId == "country_districts_summary"
                            Button(
                                onClick = {
                                    val summary = WeatherSpeechManager.buildCountryDistrictsSpeech(
                                        districtsState = districtsState,
                                        globalStorms = globalStorms,
                                        settings = settings,
                                        strings = strings
                                    )
                                    onSpeakToggle("country_districts_summary", summary)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDistrictsSpeaking) MaterialTheme.colorScheme.error else Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("country_districts_voice_button")
                            ) {
                                Icon(
                                    imageVector = if (isDistrictsSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isDistrictsSpeaking) strings.stopMapAudioButton else strings.listenMapAudioButton,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isDistrictsSpeaking) strings.stopMapAudioButton else strings.listenMapAudioButton,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Interactive Country Map showing Storm Zones, Cyclones, Rainfall, Wind & Temperature
                item {
                    val nearbyGlobalStorms = remember(districtsState.countryName, districtsState.districts, globalStorms) {
                        WeatherSpeechManager.filterStormsNearCountry(
                            countryName = districtsState.countryName,
                            districts = districtsState.districts,
                            globalStorms = globalStorms
                        )
                    }
                    CountryInteractiveWeatherMapCard(
                        countryName = districtsState.countryName,
                        districts = districtsState.districts,
                        nearbyStorms = nearbyGlobalStorms,
                        selectedDistrict = selectedDistrict,
                        onSelectMapDistrict = { selectedDistrictId = it },
                        settings = settings,
                        strings = strings,
                        pinnedLocation = pinnedLocation,
                        onDropPin = onDropPin
                    )
                }

                // Separate Framed Pinned Location Card immediately below the Country Map
                item {
                    PinnedLocationCard(
                        pinState = pinnedLocation,
                        settings = settings,
                        strings = strings,
                        onClearPin = onClearPin,
                        onUseLocation = onUsePinnedLocation,
                        onRetryPin = onDropPin,
                        modifier = Modifier.testTag("country_pinned_location_frame")
                    )
                }

                // Selected District Weather Readout Strip (separate card below pin frame)
                if (selectedDistrict != null) {
                    item {
                        CountrySelectedDistrictStrip(
                            selectedDistrict = selectedDistrict,
                            settings = settings,
                            strings = strings,
                            onOpenDistrictForecast = onSelectDistrict
                        )
                    }
                }

                item {
                    AdMobBannerCard(testTag = "country_admob_banner")
                }
            }

            // Search + Sort Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchDistrictHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Clear, contentDescription = strings.closeLabel)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("districts_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = sortMode == DistrictSortMode.NAME,
                                onClick = { sortMode = DistrictSortMode.NAME },
                                label = { Text(strings.sortByName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = weatherColors.oceanBlue.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag("sort_district_name")
                            )
                        }
                        item {
                            FilterChip(
                                selected = sortMode == DistrictSortMode.RAIN,
                                onClick = { sortMode = DistrictSortMode.RAIN },
                                leadingIcon = { Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(strings.sortByRain) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = weatherColors.oceanBlue.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag("sort_district_rain")
                            )
                        }
                        item {
                            FilterChip(
                                selected = sortMode == DistrictSortMode.TEMP,
                                onClick = { sortMode = DistrictSortMode.TEMP },
                                leadingIcon = { Icon(Icons.Rounded.Thermostat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(strings.sortByTemp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = weatherColors.earthBrown.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag("sort_district_temp")
                            )
                        }
                        item {
                            FilterChip(
                                selected = sortMode == DistrictSortMode.WIND,
                                onClick = { sortMode = DistrictSortMode.WIND },
                                leadingIcon = { Icon(Icons.Rounded.Air, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(strings.sortByWind) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = weatherColors.forestGreen.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag("sort_district_wind")
                            )
                        }
                    }
                }
            }

            if (districtsState.isLoading && districtsState.districts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = strings.loadingDistricts,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (districtsState.error && districtsState.districts.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.errorLoadingWeather,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(strings.retryLabel)
                            }
                        }
                    }
                }
            } else {
                items(filteredDistricts, key = { it.id }) { district ->
                    DistrictWeatherCard(
                        district = district,
                        settings = settings,
                        strings = strings,
                        onClick = { onSelectDistrict(district) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CountryInteractiveWeatherMapCard(
    countryName: String,
    districts: List<DistrictWeatherItem>,
    nearbyStorms: List<GlobalStormMarker>,
    selectedDistrict: DistrictWeatherItem?,
    onSelectMapDistrict: (String) -> Unit,
    settings: UserSettings,
    strings: LocalizedStrings,
    pinnedLocation: PinnedLocationUiState?,
    onDropPin: (Double, Double) -> Unit
) {
    val weatherColors = LocalWeatherColors.current
    val density = LocalDensity.current
    val densityPx = density.density
    val textMeasurer = rememberTextMeasurer()

    var baseStyle by remember { mutableStateOf(MapBaseStyle.ROAD_MAP) }
    var metricMode by remember { mutableStateOf(CountryMapMetric.ALL) }
    var viewport by remember(countryName, districts.size) {
        mutableStateOf(computeCountryViewport(countryName, districts))
    }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    var windPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(36L)
            windPhase = (windPhase + 0.03f) % 1f
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("country_weather_map_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Map Title & Style Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = strings.countryMapTitle,
                    tint = weatherColors.oceanBlue
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$countryName • ${strings.countryMapTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.zoomLevelShort} ${String.format(Locale.US, "%.1fx", viewport.zoomFloat)} • ${strings.pinDropHint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("country_map_style_switcher")
            ) {
                SegmentedButton(
                    selected = baseStyle == MapBaseStyle.ROAD_MAP,
                    onClick = { baseStyle = MapBaseStyle.ROAD_MAP },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("country_map_road")
                ) {
                    Text(strings.mapStyleRoad, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = baseStyle == MapBaseStyle.SATELLITE_MAP,
                    onClick = { baseStyle = MapBaseStyle.SATELLITE_MAP },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.SatelliteAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("country_map_satellite")
                ) {
                    Text(strings.mapStyleSatellite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = metricMode == CountryMapMetric.ALL,
                    onClick = { metricMode = CountryMapMetric.ALL },
                    label = { Text(strings.countryMapAllMetrics) },
                    modifier = Modifier.testTag("country_metric_all")
                )
                FilterChip(
                    selected = metricMode == CountryMapMetric.STORM,
                    onClick = { metricMode = CountryMapMetric.STORM },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Thunderstorm,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(strings.countryStormZoneChip) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFEF4444).copy(alpha = 0.22f)
                    ),
                    modifier = Modifier.testTag("country_metric_storm")
                )
                FilterChip(
                    selected = metricMode == CountryMapMetric.RAIN,
                    onClick = { metricMode = CountryMapMetric.RAIN },
                    leadingIcon = { Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.currentRainfall) },
                    modifier = Modifier.testTag("country_metric_rain")
                )
                FilterChip(
                    selected = metricMode == CountryMapMetric.WIND,
                    onClick = { metricMode = CountryMapMetric.WIND },
                    leadingIcon = { Icon(Icons.Rounded.Air, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.windSpeed) },
                    modifier = Modifier.testTag("country_metric_wind")
                )
                FilterChip(
                    selected = metricMode == CountryMapMetric.TEMP,
                    onClick = { metricMode = CountryMapMetric.TEMP },
                    leadingIcon = { Icon(Icons.Rounded.Thermostat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.layerTemperature) },
                    modifier = Modifier.testTag("country_metric_temp")
                )
            }

            // Interactive Country Map Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.95f)
                    .clip(RoundedCornerShape(16.dp))
                    .clipToBounds()
                    .background(Color(0xFF0A1628))
                    .onSizeChanged { mapSize = it }
                    .pointerInput(districts, viewport) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                if (mapSize.width <= 0 || mapSize.height <= 0) return@detectTapGestures
                                val tapThresholdPx = 24.dp.toPx()
                                var nearest: DistrictWeatherItem? = null
                                var bestDist = Float.MAX_VALUE
                                districts.forEach { d ->
                                    val pt = SlippyMapUtils.projectLatLonToViewport(
                                        lat = d.latitude,
                                        lon = d.longitude,
                                        viewport = viewport,
                                        canvasWidth = mapSize.width.toFloat(),
                                        canvasHeight = mapSize.height.toFloat(),
                                        densityPxPerDp = densityPx
                                    )
                                    val dist = hypot(pt.x - tapOffset.x, pt.y - tapOffset.y)
                                    if (dist < tapThresholdPx && dist < bestDist) {
                                        bestDist = dist
                                        nearest = d
                                    }
                                }
                                nearest?.let { onSelectMapDistrict(it.id) }
                                val (lat, lon) = SlippyMapUtils.unprojectViewportToLatLon(
                                    tapOffset = tapOffset,
                                    viewport = viewport,
                                    canvasWidth = mapSize.width.toFloat(),
                                    canvasHeight = mapSize.height.toFloat(),
                                    densityPxPerDp = densityPx
                                )
                                onDropPin(lat, lon)
                            },
                            onLongPress = { tapOffset ->
                                if (mapSize.width <= 0 || mapSize.height <= 0) return@detectTapGestures
                                val (lat, lon) = SlippyMapUtils.unprojectViewportToLatLon(
                                    tapOffset = tapOffset,
                                    viewport = viewport,
                                    canvasWidth = mapSize.width.toFloat(),
                                    canvasHeight = mapSize.height.toFloat(),
                                    densityPxPerDp = densityPx
                                )
                                onDropPin(lat, lon)
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val zoomDelta = (ln(zoom.toDouble()) / ln(2.0)).toFloat()
                            val nextZoom = (viewport.zoomFloat + zoomDelta).coerceIn(
                                SlippyMapUtils.MIN_VIEWPORT_ZOOM,
                                SlippyMapUtils.MAX_VIEWPORT_ZOOM
                            )
                            val zoomed = viewport.copy(zoomFloat = nextZoom)
                            viewport = SlippyMapUtils.panViewport(zoomed, pan, densityPx)
                        }
                    }
            ) {
                ViewportTileGridLayer(
                    viewport = viewport,
                    maxTileZoom = 12,
                    tileUrlProvider = { z, x, y ->
                        when (baseStyle) {
                            MapBaseStyle.ROAD_MAP -> SlippyMapUtils.osmTileUrl(z, x, y)
                            MapBaseStyle.SATELLITE_MAP -> SlippyMapUtils.esriSatelliteTileUrl(z, x, y)
                        }
                    },
                    alpha = 0.94f,
                    contentDesc = "$countryName ${strings.countryMapTitle}"
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val showStormZones = metricMode == CountryMapMetric.ALL || metricMode == CountryMapMetric.STORM
                    val showRain = metricMode == CountryMapMetric.ALL || metricMode == CountryMapMetric.RAIN || metricMode == CountryMapMetric.STORM
                    val showWind = metricMode == CountryMapMetric.ALL || metricMode == CountryMapMetric.WIND
                    val minPillSpacingPx = 56.dp.toPx()
                    val stormDash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), windPhase * 32f)

                    // 0. Clear Storm & Thunder Zones across affected Country Districts
                    if (showStormZones) {
                        districts.filter { isDistrictStormZone(it) }.forEach { d ->
                            val pos = SlippyMapUtils.projectLatLonToViewport(
                                d.latitude, d.longitude, viewport, size.width, size.height, densityPx
                            )
                            if (pos.x !in -90f..(size.width + 90f) || pos.y !in -90f..(size.height + 90f)) {
                                return@forEach
                            }
                            val severe = isSevereDistrictStormZone(d)
                            val zoneColor = if (severe) Color(0xFFEF4444) else Color(0xFFF97316)
                            val zoneRadius = if (severe) 42.dp.toPx() else 34.dp.toPx()
                            val pulseRadius = zoneRadius * 0.65f + 14.dp.toPx() * windPhase

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        zoneColor.copy(alpha = 0.45f),
                                        zoneColor.copy(alpha = 0.18f),
                                        Color.Transparent
                                    ),
                                    center = pos,
                                    radius = zoneRadius * 1.25f
                                ),
                                radius = zoneRadius * 1.25f,
                                center = pos
                            )
                            drawCircle(
                                color = zoneColor.copy(alpha = 0.92f),
                                radius = zoneRadius,
                                center = pos,
                                style = Stroke(width = 2.0.dp.toPx(), pathEffect = stormDash)
                            )
                            drawCircle(
                                color = Color(0xFFFEF08A).copy(alpha = (0.90f - windPhase * 0.65f).coerceIn(0.2f, 0.9f)),
                                radius = pulseRadius,
                                center = pos,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }

                    // 1. Rainfall intensity halos
                    if (showRain) {
                        districts.forEach { d ->
                            val rain = maxOf(d.precipitationMm, d.dailyRainSumMm)
                            if (rain > 0.1 || d.rainProbabilityPercent >= 40) {
                                val pos = SlippyMapUtils.projectLatLonToViewport(
                                    d.latitude, d.longitude, viewport, size.width, size.height, densityPx
                                )
                                if (pos.x !in -60f..(size.width + 60f) || pos.y !in -60f..(size.height + 60f)) {
                                    return@forEach
                                }
                                val radiusPx = (24.dp.toPx() + rain.toFloat().coerceAtMost(40f) * 0.9f)
                                val intensity = (0.16f + (rain.toFloat() / 35f).coerceIn(0f, 0.36f))
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF0284C7).copy(alpha = intensity),
                                            Color(0xFF38BDF8).copy(alpha = intensity * 0.35f),
                                            Color.Transparent
                                        ),
                                        center = pos,
                                        radius = radiusPx
                                    ),
                                    radius = radiusPx,
                                    center = pos
                                )
                            }
                        }
                    }

                    // 2. Animated Wind direction vectors
                    if (showWind) {
                        districts.forEachIndexed { idx, d ->
                            val pos = SlippyMapUtils.projectLatLonToViewport(
                                d.latitude, d.longitude, viewport, size.width, size.height, densityPx
                            )
                            if (pos.x !in -40f..(size.width + 40f) || pos.y !in -40f..(size.height + 40f)) {
                                return@forEachIndexed
                            }
                            val windTint = when {
                                d.windSpeedKmh >= 35.0 -> Color(0xFFF59E0B)
                                d.windSpeedKmh >= 20.0 -> Color(0xFF38BDF8)
                                else -> Color(0xFF22C55E)
                            }
                            val pulseOffset = (((windPhase + idx * 0.11f) % 1f) - 0.5f) * 6.dp.toPx()
                            val arrowLen = 18.dp.toPx()
                            rotate(degrees = d.windDirectionDeg.toFloat(), pivot = pos) {
                                val start = Offset(pos.x, pos.y + arrowLen * 0.5f - pulseOffset)
                                val tip = Offset(pos.x, pos.y - arrowLen * 0.5f - pulseOffset)
                                drawLine(
                                    color = windTint.copy(alpha = 0.88f),
                                    start = start,
                                    end = tip,
                                    strokeWidth = 2.4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                val head = Path().apply {
                                    moveTo(tip.x, tip.y - 3.dp.toPx())
                                    lineTo(tip.x - 4.dp.toPx(), tip.y + 4.dp.toPx())
                                    lineTo(tip.x + 4.dp.toPx(), tip.y + 4.dp.toPx())
                                    close()
                                }
                                drawPath(path = head, color = windTint)
                            }
                        }
                    }

                    // 3. District Dots + Non-Overlapping Weather Metric Badges
                    val orderedDistricts = districts.sortedWith(
                        compareByDescending<DistrictWeatherItem> { it.id == selectedDistrict?.id }
                            .thenByDescending { maxOf(it.precipitationMm, it.dailyRainSumMm) + it.windSpeedKmh * 0.2 }
                    )
                    val placedBadgeCenters = mutableListOf<Offset>()

                    orderedDistricts.forEach { d ->
                        val pos = SlippyMapUtils.projectLatLonToViewport(
                            d.latitude, d.longitude, viewport, size.width, size.height, densityPx
                        )
                        if (pos.x !in 0f..size.width || pos.y !in 0f..size.height) return@forEach

                        val isSelected = d.id == selectedDistrict?.id
                        val dotColor = when (metricMode) {
                            CountryMapMetric.STORM -> when {
                                isSevereDistrictStormZone(d) -> Color(0xFFEF4444)
                                isDistrictStormZone(d) -> Color(0xFFF59E0B)
                                else -> Color(0xFF38BDF8)
                            }
                            CountryMapMetric.TEMP, CountryMapMetric.ALL -> when {
                                d.temperatureC >= 31.0 -> Color(0xFFF97316)
                                d.temperatureC <= 22.0 -> Color(0xFF38BDF8)
                                else -> Color(0xFFFBBF24)
                            }
                            CountryMapMetric.RAIN -> Color(0xFF38BDF8)
                            CountryMapMetric.WIND -> Color(0xFF4ADE80)
                        }

                        if (isSelected) {
                            drawCircle(
                                color = Color.White,
                                radius = 9.dp.toPx(),
                                center = pos,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                        drawCircle(
                            color = dotColor,
                            radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                            center = pos
                        )

                        val stormActive = isDistrictStormZone(d)
                        val canPlaceBadge = isSelected || stormActive || placedBadgeCenters.none {
                            hypot(it.x - pos.x, it.y - pos.y) < minPillSpacingPx
                        }

                        if (canPlaceBadge) {
                            placedBadgeCenters.add(pos)
                            val rainVal = if (d.precipitationMm > 0.05) d.precipitationMm else d.dailyRainSumMm
                            val tempStr = WeatherFormatters.formatTemperature(d.temperatureC, settings.temperatureUnit, false)
                            val rainStr = String.format(Locale.US, "%.1fmm", rainVal)
                            val windStr = WeatherFormatters.formatWindSpeed(d.windSpeedKmh, settings.windSpeedUnit)

                            val metricLine = when (metricMode) {
                                CountryMapMetric.ALL -> "$tempStr • $rainStr • $windStr"
                                CountryMapMetric.STORM -> if (stormActive) "⚡ $rainStr • $windStr" else "$rainStr • $windStr"
                                CountryMapMetric.TEMP -> tempStr
                                CountryMapMetric.RAIN -> "$rainStr (${d.rainProbabilityPercent}%)"
                                CountryMapMetric.WIND -> windStr
                            }
                            val titleLine = if (stormActive) "⚡ ${d.name}" else d.name
                            val badgeText = "$titleLine\n$metricLine"
                            val measured = textMeasurer.measure(
                                text = badgeText,
                                style = TextStyle(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = if (isSelected || stormActive) FontWeight.Bold else FontWeight.SemiBold,
                                    color = Color.White
                                )
                            )
                            val padH = 5.dp.toPx()
                            val padV = 3.dp.toPx()
                            val boxW = measured.size.width + padH * 2
                            val boxH = measured.size.height + padV * 2
                            val boxX = (pos.x - boxW / 2f).coerceIn(4f, (size.width - boxW - 4f).coerceAtLeast(4f))
                            val boxY = (pos.y - boxH - 10.dp.toPx()).coerceIn(4f, (size.height - boxH - 4f).coerceAtLeast(4f))

                            drawRoundRect(
                                color = when {
                                    stormActive -> Color(0xEE7F1D1D)
                                    isSelected -> Color(0xEE0F294A)
                                    else -> Color(0xCC091526)
                                },
                                topLeft = Offset(boxX, boxY),
                                size = Size(boxW, boxH),
                                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                            )
                            if (isSelected || stormActive) {
                                drawRoundRect(
                                    color = if (stormActive) Color(0xFFEF4444) else Color(0xFF38BDF8),
                                    topLeft = Offset(boxX, boxY),
                                    size = Size(boxW, boxH),
                                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(boxX + padH, boxY + padV)
                            )
                        }
                    }

                    // 3b. Active Cyclones / Major Storms near or inside Country Viewport
                    if (showStormZones) {
                        nearbyStorms.forEach { storm ->
                            val pos = SlippyMapUtils.projectLatLonToViewport(
                                storm.latitude, storm.longitude, viewport, size.width, size.height, densityPx
                            )
                            if (pos.x in -100f..(size.width + 100f) && pos.y in -100f..(size.height + 100f)) {
                                val stormColor = when (storm.severity) {
                                    AlertSeverity.WARNING -> Color(0xFFEF4444)
                                    AlertSeverity.WATCH -> Color(0xFFF97316)
                                    AlertSeverity.ADVISORY -> Color(0xFFFACC15)
                                }
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(stormColor.copy(alpha = 0.45f), Color.Transparent),
                                        center = pos,
                                        radius = 42.dp.toPx()
                                    ),
                                    radius = 42.dp.toPx(),
                                    center = pos
                                )
                                drawCircle(
                                    color = stormColor,
                                    radius = (18f + 12f * windPhase).dp.toPx(),
                                    center = pos,
                                    style = Stroke(width = 2.2.dp.toPx())
                                )
                                if (storm.type == WeatherAlertType.CYCLONE) {
                                    rotate(degrees = windPhase * 360f, pivot = pos) {
                                        drawArc(
                                            color = Color.White,
                                            startAngle = 15f,
                                            sweepAngle = 115f,
                                            useCenter = false,
                                            topLeft = Offset(pos.x - 10.dp.toPx(), pos.y - 10.dp.toPx()),
                                            size = Size(20.dp.toPx(), 20.dp.toPx()),
                                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = Color.White,
                                            startAngle = 195f,
                                            sweepAngle = 115f,
                                            useCenter = false,
                                            topLeft = Offset(pos.x - 10.dp.toPx(), pos.y - 10.dp.toPx()),
                                            size = Size(20.dp.toPx(), 20.dp.toPx()),
                                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                drawCircle(color = stormColor, radius = 5.5.dp.toPx(), center = pos)
                                val stormTag = "🌀 ${storm.title.take(24)}\n● ${String.format(Locale.US, "%.2f°, %.2f°", storm.latitude, storm.longitude)}"
                                val measured = textMeasurer.measure(
                                    text = stormTag,
                                    style = TextStyle(color = Color.White, fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold)
                                )
                                val tagX = (pos.x + 12f).coerceIn(6f, (size.width - measured.size.width - 14f).coerceAtLeast(6f))
                                val tagY = (pos.y - measured.size.height - 6f).coerceIn(6f, (size.height - measured.size.height - 8f).coerceAtLeast(6f))
                                drawRoundRect(
                                    color = stormColor.copy(alpha = 0.94f),
                                    topLeft = Offset(tagX, tagY),
                                    size = Size(measured.size.width + 10f, measured.size.height + 6f),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                drawText(textLayoutResult = measured, topLeft = Offset(tagX + 5f, tagY + 3f))
                            }
                        }
                    }

                    // 4. Dropped Custom Pin Marker with live radar pulse
                    pinnedLocation?.let { pin ->
                        val pinPos = SlippyMapUtils.projectLatLonToViewport(
                            pin.latitude, pin.longitude, viewport, size.width, size.height, densityPx
                        )
                        if (pinPos.x in -30f..(size.width + 30f) && pinPos.y in -30f..(size.height + 30f)) {
                            drawCircle(
                                color = Color(0xFFEF4444).copy(alpha = (0.7f - windPhase * 0.55f).coerceIn(0.15f, 0.7f)),
                                radius = (10f + 12f * windPhase).dp.toPx(),
                                center = pinPos,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            val headCenter = Offset(pinPos.x, pinPos.y - 16.dp.toPx())
                            drawLine(
                                color = Color.White,
                                start = headCenter,
                                end = pinPos,
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = Color.White, radius = 9.dp.toPx(), center = headCenter)
                            drawCircle(color = Color(0xFFEF4444), radius = 7.dp.toPx(), center = headCenter)
                            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = headCenter)
                        }
                    }
                }

                // Floating Zoom Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC091526),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        IconButton(
                            onClick = {
                                viewport = viewport.copy(
                                    zoomFloat = (viewport.zoomFloat + 0.8f).coerceAtMost(SlippyMapUtils.MAX_VIEWPORT_ZOOM)
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("country_map_zoom_in")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.zoomInLabel, tint = Color.White)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC091526),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        IconButton(
                            onClick = {
                                viewport = viewport.copy(
                                    zoomFloat = (viewport.zoomFloat - 0.8f).coerceAtLeast(SlippyMapUtils.MIN_VIEWPORT_ZOOM)
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("country_map_zoom_out")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = strings.zoomOutLabel, tint = Color.White)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC091526),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        IconButton(
                            onClick = { viewport = computeCountryViewport(countryName, districts) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("country_map_reset")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetZoomLabel, tint = Color.White)
                        }
                    }
                }
            }

            // Storm Zones & Map Legend Bar directly under the Country Map canvas
            val activeStormDistricts = remember(districts) { districts.filter { isDistrictStormZone(it) } }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (activeStormDistricts.isNotEmpty() || nearbyStorms.isNotEmpty()) {
                    Color(0xFFEF4444).copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                border = BorderStroke(
                    1.dp,
                    if (activeStormDistricts.isNotEmpty() || nearbyStorms.isNotEmpty()) {
                        Color(0xFFEF4444).copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("country_storm_zones_legend")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (nearbyStorms.isNotEmpty()) Icons.Rounded.Cyclone else Icons.Rounded.Thunderstorm,
                            contentDescription = strings.countryStormZonesTitle,
                            tint = if (activeStormDistricts.isNotEmpty() || nearbyStorms.isNotEmpty()) Color(0xFFEF4444) else weatherColors.forestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (activeStormDistricts.isNotEmpty() || nearbyStorms.isNotEmpty()) {
                                "${strings.countryStormZonesTitle}: ${activeStormDistricts.size + nearbyStorms.size}"
                            } else {
                                strings.noCountryStormZonesNote
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CountryMapLegendChip(color = Color(0xFFEF4444), label = strings.stormZoneLegendLabel)
                        CountryMapLegendChip(color = Color(0xFFF97316), label = strings.cycloneBadgeLabel)
                        CountryMapLegendChip(color = Color(0xFF0284C7), label = strings.currentRainfall)
                        CountryMapLegendChip(color = Color(0xFF22C55E), label = strings.windSpeed)
                    }
                }
            }
        }
    }
}

@Composable
private fun CountryMapLegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CountrySelectedDistrictStrip(
    selectedDistrict: DistrictWeatherItem,
    settings: UserSettings,
    strings: LocalizedStrings,
    onOpenDistrictForecast: (DistrictWeatherItem) -> Unit
) {
    val weatherColors = LocalWeatherColors.current
    val rainVal = if (selectedDistrict.precipitationMm > 0.05) {
        selectedDistrict.precipitationMm
    } else {
        selectedDistrict.dailyRainSumMm
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, weatherColors.oceanBlue.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("country_map_selected_strip")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeatherConditionGraphic(
                    weatherCode = selectedDistrict.weatherCode,
                    isDay = true,
                    size = 34.dp,
                    contentDesc = selectedDistrict.name
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedDistrict.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = WeatherFormatters.wmoConditionLabel(selectedDistrict.weatherCode, strings),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = { onOpenDistrictForecast(selectedDistrict) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("country_map_open_forecast")
                ) {
                    Text(strings.countryMapOpenForecast)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DistrictMetricTile(
                    icon = Icons.Rounded.WaterDrop,
                    label = strings.currentRainfall,
                    value = "${String.format(Locale.US, "%.1f mm", rainVal)} (${selectedDistrict.rainProbabilityPercent}%)",
                    accent = weatherColors.oceanBlue,
                    modifier = Modifier.weight(1.1f)
                )
                DistrictMetricTile(
                    icon = Icons.Rounded.Thermostat,
                    label = strings.layerTemperature,
                    value = WeatherFormatters.formatTemperature(selectedDistrict.temperatureC, settings.temperatureUnit, false),
                    accent = weatherColors.earthBrown,
                    modifier = Modifier.weight(0.8f)
                )
                DistrictMetricTile(
                    icon = Icons.Rounded.Air,
                    label = strings.windSpeed,
                    value = WeatherFormatters.formatWindSpeed(selectedDistrict.windSpeedKmh, settings.windSpeedUnit),
                    accent = weatherColors.forestGreen,
                    modifier = Modifier.weight(1.0f)
                )
            }
        }
    }
}

@Composable
private fun CountryHighlightPill(
    title: String,
    metric: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = metric,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DistrictWeatherCard(
    district: DistrictWeatherItem,
    settings: UserSettings,
    strings: LocalizedStrings,
    onClick: () -> Unit
) {
    val weatherColors = LocalWeatherColors.current
    val condLabel = WeatherFormatters.wmoConditionLabel(district.weatherCode, strings)
    val rainValue = if (district.precipitationMm > 0.05) district.precipitationMm else district.dailyRainSumMm

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("district_card_${district.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeatherConditionGraphic(
                    weatherCode = district.weatherCode,
                    isDay = true,
                    size = 42.dp,
                    contentDesc = condLabel
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = weatherColors.forestGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = district.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isDistrictStormZone(district)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFEF4444).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "⚡ ${strings.stormZoneLegendLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEF4444),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (district.region.isNotBlank()) "${district.region} • $condLabel" else condLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = WeatherFormatters.formatTemperature(district.temperatureC, settings.temperatureUnit, false),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Separate distinct chips for Rainfall, Temperature, Wind Speed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DistrictMetricTile(
                    icon = Icons.Rounded.WaterDrop,
                    label = strings.currentRainfall,
                    value = "${String.format(Locale.US, "%.1f mm", rainValue)} (${district.rainProbabilityPercent}%)",
                    accent = weatherColors.oceanBlue,
                    modifier = Modifier.weight(1.15f)
                )
                DistrictMetricTile(
                    icon = Icons.Rounded.Thermostat,
                    label = strings.layerTemperature,
                    value = WeatherFormatters.formatTemperature(district.temperatureC, settings.temperatureUnit, false),
                    accent = weatherColors.earthBrown,
                    modifier = Modifier.weight(0.85f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = weatherColors.forestGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, weatherColors.forestGreen.copy(alpha = 0.28f)),
                    modifier = Modifier.weight(1.05f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            WindDirectionArrow(
                                degrees = district.windDirectionDeg,
                                size = 14.dp,
                                tint = weatherColors.forestGreen
                            )
                            Text(
                                text = strings.windSpeed,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = WeatherFormatters.formatWindSpeed(district.windSpeedKmh, settings.windSpeedUnit),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DistrictMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
