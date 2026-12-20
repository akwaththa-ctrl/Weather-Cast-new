package com.example.model

import com.example.localization.AppLanguage

enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F")
}

enum class WindSpeedUnit(val label: String) {
    KMH("km/h"),
    MS("m/s"),
    MPH("mph"),
    KNOTS("kn")
}

enum class ThemeMode {
    DARK,
    LIGHT
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windSpeedUnit: WindSpeedUnit = WindSpeedUnit.KMH,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useAutoLocation: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val alertHeavyRain: Boolean = true,
    val alertThunderstorm: Boolean = true,
    val alertStrongWind: Boolean = true,
    val alertCyclone: Boolean = true
)

data class SavedLocation(
    val id: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isFavorite: Boolean = false,
    val isCurrentGps: Boolean = false
)

data class CurrentWeather(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val isDay: Boolean,
    val precipitationMm: Double,
    val rainMm: Double,
    val weatherCode: Int,
    val cloudCoverPercent: Int,
    val pressureMslHpa: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val windGustsKmh: Double,
    val visibilityMeters: Double,
    val observationTimeIso: String
)

data class HourlyForecast(
    val timeIso: String,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val precipitationProbability: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val pressureMslHpa: Double,
    val cloudCoverPercent: Int,
    val visibilityMeters: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val windGustsKmh: Double
)

data class DailyForecast(
    val dateIso: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val precipitationSumMm: Double,
    val rainSumMm: Double,
    val precipitationHours: Double,
    val precipitationProbabilityMax: Int,
    val windSpeedMaxKmh: Double,
    val windGustsMaxKmh: Double,
    val windDirectionDominantDeg: Int,
    val avgCloudCoverPercent: Int = 50,
    val avgHumidityPercent: Int = 75
)

data class WeatherBundle(
    val location: SavedLocation,
    val timezone: String,
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean = false,
    val sourceName: String = "Open-Meteo"
)

data class GridHourlySample(
    val timeIso: String,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int
)

data class GridWeatherPoint(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val pressureMslHpa: Double,
    val cloudCoverPercent: Int,
    val precipitationMm: Double,
    val weatherCode: Int = 2,
    val hourlyWind: List<GridHourlySample> = emptyList()
)

data class DistrictWeatherItem(
    val id: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val precipitationMm: Double,
    val dailyRainSumMm: Double,
    val rainProbabilityPercent: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val weatherCode: Int
)

data class GlobalStormMarker(
    val id: String,
    val title: String,
    val type: WeatherAlertType,
    val severity: AlertSeverity,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val description: String,
    val issuedTimeText: String
)

data class TileFrame(
    val timestampSec: Long,
    val path: String
)

data class RadarSatelliteInfo(
    val host: String,
    val radarPast: List<TileFrame>,
    val radarNowcast: List<TileFrame>,
    val satelliteInfrared: List<TileFrame>,
    val updatedAtMillis: Long
)

enum class WeatherAlertType {
    HEAVY_RAIN,
    THUNDERSTORM,
    STRONG_WIND,
    FLOOD,
    CYCLONE
}

enum class AlertSeverity {
    ADVISORY,
    WATCH,
    WARNING
}

data class WeatherAlertItem(
    val id: String,
    val type: WeatherAlertType,
    val severity: AlertSeverity,
    val title: String,
    val description: String,
    val source: String,
    val isOfficialExternal: Boolean,
    val issuedTimeText: String
)

enum class SatelliteMode {
    INFRARED,
    VISIBLE,
    RADAR_COMPOSITE
}

enum class MapBaseStyle {
    ROAD_MAP,
    SATELLITE_MAP
}

enum class WeatherMapLayer {
    CLOUD_COVER,
    STORM_CELLS,
    RAINFALL_RADAR,
    TEMPERATURE,
    WIND_SPEED,
    WIND_DIRECTION,
    PRESSURE
}
