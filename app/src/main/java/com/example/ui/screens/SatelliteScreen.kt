package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.localization.WeatherFormatters
import com.example.model.GridWeatherPoint
import com.example.model.SatelliteMode
import com.example.model.SavedLocation
import com.example.model.WeatherAlertItem
import com.example.model.WeatherAlertType
import com.example.ui.SatelliteUiState
import com.example.ui.components.SlippyMapUtils
import com.example.ui.components.TileGridLayer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWeatherColors
import com.example.voice.WeatherSpeechManager
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SatelliteScreen(
    satelliteState: SatelliteUiState,
    gridPoints: List<GridWeatherPoint>,
    alerts: List<WeatherAlertItem>,
    quickCities: List<SavedLocation>,
    language: AppLanguage,
    strings: LocalizedStrings,
    activeSpeechId: String?,
    isSpeaking: Boolean,
    visibleTileUrlProvider: (z: Int, x: Int, y: Int) -> String,
    visibleDateUtc: String,
    onRefresh: () -> Unit,
    onOpenMenu: () -> Unit,
    onSpeakToggle: (id: String, text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val weatherColors = LocalWeatherColors.current
    var mode by remember { mutableStateOf(SatelliteMode.INFRARED) }
    var showRadarOverlay by remember { mutableStateOf(true) }
    var showStormCloudLayer by remember { mutableStateOf(true) }
    var showCityMarkers by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var frameIndex by remember { mutableIntStateOf(0) }

    var zoomScale by remember { mutableFloatStateOf(1.25f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val textMeasurer = rememberTextMeasurer()

    val avgCloudPercent = remember(gridPoints) {
        if (gridPoints.isEmpty()) 0
        else gridPoints.map { it.cloudCoverPercent }.average().roundToInt()
    }
    val stormPoints = remember(gridPoints) {
        gridPoints.filter { pt ->
            pt.precipitationMm >= 1.2 || (pt.cloudCoverPercent >= 78 && pt.windSpeedKmh >= 22.0)
        }
    }
    val lowestPressurePoint = remember(gridPoints) {
        gridPoints.minByOrNull { it.pressureMslHpa }
    }
    val hasSevereAlert = remember(alerts) {
        alerts.any {
            it.type == WeatherAlertType.CYCLONE ||
                it.type == WeatherAlertType.THUNDERSTORM ||
                it.type == WeatherAlertType.HEAVY_RAIN
        }
    }

    val irFrames = satelliteState.info?.satelliteInfrared ?: emptyList()
    val radarFrames = remember(satelliteState.info) {
        (satelliteState.info?.radarPast ?: emptyList()) + (satelliteState.info?.radarNowcast ?: emptyList())
    }

    LaunchedEffect(irFrames.size, isPlaying, mode) {
        if (isPlaying && irFrames.isNotEmpty() && mode != SatelliteMode.VISIBLE) {
            while (true) {
                delay(900L)
                frameIndex = (frameIndex + 1) % irFrames.size
            }
        }
    }

    val safeIrIndex = if (irFrames.isNotEmpty()) frameIndex.coerceIn(0, irFrames.lastIndex) else 0
    val activeIrFrame = irFrames.getOrNull(safeIrIndex)
    val activeRadarFrame = if (radarFrames.isNotEmpty()) {
        val ratio = if (irFrames.size > 1) safeIrIndex.toFloat() / irFrames.lastIndex else 1f
        val rIdx = (ratio * radarFrames.lastIndex).roundToInt().coerceIn(0, radarFrames.lastIndex)
        radarFrames[rIdx]
    } else null

    val delayMinutes = activeIrFrame?.let {
        ((System.currentTimeMillis() - it.timestampSec * 1000L) / 60000L).coerceAtLeast(0L)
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
                            .testTag("satellite_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = strings.menuButtonDesc,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.satelliteTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.satelliteSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("satellite_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.refreshLabel,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Mode & Cloud/Storm Overlay Chips (FlowRow prevents squeezing in Sinhala/Tamil)
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = mode == SatelliteMode.INFRARED,
                        onClick = { mode = SatelliteMode.INFRARED },
                        label = { Text(strings.satelliteInfrared) },
                        modifier = Modifier.testTag("satellite_mode_ir")
                    )
                    FilterChip(
                        selected = mode == SatelliteMode.VISIBLE,
                        onClick = { mode = SatelliteMode.VISIBLE },
                        label = { Text(strings.satelliteVisible) },
                        modifier = Modifier.testTag("satellite_mode_visible")
                    )
                    FilterChip(
                        selected = showRadarOverlay,
                        onClick = { showRadarOverlay = !showRadarOverlay },
                        label = { Text(strings.satelliteRadarOverlay) },
                        modifier = Modifier.testTag("satellite_radar_toggle")
                    )
                    FilterChip(
                        selected = showStormCloudLayer,
                        onClick = { showStormCloudLayer = !showStormCloudLayer },
                        label = { Text(strings.satelliteStormCloudLayer) },
                        modifier = Modifier.testTag("satellite_storm_cloud_toggle")
                    )
                }
            }

            // Status Banner (Live, Delayed, or Unavailable)
            item {
                val isUnavailable = satelliteState.error || (mode == SatelliteMode.INFRARED && irFrames.isEmpty() && !satelliteState.isLoading)
                val isDelayed = delayMinutes != null && delayMinutes > 35L
                val statusColor = when {
                    isUnavailable -> weatherColors.warningColor
                    isDelayed -> weatherColors.watchColor
                    else -> weatherColors.safeColor
                }
                val statusText = when {
                    isUnavailable -> strings.satelliteUnavailableNotice
                    mode == SatelliteMode.VISIBLE -> strings.visiblePassInfo
                    isDelayed -> String.format(strings.satelliteDelayedNotice, delayMinutes)
                    else -> strings.satelliteLiveNotice
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (isUnavailable || isDelayed) Icons.Rounded.Warning else Icons.Rounded.SatelliteAlt,
                                contentDescription = statusText,
                                tint = statusColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isUnavailable) {
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("satellite_retry_button")
                            ) {
                                Text(strings.retryLabel)
                            }
                        }
                    }
                }
            }

            // Interactive Zoomable Satellite Canvas
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF040D1E)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .clipToBounds()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    zoomScale = (zoomScale * zoom).coerceIn(1f, 4.5f)
                                    val maxOffset = (zoomScale - 1f) * 280f
                                    panOffset = Offset(
                                        x = (panOffset.x + pan.x).coerceIn(-maxOffset, maxOffset),
                                        y = (panOffset.y + pan.y).coerceIn(-maxOffset, maxOffset)
                                    )
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        zoomScale = 1.25f
                                        panOffset = Offset.Zero
                                    }
                                )
                            }
                    ) {
                        val window = SlippyMapUtils.SATELLITE_WINDOW
                        val host = satelliteState.info?.host ?: "https://tilecache.rainviewer.com"

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = zoomScale,
                                    scaleY = zoomScale,
                                    translationX = panOffset.x,
                                    translationY = panOffset.y
                                )
                        ) {
                            // Base map or Visible Satellite
                            if (mode == SatelliteMode.VISIBLE) {
                                TileGridLayer(
                                    window = window,
                                    tileUrlProvider = visibleTileUrlProvider,
                                    alpha = 1f,
                                    contentDesc = strings.satelliteVisible
                                )
                            } else {
                                TileGridLayer(
                                    window = window,
                                    tileUrlProvider = { z, x, y -> SlippyMapUtils.osmTileUrl(z, x, y) },
                                    alpha = 0.55f,
                                    contentDesc = strings.satelliteTitle
                                )
                                if (activeIrFrame != null) {
                                    TileGridLayer(
                                        window = window,
                                        tileUrlProvider = { z, x, y ->
                                            SlippyMapUtils.rainViewerInfraredTileUrl(host, activeIrFrame.path, z, x, y)
                                        },
                                        alpha = 0.85f,
                                        contentDesc = strings.satelliteInfrared
                                    )
                                }
                            }

                            if (showRadarOverlay && activeRadarFrame != null) {
                                TileGridLayer(
                                    window = window,
                                    tileUrlProvider = { z, x, y ->
                                        SlippyMapUtils.rainViewerRadarTileUrl(host, activeRadarFrame.path, z, x, y)
                                    },
                                    alpha = 0.72f,
                                    contentDesc = strings.satelliteRadarOverlay
                                )
                            }

                            // Cloud Formation Contours, Storm Cores & Pressure Low Overlay
                            if (showStormCloudLayer && gridPoints.isNotEmpty()) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    // 1. Cloud structure formations over Sri Lanka & surrounding ocean
                                    gridPoints.forEach { pt ->
                                        if (pt.cloudCoverPercent >= 25) {
                                            val center = SlippyMapUtils.projectLatLonToCanvas(
                                                lat = pt.latitude,
                                                lon = pt.longitude,
                                                window = window,
                                                canvasWidth = size.width,
                                                canvasHeight = size.height
                                            )
                                            val cloudAlpha = ((pt.cloudCoverPercent - 15) / 100f).coerceIn(0.10f, 0.55f)
                                            val cloudColor = if (pt.cloudCoverPercent >= 75) {
                                                Color(0xFFE0F2FE)
                                            } else {
                                                Color(0xFF93C5FD)
                                            }
                                            val radiusPx = (36f + pt.cloudCoverPercent * 0.42f).dp.toPx() / zoomScale.coerceAtMost(2.2f)
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        cloudColor.copy(alpha = cloudAlpha),
                                                        cloudColor.copy(alpha = cloudAlpha * 0.35f),
                                                        Color.Transparent
                                                    ),
                                                    center = center,
                                                    radius = radiusPx
                                                ),
                                                radius = radiusPx,
                                                center = center
                                            )
                                        }
                                    }

                                    // 2. Convective storm cell centers & spiral storm bands
                                    stormPoints.forEach { pt ->
                                        val center = SlippyMapUtils.projectLatLonToCanvas(
                                            lat = pt.latitude,
                                            lon = pt.longitude,
                                            window = window,
                                            canvasWidth = size.width,
                                            canvasHeight = size.height
                                        )
                                        val isHeavy = pt.precipitationMm >= 4.0 || pt.windSpeedKmh >= 35.0
                                        val stormColor = if (isHeavy) Color(0xFFEF4444) else Color(0xFFF59E0B)
                                        val outerR = 26.dp.toPx() / zoomScale.coerceAtMost(2f)
                                        val innerR = 14.dp.toPx() / zoomScale.coerceAtMost(2f)

                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    stormColor.copy(alpha = 0.52f),
                                                    stormColor.copy(alpha = 0.14f),
                                                    Color.Transparent
                                                ),
                                                center = center,
                                                radius = outerR
                                            ),
                                            radius = outerR,
                                            center = center
                                        )
                                        drawArc(
                                            color = stormColor.copy(alpha = 0.92f),
                                            startAngle = 20f,
                                            sweepAngle = 140f,
                                            useCenter = false,
                                            topLeft = Offset(center.x - innerR, center.y - innerR),
                                            size = Size(innerR * 2f, innerR * 2f),
                                            style = Stroke(width = 2.2.dp.toPx() / zoomScale, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = stormColor.copy(alpha = 0.92f),
                                            startAngle = 200f,
                                            sweepAngle = 140f,
                                            useCenter = false,
                                            topLeft = Offset(center.x - innerR, center.y - innerR),
                                            size = Size(innerR * 2f, innerR * 2f),
                                            style = Stroke(width = 2.2.dp.toPx() / zoomScale, cap = StrokeCap.Round)
                                        )
                                        drawCircle(
                                            color = stormColor,
                                            radius = 4.dp.toPx() / zoomScale,
                                            center = center
                                        )
                                    }

                                    // 3. Lowest Atmospheric Pressure Center Marker (L)
                                    lowestPressurePoint?.let { lowPt ->
                                        val pos = SlippyMapUtils.projectLatLonToCanvas(
                                            lat = lowPt.latitude,
                                            lon = lowPt.longitude,
                                            window = window,
                                            canvasWidth = size.width,
                                            canvasHeight = size.height
                                        )
                                        val badgeLabel = "L ${lowPt.pressureMslHpa.toInt()} hPa"
                                        val measured = textMeasurer.measure(
                                            text = badgeLabel,
                                            style = TextStyle(
                                                color = Color(0xFFFDE047),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = JetBrainsMonoFamily
                                            )
                                        )
                                        drawRoundRect(
                                            color = Color(0xFF0F172A).copy(alpha = 0.82f),
                                            topLeft = Offset(pos.x - measured.size.width / 2f - 5f, pos.y - measured.size.height - 12f),
                                            size = Size(measured.size.width + 10f, measured.size.height + 4f),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                        )
                                        drawText(
                                            textLayoutResult = measured,
                                            topLeft = Offset(pos.x - measured.size.width / 2f, pos.y - measured.size.height - 10f)
                                        )
                                    }
                                }
                            }

                            // Sri Lanka City & Coastline Marker Overlay
                            if (showCityMarkers) {
                                val markerColor = MaterialTheme.colorScheme.secondary
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    quickCities.take(6).forEach { city ->
                                        val pos = SlippyMapUtils.projectLatLonToCanvas(
                                            lat = city.latitude,
                                            lon = city.longitude,
                                            window = window,
                                            canvasWidth = size.width,
                                            canvasHeight = size.height
                                        )
                                        drawCircle(
                                            color = Color.Black.copy(alpha = 0.65f),
                                            radius = 6.dp.toPx() / zoomScale,
                                            center = pos
                                        )
                                        drawCircle(
                                            color = markerColor,
                                            radius = 3.5.dp.toPx() / zoomScale,
                                            center = pos
                                        )
                                    }
                                }
                            }
                        }

                        if (satelliteState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Map Controls Overlay (Zoom +, -, Reset, City Markers)
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                IconButton(
                                    onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(4.5f) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("satellite_zoom_in")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.zoomInLabel, tint = Color.White)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                IconButton(
                                    onClick = {
                                        zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                        if (zoomScale <= 1.05f) panOffset = Offset.Zero
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("satellite_zoom_out")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = strings.zoomOutLabel, tint = Color.White)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                IconButton(
                                    onClick = {
                                        zoomScale = 1.25f
                                        panOffset = Offset.Zero
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("satellite_reset_zoom")
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetZoomLabel, tint = Color.White)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (showCityMarkers) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.65f)
                            ) {
                                IconButton(
                                    onClick = { showCityMarkers = !showCityMarkers },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("satellite_toggle_cities")
                                ) {
                                    Icon(
                                        Icons.Rounded.LocationCity,
                                        contentDescription = strings.cityMarkersLabel,
                                        tint = if (showCityMarkers) Color.Black else Color.White
                                    )
                                }
                            }
                        }

                        // Capture & Update Timestamp Overlay
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                val captureStr = when {
                                    mode == SatelliteMode.VISIBLE -> visibleDateUtc
                                    activeIrFrame != null -> WeatherFormatters.formatLocalTimeFromEpoch(activeIrFrame.timestampSec)
                                    else -> "--"
                                }
                                val updateStr = satelliteState.info?.updatedAtMillis?.let {
                                    WeatherFormatters.formatTimestamp(it)
                                } ?: "--"

                                Text(
                                    text = "${strings.captureTimeLabel}: $captureStr",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = Color.White
                                )
                                Text(
                                    text = "${strings.dataUpdateTimeLabel}: $updateStr",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = Color(0xFF93C5FD)
                                )
                            }
                        }
                    }
                }
            }

            // Animation Timeline Controls for IR Satellite Sequence
            if (mode != SatelliteMode.VISIBLE && irFrames.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { isPlaying = !isPlaying },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("satellite_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) strings.pauseLabel else strings.playLabel,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = safeIrIndex.toFloat(),
                                onValueChange = {
                                    isPlaying = false
                                    frameIndex = it.roundToInt().coerceIn(0, irFrames.lastIndex)
                                },
                                valueRange = 0f..(irFrames.lastIndex.coerceAtLeast(1)).toFloat(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("satellite_timeline_slider")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${safeIrIndex + 1}/${irFrames.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Cloud Structure & Storm Analysis Card + Color Legend
            item {
                val speechId = "satellite_cloud_storm"
                val isAnalysisSpeaking = isSpeaking && activeSpeechId == speechId
                val stormCountDisplay = if (stormPoints.isNotEmpty()) stormPoints.size else if (hasSevereAlert) alerts.size else 0

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("satellite_cloud_storm_card")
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
                                imageVector = if (stormCountDisplay > 0) Icons.Rounded.Thunderstorm else Icons.Rounded.Cloud,
                                contentDescription = strings.cloudFormationTitle,
                                tint = if (stormCountDisplay > 0) weatherColors.warningColor else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.cloudFormationTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val spoken = WeatherSpeechManager.buildSatelliteStormSpeech(
                                        avgCloudPercent = avgCloudPercent,
                                        stormCells = stormCountDisplay,
                                        minPressureHpa = lowestPressurePoint?.pressureMslHpa,
                                        strings = strings,
                                        language = language
                                    )
                                    onSpeakToggle(speechId, spoken)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("satellite_voice_analysis_button")
                            ) {
                                Icon(
                                    imageVector = if (isAnalysisSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isAnalysisSpeaking) strings.stopVoiceLabel else strings.listenLabel,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SatelliteMetricPill(
                                label = strings.avgCloudCoverLabel,
                                value = "$avgCloudPercent%",
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            SatelliteMetricPill(
                                label = strings.stormCellsDetectedLabel,
                                value = "$stormCountDisplay",
                                accent = if (stormCountDisplay > 0) weatherColors.warningColor else weatherColors.safeColor,
                                modifier = Modifier.weight(1f)
                            )
                            SatelliteMetricPill(
                                label = strings.lowestPressureLabel,
                                value = "${lowestPressurePoint?.pressureMslHpa?.toInt() ?: "--"} hPa",
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (stormCountDisplay > 0) weatherColors.warningColor else weatherColors.safeColor).copy(alpha = 0.13f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (stormCountDisplay > 0) strings.stormCellAlertNote else strings.noStormCellsNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                        Text(
                            text = strings.legendTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LegendDotItem(color = Color(0xFF93C5FD), label = strings.legendThinCloud)
                            LegendDotItem(color = Color(0xFFE0F2FE), label = strings.legendDenseCloud)
                            LegendDotItem(color = Color(0xFF22D3EE), label = strings.legendLightRain)
                            LegendDotItem(color = Color(0xFFEF4444), label = strings.legendHeavyStorm)
                        }
                    }
                }
            }

            // Source Attribution Card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.sourceLabel}: RainViewer IR & Radar • NASA GIBS VIIRS True Color • Open-Meteo Cloud/Pressure Grid • OpenStreetMap",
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
private fun SatelliteMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LegendDotItem(
    color: Color,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
