package com.example.localization

import com.example.model.DailyForecast
import com.example.model.TemperatureUnit
import com.example.model.WindSpeedUnit
import java.util.Locale

object ForecastNarrator {

    /**
     * Generates a meaningful 3 or 4 sentence forecast dynamically from real Open-Meteo daily data.
     * Covers:
     * 1) General weather conditions
     * 2) Expected rainfall and rain probability
     * 3) Minimum and maximum temperatures + wind direction and wind speed
     * 4) Significant weather warnings (included as sentence 4 when warning thresholds are met)
     */
    fun generateDailySummary(
        day: DailyForecast,
        language: AppLanguage,
        tempUnit: TemperatureUnit,
        windUnit: WindSpeedUnit
    ): String {
        val strings = stringsFor(language)
        val condition = WeatherFormatters.wmoConditionLabel(day.weatherCode, strings)
        val minTemp = WeatherFormatters.formatTemperature(day.tempMinC, tempUnit)
        val maxTemp = WeatherFormatters.formatTemperature(day.tempMaxC, tempUnit)
        val windDir = WeatherFormatters.compassDirection(day.windDirectionDominantDeg, strings)
        val windSpeed = WeatherFormatters.formatWindSpeed(day.windSpeedMaxKmh, windUnit)
        val gustsSpeed = WeatherFormatters.formatWindSpeed(day.windGustsMaxKmh, windUnit)
        val rainMm = String.format(Locale.US, "%.1f", day.precipitationSumMm)
        val rainProb = day.precipitationProbabilityMax.coerceIn(0, 100)

        val hasThunderstorm = day.weatherCode in listOf(95, 96, 99)
        val hasHeavyRain = day.precipitationSumMm >= 35.0 || day.weatherCode in listOf(65, 67, 82)
        val hasStrongWind = day.windSpeedMaxKmh >= 40.0 || day.windGustsMaxKmh >= 55.0

        return when (language) {
            AppLanguage.ENGLISH -> buildEnglish(
                condition, rainMm, rainProb, minTemp, maxTemp, windDir, windSpeed, gustsSpeed,
                hasThunderstorm, hasHeavyRain, hasStrongWind, day.precipitationSumMm
            )
            AppLanguage.SINHALA -> buildSinhala(
                condition, rainMm, rainProb, minTemp, maxTemp, windDir, windSpeed, gustsSpeed,
                hasThunderstorm, hasHeavyRain, hasStrongWind, day.precipitationSumMm
            )
            AppLanguage.TAMIL -> buildTamil(
                condition, rainMm, rainProb, minTemp, maxTemp, windDir, windSpeed, gustsSpeed,
                hasThunderstorm, hasHeavyRain, hasStrongWind, day.precipitationSumMm
            )
        }
    }

    private fun buildEnglish(
        condition: String,
        rainMm: String,
        rainProb: Int,
        minTemp: String,
        maxTemp: String,
        windDir: String,
        windSpeed: String,
        gustsSpeed: String,
        hasThunderstorm: Boolean,
        hasHeavyRain: Boolean,
        hasStrongWind: Boolean,
        rawRainMm: Double
    ): String {
        val s1 = "Overall conditions are expected to feature ${condition.lowercase(Locale.ENGLISH)} across the day."
        val s2 = if (rawRainMm < 0.5 && rainProb < 20) {
            "Dry conditions are likely with a low rain probability of $rainProb% and minimal accumulation near $rainMm mm."
        } else {
            "Rainfall around $rainMm mm is possible, with a $rainProb% probability of precipitation at times."
        }
        val s3 = "Temperatures are forecast between a minimum of $minTemp and a maximum of $maxTemp, with $windDir winds reaching up to $windSpeed."

        val warning = when {
            hasThunderstorm && hasHeavyRain ->
                "Weather warning: heavy rainfall and thunderstorm activity may cause localized flooding or lightning hazards."
            hasThunderstorm ->
                "Weather warning: scattered thunderstorms are possible, so outdoor precautions are advised during storm periods."
            hasHeavyRain ->
                "Weather warning: heavy rainfall totals may lead to waterlogging in low-lying areas."
            hasStrongWind ->
                "Weather advisory: strong winds with gusts up to $gustsSpeed may affect coastal waters and exposed areas."
            else -> null
        }

        return if (warning != null) "$s1 $s2 $s3 $warning" else "$s1 $s2 $s3"
    }

    private fun buildSinhala(
        condition: String,
        rainMm: String,
        rainProb: Int,
        minTemp: String,
        maxTemp: String,
        windDir: String,
        windSpeed: String,
        gustsSpeed: String,
        hasThunderstorm: Boolean,
        hasHeavyRain: Boolean,
        hasStrongWind: Boolean,
        rawRainMm: Double
    ): String {
        val s1 = "දිනය පුරා සාමාන්‍ය කාලගුණ තත්ත්වය $condition ලෙස පැවතීමට ඉඩ ඇත."
        val s2 = if (rawRainMm < 0.5 && rainProb < 20) {
            "වැසි සම්භාවිතාව $rainProb% ක අඩු මට්ටමක පවතින අතර මිලිමීටර් $rainMm ක පමණ සුළු වර්ෂාපතනයක් අපේක්ෂා කෙරේ."
        } else {
            "වැසි ඇතිවීමේ සම්භාවිතාව $rainProb% ක් වන අතර මිලිමීටර් $rainMm ක පමණ වර්ෂාපතනයක් අපේක්ෂා කළ හැක."
        }
        val s3 = "උෂ්ණත්වය අවම $minTemp සහ උපරිම $maxTemp අතර පැවතිය හැකි අතර $windDir දිශාවෙන් $windSpeed වේගයෙන් සුළං හමා යා හැක."

        val warning = when {
            hasThunderstorm && hasHeavyRain ->
                "කාලගුණ අවවාදය: තද වැසි සහ ගිගුරුම් සහිත කාලගුණය හේතුවෙන් පහත් බිම් ජලයෙන් යටවීමේ අවදානමක් පවතී."
            hasThunderstorm ->
                "කාලගුණ අවවාදය: ගිගුරුම් සහිත වැසි ඇතිවිය හැකි බැවින් අකුණු අනතුරු පිළිබඳ සැලකිලිමත් වන්න."
            hasHeavyRain ->
                "කාලගුණ අවවාදය: තද වර්ෂාපතනයක් අපේක්ෂා කරන බැවින් ප්‍රවේශම් වන ලෙස උපදෙස් දෙනු ලැබේ."
            hasStrongWind ->
                "සුළං අවවාදය: $gustsSpeed දක්වා තද සුළං ප්‍රවාහ ඇතිවිය හැකි බැවින් මුහුදු හා වෙරළබඩ ප්‍රදේශවල අවධානයෙන් සිටින්න."
            else -> null
        }

        return if (warning != null) "$s1 $s2 $s3 $warning" else "$s1 $s2 $s3"
    }

    private fun buildTamil(
        condition: String,
        rainMm: String,
        rainProb: Int,
        minTemp: String,
        maxTemp: String,
        windDir: String,
        windSpeed: String,
        gustsSpeed: String,
        hasThunderstorm: Boolean,
        hasHeavyRain: Boolean,
        hasStrongWind: Boolean,
        rawRainMm: Double
    ): String {
        val s1 = "நாள் முழுவதும் பொதுவான வானிலை $condition நிலையில் இருக்க வாய்ப்புள்ளது."
        val s2 = if (rawRainMm < 0.5 && rainProb < 20) {
            "மழைக்கான வாய்ப்பு $rainProb% எனக் குறைவாகவும் சுமார் $rainMm மில்லிமீட்டர் மழைப்பொழிவும் எதிர்பார்க்கப்படுகிறது."
        } else {
            "சுமார் $rainMm மில்லிமீட்டர் மழைப்பொழிவுடன் $rainProb% மழைக்கான வாய்ப்பு நிலவக்கூடும்."
        }
        val s3 = "வெப்பநிலை குறைந்தபட்சம் $minTemp முதல் அதிகபட்சம் $maxTemp வரை இருக்கலாம் மேலும் $windDir திசையிலிருந்து $windSpeed வேகத்தில் காற்று வீசக்கூடும்."

        val warning = when {
            hasThunderstorm && hasHeavyRain ->
                "வானிலை எச்சரிக்கை: கனமழை மற்றும் இடி மின்னல் காரணமாக தாழ்வான பகுதிகளில் நீர் தேங்க வாய்ப்புள்ளது."
            hasThunderstorm ->
                "வானிலை எச்சரிக்கை: இடியுடன் கூடிய மழை பெய்ய வாய்ப்புள்ளதால் மின்னல் பாதுகாப்பு குறித்து கவனமாக இருக்கவும்."
            hasHeavyRain ->
                "வானிலை எச்சரிக்கை: கனமழை எதிர்பார்க்கப்படுவதால் பொதுமக்கள் எச்சரிக்கையுடன் இருக்குமாறு அறிவுறுத்தப்படுகிறது."
            hasStrongWind ->
                "காற்று எச்சரிக்கை: $gustsSpeed வரை பலத்த காற்று வீசக்கூடும் என்பதால் கடலோரப் பகுதிகளில் கவனமாக இருக்கவும்."
            else -> null
        }

        return if (warning != null) "$s1 $s2 $s3 $warning" else "$s1 $s2 $s3"
    }
}
