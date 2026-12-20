package com.example.data.repository

import com.example.data.local.WeatherCacheEntity
import com.example.data.local.WeatherDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.remote.GdacsApi
import com.example.data.remote.NetworkModule
import com.example.data.remote.NhcApi
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoForecastDto
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.RainViewerApi
import com.example.data.remote.StormGeoParser
import com.example.localization.AppLanguage
import com.example.localization.WeatherFormatters
import com.example.localization.stringsFor
import com.example.model.AlertSeverity
import com.example.model.CurrentWeather
import com.example.model.DailyForecast
import com.example.model.DistrictWeatherItem
import com.example.model.GlobalStormMarker
import com.example.model.GridHourlySample
import com.example.model.GridWeatherPoint
import com.example.model.HourlyForecast
import com.example.model.RadarSatelliteInfo
import com.example.model.SavedLocation
import com.example.model.TileFrame
import com.example.model.UserSettings
import com.example.model.WeatherAlertItem
import com.example.model.WeatherAlertType
import com.example.model.WeatherBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class WeatherRepository(
    private val dao: WeatherDao,
    private val forecastApi: OpenMeteoForecastApi = NetworkModule.openMeteoForecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi = NetworkModule.openMeteoGeocodingApi,
    private val rainViewerApi: RainViewerApi = NetworkModule.rainViewerApi,
    private val gdacsApi: GdacsApi = NetworkModule.gdacsApi,
    private val nhcApi: NhcApi = NetworkModule.nhcApi
) {

    private val forecastAdapter = NetworkModule.moshi.adapter(OpenMeteoForecastDto::class.java)

    val sriLankaQuickCities: List<SavedLocation> = listOf(
        SavedLocation("colombo_lk", "Colombo", "Western", "Sri Lanka", 6.9271, 79.8612, isFavorite = true),
        SavedLocation("kandy_lk", "Kandy", "Central", "Sri Lanka", 7.2906, 80.6337),
        SavedLocation("galle_lk", "Galle", "Southern", "Sri Lanka", 6.0535, 80.2210),
        SavedLocation("jaffna_lk", "Jaffna", "Northern", "Sri Lanka", 9.6615, 80.0255),
        SavedLocation("trinco_lk", "Trincomalee", "Eastern", "Sri Lanka", 8.5874, 81.2152),
        SavedLocation("anuradhapura_lk", "Anuradhapura", "North Central", "Sri Lanka", 8.3114, 80.4037),
        SavedLocation("nuwara_eliya_lk", "Nuwara Eliya", "Central", "Sri Lanka", 6.9497, 80.7891),
        SavedLocation("batticaloa_lk", "Batticaloa", "Eastern", "Sri Lanka", 7.7310, 81.6747),
        SavedLocation("ratnapura_lk", "Ratnapura", "Sabaragamuwa", "Sri Lanka", 6.6828, 80.3992),
        SavedLocation("hambantota_lk", "Hambantota", "Southern", "Sri Lanka", 6.1241, 81.1185)
    )

    fun observeSavedLocations(): Flow<List<SavedLocation>> =
        dao.observeLocations().map { list -> list.map { it.toDomain() } }

    suspend fun ensureDefaultLocationSeeded(): SavedLocation = withContext(Dispatchers.IO) {
        val existing = dao.getLocationById("colombo_lk")
        if (existing != null) {
            existing.toDomain()
        } else {
            val defaultColombo = sriLankaQuickCities.first()
            dao.upsertLocation(defaultColombo.toEntity())
            defaultColombo
        }
    }

    suspend fun getLocationOrDefault(id: String): SavedLocation = withContext(Dispatchers.IO) {
        dao.getLocationById(id)?.toDomain()
            ?: sriLankaQuickCities.firstOrNull { it.id == id }
            ?: ensureDefaultLocationSeeded()
    }

    suspend fun saveLocation(location: SavedLocation) = withContext(Dispatchers.IO) {
        dao.upsertLocation(location.toEntity())
    }

    suspend fun toggleFavorite(location: SavedLocation) = withContext(Dispatchers.IO) {
        val existing = dao.getLocationById(location.id)
        if (existing != null) {
            dao.setFavorite(location.id, !existing.isFavorite)
        } else {
            dao.upsertLocation(location.copy(isFavorite = true).toEntity())
        }
    }

    suspend fun deleteLocation(id: String) = withContext(Dispatchers.IO) {
        dao.deleteLocation(id)
    }

    suspend fun fetchWeather(location: SavedLocation): Result<WeatherBundle> = withContext(Dispatchers.IO) {
        try {
            val dto = forecastApi.getForecast(
                latitude = location.latitude,
                longitude = location.longitude
            )
            val now = System.currentTimeMillis()
            val bundle = mapDtoToBundle(dto, location, now, isFromCache = false)
            val json = forecastAdapter.toJson(dto)
            dao.upsertCachedWeather(
                WeatherCacheEntity(
                    locationId = location.id,
                    payloadJson = json,
                    cachedAtMillis = now
                )
            )
            Result.success(bundle)
        } catch (e: Exception) {
            val cached = dao.getCachedWeather(location.id)
            if (cached != null) {
                val parsed = runCatching { forecastAdapter.fromJson(cached.payloadJson) }.getOrNull()
                if (parsed != null) {
                    return@withContext Result.success(
                        mapDtoToBundle(parsed, location, cached.cachedAtMillis, isFromCache = true)
                    )
                }
            }
            Result.failure(e)
        }
    }

    suspend fun getCachedWeatherOnly(location: SavedLocation): WeatherBundle? = withContext(Dispatchers.IO) {
        val cached = dao.getCachedWeather(location.id) ?: return@withContext null
        val parsed = runCatching { forecastAdapter.fromJson(cached.payloadJson) }.getOrNull() ?: return@withContext null
        mapDtoToBundle(parsed, location, cached.cachedAtMillis, isFromCache = true)
    }

    suspend fun searchLocations(query: String): Result<List<SavedLocation>> = withContext(Dispatchers.IO) {
        try {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
            val resp = geocodingApi.searchLocations(query = trimmed)
            val mapped = (resp.results ?: emptyList()).map { r ->
                SavedLocation(
                    id = "geo_${r.id}_${r.latitude.roundToInt()}_${r.longitude.roundToInt()}",
                    name = r.name,
                    region = r.admin1.orEmpty(),
                    country = r.country.orEmpty(),
                    latitude = r.latitude,
                    longitude = r.longitude,
                    isFavorite = false
                )
            }
            Result.success(mapped)
        } catch (e: Exception) {
            // Fallback offline filter over quick Sri Lankan cities
            val localMatches = sriLankaQuickCities.filter {
                it.name.contains(query.trim(), ignoreCase = true) ||
                    it.region.contains(query.trim(), ignoreCase = true)
            }
            if (localMatches.isNotEmpty()) Result.success(localMatches) else Result.failure(e)
        }
    }

    suspend fun fetchRadarAndSatellite(): Result<RadarSatelliteInfo> = withContext(Dispatchers.IO) {
        try {
            val dto = rainViewerApi.getWeatherMaps()
            val past = dto.radar?.past?.map { TileFrame(it.time, it.path) } ?: emptyList()
            val nowcast = dto.radar?.nowcast?.map { TileFrame(it.time, it.path) } ?: emptyList()
            val ir = dto.satellite?.infrared?.map { TileFrame(it.time, it.path) } ?: emptyList()
            Result.success(
                RadarSatelliteInfo(
                    host = dto.host.ifBlank { "https://tilecache.rainviewer.com" },
                    radarPast = past,
                    radarNowcast = nowcast,
                    satelliteInfrared = ir,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSriLankaGridWeather(): Result<List<GridWeatherPoint>> =
        fetchGlobalWeatherGrid()

    suspend fun fetchGlobalWeatherGrid(): Result<List<GridWeatherPoint>> = withContext(Dispatchers.IO) {
        try {
            val hubs = GeoCatalog.globalWeatherHubs
            val latParam = hubs.joinToString(",") { it.latitude.toString() }
            val lonParam = hubs.joinToString(",") { it.longitude.toString() }

            val result = forecastApi.getGridForecast(
                latitudes = latParam,
                longitudes = lonParam
            )

            val mapped = result.mapIndexed { idx, dto ->
                val hub = hubs.getOrNull(idx)
                val times = dto.hourly?.time ?: emptyList()
                val speeds = dto.hourly?.windSpeed10m ?: emptyList()
                val dirs = dto.hourly?.windDirection10m ?: emptyList()
                val hourlySamples = times.indices.map { i ->
                    GridHourlySample(
                        timeIso = times[i],
                        windSpeedKmh = speeds.getOrNull(i) ?: 0.0,
                        windDirectionDeg = dirs.getOrNull(i) ?: 0
                    )
                }
                GridWeatherPoint(
                    name = hub?.name ?: String.format(Locale.US, "%.1f° %.1f°", dto.latitude, dto.longitude),
                    latitude = hub?.latitude ?: dto.latitude,
                    longitude = hub?.longitude ?: dto.longitude,
                    temperatureC = dto.current?.temperature2m ?: 26.0,
                    windSpeedKmh = dto.current?.windSpeed10m ?: 12.0,
                    windDirectionDeg = dto.current?.windDirection10m ?: 225,
                    pressureMslHpa = dto.current?.pressureMsl ?: 1013.0,
                    cloudCoverPercent = dto.current?.cloudCover ?: 40,
                    precipitationMm = dto.current?.precipitation ?: 0.0,
                    weatherCode = dto.current?.weatherCode ?: 2,
                    hourlyWind = hourlySamples
                )
            }
            Result.success(mapped)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchCountryDistrictsWeather(activeLocation: SavedLocation): Result<List<DistrictWeatherItem>> =
        withContext(Dispatchers.IO) {
            try {
                val targetCountry = activeLocation.country.trim().ifBlank { "Sri Lanka" }
                val places: List<SavedLocation> = if (targetCountry.equals("Sri Lanka", ignoreCase = true)) {
                    GeoCatalog.sriLankaAllDistricts
                } else {
                    val geoResp = runCatching {
                        geocodingApi.searchLocations(query = targetCountry, count = 40)
                    }.getOrNull()
                    val matching = (geoResp?.results ?: emptyList())
                        .filter { it.country.equals(targetCountry, ignoreCase = true) }
                        .distinctBy { it.name.lowercase(Locale.US) }
                        .take(24)
                        .map { r ->
                            SavedLocation(
                                id = "dist_${r.id}_${r.latitude.roundToInt()}_${r.longitude.roundToInt()}",
                                name = r.name,
                                region = r.admin1.orEmpty().ifBlank { targetCountry },
                                country = r.country ?: targetCountry,
                                latitude = r.latitude,
                                longitude = r.longitude
                            )
                        }
                    if (matching.isEmpty()) {
                        listOf(activeLocation)
                    } else if (matching.none { it.name.equals(activeLocation.name, ignoreCase = true) }) {
                        listOf(activeLocation) + matching
                    } else {
                        matching
                    }
                }

                val latParam = places.joinToString(",") { it.latitude.toString() }
                val lonParam = places.joinToString(",") { it.longitude.toString() }
                val forecasts = forecastApi.getGridForecast(
                    latitudes = latParam,
                    longitudes = lonParam
                )

                val items = places.mapIndexed { idx, place ->
                    val dto = forecasts.getOrNull(idx)
                    val current = dto?.current
                    val daily = dto?.daily
                    DistrictWeatherItem(
                        id = place.id,
                        name = place.name,
                        region = place.region,
                        country = place.country.ifBlank { targetCountry },
                        latitude = place.latitude,
                        longitude = place.longitude,
                        temperatureC = current?.temperature2m ?: 27.0,
                        precipitationMm = current?.precipitation ?: 0.0,
                        dailyRainSumMm = daily?.precipitationSum?.firstOrNull() ?: 0.0,
                        rainProbabilityPercent = daily?.precipitationProbabilityMax?.firstOrNull() ?: 0,
                        windSpeedKmh = current?.windSpeed10m ?: 10.0,
                        windDirectionDeg = current?.windDirection10m ?: 220,
                        weatherCode = current?.weatherCode ?: 2
                    )
                }
                Result.success(items)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchGlobalStormMarkers(language: AppLanguage): Result<List<GlobalStormMarker>> = withContext(Dispatchers.IO) {
        val strings = stringsFor(language)
        try {
            coroutineScope {
                val gdacsDeferred = async { runCatching { gdacsApi.getActiveEvents(eventTypes = "TC") } }
                val nhcDeferred = async { runCatching { nhcApi.getCurrentStorms() } }

                val gdacsRes = gdacsDeferred.await()
                val nhcRes = nhcDeferred.await()

                if (gdacsRes.isFailure && nhcRes.isFailure) {
                    return@coroutineScope Result.failure(
                        gdacsRes.exceptionOrNull() ?: nhcRes.exceptionOrNull() ?: Exception("Storm feed unavailable")
                    )
                }

                val gdacsMarkers = gdacsRes.getOrNull()?.let {
                    StormGeoParser.parseGdacsStormMarkers(it, strings.notifCycloneTitle)
                } ?: emptyList()

                val nhcMarkers = nhcRes.getOrNull()?.let {
                    StormGeoParser.parseNhcStormMarkers(it)
                } ?: emptyList()

                Result.success(StormGeoParser.mergeStormMarkers(nhcMarkers, gdacsMarkers))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchOfficialGdacsAlerts(language: AppLanguage): Result<List<WeatherAlertItem>> = withContext(Dispatchers.IO) {
        val strings = stringsFor(language)
        try {
            val collection = gdacsApi.getActiveEvents(eventTypes = "TC,FL")
            val mapped = collection.features.mapNotNull { feature ->
                val props = feature.properties ?: return@mapNotNull null
                if (props.iscurrent == false) return@mapNotNull null
                val latLon = StormGeoParser.extractLatLon(feature.geometry?.type, feature.geometry?.coordinates)
                val lat = latLon?.first
                val lon = latLon?.second
                val inIndianOceanOrSriLanka = if (lat != null && lon != null) {
                    lat in -15.0..28.0 && lon in 60.0..100.0
                } else {
                    props.country?.contains("Sri Lanka", ignoreCase = true) == true ||
                        props.country?.contains("India", ignoreCase = true) == true
                }
                val isHighAlertCyclone = props.eventtype == "TC" &&
                    (props.alertlevel.equals("Red", true) || props.alertlevel.equals("Orange", true))

                if (!inIndianOceanOrSriLanka && !isHighAlertCyclone) return@mapNotNull null

                val type = if (props.eventtype == "TC") WeatherAlertType.CYCLONE else WeatherAlertType.FLOOD
                val severity = when (props.alertlevel?.lowercase(Locale.US)) {
                    "red" -> AlertSeverity.WARNING
                    "orange" -> AlertSeverity.WATCH
                    else -> AlertSeverity.ADVISORY
                }
                val title = StormGeoParser.resolveStormName(props, strings.notifCycloneTitle)
                val countryText = props.country?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                val desc = props.description?.takeIf { it.isNotBlank() }
                    ?: "$title$countryText — ${props.alertlevel ?: "Green"}"
                WeatherAlertItem(
                    id = "gdacs_${props.eventid ?: title.hashCode()}",
                    type = type,
                    severity = severity,
                    title = "$title$countryText",
                    description = desc,
                    source = strings.officialExternalSource,
                    isOfficialExternal = true,
                    issuedTimeText = (props.todate ?: props.fromdate)?.take(16)?.replace("T", " ") ?: ""
                )
            }
            Result.success(mapped)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun resolveNearestPlaceLabel(
        latitude: Double,
        longitude: Double,
        countryHint: String = ""
    ): Pair<String, String> {
        val closestDistrict = GeoCatalog.sriLankaAllDistricts
            .map { it to haversineKm(latitude, longitude, it.latitude, it.longitude) }
            .minByOrNull { it.second }
        if (closestDistrict != null && closestDistrict.second <= 38.0) {
            val d = closestDistrict.first
            val label = if (closestDistrict.second <= 7.0) d.name else "${d.name} (${String.format(Locale.US, "%.0f km", closestDistrict.second)})"
            return label to d.country
        }

        val closestHub = GeoCatalog.globalWeatherHubs
            .map { it to haversineKm(latitude, longitude, it.latitude, it.longitude) }
            .minByOrNull { it.second }
        if (closestHub != null && closestHub.second <= 120.0) {
            val h = closestHub.first
            val label = if (closestHub.second <= 15.0) h.name else "${h.name} (${String.format(Locale.US, "%.0f km", closestHub.second)})"
            return label to countryHint
        }

        val coordLabel = String.format(Locale.US, "%.2f°, %.2f°", latitude, longitude)
        return coordLabel to countryHint
    }

    suspend fun fetchWeatherAtCoordinate(
        latitude: Double,
        longitude: Double,
        countryHint: String = ""
    ): Result<WeatherBundle> = withContext(Dispatchers.IO) {
        try {
            val (placeLabel, resolvedCountry) = resolveNearestPlaceLabel(latitude, longitude, countryHint)
            val dto = forecastApi.getForecast(latitude = latitude, longitude = longitude)
            val tzRegion = dto.timezone.substringAfter('/', "").replace('_', ' ')
            val pinLocation = SavedLocation(
                id = String.format(Locale.US, "pin_%.4f_%.4f", latitude, longitude),
                name = placeLabel,
                region = tzRegion,
                country = resolvedCountry,
                latitude = latitude,
                longitude = longitude
            )
            Result.success(mapDtoToBundle(dto, pinLocation, System.currentTimeMillis(), isFromCache = false))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    fun evaluateLocalWeatherWarnings(
        bundle: WeatherBundle,
        settings: UserSettings
    ): List<WeatherAlertItem> {
        val strings = stringsFor(settings.language)
        val alerts = mutableListOf<WeatherAlertItem>()
        val next24Hourly = bundle.hourly.take(24)
        val today = bundle.daily.firstOrNull()

        val maxRain24h = next24Hourly.sumOf { it.precipitationMm }
        val maxHourlyRain = next24Hourly.maxOfOrNull { it.precipitationMm } ?: 0.0
        val hasThunderstorm = bundle.current.weatherCode in listOf(95, 96, 99) ||
            next24Hourly.any { it.weatherCode in listOf(95, 96, 99) }
        val maxWind = maxOf(
            bundle.current.windSpeedKmh,
            next24Hourly.maxOfOrNull { it.windSpeedKmh } ?: 0.0,
            today?.windSpeedMaxKmh ?: 0.0
        )
        val maxGusts = maxOf(
            bundle.current.windGustsKmh,
            next24Hourly.maxOfOrNull { it.windGustsKmh } ?: 0.0,
            today?.windGustsMaxKmh ?: 0.0
        )

        if (maxRain24h >= 35.0 || maxHourlyRain >= 12.0 || (today?.precipitationSumMm ?: 0.0) >= 40.0) {
            alerts.add(
                WeatherAlertItem(
                    id = "local_heavy_rain_${bundle.location.id}",
                    type = WeatherAlertType.HEAVY_RAIN,
                    severity = if (maxRain24h >= 65.0) AlertSeverity.WARNING else AlertSeverity.WATCH,
                    title = strings.notifHeavyRainTitle,
                    description = "${bundle.location.name}: ~${String.format(Locale.US, "%.1f", maxRain24h)} mm (24h)",
                    source = strings.modelThresholdSource,
                    isOfficialExternal = false,
                    issuedTimeText = WeatherFormatters.formatTimestamp(bundle.fetchedAtMillis)
                )
            )
        }

        if (hasThunderstorm) {
            alerts.add(
                WeatherAlertItem(
                    id = "local_thunder_${bundle.location.id}",
                    type = WeatherAlertType.THUNDERSTORM,
                    severity = AlertSeverity.WARNING,
                    title = strings.notifThunderstormTitle,
                    description = "${bundle.location.name}: ${strings.condThunderstorm}",
                    source = strings.modelThresholdSource,
                    isOfficialExternal = false,
                    issuedTimeText = WeatherFormatters.formatTimestamp(bundle.fetchedAtMillis)
                )
            )
        }

        if (maxWind >= 40.0 || maxGusts >= 55.0) {
            alerts.add(
                WeatherAlertItem(
                    id = "local_wind_${bundle.location.id}",
                    type = WeatherAlertType.STRONG_WIND,
                    severity = if (maxGusts >= 70.0) AlertSeverity.WARNING else AlertSeverity.ADVISORY,
                    title = strings.notifStrongWindTitle,
                    description = "${bundle.location.name}: ${WeatherFormatters.formatWindSpeed(maxGusts, settings.windSpeedUnit)}",
                    source = strings.modelThresholdSource,
                    isOfficialExternal = false,
                    issuedTimeText = WeatherFormatters.formatTimestamp(bundle.fetchedAtMillis)
                )
            )
        }

        return alerts
    }

    fun visibleSatelliteTileUrl(z: Int, x: Int, y: Int): String {
        // NASA GIBS VIIRS SNPP True Color uses yesterday's complete orbital mosaic or latest available day
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dateStr = dateFmt.format(cal.time)
        return "https://gibs.earthdata.nasa.gov/wmts/epsg3857/best/VIIRS_SNPP_CorrectedReflectance_TrueColor/default/$dateStr/GoogleMapsCompatible_Level9/$z/$y/$x.jpg"
    }

    fun visibleSatelliteDateUtc(): String {
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return "${dateFmt.format(cal.time)} UTC"
    }

    private fun mapDtoToBundle(
        dto: OpenMeteoForecastDto,
        location: SavedLocation,
        fetchedAtMillis: Long,
        isFromCache: Boolean
    ): WeatherBundle {
        val c = dto.current
        val current = CurrentWeather(
            temperatureC = c?.temperature2m ?: 27.0,
            apparentTemperatureC = c?.apparentTemperature ?: c?.temperature2m ?: 29.0,
            humidityPercent = c?.relativeHumidity2m ?: 75,
            isDay = (c?.isDay ?: 1) == 1,
            precipitationMm = c?.precipitation ?: 0.0,
            rainMm = c?.rain ?: 0.0,
            weatherCode = c?.weatherCode ?: 2,
            cloudCoverPercent = c?.cloudCover ?: 40,
            pressureMslHpa = c?.pressureMsl ?: 1011.0,
            windSpeedKmh = c?.windSpeed10m ?: 10.0,
            windDirectionDeg = c?.windDirection10m ?: 220,
            windGustsKmh = c?.windGusts10m ?: 18.0,
            visibilityMeters = c?.visibility ?: 10000.0,
            observationTimeIso = c?.time ?: ""
        )

        val h = dto.hourly
        val hourlyList = if (h != null) {
            h.time.indices.map { i ->
                HourlyForecast(
                    timeIso = h.time[i],
                    temperatureC = h.temperature2m.getOrNull(i) ?: current.temperatureC,
                    apparentTemperatureC = h.apparentTemperature.getOrNull(i) ?: current.apparentTemperatureC,
                    humidityPercent = h.relativeHumidity2m.getOrNull(i) ?: current.humidityPercent,
                    precipitationProbability = h.precipitationProbability.getOrNull(i) ?: 0,
                    precipitationMm = h.precipitation.getOrNull(i) ?: 0.0,
                    weatherCode = h.weatherCode.getOrNull(i) ?: current.weatherCode,
                    pressureMslHpa = h.pressureMsl.getOrNull(i) ?: current.pressureMslHpa,
                    cloudCoverPercent = h.cloudCover.getOrNull(i) ?: current.cloudCoverPercent,
                    visibilityMeters = h.visibility.getOrNull(i) ?: current.visibilityMeters,
                    windSpeedKmh = h.windSpeed10m.getOrNull(i) ?: current.windSpeedKmh,
                    windDirectionDeg = h.windDirection10m.getOrNull(i) ?: current.windDirectionDeg,
                    windGustsKmh = h.windGusts10m.getOrNull(i) ?: current.windGustsKmh
                )
            }
        } else {
            emptyList()
        }

        val d = dto.daily
        val dailyList = if (d != null) {
            d.time.indices.map { i ->
                val dateStr = d.time[i]
                val matchingHourly = hourlyList.filter { it.timeIso.startsWith(dateStr) }
                val avgCloud = if (matchingHourly.isNotEmpty()) {
                    matchingHourly.map { it.cloudCoverPercent }.average().roundToInt()
                } else 50
                val avgHum = if (matchingHourly.isNotEmpty()) {
                    matchingHourly.map { it.humidityPercent }.average().roundToInt()
                } else 75

                DailyForecast(
                    dateIso = dateStr,
                    weatherCode = d.weatherCode.getOrNull(i) ?: 2,
                    tempMaxC = d.temperature2mMax.getOrNull(i) ?: 31.0,
                    tempMinC = d.temperature2mMin.getOrNull(i) ?: 24.0,
                    sunriseIso = d.sunrise.getOrNull(i) ?: "${dateStr}T06:05",
                    sunsetIso = d.sunset.getOrNull(i) ?: "${dateStr}T18:10",
                    precipitationSumMm = d.precipitationSum.getOrNull(i) ?: 0.0,
                    rainSumMm = d.rainSum.getOrNull(i) ?: 0.0,
                    precipitationHours = d.precipitationHours.getOrNull(i) ?: 0.0,
                    precipitationProbabilityMax = d.precipitationProbabilityMax.getOrNull(i) ?: 0,
                    windSpeedMaxKmh = d.windSpeed10mMax.getOrNull(i) ?: 15.0,
                    windGustsMaxKmh = d.windGusts10mMax.getOrNull(i) ?: 25.0,
                    windDirectionDominantDeg = d.windDirection10mDominant.getOrNull(i) ?: 225,
                    avgCloudCoverPercent = avgCloud,
                    avgHumidityPercent = avgHum
                )
            }
        } else {
            emptyList()
        }

        return WeatherBundle(
            location = location,
            timezone = dto.timezone,
            current = current,
            hourly = hourlyList,
            daily = dailyList,
            fetchedAtMillis = fetchedAtMillis,
            isFromCache = isFromCache,
            sourceName = "Open-Meteo"
        )
    }
}
