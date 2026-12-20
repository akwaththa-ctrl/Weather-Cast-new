package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.remote.NetworkModule
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

data class TileWindow(
    val zoom: Int,
    val startX: Int,
    val startY: Int,
    val cols: Int,
    val rows: Int
)

data class MapViewportState(
    val centerLat: Double = 15.0,
    val centerLon: Double = 35.0,
    val zoomFloat: Float = 1.45f
)

object SlippyMapUtils {

    const val MIN_VIEWPORT_ZOOM = 1.15f
    const val MAX_VIEWPORT_ZOOM = 12.0f
    const val BASE_TILE_DP = 192f

    // Centered on Sri Lanka & surrounding Indian Ocean (legacy fixed-window constants preserved for tests/compatibility)
    val SATELLITE_WINDOW = TileWindow(zoom = 5, startX = 22, startY = 14, cols = 3, rows = 3)
    val WEATHER_MAP_WINDOW = TileWindow(zoom = 6, startX = 45, startY = 29, cols = 3, rows = 3)

    fun lonToTileXDouble(lon: Double, zoom: Int): Double {
        return ((lon + 180.0) / 360.0) * (1 shl zoom)
    }

    fun latToTileYDouble(lat: Double, zoom: Int): Double {
        val latRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
        return (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * (1 shl zoom)
    }

    fun lonToNormX(lon: Double): Double = (wrapLongitude(lon) + 180.0) / 360.0

    fun latToNormY(lat: Double): Double {
        val latRad = Math.toRadians(lat.coerceIn(-82.0, 82.0))
        return (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0
    }

    fun normYToLat(normY: Double): Double {
        val clamped = normY.coerceIn(0.03, 0.97)
        val n = PI * (1.0 - 2.0 * clamped)
        return Math.toDegrees(kotlin.math.atan(sinh(n))).coerceIn(-80.0, 80.0)
    }

    fun wrapLongitude(lon: Double): Double {
        var wrapped = ((lon + 180.0) % 360.0)
        if (wrapped < 0) wrapped += 360.0
        return wrapped - 180.0
    }

    fun worldSizePx(zoomFloat: Float, densityPxPerDp: Float): Float {
        return (BASE_TILE_DP * densityPxPerDp * 2.0.pow(zoomFloat.toDouble())).toFloat()
    }

    fun panViewport(
        current: MapViewportState,
        panDeltaPx: Offset,
        densityPxPerDp: Float
    ): MapViewportState {
        val worldPx = worldSizePx(current.zoomFloat, densityPxPerDp).coerceAtLeast(1f)
        val newLon = wrapLongitude(current.centerLon - (panDeltaPx.x / worldPx) * 360.0)
        val newNormY = (latToNormY(current.centerLat) - (panDeltaPx.y / worldPx)).coerceIn(0.06, 0.94)
        return current.copy(
            centerLat = normYToLat(newNormY),
            centerLon = newLon
        )
    }

    fun projectLatLonToViewport(
        lat: Double,
        lon: Double,
        viewport: MapViewportState,
        canvasWidth: Float,
        canvasHeight: Float,
        densityPxPerDp: Float
    ): Offset {
        val worldPx = worldSizePx(viewport.zoomFloat, densityPxPerDp)
        var dxNorm = lonToNormX(lon) - lonToNormX(viewport.centerLon)
        if (dxNorm > 0.5) dxNorm -= 1.0
        else if (dxNorm < -0.5) dxNorm += 1.0
        val dyNorm = latToNormY(lat) - latToNormY(viewport.centerLat)
        return Offset(
            x = canvasWidth / 2f + (dxNorm * worldPx).toFloat(),
            y = canvasHeight / 2f + (dyNorm * worldPx).toFloat()
        )
    }

    fun unprojectViewportToLatLon(
        tapOffset: Offset,
        viewport: MapViewportState,
        canvasWidth: Float,
        canvasHeight: Float,
        densityPxPerDp: Float
    ): Pair<Double, Double> {
        val worldPx = worldSizePx(viewport.zoomFloat, densityPxPerDp).coerceAtLeast(1f)
        val dxNorm = (tapOffset.x - canvasWidth / 2f) / worldPx.toDouble()
        val dyNorm = (tapOffset.y - canvasHeight / 2f) / worldPx.toDouble()
        val lon = wrapLongitude((lonToNormX(viewport.centerLon) + dxNorm) * 360.0 - 180.0)
        val lat = normYToLat(latToNormY(viewport.centerLat) + dyNorm)
        return lat to lon
    }

    fun projectLatLonToCanvas(
        lat: Double,
        lon: Double,
        window: TileWindow,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset {
        val tx = lonToTileXDouble(lon, window.zoom)
        val ty = latToTileYDouble(lat, window.zoom)
        val normX = ((tx - window.startX) / window.cols.toDouble()).toFloat()
        val normY = ((ty - window.startY) / window.rows.toDouble()).toFloat()
        return Offset(normX * canvasWidth, normY * canvasHeight)
    }

    fun osmTileUrl(z: Int, x: Int, y: Int): String =
        "https://tile.openstreetmap.org/$z/$x/$y.png"

    fun esriSatelliteTileUrl(z: Int, x: Int, y: Int): String =
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"

    fun rainViewerRadarTileUrl(host: String, path: String, z: Int, x: Int, y: Int): String =
        "$host$path/256/$z/$x/$y/2/1_1.png"

    fun rainViewerInfraredTileUrl(host: String, path: String, z: Int, x: Int, y: Int): String =
        "$host$path/256/$z/$x/$y/0/0_0.png"
}

@Composable
fun ViewportTileGridLayer(
    viewport: MapViewportState,
    maxTileZoom: Int = 12,
    tileUrlProvider: (z: Int, x: Int, y: Int) -> String,
    alpha: Float = 1f,
    contentDesc: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val imageLoader = remember(context) { NetworkModule.createTileImageLoader(context) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportWidthPx = with(density) { maxWidth.toPx() }
        val viewportHeightPx = with(density) { maxHeight.toPx() }

        val targetZoom = viewport.zoomFloat.roundToInt().coerceIn(1, maxTileZoom)
        val n = 1 shl targetZoom
        val worldPx = SlippyMapUtils.worldSizePx(viewport.zoomFloat, density.density)
        val tileSizePx = (worldPx / n.toDouble()).toFloat().coerceAtLeast(16f)

        val centerTx = SlippyMapUtils.lonToTileXDouble(viewport.centerLon, targetZoom)
        val centerTy = SlippyMapUtils.latToTileYDouble(viewport.centerLat, targetZoom)
        val centerTileX = floor(centerTx).toInt()
        val centerTileY = floor(centerTy).toInt()

        val halfCols = min(6, ceil(viewportWidthPx / (2.0 * tileSizePx)).toInt() + 1)
        val halfRows = min(6, ceil(viewportHeightPx / (2.0 * tileSizePx)).toInt() + 1)
        val tileSizeDp = with(density) { (tileSizePx + 1.5f).toDp() }

        for (dy in -halfRows..halfRows) {
            val tileY = centerTileY + dy
            if (tileY !in 0 until n) continue
            val topPx = viewportHeightPx / 2f + (tileY - centerTy).toFloat() * tileSizePx

            for (dx in -halfCols..halfCols) {
                val rawTileX = centerTileX + dx
                val wrappedX = ((rawTileX % n) + n) % n
                val leftPx = viewportWidthPx / 2f + (rawTileX - centerTx).toFloat() * tileSizePx
                val url = tileUrlProvider(targetZoom, wrappedX, tileY)

                key(targetZoom, rawTileX, tileY, url) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(url)
                            .crossfade(false)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = contentDesc,
                        contentScale = ContentScale.FillBounds,
                        alpha = alpha,
                        modifier = Modifier
                            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                            .size(tileSizeDp)
                    )
                }
            }
        }
    }
}

@Composable
fun TileGridLayer(
    window: TileWindow,
    tileUrlProvider: (z: Int, x: Int, y: Int) -> String,
    alpha: Float = 1f,
    contentDesc: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { NetworkModule.createTileImageLoader(context) }

    Column(modifier = modifier.fillMaxSize()) {
        for (row in 0 until window.rows) {
            val y = window.startY + row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                for (col in 0 until window.cols) {
                    val x = window.startX + col
                    val url = tileUrlProvider(window.zoom, x, y)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(url)
                                .crossfade(false)
                                .build(),
                            imageLoader = imageLoader,
                            contentDescription = contentDesc,
                            contentScale = ContentScale.FillBounds,
                            alpha = alpha,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}
