package com.example.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.localization.AppLanguage
import com.example.localization.ForecastNarrator
import com.example.localization.LocalizedStrings
import com.example.localization.WeatherFormatters
import com.example.model.DistrictWeatherItem
import com.example.model.GlobalStormMarker
import com.example.model.UserSettings
import com.example.model.WeatherBundle
import com.example.ui.DistrictsUiState
import com.example.ui.WeatherMapUiState
import com.example.ui.WeatherViewModel
import com.example.ui.screens.isDistrictStormZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.roundToInt

class WeatherSpeechManager(context: Context) {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeSpeechId = MutableStateFlow<String?>(null)
    val activeSpeechId: StateFlow<String?> = _activeSpeechId.asStateFlow()

    private val _ttsError = MutableStateFlow(false)
    val ttsError: StateFlow<Boolean> = _ttsError.asStateFlow()

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                _isReady.value = true
                _ttsError.value = false
                tts?.setSpeechRate(0.95f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        _activeSpeechId.value = utteranceId
                    }

                    override fun onDone(utteranceId: String?) {
                        if (_activeSpeechId.value == utteranceId) {
                            _isSpeaking.value = false
                            _activeSpeechId.value = null
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (_activeSpeechId.value == utteranceId) {
                            _isSpeaking.value = false
                            _activeSpeechId.value = null
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Log.w("WeatherSpeech", "TTS error code=$errorCode for $utteranceId")
                        if (_activeSpeechId.value == utteranceId) {
                            _isSpeaking.value = false
                            _activeSpeechId.value = null
                        }
                    }
                })
            } else {
                Log.w("WeatherSpeech", "TextToSpeech init failed with status=$status")
                _isReady.value = false
                _ttsError.value = true
            }
        }
    }

    fun toggleSpeak(id: String, text: String, language: AppLanguage): Boolean {
        if (_isSpeaking.value && _activeSpeechId.value == id) {
            stop()
            return true
        }
        return speak(id, text, language)
    }

    fun speak(id: String, text: String, language: AppLanguage): Boolean {
        val engine = tts ?: return false
        if (!_isReady.value || text.isBlank()) return false

        val preferredLocale = when (language) {
            AppLanguage.SINHALA -> Locale.forLanguageTag("si-LK")
            AppLanguage.TAMIL -> Locale.forLanguageTag("ta-LK")
            AppLanguage.ENGLISH -> Locale.US
        }

        val langResult = engine.setLanguage(preferredLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Try broader language tag or English fallback cleanly
            val broadLocale = when (language) {
                AppLanguage.SINHALA -> Locale.forLanguageTag("si")
                AppLanguage.TAMIL -> Locale.forLanguageTag("ta-IN")
                AppLanguage.ENGLISH -> Locale.ENGLISH
            }
            val broadResult = engine.setLanguage(broadLocale)
            if (broadResult == TextToSpeech.LANG_MISSING_DATA || broadResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.ENGLISH)
            }
        }

        engine.setSpeechRate(0.95f)
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
        }
        _activeSpeechId.value = id
        _isSpeaking.value = true
        val res = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id)
        if (res != TextToSpeech.SUCCESS) {
            _isSpeaking.value = false
            _activeSpeechId.value = null
            return false
        }
        return true
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
        _activeSpeechId.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isSpeaking.value = false
        _activeSpeechId.value = null
        _isReady.value = false
    }

    companion object {
        fun buildCurrentWeatherSpeech(
            bundle: WeatherBundle,
            settings: UserSettings,
            strings: LocalizedStrings
        ): String {
            val c = bundle.current
            val today = bundle.daily.firstOrNull()
            val cond = WeatherFormatters.wmoConditionLabel(c.weatherCode, strings)
            val temp = WeatherFormatters.formatTemperature(c.temperatureC, settings.temperatureUnit)
            val feels = WeatherFormatters.formatTemperature(c.apparentTemperatureC, settings.temperatureUnit)
            val windSpeed = WeatherFormatters.formatWindSpeed(c.windSpeedKmh, settings.windSpeedUnit)
            val windDir = WeatherFormatters.compassDirection(c.windDirectionDeg, strings)
            val minTemp = WeatherFormatters.formatTemperature(today?.tempMinC ?: c.temperatureC, settings.temperatureUnit)
            val maxTemp = WeatherFormatters.formatTemperature(today?.tempMaxC ?: c.temperatureC, settings.temperatureUnit)
            val rainProb = today?.precipitationProbabilityMax ?: bundle.hourly.firstOrNull()?.precipitationProbability ?: 0

            return when (settings.language) {
                AppLanguage.SINHALA ->
                    "${bundle.location.name} සඳහා වත්මන් කාලගුණ වාර්තාව. " +
                        "දැනට පවතින කාලගුණ තත්ත්වය $cond වේ. " +
                        "උෂ්ණත්වය $temp ක් වන අතර දැනෙන උෂ්ණත්වය $feels කි. " +
                        "අද අවම උෂ්ණත්වය $minTemp සහ උපරිම උෂ්ණත්වය $maxTemp අතර පවතී. " +
                        "ආර්ද්‍රතාවය සියයට ${c.humidityPercent} කි. " +
                        "සුළඟ $windDir දිශාවෙන් පැයට කිලෝමීටර $windSpeed වේගයෙන් හමා යයි. " +
                        "වැසි ඇතිවීමේ සම්භාවිතාව සියයට $rainProb කි."

                AppLanguage.TAMIL ->
                    "${bundle.location.name} நகரத்திற்கான தற்போதைய வானிலை அறிக்கை. " +
                        "தற்போதைய வானிலை நிலை $cond ஆகும். " +
                        "வெப்பநிலை $temp ஆகவும், உணரப்படும் வெப்பநிலை $feels ஆகவும் உள்ளது. " +
                        "இன்றைய குறைந்தபட்ச வெப்பநிலை $minTemp மற்றும் அதிகபட்ச வெப்பநிலை $maxTemp ஆகும். " +
                        "ஈரப்பதம் ${c.humidityPercent} சதவீதம். " +
                        "காற்று $windDir திசையிலிருந்து $windSpeed வேகத்தில் வீசுகிறது. " +
                        "மழை பெய்வதற்கான வாய்ப்பு ${rainProb} சதவீதம்."

                AppLanguage.ENGLISH ->
                    "Current weather report for ${bundle.location.name}. " +
                        "Conditions are $cond with a temperature of $temp, feeling like $feels. " +
                        "Today's range is from $minTemp to $maxTemp. " +
                        "Humidity is ${c.humidityPercent} percent, with $windDir winds at $windSpeed. " +
                        "Rain probability today is $rainProb percent."
            }
        }

        fun buildSevenDaySummarySpeech(
            bundle: WeatherBundle,
            settings: UserSettings,
            strings: LocalizedStrings
        ): String {
            val days = bundle.daily.take(3)
            if (days.isEmpty()) return ""
            val intro = when (settings.language) {
                AppLanguage.SINHALA -> "${bundle.location.name} සඳහා ඉදිරි දින කාලගුණ අනාවැකිය. "
                AppLanguage.TAMIL -> "${bundle.location.name} நகரத்திற்கான அடுத்த சில நாட்களின் வானிலை முன்னறிவிப்பு. "
                AppLanguage.ENGLISH -> "Weather outlook for the next few days in ${bundle.location.name}. "
            }
            val summaries = days.mapIndexed { idx, day ->
                val dayName = WeatherFormatters.formatDayHeader(day.dateIso, idx, settings.language, strings)
                val body = ForecastNarrator.generateDailySummary(
                    day = day,
                    language = settings.language,
                    tempUnit = settings.temperatureUnit,
                    windUnit = settings.windSpeedUnit
                )
                "$dayName. $body"
            }
            return intro + summaries.joinToString(" ")
        }

        fun buildSatelliteStormSpeech(
            avgCloudPercent: Int,
            stormCells: Int,
            minPressureHpa: Double?,
            strings: LocalizedStrings,
            language: AppLanguage
        ): String {
            val pressureText = minPressureHpa?.roundToInt()?.toString() ?: "--"
            return when (language) {
                AppLanguage.SINHALA ->
                    "සජීවී චන්ද්‍රිකා වළාකුළු සහ කුණාටු විශ්ලේෂණය. " +
                        "ශ්‍රී ලංකාව සහ අවට මුහුදු ප්‍රදේශයේ සාමාන්‍ය වළාකුළු ආවරණය සියයට $avgCloudPercent කි. " +
                        "අවම වායුගෝලීය පීඩනය හෙක්ටොපැස්කල් $pressureText කි. " +
                        if (stormCells > 0) "වැසි හෝ කුණාටු කලාප $stormCells ක් හඳුනාගෙන ඇත."
                        else strings.noStormCellsNote

                AppLanguage.TAMIL ->
                    "நேரடி செயற்கைக்கோள் மேக அமைப்பு மற்றும் புயல் பகுப்பாய்வு. " +
                        "இலங்கை மற்றும் சுற்றியுள்ள கடல் பகுதியில் சராசரி மேக மூட்டம் $avgCloudPercent சதவீதம். " +
                        "குறைந்தபட்ச காற்றழுத்தம் $pressureText hPa. " +
                        if (stormCells > 0) "$stormCells மழை அல்லது புயல் மையங்கள் கண்டறியப்பட்டுள்ளன."
                        else strings.noStormCellsNote

                AppLanguage.ENGLISH ->
                    "Live satellite cloud formation and storm analysis. " +
                        "Average cloud cover across Sri Lanka and surrounding seas is $avgCloudPercent percent. " +
                        "Lowest atmospheric pressure is $pressureText hectopascals. " +
                        if (stormCells > 0) "$stormCells convective rain or storm cells detected."
                        else strings.noStormCellsNote
            }
        }

        fun buildGlobalMapSpeech(
            mapState: WeatherMapUiState,
            settings: UserSettings,
            strings: LocalizedStrings
        ): String {
            val points = mapState.gridPoints
            val stormCells = points.count { WeatherViewModel.isStormCellPoint(it) }
            val globalCount = mapState.globalStorms.size
            val avgCloud = if (points.isEmpty()) 0 else points.map { it.cloudCoverPercent }.average().roundToInt()
            val avgWindText = if (points.isEmpty()) "--" else {
                WeatherFormatters.formatWindSpeed(points.map { it.windSpeedKmh }.average(), settings.windSpeedUnit)
            }
            val lowestPressurePt = points.minByOrNull { it.pressureMslHpa }
            val topStormTitles = mapState.globalStorms.take(3).joinToString(", ") { storm ->
                if (storm.country.isNotBlank()) "${storm.title} (${storm.country})" else storm.title
            }

            return when (settings.language) {
                AppLanguage.SINHALA -> buildString {
                    append("${strings.worldMapTitle} සාරාංශය. ")
                    if (globalCount > 0) {
                        append("මේ වන විට ලෝකයේ සක්‍රීය කුණාටු සහ සුළි කුණාටු $globalCount ක් වාර්තා වේ: $topStormTitles. ")
                    } else {
                        append("${strings.noGlobalStorms} ")
                    }
                    if (stormCells > 0) {
                        append("සිතියම් ජාලයේ කුණාටු කලාප $stormCells ක් හඳුනාගෙන ඇත. ")
                    }
                    append("සාමාන්‍ය වළාකුළු ආවරණය සියයට $avgCloud ක් වන අතර සාමාන්‍ය සුළං වේගය $avgWindText වේ. ")
                    if (lowestPressurePt != null) {
                        append("අවම වායු පීඩනය ${lowestPressurePt.name} අසල හෙක්ටොපැස්කල් ${lowestPressurePt.pressureMslHpa.roundToInt()} කි.")
                    }
                }

                AppLanguage.TAMIL -> buildString {
                    append("${strings.worldMapTitle} சுருக்கம். ")
                    if (globalCount > 0) {
                        append("தற்போது உலகில் $globalCount செயலில் உள்ள புயல்கள் பதிவாகியுள்ளன: $topStormTitles. ")
                    } else {
                        append("${strings.noGlobalStorms} ")
                    }
                    if (stormCells > 0) {
                        append("வரைபடத்தில் $stormCells புயல் மண்டலங்கள் கண்டறியப்பட்டுள்ளன. ")
                    }
                    append("சராசரி மேகமூட்டம் $avgCloud சதவீதம் மற்றும் சராசரி காற்றின் வேகம் $avgWindText ஆகும். ")
                    if (lowestPressurePt != null) {
                        append("குறைந்தபட்ச காற்றழுத்தம் ${lowestPressurePt.name} அருகே ${lowestPressurePt.pressureMslHpa.roundToInt()} hPa ஆகும்.")
                    }
                }

                AppLanguage.ENGLISH -> buildString {
                    append("${strings.worldMapTitle} report. ")
                    if (globalCount > 0) {
                        append("There are $globalCount active global storms or cyclones right now, including $topStormTitles. ")
                    } else {
                        append("${strings.noGlobalStorms} ")
                    }
                    if (stormCells > 0) {
                        append("$stormCells active convective storm zones are highlighted on the global grid. ")
                    }
                    append("Average cloud cover is $avgCloud percent with mean wind speed at $avgWindText. ")
                    if (lowestPressurePt != null) {
                        append("Lowest pressure is ${lowestPressurePt.pressureMslHpa.roundToInt()} hectopascals near ${lowestPressurePt.name}.")
                    }
                }
            }
        }

        fun buildCountryDistrictsSpeech(
            districtsState: DistrictsUiState,
            globalStorms: List<GlobalStormMarker>,
            settings: UserSettings,
            strings: LocalizedStrings
        ): String {
            val country = districtsState.countryName
            val districts = districtsState.districts
            if (districts.isEmpty()) {
                return when (settings.language) {
                    AppLanguage.SINHALA -> "$country දිස්ත්‍රික්ක කාලගුණ දත්ත තවමත් පූරණය වෙමින් පවතී."
                    AppLanguage.TAMIL -> "$country மாவட்ட வானிலை தரவுகள் ஏற்றப்படுகின்றன."
                    AppLanguage.ENGLISH -> "District weather data for $country is still loading."
                }
            }

            val stormDistricts = districts.filter { isDistrictStormZone(it) }
            val nearbyStorms = filterStormsNearCountry(country, districts, globalStorms)
            val warmest = districts.maxByOrNull { it.temperatureC }
            val wettest = districts.maxByOrNull { maxOf(it.precipitationMm, it.dailyRainSumMm) }
            val windiest = districts.maxByOrNull { it.windSpeedKmh }

            val warmTemp = warmest?.let { WeatherFormatters.formatTemperature(it.temperatureC, settings.temperatureUnit, false) } ?: "--"
            val wetMm = wettest?.let { String.format(Locale.US, "%.1f", maxOf(it.precipitationMm, it.dailyRainSumMm)) } ?: "0.0"
            val windySpeed = windiest?.let { WeatherFormatters.formatWindSpeed(it.windSpeedKmh, settings.windSpeedUnit) } ?: "--"
            val stormNames = stormDistricts.take(3).joinToString(", ") { it.name }
            val cycloneNames = nearbyStorms.take(2).joinToString(", ") { it.title }

            return when (settings.language) {
                AppLanguage.SINHALA -> buildString {
                    append("$country සඳහා දිස්ත්‍රික්ක ${districts.size} ක සජීවී කාලගුණ වාර්තාව. ")
                    if (stormDistricts.isNotEmpty()) {
                        append("දිස්ත්‍රික්ක ${stormDistricts.size} ක කුණාටු සහ තද වැසි කලාප හඳුනාගෙන ඇත: $stormNames. ")
                    } else {
                        append("${strings.noCountryStormZonesNote} ")
                    }
                    if (nearbyStorms.isNotEmpty()) {
                        append("අවට කලාපයේ සක්‍රීය කුණාටු: $cycloneNames. ")
                    }
                    if (warmest != null) append("වැඩිම උෂ්ණත්වය ${warmest.name} හි $warmTemp කි. ")
                    if (wettest != null) append("වැඩිම වර්ෂාපතනය ${wettest.name} හි මිලිමීටර $wetMm කි. ")
                    if (windiest != null) append("වැඩිම සුළං වේගය ${windiest.name} හි $windySpeed කි.")
                }

                AppLanguage.TAMIL -> buildString {
                    append("$country நாட்டின் ${districts.size} மாவட்டங்களுக்கான நேரலை வானிலை அறிக்கை. ")
                    if (stormDistricts.isNotEmpty()) {
                        append("${stormDistricts.size} மாவட்டங்களில் புயல் மண்டலங்கள் கண்டறியப்பட்டுள்ளன: $stormNames. ")
                    } else {
                        append("${strings.noCountryStormZonesNote} ")
                    }
                    if (nearbyStorms.isNotEmpty()) {
                        append("அருகிலுள்ள செயலில் உள்ள புயல்கள்: $cycloneNames. ")
                    }
                    if (warmest != null) append("அதிக வெப்பநிலை ${warmest.name} நகரில் $warmTemp. ")
                    if (wettest != null) append("அதிக மழைப்பொழிவு ${wettest.name} நகரில் $wetMm மில்லிமீட்டர். ")
                    if (windiest != null) append("அதிக காற்றின் வேகம் ${windiest.name} நகரில் $windySpeed.")
                }

                AppLanguage.ENGLISH -> buildString {
                    append("Live weather summary for ${districts.size} districts across $country. ")
                    if (stormDistricts.isNotEmpty()) {
                        append("${stormDistricts.size} active storm zones detected in $stormNames. ")
                    } else {
                        append("${strings.noCountryStormZonesNote} ")
                    }
                    if (nearbyStorms.isNotEmpty()) {
                        append("Nearby tracked storms: $cycloneNames. ")
                    }
                    if (warmest != null) append("Warmest area is ${warmest.name} at $warmTemp. ")
                    if (wettest != null) append("Highest rainfall is in ${wettest.name} with $wetMm millimeters. ")
                    if (windiest != null) append("Strongest wind is in ${windiest.name} at $windySpeed.")
                }
            }
        }

        fun filterStormsNearCountry(
            countryName: String,
            districts: List<DistrictWeatherItem>,
            globalStorms: List<GlobalStormMarker>
        ): List<GlobalStormMarker> {
            if (globalStorms.isEmpty()) return emptyList()
            if (districts.isEmpty()) {
                return globalStorms.filter { it.country.contains(countryName, ignoreCase = true) }
            }
            val minLat = districts.minOf { it.latitude } - 8.5
            val maxLat = districts.maxOf { it.latitude } + 8.5
            val minLon = districts.minOf { it.longitude } - 8.5
            val maxLon = districts.maxOf { it.longitude } + 8.5
            return globalStorms.filter { storm ->
                storm.country.contains(countryName, ignoreCase = true) ||
                    (storm.latitude in minLat..maxLat && storm.longitude in minLon..maxLon)
            }
        }
    }
}
