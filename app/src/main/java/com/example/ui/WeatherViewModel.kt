package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsDataStore
import com.example.data.local.WeatherDatabase
import com.example.data.location.DeviceLocationProvider
import com.example.data.repository.WeatherRepository
import com.example.localization.AppLanguage
import com.example.model.DistrictWeatherItem
import com.example.model.GlobalStormMarker
import com.example.model.GridWeatherPoint
import com.example.model.RadarSatelliteInfo
import com.example.model.SavedLocation
import com.example.model.TemperatureUnit
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.WeatherAlertItem
import com.example.model.WeatherBundle
import com.example.model.WindSpeedUnit
import com.example.notifications.WeatherNotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val bundle: WeatherBundle) : WeatherUiState
    data class Error(val messageKey: String) : WeatherUiState
}

data class SatelliteUiState(
    val isLoading: Boolean = false,
    val info: RadarSatelliteInfo? = null,
    val error: Boolean = false
)

data class WeatherMapUiState(
    val isLoading: Boolean = false,
    val gridPoints: List<GridWeatherPoint> = emptyList(),
    val globalStorms: List<GlobalStormMarker> = emptyList(),
    val radarInfo: RadarSatelliteInfo? = null,
    val lastUpdatedMillis: Long = 0L,
    val error: Boolean = false
)

data class DistrictsUiState(
    val isLoading: Boolean = false,
    val countryName: String = "Sri Lanka",
    val districts: List<DistrictWeatherItem> = emptyList(),
    val lastUpdatedMillis: Long = 0L,
    val error: Boolean = false
)

data class SearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<SavedLocation> = emptyList(),
    val isDetectingGps: Boolean = false,
    val gpsMessage: String? = null
)

data class PinnedLocationUiState(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val placeLabel: String = "",
    val isLoading: Boolean = false,
    val bundle: WeatherBundle? = null,
    val error: Boolean = false
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val MAP_AUTO_REFRESH_INTERVAL_MS = 45_000L
        const val FULL_AUTO_REFRESH_INTERVAL_MS = 180_000L
        const val RESUME_MAP_STALE_THRESHOLD_MS = 25_000L
        const val RESUME_FULL_STALE_THRESHOLD_MS = 90_000L

        private val SEVERE_WMO_CODES = setOf(65, 82, 95, 96, 99)

        fun shouldAutoRefresh(
            lastFetchedMs: Long,
            nowMs: Long,
            thresholdMs: Long
        ): Boolean {
            return lastFetchedMs <= 0L || (nowMs - lastFetchedMs) >= thresholdMs
        }

        fun isStormCellPoint(point: GridWeatherPoint): Boolean {
            return point.weatherCode in SEVERE_WMO_CODES ||
                point.precipitationMm >= 0.4 ||
                point.pressureMslHpa < 1006.0 ||
                point.windSpeedKmh >= 35.0 ||
                (point.cloudCoverPercent >= 75 && point.windSpeedKmh >= 20.0)
        }
    }

    private val settingsStore = SettingsDataStore(application)
    private val db = WeatherDatabase.getInstance(application)
    private val repository = WeatherRepository(db.weatherDao())
    private val locationProvider = DeviceLocationProvider(application)
    private val notificationHelper = WeatherNotificationHelper(application)

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val notifiedIds: StateFlow<Set<String>> = settingsStore.notifiedIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val savedLocations: StateFlow<List<SavedLocation>> = repository.observeSavedLocations()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val quickCities: List<SavedLocation> = repository.sriLankaQuickCities

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _satelliteState = MutableStateFlow(SatelliteUiState(isLoading = true))
    val satelliteState: StateFlow<SatelliteUiState> = _satelliteState.asStateFlow()

    private val _mapState = MutableStateFlow(WeatherMapUiState(isLoading = true))
    val mapState: StateFlow<WeatherMapUiState> = _mapState.asStateFlow()

    private val _districtsState = MutableStateFlow(DistrictsUiState(isLoading = true))
    val districtsState: StateFlow<DistrictsUiState> = _districtsState.asStateFlow()

    private val _alerts = MutableStateFlow<List<WeatherAlertItem>>(emptyList())
    val alerts: StateFlow<List<WeatherAlertItem>> = _alerts.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _worldMapPin = MutableStateFlow<PinnedLocationUiState?>(null)
    val worldMapPin: StateFlow<PinnedLocationUiState?> = _worldMapPin.asStateFlow()

    private val _countryMapPin = MutableStateFlow<PinnedLocationUiState?>(null)
    val countryMapPin: StateFlow<PinnedLocationUiState?> = _countryMapPin.asStateFlow()

    private var activeLocation: SavedLocation? = null
    private var lastNotifiedAlertIds: Set<String> = emptySet()
    private var lastMapSyncMillis: Long = 0L
    private var lastFullSyncMillis: Long = 0L
    private var lastDistrictSyncMillis: Long = 0L
    private var autoRefreshJob: Job? = null
    private var worldPinJob: Job? = null
    private var countryPinJob: Job? = null

    init {
        viewModelScope.launch {
            val currentSettings = settingsStore.settingsFlow.first()
            val savedId = settingsStore.activeLocationIdFlow.first()
            val seededDefault = repository.ensureDefaultLocationSeeded()

            var initialLoc = repository.getLocationOrDefault(savedId)
            if (currentSettings.useAutoLocation && locationProvider.hasLocationPermission()) {
                val gpsLoc = locationProvider.detectCurrentLocation()
                if (gpsLoc != null) {
                    repository.saveLocation(gpsLoc)
                    settingsStore.setActiveLocationId(gpsLoc.id)
                    initialLoc = gpsLoc
                }
            } else if (initialLoc.id.isBlank()) {
                initialLoc = seededDefault
            }

            activeLocation = initialLoc
            loadAllData(initialLoc, silent = false)
            startContinuousAutoRefresh()
        }
    }

    private fun startContinuousAutoRefresh() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            var tick = 0
            while (isActive) {
                delay(MAP_AUTO_REFRESH_INTERVAL_MS)
                tick += 1
                val loc = activeLocation ?: repository.sriLankaQuickCities.first()
                // Every 45s: keep map storms, radar, global weather grid, dropped pins, and alerts live
                performMapGridSync(silent = true)
                refreshActivePinsSilently()
                (_weatherState.value as? WeatherUiState.Success)?.bundle?.let { bundle ->
                    evaluateAndNotifyAlerts(bundle)
                }
                // Every 3 minutes: also silently refresh full location forecast and country districts
                if (tick % 4 == 0) {
                    loadAllData(loc, silent = true)
                }
            }
        }
    }

    private fun refreshActivePinsSilently() {
        _worldMapPin.value?.let { pin ->
            if (!pin.isLoading) {
                fetchPinWeather(
                    targetFlow = _worldMapPin,
                    lat = pin.latitude,
                    lon = pin.longitude,
                    countryHint = "",
                    silent = true
                )
            }
        }
        _countryMapPin.value?.let { pin ->
            if (!pin.isLoading) {
                fetchPinWeather(
                    targetFlow = _countryMapPin,
                    lat = pin.latitude,
                    lon = pin.longitude,
                    countryHint = _districtsState.value.countryName,
                    silent = true
                )
            }
        }
    }

    fun refreshOnResumeIfStale(nowMs: Long = System.currentTimeMillis()) {
        val loc = activeLocation ?: return
        if (shouldAutoRefresh(lastFullSyncMillis, nowMs, RESUME_FULL_STALE_THRESHOLD_MS)) {
            viewModelScope.launch {
                loadAllData(loc, silent = true)
            }
        } else if (shouldAutoRefresh(lastMapSyncMillis, nowMs, RESUME_MAP_STALE_THRESHOLD_MS)) {
            viewModelScope.launch {
                performMapGridSync(silent = true)
                (_weatherState.value as? WeatherUiState.Success)?.bundle?.let { bundle ->
                    evaluateAndNotifyAlerts(bundle)
                }
            }
        }
    }

    fun refreshAll() {
        val loc = activeLocation ?: repository.sriLankaQuickCities.first()
        viewModelScope.launch {
            loadAllData(loc, silent = false)
        }
    }

    fun refreshSatelliteOnly() {
        viewModelScope.launch {
            performSatelliteSync(silent = false)
        }
    }

    private suspend fun performSatelliteSync(silent: Boolean) {
        if (!silent) {
            _satelliteState.update { it.copy(isLoading = true, error = false) }
        }
        val res = repository.fetchRadarAndSatellite()
        res.fold(
            onSuccess = { info ->
                _satelliteState.value = SatelliteUiState(isLoading = false, info = info, error = false)
                _mapState.update { it.copy(radarInfo = info) }
            },
            onFailure = {
                _satelliteState.update { it.copy(isLoading = false, error = it.info == null) }
            }
        )
    }

    fun refreshMapGridOnly() {
        viewModelScope.launch {
            performMapGridSync(silent = false)
        }
    }

    private suspend fun performMapGridSync(silent: Boolean) {
        if (!silent) {
            _mapState.update { it.copy(isLoading = true, error = false) }
        }
        coroutineScope {
            val gridDeferred = async { repository.fetchGlobalWeatherGrid() }
            val radarDeferred = async { repository.fetchRadarAndSatellite() }
            val stormsDeferred = async { repository.fetchGlobalStormMarkers(settings.value.language) }

            val gridRes = gridDeferred.await()
            val radarRes = radarDeferred.await()
            val stormsRes = stormsDeferred.await()

            val syncNow = System.currentTimeMillis()
            val anySuccess = gridRes.isSuccess || radarRes.isSuccess || stormsRes.isSuccess
            if (anySuccess) {
                lastMapSyncMillis = syncNow
            }

            radarRes.onSuccess { info ->
                _satelliteState.value = SatelliteUiState(isLoading = false, info = info, error = false)
            }

            _mapState.update { prev ->
                WeatherMapUiState(
                    isLoading = false,
                    gridPoints = gridRes.getOrElse { prev.gridPoints },
                    globalStorms = stormsRes.getOrElse { prev.globalStorms },
                    radarInfo = radarRes.getOrElse { prev.radarInfo },
                    lastUpdatedMillis = if (anySuccess) syncNow else prev.lastUpdatedMillis,
                    error = gridRes.isFailure && prev.gridPoints.isEmpty()
                )
            }
        }
    }

    fun refreshDistrictsOnly() {
        val loc = activeLocation ?: repository.sriLankaQuickCities.first()
        viewModelScope.launch {
            loadDistrictsForLocation(loc, silent = false)
        }
    }

    private suspend fun loadDistrictsForLocation(location: SavedLocation, silent: Boolean = false) {
        val country = location.country.trim().ifBlank { "Sri Lanka" }
        if (!silent) {
            _districtsState.update { it.copy(isLoading = true, countryName = country, error = false) }
        }
        val res = repository.fetchCountryDistrictsWeather(location)
        val syncNow = System.currentTimeMillis()
        res.fold(
            onSuccess = { items ->
                lastDistrictSyncMillis = syncNow
                _districtsState.value = DistrictsUiState(
                    isLoading = false,
                    countryName = country,
                    districts = items,
                    lastUpdatedMillis = syncNow,
                    error = false
                )
            },
            onFailure = {
                _districtsState.update {
                    it.copy(isLoading = false, countryName = country, error = it.districts.isEmpty())
                }
            }
        )
    }

    private suspend fun loadAllData(location: SavedLocation, silent: Boolean = false) {
        activeLocation = location

        // Show cached data immediately while refreshing if available
        val cached = if (!silent) repository.getCachedWeatherOnly(location) else null
        if (!silent) {
            if (cached != null && _weatherState.value !is WeatherUiState.Success) {
                _weatherState.value = WeatherUiState.Success(cached)
            } else if (_weatherState.value !is WeatherUiState.Success) {
                _weatherState.value = WeatherUiState.Loading
            }
        }

        val weatherResult = repository.fetchWeather(location)
        weatherResult.fold(
            onSuccess = { bundle ->
                lastFullSyncMillis = System.currentTimeMillis()
                _weatherState.value = WeatherUiState.Success(bundle)
                evaluateAndNotifyAlerts(bundle)
            },
            onFailure = {
                if (!silent) {
                    if (cached != null) {
                        _weatherState.value = WeatherUiState.Success(cached)
                        evaluateAndNotifyAlerts(cached)
                    } else if (_weatherState.value !is WeatherUiState.Success) {
                        _weatherState.value = WeatherUiState.Error("network_error")
                    }
                }
            }
        )

        // Load global map grid, radar/satellite, storms, and country districts in parallel
        viewModelScope.launch { performMapGridSync(silent = silent) }
        viewModelScope.launch { loadDistrictsForLocation(location, silent = silent) }
    }

    private fun evaluateAndNotifyAlerts(bundle: WeatherBundle) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val localWarnings = repository.evaluateLocalWeatherWarnings(bundle, currentSettings)
            val gdacsRes = repository.fetchOfficialGdacsAlerts(currentSettings.language)
            val gdacsAlerts = gdacsRes.getOrElse {
                _alerts.value.filter { it.isOfficialExternal }
            }
            val combined = gdacsAlerts + localWarnings
            _alerts.value = combined

            val newIds = combined.map { it.id }.toSet()
            if (combined.isNotEmpty() && newIds != lastNotifiedAlertIds) {
                lastNotifiedAlertIds = newIds
                notificationHelper.dispatchAlertsIfPermitted(combined, currentSettings)
            }
        }
    }

    fun selectLocation(location: SavedLocation) {
        viewModelScope.launch {
            repository.saveLocation(location)
            settingsStore.setActiveLocationId(location.id)
            activeLocation = location
            _weatherState.value = WeatherUiState.Loading
            loadAllData(location)
        }
    }

    fun toggleFavorite(location: SavedLocation) {
        viewModelScope.launch {
            repository.toggleFavorite(location)
        }
    }

    fun deleteSavedLocation(id: String) {
        viewModelScope.launch {
            repository.deleteLocation(id)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query, gpsMessage = null) }
        if (query.trim().length < 2) {
            _searchState.update { it.copy(results = emptyList(), isSearching = false) }
            return
        }
        viewModelScope.launch {
            _searchState.update { it.copy(isSearching = true) }
            val res = repository.searchLocations(query)
            _searchState.update {
                it.copy(
                    isSearching = false,
                    results = res.getOrElse { emptyList() }
                )
            }
        }
    }

    fun detectGpsLocation(onDetected: () -> Unit = {}) {
        viewModelScope.launch {
            _searchState.update { it.copy(isDetectingGps = true, gpsMessage = null) }
            val gpsLoc = locationProvider.detectCurrentLocation()
            if (gpsLoc != null) {
                _searchState.update { it.copy(isDetectingGps = false, gpsMessage = null) }
                selectLocation(gpsLoc)
                onDetected()
            } else {
                _searchState.update {
                    it.copy(isDetectingGps = false, gpsMessage = "gps_unavailable")
                }
            }
        }
    }

    fun hasLocationPermission(): Boolean = locationProvider.hasLocationPermission()

    fun hasNotificationPermission(): Boolean = notificationHelper.hasNotificationPermission()

    fun addNotifiedIds(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch { settingsStore.addNotifiedIds(ids) }
    }

    fun refreshAutoGpsIfEnabled() {
        viewModelScope.launch {
            val currentSettings = settingsStore.settingsFlow.first()
            if (currentSettings.useAutoLocation && locationProvider.hasLocationPermission()) {
                val gpsLoc = locationProvider.detectCurrentLocation()
                if (gpsLoc != null) {
                    val existing = activeLocation
                    if (existing == null || !existing.isCurrentGps ||
                        kotlin.math.abs(existing.latitude - gpsLoc.latitude) > 0.01 ||
                        kotlin.math.abs(existing.longitude - gpsLoc.longitude) > 0.01
                    ) {
                        selectLocation(gpsLoc)
                    }
                }
            }
        }
    }

    fun sendTestNotification(): Boolean {
        return notificationHelper.sendTestNotification(settings.value.language)
    }

    fun visibleSatelliteTileUrl(z: Int, x: Int, y: Int): String =
        repository.visibleSatelliteTileUrl(z, x, y)

    fun visibleSatelliteDateUtc(): String = repository.visibleSatelliteDateUtc()

    fun dropWorldMapPin(latitude: Double, longitude: Double) {
        worldPinJob?.cancel()
        worldPinJob = fetchPinWeather(
            targetFlow = _worldMapPin,
            lat = latitude,
            lon = longitude,
            countryHint = "",
            silent = false
        )
    }

    fun clearWorldMapPin() {
        worldPinJob?.cancel()
        _worldMapPin.value = null
    }

    fun dropCountryMapPin(latitude: Double, longitude: Double) {
        countryPinJob?.cancel()
        countryPinJob = fetchPinWeather(
            targetFlow = _countryMapPin,
            lat = latitude,
            lon = longitude,
            countryHint = _districtsState.value.countryName,
            silent = false
        )
    }

    fun clearCountryMapPin() {
        countryPinJob?.cancel()
        _countryMapPin.value = null
    }

    private fun fetchPinWeather(
        targetFlow: MutableStateFlow<PinnedLocationUiState?>,
        lat: Double,
        lon: Double,
        countryHint: String,
        silent: Boolean
    ): Job {
        val (baseLabel, _) = repository.resolveNearestPlaceLabel(lat, lon, countryHint)
        val matchedDistrict = if (countryHint.isNotBlank()) {
            _districtsState.value.districts
                .minByOrNull { kotlin.math.hypot(it.latitude - lat, it.longitude - lon) }
                ?.takeIf { kotlin.math.hypot(it.latitude - lat, it.longitude - lon) <= 0.45 }
        } else null
        val initialLabel = if (baseLabel.contains("°") && matchedDistrict != null) {
            matchedDistrict.name
        } else {
            baseLabel
        }
        if (!silent || targetFlow.value == null) {
            targetFlow.value = PinnedLocationUiState(
                latitude = lat,
                longitude = lon,
                placeLabel = initialLabel,
                isLoading = true,
                bundle = if (silent) targetFlow.value?.bundle else null,
                error = false
            )
        }
        return viewModelScope.launch {
            val res = repository.fetchWeatherAtCoordinate(lat, lon, countryHint)
            res.fold(
                onSuccess = { bundle ->
                    val resolvedName = if (bundle.location.name.contains("°") && matchedDistrict != null) {
                        matchedDistrict.name
                    } else {
                        bundle.location.name
                    }
                    val finalBundle = if (resolvedName != bundle.location.name) {
                        bundle.copy(location = bundle.location.copy(name = resolvedName))
                    } else {
                        bundle
                    }
                    targetFlow.value = PinnedLocationUiState(
                        latitude = lat,
                        longitude = lon,
                        placeLabel = resolvedName,
                        isLoading = false,
                        bundle = finalBundle,
                        error = false
                    )
                },
                onFailure = {
                    targetFlow.update { cur ->
                        if (cur == null) null
                        else cur.copy(isLoading = false, error = cur.bundle == null)
                    }
                }
            )
        }
    }

    // Settings updates
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsStore.setLanguage(language)
            val currentBundle = (_weatherState.value as? WeatherUiState.Success)?.bundle
            if (currentBundle != null) {
                evaluateAndNotifyAlerts(currentBundle)
            }
        }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { settingsStore.setTemperatureUnit(unit) }
    }

    fun setWindSpeedUnit(unit: WindSpeedUnit) {
        viewModelScope.launch { settingsStore.setWindSpeedUnit(unit) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setUseAutoLocation(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setUseAutoLocation(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setNotificationsEnabled(enabled) }
    }

    fun setAlertHeavyRain(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAlertHeavyRain(enabled) }
    }

    fun setAlertThunderstorm(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAlertThunderstorm(enabled) }
    }

    fun setAlertStrongWind(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAlertStrongWind(enabled) }
    }

    fun setAlertCyclone(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAlertCyclone(enabled) }
    }
}
