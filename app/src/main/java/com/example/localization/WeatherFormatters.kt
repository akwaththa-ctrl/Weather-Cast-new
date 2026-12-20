package com.example.localization

import com.example.model.TemperatureUnit
import com.example.model.WindSpeedUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object WeatherFormatters {

    fun formatTemperature(tempC: Double, unit: TemperatureUnit, includeUnit: Boolean = true): String {
        val value = when (unit) {
            TemperatureUnit.CELSIUS -> tempC
            TemperatureUnit.FAHRENHEIT -> (tempC * 9.0 / 5.0) + 32.0
        }.roundToInt()
        return if (includeUnit) "$value${unit.symbol}" else "$value°"
    }

    fun convertWindSpeed(kmh: Double, unit: WindSpeedUnit): Double = when (unit) {
        WindSpeedUnit.KMH -> kmh
        WindSpeedUnit.MS -> kmh / 3.6
        WindSpeedUnit.MPH -> kmh * 0.621371
        WindSpeedUnit.KNOTS -> kmh * 0.539957
    }

    fun formatWindSpeed(kmh: Double, unit: WindSpeedUnit): String {
        val value = convertWindSpeed(kmh, unit)
        val rounded = if (unit == WindSpeedUnit.MS) {
            String.format(Locale.US, "%.1f", value)
        } else {
            value.roundToInt().toString()
        }
        return "$rounded ${unit.label}"
    }

    fun formatVisibility(meters: Double): String {
        val km = meters / 1000.0
        return if (km >= 10.0) {
            "${km.roundToInt()} km"
        } else {
            String.format(Locale.US, "%.1f km", km)
        }
    }

    fun compassDirection(degrees: Int, strings: LocalizedStrings): String {
        val normalized = ((degrees % 360) + 360) % 360
        return when {
            normalized < 23 || normalized >= 338 -> strings.dirN
            normalized < 68 -> strings.dirNE
            normalized < 113 -> strings.dirE
            normalized < 158 -> strings.dirSE
            normalized < 203 -> strings.dirS
            normalized < 248 -> strings.dirSW
            normalized < 293 -> strings.dirW
            else -> strings.dirNW
        }
    }

    fun compassShort(degrees: Int): String {
        val normalized = ((degrees % 360) + 360) % 360
        return when {
            normalized < 23 || normalized >= 338 -> "N"
            normalized < 68 -> "NE"
            normalized < 113 -> "E"
            normalized < 158 -> "SE"
            normalized < 203 -> "S"
            normalized < 248 -> "SW"
            normalized < 293 -> "W"
            else -> "NW"
        }
    }

    fun wmoConditionLabel(code: Int, strings: LocalizedStrings): String = when (code) {
        0 -> strings.condClearSky
        1 -> strings.condMainlyClear
        2 -> strings.condPartlyCloudy
        3 -> strings.condOvercast
        45, 48 -> strings.condFog
        51, 53 -> strings.condLightDrizzle
        55, 56, 57 -> strings.condDenseDrizzle
        61, 66 -> strings.condLightRain
        63 -> strings.condModerateRain
        65, 67 -> strings.condHeavyRain
        80, 81 -> strings.condShowers
        82 -> strings.condHeavyShowers
        95 -> strings.condThunderstorm
        96, 99 -> strings.condSevereThunderstorm
        else -> strings.condPartlyCloudy
    }

    fun formatTimeFromIso(iso: String): String {
        // Expects "2026-12-08T06:05" or "2026-12-08T06:05:00"
        val tIdx = iso.indexOf('T')
        if (tIdx == -1 || iso.length < tIdx + 6) return iso
        return iso.substring(tIdx + 1, tIdx + 6)
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm, dd MMM", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatEpochSeconds(epochSec: Long): String {
        val sdf = SimpleDateFormat("HH:mm 'UTC'", Locale.US)
        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochSec * 1000L))
    }

    fun formatLocalTimeFromEpoch(epochSec: Long): String {
        val sdf = SimpleDateFormat("HH:mm, dd MMM", Locale.US)
        return sdf.format(Date(epochSec * 1000L))
    }

    fun formatDayHeader(
        dateIso: String,
        index: Int,
        language: AppLanguage,
        strings: LocalizedStrings
    ): String {
        if (index == 0) return "${strings.todayLabel} • $dateIso"
        if (index == 1) return "${strings.tomorrowLabel} • $dateIso"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateIso) ?: return dateIso
            val locale = when (language) {
                AppLanguage.ENGLISH -> Locale.ENGLISH
                AppLanguage.SINHALA -> Locale.forLanguageTag("si-LK")
                AppLanguage.TAMIL -> Locale.forLanguageTag("ta-LK")
            }
            val dayFmt = SimpleDateFormat("EEE, dd MMM", locale)
            dayFmt.format(date)
        } catch (_: Exception) {
            dateIso
        }
    }
}
