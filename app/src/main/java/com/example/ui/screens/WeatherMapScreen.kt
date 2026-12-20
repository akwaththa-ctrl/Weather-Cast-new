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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import com.example.localization.LocalizedStrings
import com.example.localization.WeatherFormatters
import com.example.model.AlertSeverity
import com.example.model.GlobalStormMarker
import com.example.model.GridWeatherPoint
import com.example.model.MapBaseStyle
import com.example.model.SavedLocation
import com.example.model.UserSettings
import com.example.model.WeatherAlertType
import com.example.model.WeatherMapLayer
import com.example.ui.PinnedLocationUiState
import com.example.ui.WeatherMapUiState
import com.example.ui.WeatherViewModel
import com.example.ui.components.MapViewportState
import com.example.ui.components.PinnedLocationCard
import com.example.ui.components.SlippyMapUtils
import com.example.ui.components.ViewportTileGridLayer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWeatherColors
import com.example.voice.WeatherSpeechManager
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin

private data class MapRegionPreset(
    val id: String,
    val label: String,
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Float
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherMapScreen(
    mapState: WeatherMapUiState,
    quickCities: List<SavedLocation>,
    settings: UserSettings,
    strings: LocalizedStrings,
    onRefresh: () -> Unit,
    onOpenMenu: () -> Unit,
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
    val density = LocalDensity.current

    var baseStyle by remember { mutableStateOf(MapBaseStyle.SATELLITE_MAP) }
    var activeLayers by remember {
        mutableStateOf(
            setOf(
                WeatherMapLayer.CLOUD_COVER,
                WeatherMapLayer.STORM_CELLS,
                WeatherMapLayer.RAINFALL_RADAR,
                WeatherMapLayer.WIND_SPEED,
                WeatherMapLayer.WIND_DIRECTION
            )
        )
    }

    var timelineHourIndex by remember { mutableIntStateOf(0) }
    var isWindPlaying by remember { mutableStateOf(true) }
    var windPhase by remember { mutableFloatStateOf(0f) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedStormId by remember { mutableStateOf<String?>(null) }

    // Default to global World Weather Map view
    var viewport by remember {
        mutableStateOf(
            MapViewportState(
                centerLat = 14.0,
                centerLon = 35.0,
                zoomFloat = 1.45f
            )
        )
    }
    var selectedPresetId by remember { mutableStateOf("world") }

    val presets = remember(strings) {
        listOf(
            MapRegionPreset("world", strings.presetWorld, 14.0, 35.0, 1.45f),
            MapRegionPreset("srilanka", strings.presetSriLanka, 7.87, 80.65, 7.1f),
            MapRegionPreset("asia", strings.presetAsia, 11.0, 82.0, 3.6f),
            MapRegionPreset("europe", strings.presetEurope, 49.0, 12.0, 3.9f),
            MapRegionPreset("americas", strings.presetAmericas, 18.0, -80.0, 2.7f)
        )
    }

    val maxTimelineHours = remember(mapState.gridPoints) {
        (mapState.gridPoints.firstOrNull()?.hourlyWind?.size ?: 24).coerceAtMost(48)
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(32L)
            windPhase = (windPhase + 0.025f) % 1f
        }
    }

    LaunchedEffect(isWindPlaying, maxTimelineHours) {
        if (isWindPlaying && maxTimelineHours > 1) {
            while (true) {
                delay(1400L)
                timelineHourIndex = (timelineHourIndex + 1) % maxTimelineHours
            }
        }
    }

    val safeHourIdx = timelineHourIndex.coerceIn(0, (maxTimelineHours - 1).coerceAtLeast(0))
    val currentTimelineLabel = remember(mapState.gridPoints, safeHourIdx) {
        val sample = mapState.gridPoints.firstOrNull()?.hourlyWind?.getOrNull(safeHourIdx)
        if (safeHourIdx == 0 || sample == null) strings.nowLabel
        else "+${safeHourIdx}h (${WeatherFormatters.formatTimeFromIso(sample.timeIso)})"
    }

    val stormPoints = remember(mapState.gridPoints) {
        mapState.gridPoints.filter { pt -> WeatherViewModel.isStormCellPoint(pt) }
    }
    val avgCloudCover = remember(mapState.gridPoints) {
        if (mapState.gridPoints.isEmpty()) 0 else mapState.gridPoints.map { it.cloudCoverPercent }.average().roundToInt()
    }
    val lowestPressurePoint = remember(mapState.gridPoints) {
        mapState.gridPoints.minByOrNull { it.pressureMslHpa }
    }

    val textMeasurer = rememberTextMeasurer()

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
                            .testTag("weather_map_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = strings.menuButtonDesc,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.worldMapTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val syncText = if (mapState.lastUpdatedMillis > 0L) {
                            "${strings.worldMapSubtitle} • ${WeatherFormatters.formatTimestamp(mapState.lastUpdatedMillis)}"
                        } else {
                            strings.worldMapSubtitle
                        }
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val isMapSpeaking = isSpeaking && activeSpeechId == "world_map_summary"
                    IconButton(
                        onClick = {
                            val summary = WeatherSpeechManager.buildGlobalMapSpeech(mapState, settings, strings)
                            onSpeakToggle("world_map_summary", summary)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_header_voice_button")
                    ) {
                        Icon(
                            imageVector = if (isMapSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMapSpeaking) strings.stopMapAudioButton else strings.listenMapAudioButton,
                            tint = if (isMapSpeaking) MaterialTheme.colorScheme.error else weatherColors.voiceButtonBg
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("weather_map_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.refreshLabel,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Dedicated Voice Summary Button for Global Weather Map
            item {
                val isMapSpeaking = isSpeaking && activeSpeechId == "world_map_summary"
                Button(
                    onClick = {
                        val summary = WeatherSpeechManager.buildGlobalMapSpeech(mapState, settings, strings)
                        onSpeakToggle("world_map_summary", summary)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMapSpeaking) MaterialTheme.colorScheme.error else weatherColors.voiceButtonBg,
                        contentColor = if (isMapSpeaking) MaterialTheme.colorScheme.onError else weatherColors.voiceButtonFg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("weather_map_voice_button")
                ) {
                    Icon(
                        imageVector = if (isMapSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMapSpeaking) strings.stopMapAudioButton else strings.listenMapAudioButton,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMapSpeaking) strings.stopMapAudioButton else strings.listenMapAudioButton,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Road Map vs. Satellite Map Base Switcher
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_base_style_switcher")
                ) {
                    SegmentedButton(
                        selected = baseStyle == MapBaseStyle.SATELLITE_MAP,
                        onClick = { baseStyle = MapBaseStyle.SATELLITE_MAP },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = { Icon(Icons.Rounded.SatelliteAlt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = weatherColors.oceanBlue.copy(alpha = 0.22f),
                            activeContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("map_style_satellite")
                    ) {
                        Text(strings.mapStyleSatellite, fontWeight = FontWeight.SemiBold)
                    }
                    SegmentedButton(
                        selected = baseStyle == MapBaseStyle.ROAD_MAP,
                        onClick = { baseStyle = MapBaseStyle.ROAD_MAP },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = weatherColors.forestGreen.copy(alpha = 0.22f),
                            activeContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("map_style_road")
                    ) {
                        Text(strings.mapStyleRoad, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // World & Regional Quick-Jump Presets
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(presets.size) { index ->
                        val preset = presets[index]
                        FilterChip(
                            selected = selectedPresetId == preset.id,
                            onClick = {
                                selectedPresetId = preset.id
                                viewport = MapViewportState(
                                    centerLat = preset.centerLat,
                                    centerLon = preset.centerLon,
                                    zoomFloat = preset.zoom
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = weatherColors.oceanBlue.copy(alpha = 0.24f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("map_preset_${preset.id}")
                        )
                    }
                }
            }

            // Toggleable Weather Map Layers
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.mapLayersTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LayerChip(
                            label = strings.layerCloudCover,
                            icon = Icons.Rounded.Cloud,
                            selected = WeatherMapLayer.CLOUD_COVER in activeLayers,
                            accent = weatherColors.oceanBlue,
                            tag = "layer_cloud_cover",
                            onClick = { activeLayers = toggleLayer(activeLayers, WeatherMapLayer.CLOUD_COVER) }
                        )
                        LayerChip(
                            label = strings.layerStormCells,
                            icon = Icons.Rounded.Thunderstorm,
                            selected = WeatherMapLayer.STORM_CELLS in activeLayers,
                            accent = weatherColors.earthBrown,
                            tag = "layer_storm_cells",
                            onClick = { activeLayers = toggleLayer(activeLayers, WeatherMapLayer.STORM_CELLS) }
                        )
                        LayerChip(
                            label = strings.layerRainfallRadar,
                            icon = Icons.Rounded.WaterDrop,
                            selected = WeatherMapLayer.RAINFALL_RADAR in activeLayers,
                            accent = weatherColors.oceanBlue,
                            tag = "layer_rainfall_radar",
                            onClick = { activeLayers = toggleLayer(activeLayers, WeatherMapLayer.RAINFALL_RADAR) }
                        )
                        LayerChip(
                            label = strings.layerWindSpeed,
                            icon = Icons.Rounded.Air,
                            selected = WeatherMapLayer.WIND_SPEED in activeLayers,
                            accent = weatherColors.forestGreen,
                            tag = "layer_wind_speed",
                            onClick = { activeLayers = toggleLayer(activeLayers, WeatherMapLayer.WIND_SPEED) }
                        )
                        LayerChip(
                            label = strings.layerWindDirection,
                            icon = Icons.Rounded.Air,
                            selected = WeatherMapLayer.WIND_DIRECTION in activeLayers,
                            accent = weatherColors.forestGreen,
                            tag = "layer_wind_direction",
                            onClick = { activeLayers = toggleLayer(activeLayers, WeatherMapLayer.WIND_DIRECTION) }
                        )
                        LayerChip(
                            label = strings.layerTemperature,
                            icon = Icons.Rounded.Thermostat,
                            selected = WeatherMapLayer.TEMPERATURE in activeLayers,
                            accent = weatherColors.earthBrown,
                            tag = "layer_temperature",
                            onClick = { activeLayers = toggleLayer(activeLayers, WeatherMapLayer.TEMPERATURE) }
                        )
                        LayerChip(
                            label = strings.layerPressure,
                            icon = Icons.Rounded.Compress,
                            selected = WeatherMapLayer.PRESSURE in activeLayers,
                            accent = weatherColors.oceanBlue,
                            tag = "layer_pressure",
                            onClick = { activeLayers = toggleLayer(activeLayers, WeatherMapLayer.PRESSURE) }
                        )
                    }
                }
            }

            // Pin Drop & Storm Tap Helper Strip
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.pinDropHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Dynamic Multi-Zoom Global + Street-Level Weather Map Canvas
            item {
                val radarHost = mapState.radarInfo?.host ?: "https://tilecache.rainviewer.com"
                val latestRadar = mapState.radarInfo?.radarPast?.lastOrNull()
                val densityPx = density.density
                val isZoomedClose = viewport.zoomFloat >= 6.0f
                val isStreetZoom = viewport.zoomFloat >= 8.5f

                // Keep atmospheric overlays non-obstructive as user zooms in to see roads & cities clearly
                val overlayOpacityFactor = when {
                    viewport.zoomFloat >= 8.5f -> 0.34f
                    viewport.zoomFloat >= 6.0f -> 0.56f
                    else -> 0.88f
                }

                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1628)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.90f)
                            .clip(RoundedCornerShape(22.dp))
                            .clipToBounds()
                            .onSizeChanged { mapSize = it }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    selectedPresetId = "custom"
                                    val zoomDelta = (ln(zoom.toDouble()) / ln(2.0)).toFloat()
                                    val nextZoom = (viewport.zoomFloat + zoomDelta).coerceIn(
                                        SlippyMapUtils.MIN_VIEWPORT_ZOOM,
                                        SlippyMapUtils.MAX_VIEWPORT_ZOOM
                                    )
                                    val zoomedViewport = viewport.copy(zoomFloat = nextZoom)
                                    viewport = SlippyMapUtils.panViewport(zoomedViewport, pan, densityPx)
                                }
                            }
                            .pointerInput(viewport, mapState.globalStorms) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        if (mapSize.width <= 0 || mapSize.height <= 0) return@detectTapGestures
                                        val stormHitRadius = 26.dp.toPx()
                                        val hitStorm = mapState.globalStorms
                                            .map { storm ->
                                                val pos = SlippyMapUtils.projectLatLonToViewport(
                                                    storm.latitude,
                                                    storm.longitude,
                                                    viewport,
                                                    mapSize.width.toFloat(),
                                                    mapSize.height.toFloat(),
                                                    densityPx
                                                )
                                                storm to hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
                                            }
                                            .filter { it.second <= stormHitRadius }
                                            .minByOrNull { it.second }
                                            ?.first

                                        if (hitStorm != null) {
                                            selectedStormId = hitStorm.id
                                        } else {
                                            val (lat, lon) = SlippyMapUtils.unprojectViewportToLatLon(
                                                tapOffset = tapOffset,
                                                viewport = viewport,
                                                canvasWidth = mapSize.width.toFloat(),
                                                canvasHeight = mapSize.height.toFloat(),
                                                densityPxPerDp = densityPx
                                            )
                                            onDropPin(lat, lon)
                                        }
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
                                    },
                                    onDoubleTap = {
                                        selectedPresetId = "custom"
                                        viewport = if (viewport.zoomFloat < 9.5f) {
                                            viewport.copy(
                                                zoomFloat = (viewport.zoomFloat + 1.8f).coerceAtMost(SlippyMapUtils.MAX_VIEWPORT_ZOOM)
                                            )
                                        } else {
                                            MapViewportState(14.0, 35.0, 1.45f)
                                        }
                                    }
                                )
                            }
                    ) {
                        // 1. Dynamic Multi-Zoom Base Tile Layer (Satellite Imagery or OSM Road Map with crisp streets & cities)
                        ViewportTileGridLayer(
                            viewport = viewport,
                            maxTileZoom = 12,
                            tileUrlProvider = { z, x, y ->
                                when (baseStyle) {
                                    MapBaseStyle.SATELLITE_MAP -> SlippyMapUtils.esriSatelliteTileUrl(z, x, y)
                                    MapBaseStyle.ROAD_MAP -> SlippyMapUtils.osmTileUrl(z, x, y)
                                }
                            },
                            alpha = if (baseStyle == MapBaseStyle.SATELLITE_MAP) 0.94f else 0.95f,
                            contentDesc = strings.worldMapTitle
                        )

                        // 2. RainViewer Live Rainfall Radar (capped cleanly at tile z=7 and softer when zoomed to streets)
                        if (WeatherMapLayer.RAINFALL_RADAR in activeLayers && latestRadar != null) {
                            ViewportTileGridLayer(
                                viewport = viewport,
                                maxTileZoom = 7,
                                tileUrlProvider = { z, x, y ->
                                    SlippyMapUtils.rainViewerRadarTileUrl(radarHost, latestRadar.path, z, x, y)
                                },
                                alpha = if (isStreetZoom) 0.38f else if (isZoomedClose) 0.54f else 0.72f,
                                contentDesc = strings.layerRainfallRadar
                            )
                        }

                        // 3. Zoom-Adaptive Clouds, Global Cyclones/Storms, Wind & Metrics Canvas
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val points = mapState.gridPoints

                            // Cloud Cover Formations (subtle & translucent at close zoom so roads remain crisp)
                            if (WeatherMapLayer.CLOUD_COVER in activeLayers) {
                                val cloudRadiusPx = if (isZoomedClose) 36.dp.toPx() else 52.dp.toPx()
                                points.forEach { pt ->
                                    val center = SlippyMapUtils.projectLatLonToViewport(
                                        pt.latitude, pt.longitude, viewport, size.width, size.height, densityPx
                                    )
                                    if (center.x < -cloudRadiusPx || center.x > size.width + cloudRadiusPx ||
                                        center.y < -cloudRadiusPx || center.y > size.height + cloudRadiusPx
                                    ) return@forEach

                                    val densityVal = (pt.cloudCoverPercent / 100f).coerceIn(0.08f, 0.72f) * overlayOpacityFactor
                                    val cloudTint = if (pt.cloudCoverPercent >= 75) Color(0xFFE2E8F0) else Color.White
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                cloudTint.copy(alpha = densityVal * 0.65f),
                                                cloudTint.copy(alpha = densityVal * 0.22f),
                                                Color.Transparent
                                            ),
                                            center = center,
                                            radius = cloudRadiusPx
                                        ),
                                        radius = cloudRadiusPx,
                                        center = center
                                    )
                                }
                            }

                            // (Storm zones & global cyclones rendered cleanly after wind/temp/pressure layers below)

                            // Temperature Layer (compact corner pills so roads/city text remain readable)
                            if (WeatherMapLayer.TEMPERATURE in activeLayers) {
                                points.forEach { pt ->
                                    val center = SlippyMapUtils.projectLatLonToViewport(
                                        pt.latitude, pt.longitude, viewport, size.width, size.height, densityPx
                                    )
                                    if (center.x < -30f || center.x > size.width + 30f ||
                                        center.y < -30f || center.y > size.height + 30f
                                    ) return@forEach

                                    val tempColor = when {
                                        pt.temperatureC >= 31 -> Color(0xFFEF4444)
                                        pt.temperatureC >= 25 -> Color(0xFFF59E0B)
                                        pt.temperatureC >= 15 -> Color(0xFF22D3EE)
                                        else -> Color(0xFF60A5FA)
                                    }
                                    if (!isZoomedClose) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(tempColor.copy(alpha = 0.30f), Color.Transparent),
                                                center = center,
                                                radius = 34.dp.toPx()
                                            ),
                                            radius = 34.dp.toPx(),
                                            center = center
                                        )
                                    }
                                    val label = WeatherFormatters.formatTemperature(pt.temperatureC, settings.temperatureUnit, false)
                                    val measured = textMeasurer.measure(
                                        text = label,
                                        style = TextStyle(
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = JetBrainsMonoFamily
                                        )
                                    )
                                    val badgeTopLeft = Offset(center.x + 6f, center.y + 4f)
                                    drawRoundRect(
                                        color = Color.Black.copy(alpha = 0.62f),
                                        topLeft = badgeTopLeft,
                                        size = Size(measured.size.width + 8f, measured.size.height + 4f),
                                        cornerRadius = CornerRadius(5f, 5f)
                                    )
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(badgeTopLeft.x + 4f, badgeTopLeft.y + 2f)
                                    )
                                }
                            }

                            // Wind Streamlines & Crisp Arrows (thinner when zoomed into streets)
                            val showFlowLines = WeatherMapLayer.WIND_SPEED in activeLayers || WeatherMapLayer.WIND_DIRECTION in activeLayers
                            if (showFlowLines && points.isNotEmpty()) {
                                val streamLen = if (isZoomedClose) 20.dp.toPx() else 28.dp.toPx()
                                val streamWidth = if (isZoomedClose) 1.7.dp.toPx() else 2.2.dp.toPx()
                                val streamSpread = if (isZoomedClose) 10f else 13f

                                points.forEachIndexed { idx, pt ->
                                    val baseCenter = SlippyMapUtils.projectLatLonToViewport(
                                        pt.latitude, pt.longitude, viewport, size.width, size.height, densityPx
                                    )
                                    if (baseCenter.x < -50f || baseCenter.x > size.width + 50f ||
                                        baseCenter.y < -50f || baseCenter.y > size.height + 50f
                                    ) return@forEachIndexed

                                    val sample = pt.hourlyWind.getOrNull(safeHourIdx)
                                    val speedKmh = sample?.windSpeedKmh ?: pt.windSpeedKmh
                                    val dirDeg = sample?.windDirectionDeg ?: pt.windDirectionDeg

                                    val flowRad = Math.toRadians(((dirDeg + 180) % 360).toDouble())
                                    val dx = sin(flowRad).toFloat()
                                    val dy = -cos(flowRad).toFloat()

                                    val speedColor = when {
                                        speedKmh >= 35 -> Color(0xFFEF4444)
                                        speedKmh >= 22 -> Color(0xFFF59E0B)
                                        speedKmh >= 12 -> Color(0xFF34D399)
                                        else -> Color(0xFF38BDF8)
                                    }

                                    if (WeatherMapLayer.WIND_SPEED in activeLayers) {
                                        for (stream in -1..1) {
                                            val perpOffset = Offset(-dy * stream * streamSpread, dx * stream * streamSpread)
                                            val localPhase = (windPhase + (idx * 0.13f) + (stream + 1) * 0.31f) % 1f
                                            val travel = streamLen * (0.7f + (speedKmh.toFloat() / 40f).coerceAtMost(1.1f))
                                            val head = baseCenter + perpOffset + Offset(
                                                dx * travel * (localPhase - 0.5f),
                                                dy * travel * (localPhase - 0.5f)
                                            )
                                            val tail = head - Offset(dx * streamLen * 0.65f, dy * streamLen * 0.65f)
                                            val lineAlpha = sin(localPhase * Math.PI).toFloat().coerceIn(0.18f, 0.90f) *
                                                (if (isStreetZoom) 0.72f else 1f)

                                            drawLine(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(Color.Transparent, speedColor.copy(alpha = lineAlpha)),
                                                    start = tail,
                                                    end = head
                                                ),
                                                start = tail,
                                                end = head,
                                                strokeWidth = streamWidth,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }

                                    if (WeatherMapLayer.WIND_DIRECTION in activeLayers) {
                                        val arrowAngle = ((dirDeg + 180) % 360).toFloat()
                                        val arrowSize = if (isZoomedClose) 6.5.dp.toPx() else 7.5.dp.toPx()
                                        rotate(degrees = arrowAngle, pivot = baseCenter) {
                                            val arrowPath = Path().apply {
                                                moveTo(baseCenter.x, baseCenter.y - arrowSize)
                                                lineTo(baseCenter.x + arrowSize * 0.58f, baseCenter.y + arrowSize * 0.65f)
                                                lineTo(baseCenter.x, baseCenter.y + arrowSize * 0.22f)
                                                lineTo(baseCenter.x - arrowSize * 0.58f, baseCenter.y + arrowSize * 0.65f)
                                                close()
                                            }
                                            drawPath(arrowPath, color = speedColor.copy(alpha = if (isStreetZoom) 0.80f else 0.95f))
                                        }
                                    }
                                }
                            }

                            // Atmospheric Pressure Layer
                            if (WeatherMapLayer.PRESSURE in activeLayers) {
                                points.filterIndexed { i, _ -> i % 2 == 0 }.forEach { pt ->
                                    val pos = SlippyMapUtils.projectLatLonToViewport(
                                        pt.latitude, pt.longitude, viewport, size.width, size.height, densityPx
                                    )
                                    if (pos.x < 10f || pos.x > size.width - 10f ||
                                        pos.y < 10f || pos.y > size.height - 10f
                                    ) return@forEach

                                    val pLabel = "${pt.pressureMslHpa.toInt()} hPa"
                                    val measured = textMeasurer.measure(
                                        text = pLabel,
                                        style = TextStyle(
                                            color = Color(0xFFFEF08A),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = JetBrainsMonoFamily
                                        )
                                    )
                                    drawRoundRect(
                                        color = Color(0xFF0B1D3A).copy(alpha = 0.78f),
                                        topLeft = Offset(pos.x - measured.size.width / 2f - 4f, pos.y + 8f),
                                        size = Size(measured.size.width + 8f, measured.size.height + 4f),
                                        cornerRadius = CornerRadius(5f, 5f)
                                    )
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(pos.x - measured.size.width / 2f, pos.y + 10f)
                                    )
                                }
                            }

                            // Convective Storm Zones + Official Global GDACS/NHC Cyclones & Storms (top atmospheric overlay)
                            if (WeatherMapLayer.STORM_CELLS in activeLayers) {
                                val zoneDash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), windPhase * 32f)

                                stormPoints.forEach { pt ->
                                    val center = SlippyMapUtils.projectLatLonToViewport(
                                        pt.latitude, pt.longitude, viewport, size.width, size.height, densityPx
                                    )
                                    if (center.x < -110f || center.x > size.width + 110f ||
                                        center.y < -110f || center.y > size.height + 110f
                                    ) return@forEach

                                    val isSevereZone = pt.weatherCode in setOf(95, 96, 99) ||
                                        pt.precipitationMm >= 2.0 ||
                                        pt.pressureMslHpa < 1005.0 ||
                                        pt.windSpeedKmh >= 40.0
                                    val zoneRadius = if (isZoomedClose) 30.dp.toPx() else 36.dp.toPx()
                                    val pulseRadius = zoneRadius * 0.72f + 12.dp.toPx() * windPhase
                                    val coreColor = if (isSevereZone) Color(0xFFEF4444) else Color(0xFFF97316)

                                    // Broad Storm Zone threat fill
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                coreColor.copy(alpha = 0.44f * overlayOpacityFactor),
                                                coreColor.copy(alpha = 0.18f * overlayOpacityFactor),
                                                Color.Transparent
                                            ),
                                            center = center,
                                            radius = zoneRadius * 1.45f
                                        ),
                                        radius = zoneRadius * 1.45f,
                                        center = center
                                    )
                                    // Dashed Storm Zone perimeter boundary
                                    drawCircle(
                                        color = coreColor.copy(alpha = 0.90f),
                                        radius = zoneRadius,
                                        center = center,
                                        style = Stroke(width = 2.0.dp.toPx(), pathEffect = zoneDash)
                                    )
                                    // Pulsing shockwave ring
                                    drawCircle(
                                        color = Color(0xFFFEF08A).copy(alpha = (0.9f - windPhase * 0.65f).coerceIn(0.2f, 0.9f)),
                                        radius = pulseRadius,
                                        center = center,
                                        style = Stroke(width = 1.8.dp.toPx())
                                    )
                                    drawCircle(
                                        color = coreColor,
                                        radius = 4.5.dp.toPx(),
                                        center = center
                                    )
                                    val zoneTag = "⚡ ${pt.name.take(15)}"
                                    val cellMeasured = textMeasurer.measure(
                                        text = zoneTag,
                                        style = TextStyle(
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    drawRoundRect(
                                        color = Color(0xFF7F1D1D).copy(alpha = 0.88f),
                                        topLeft = Offset(center.x - cellMeasured.size.width / 2f - 5f, center.y + 8f),
                                        size = Size(cellMeasured.size.width + 10f, cellMeasured.size.height + 4f),
                                        cornerRadius = CornerRadius(5f, 5f)
                                    )
                                    drawRoundRect(
                                        color = coreColor.copy(alpha = 0.9f),
                                        topLeft = Offset(center.x - cellMeasured.size.width / 2f - 5f, center.y + 8f),
                                        size = Size(cellMeasured.size.width + 10f, cellMeasured.size.height + 4f),
                                        cornerRadius = CornerRadius(5f, 5f),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                    drawText(
                                        textLayoutResult = cellMeasured,
                                        topLeft = Offset(center.x - cellMeasured.size.width / 2f, center.y + 10f)
                                    )
                                }

                                // Official Global GDACS / NOAA NHC Tropical Cyclones & Major Storms
                                mapState.globalStorms.forEach { storm ->
                                    val pos = SlippyMapUtils.projectLatLonToViewport(
                                        storm.latitude, storm.longitude, viewport, size.width, size.height, densityPx
                                    )
                                    if (pos.x < -120f || pos.x > size.width + 120f ||
                                        pos.y < -120f || pos.y > size.height + 120f
                                    ) return@forEach

                                    val isStormSelected = selectedStormId == storm.id
                                    val stormColor = when (storm.severity) {
                                        AlertSeverity.WARNING -> Color(0xFFEF4444)
                                        AlertSeverity.WATCH -> Color(0xFFF97316)
                                        AlertSeverity.ADVISORY -> Color(0xFFFACC15)
                                    }
                                    val outerThreatRadius = 38.dp.toPx()
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                stormColor.copy(alpha = 0.42f),
                                                stormColor.copy(alpha = 0.16f),
                                                Color.Transparent
                                            ),
                                            center = pos,
                                            radius = outerThreatRadius
                                        ),
                                        radius = outerThreatRadius,
                                        center = pos
                                    )
                                    drawCircle(
                                        color = stormColor.copy(alpha = 0.92f),
                                        radius = 28.dp.toPx(),
                                        center = pos,
                                        style = Stroke(width = 2.0.dp.toPx(), pathEffect = zoneDash)
                                    )
                                    if (isStormSelected) {
                                        drawCircle(
                                            color = Color(0xFF38BDF8),
                                            radius = 33.dp.toPx(),
                                            center = pos,
                                            style = Stroke(width = 2.6.dp.toPx())
                                        )
                                    }
                                    val ringRadius = (16f + 14f * windPhase).dp.toPx()
                                    drawCircle(
                                        color = stormColor.copy(alpha = (0.95f - windPhase * 0.6f).coerceIn(0.25f, 0.95f)),
                                        radius = ringRadius,
                                        center = pos,
                                        style = Stroke(width = 2.4.dp.toPx())
                                    )
                                    drawCircle(
                                        color = stormColor.copy(alpha = 0.34f),
                                        radius = 13.dp.toPx(),
                                        center = pos
                                    )
                                    drawCircle(
                                        color = stormColor,
                                        radius = 5.dp.toPx(),
                                        center = pos
                                    )
                                    // Spiral arms for Tropical Cyclones
                                    if (storm.type == WeatherAlertType.CYCLONE) {
                                        rotate(degrees = windPhase * 360f, pivot = pos) {
                                            drawArc(
                                                color = Color.White.copy(alpha = 0.92f),
                                                startAngle = 15f,
                                                sweepAngle = 115f,
                                                useCenter = false,
                                                topLeft = Offset(pos.x - 10.dp.toPx(), pos.y - 10.dp.toPx()),
                                                size = Size(20.dp.toPx(), 20.dp.toPx()),
                                                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                            drawArc(
                                                color = Color.White.copy(alpha = 0.92f),
                                                startAngle = 195f,
                                                sweepAngle = 115f,
                                                useCenter = false,
                                                topLeft = Offset(pos.x - 10.dp.toPx(), pos.y - 10.dp.toPx()),
                                                size = Size(20.dp.toPx(), 20.dp.toPx()),
                                                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                    }
                                    // Full Readable Storm Name + Exact Current Coordinates Pill
                                    val stormTagText = "🌀 ${storm.title.take(28)}\n● ${String.format(Locale.US, "%.2f°, %.2f°", storm.latitude, storm.longitude)}"
                                    val measured = textMeasurer.measure(
                                        text = stormTagText,
                                        style = TextStyle(
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            lineHeight = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    val tagLeft = (pos.x + 14f).coerceIn(6f, (size.width - measured.size.width - 14f).coerceAtLeast(6f))
                                    val tagTop = (pos.y - measured.size.height - 8f).coerceIn(6f, (size.height - measured.size.height - 8f).coerceAtLeast(6f))
                                    drawRoundRect(
                                        color = stormColor.copy(alpha = 0.94f),
                                        topLeft = Offset(tagLeft, tagTop),
                                        size = Size(measured.size.width + 12f, measured.size.height + 7f),
                                        cornerRadius = CornerRadius(7f, 7f)
                                    )
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.85f),
                                        topLeft = Offset(tagLeft, tagTop),
                                        size = Size(measured.size.width + 12f, measured.size.height + 7f),
                                        cornerRadius = CornerRadius(7f, 7f),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(tagLeft + 6f, tagTop + 3.5f)
                                    )
                                }

                                // Lowest Pressure Hub badge (shown cleanly when zoomed out or mid-zoom)
                                lowestPressurePoint?.let { lowPt ->
                                    val lowPos = SlippyMapUtils.projectLatLonToViewport(
                                        lowPt.latitude, lowPt.longitude, viewport, size.width, size.height, densityPx
                                    )
                                    if (lowPos.x in 20f..(size.width - 20f) && lowPos.y in 20f..(size.height - 20f)) {
                                        val lowLabel = "L ${lowPt.pressureMslHpa.toInt()} hPa"
                                        val measured = textMeasurer.measure(
                                            text = lowLabel,
                                            style = TextStyle(
                                                color = Color(0xFFFDE047),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = JetBrainsMonoFamily
                                            )
                                        )
                                        drawRoundRect(
                                            color = Color(0xFF7F1D1D).copy(alpha = 0.84f),
                                            topLeft = Offset(lowPos.x - measured.size.width / 2f - 4f, lowPos.y - 22f),
                                            size = Size(measured.size.width + 8f, measured.size.height + 4f),
                                            cornerRadius = CornerRadius(5f, 5f)
                                        )
                                        drawText(
                                            textLayoutResult = measured,
                                            topLeft = Offset(lowPos.x - measured.size.width / 2f, lowPos.y - 20f)
                                        )
                                    }
                                }
                            }

                            // City Pin Dots + Readable City Labels when zoomed to country/regional scale
                            quickCities.forEach { city ->
                                val pos = SlippyMapUtils.projectLatLonToViewport(
                                    city.latitude, city.longitude, viewport, size.width, size.height, densityPx
                                )
                                if (pos.x in 8f..(size.width - 8f) && pos.y in 8f..(size.height - 8f)) {
                                    drawCircle(
                                        color = Color.White,
                                        radius = 3.5.dp.toPx(),
                                        center = pos,
                                        style = Stroke(width = 1.4.dp.toPx())
                                    )
                                    if (viewport.zoomFloat in 5.0f..8.6f) {
                                        val cityMeasured = textMeasurer.measure(
                                            text = city.name,
                                            style = TextStyle(
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                        drawRoundRect(
                                            color = Color.Black.copy(alpha = 0.56f),
                                            topLeft = Offset(pos.x + 6f, pos.y - cityMeasured.size.height / 2f - 2f),
                                            size = Size(cityMeasured.size.width + 8f, cityMeasured.size.height + 4f),
                                            cornerRadius = CornerRadius(4f, 4f)
                                        )
                                        drawText(
                                            textLayoutResult = cityMeasured,
                                            topLeft = Offset(pos.x + 10f, pos.y - cityMeasured.size.height / 2f)
                                        )
                                    }
                                }
                            }

                            // Dropped Pin Marker (red-gold pin with animated radar pulse)
                            pinnedLocation?.let { pin ->
                                val pinPos = SlippyMapUtils.projectLatLonToViewport(
                                    pin.latitude, pin.longitude, viewport, size.width, size.height, densityPx
                                )
                                if (pinPos.x in -40f..(size.width + 40f) && pinPos.y in -40f..(size.height + 40f)) {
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

                        if (mapState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Zoom Level Pill (top-left)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${strings.zoomLevelShort} ${String.format(Locale.US, "%.1fx", viewport.zoomFloat)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        // Map Zoom & Reset Controls (top-right)
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.68f)) {
                                IconButton(
                                    onClick = {
                                        selectedPresetId = "custom"
                                        viewport = viewport.copy(
                                            zoomFloat = (viewport.zoomFloat + 1.0f).coerceAtMost(SlippyMapUtils.MAX_VIEWPORT_ZOOM)
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("map_zoom_in")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.zoomInLabel, tint = Color.White)
                                }
                            }
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.68f)) {
                                IconButton(
                                    onClick = {
                                        selectedPresetId = "custom"
                                        viewport = viewport.copy(
                                            zoomFloat = (viewport.zoomFloat - 1.0f).coerceAtLeast(SlippyMapUtils.MIN_VIEWPORT_ZOOM)
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("map_zoom_out")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = strings.zoomOutLabel, tint = Color.White)
                                }
                            }
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.68f)) {
                                IconButton(
                                    onClick = {
                                        selectedPresetId = "world"
                                        viewport = MapViewportState(14.0, 35.0, 1.45f)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("map_reset_zoom")
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetZoomLabel, tint = Color.White)
                                }
                            }
                        }

                        // Live Wind + Coordinate Telemetry Overlay Badge
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            val avgWind = averageWindText(mapState.gridPoints, safeHourIdx, settings)
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = "${if (baseStyle == MapBaseStyle.SATELLITE_MAP) strings.mapStyleSatellite else strings.mapStyleRoad} • ${strings.windMovementTitle}: $avgWind",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = weatherColors.oceanBlue
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.2f°, %.2f° • %s: %d",
                                        viewport.centerLat,
                                        viewport.centerLon,
                                        strings.layerStormCells,
                                        mapState.globalStorms.size
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Separate Framed Pinned Location Weather Details Box directly below the map
            item {
                PinnedLocationCard(
                    pinState = pinnedLocation,
                    settings = settings,
                    strings = strings,
                    onClearPin = onClearPin,
                    onUseLocation = onUsePinnedLocation,
                    onRetryPin = onDropPin,
                    modifier = Modifier.testTag("world_pinned_location_frame")
                )
            }

            // Selected Storm Live Details Banner
            val selectedStorm = mapState.globalStorms.firstOrNull { it.id == selectedStormId }
            if (selectedStorm != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Cyclone, contentDescription = null, tint = Color(0xFFEF4444))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (selectedStorm.country.isNotBlank()) "${selectedStorm.title} (${selectedStorm.country})" else selectedStorm.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${strings.stormCurrentPosLabel}: ${String.format(Locale.US, "%.2f°, %.2f°", selectedStorm.latitude, selectedStorm.longitude)} • ${selectedStorm.issuedTimeText}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = weatherColors.oceanBlue
                                )
                                Text(
                                    text = selectedStorm.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { selectedStormId = null },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                            }
                        }
                    }
                }
            }

            // Global Cyclones, Storms & Severe Weather Events (tap any storm to jump on map)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, weatherColors.earthBrown.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cyclone,
                                contentDescription = strings.globalStormsTitle,
                                tint = weatherColors.warningColor
                            )
                            Text(
                                text = strings.globalStormsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (mapState.lastUpdatedMillis > 0L) {
                                Text(
                                    text = WeatherFormatters.formatTimestamp(mapState.lastUpdatedMillis),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = weatherColors.oceanBlue
                                )
                            }
                        }

                        if (mapState.globalStorms.isEmpty()) {
                            Text(
                                text = strings.noGlobalStorms,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            mapState.globalStorms.take(8).forEach { storm ->
                                GlobalStormRow(
                                    storm = storm,
                                    posLabel = strings.stormCurrentPosLabel,
                                    onJumpToStorm = {
                                        selectedPresetId = "custom"
                                        selectedStormId = storm.id
                                        viewport = MapViewportState(
                                            centerLat = storm.latitude,
                                            centerLon = storm.longitude,
                                            zoomFloat = 5.4f
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Cloud Formation, Storm Cells & Pressure Live Analysis Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, weatherColors.forestGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.cloudFormationTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MapStatChip(
                                label = strings.avgCloudCoverLabel,
                                value = "$avgCloudCover%",
                                accent = weatherColors.oceanBlue,
                                modifier = Modifier.weight(1f)
                            )
                            MapStatChip(
                                label = strings.stormCellsDetectedLabel,
                                value = (stormPoints.size + mapState.globalStorms.size).toString(),
                                accent = if (stormPoints.isNotEmpty() || mapState.globalStorms.isNotEmpty()) weatherColors.warningColor else weatherColors.forestGreen,
                                modifier = Modifier.weight(1f)
                            )
                            MapStatChip(
                                label = strings.lowestPressureLabel,
                                value = lowestPressurePoint?.let { "${it.pressureMslHpa.toInt()} hPa" } ?: "--",
                                accent = weatherColors.earthBrown,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = if (stormPoints.isNotEmpty()) strings.stormCellAlertNote else strings.noStormCellsNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (stormPoints.isNotEmpty()) weatherColors.warningColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = strings.legendTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LegendDot(color = Color(0xFFFFFFFF), label = strings.legendThinCloud)
                            LegendDot(color = Color(0xFF94A3B8), label = strings.legendDenseCloud)
                            LegendDot(color = weatherColors.oceanBlue, label = strings.legendLightRain)
                            LegendDot(color = Color(0xFFEF4444), label = strings.legendHeavyStorm)
                        }
                    }
                }
            }

            // Wind Movement Forecast Timeline Scrubber
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.windTimelineLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = currentTimelineLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { isWindPlaying = !isWindPlaying },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("wind_timeline_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (isWindPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isWindPlaying) strings.pauseLabel else strings.playLabel,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = safeHourIdx.toFloat(),
                                onValueChange = {
                                    isWindPlaying = false
                                    timelineHourIndex = it.roundToInt().coerceIn(0, (maxTimelineHours - 1).coerceAtLeast(0))
                                },
                                valueRange = 0f..(maxTimelineHours - 1).coerceAtLeast(1).toFloat(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wind_timeline_slider")
                            )
                        }
                    }
                }
            }

            // Attribution
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.sourceLabel}: OpenStreetMap • Esri World Imagery • Open-Meteo Global • RainViewer • UN GDACS • NOAA NHC",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlobalStormRow(
    storm: GlobalStormMarker,
    posLabel: String,
    onJumpToStorm: () -> Unit
) {
    val badgeColor = when (storm.severity) {
        AlertSeverity.WARNING -> Color(0xFFEF4444)
        AlertSeverity.WATCH -> Color(0xFFF97316)
        AlertSeverity.ADVISORY -> Color(0xFFEAB308)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = badgeColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onJumpToStorm)
            .testTag("storm_item_${storm.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (storm.country.isNotBlank()) "${storm.title} (${storm.country})" else storm.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = storm.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = posLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = String.format(Locale.US, "%.2f°, %.2f°", storm.latitude, storm.longitude),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }
        }
    }
}

@Composable
private fun MapStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LayerChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        },
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.copy(alpha = 0.22f),
            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
            selectedLeadingIconColor = accent
        ),
        modifier = Modifier.testTag(tag)
    )
}

private fun toggleLayer(
    current: Set<WeatherMapLayer>,
    target: WeatherMapLayer
): Set<WeatherMapLayer> {
    return if (target in current) current - target else current + target
}

private fun averageWindText(
    points: List<GridWeatherPoint>,
    hourIdx: Int,
    settings: UserSettings
): String {
    if (points.isEmpty()) return "--"
    val speeds = points.map { pt ->
        pt.hourlyWind.getOrNull(hourIdx)?.windSpeedKmh ?: pt.windSpeedKmh
    }
    val avg = speeds.average()
    return WeatherFormatters.formatWindSpeed(avg, settings.windSpeedUnit)
}
