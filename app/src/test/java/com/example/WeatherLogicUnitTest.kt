package com.example

import androidx.compose.ui.geometry.Offset
import com.example.data.repository.GeoCatalog
import com.example.localization.AppLanguage
import com.example.localization.ForecastNarrator
import com.example.localization.WeatherFormatters
import com.example.localization.stringsFor
import com.example.ads.AdMobManager
import com.example.model.AlertSeverity
import com.example.model.DailyForecast
import com.example.model.DistrictWeatherItem
import com.example.model.GlobalStormMarker
import com.example.model.GridWeatherPoint
import com.example.model.TemperatureUnit
import com.example.model.UserSettings
import com.example.model.WeatherAlertType
import com.example.model.WindSpeedUnit
import com.example.security.SecurityInspector
import com.example.share.ApkShareHelper
import com.example.ui.DistrictsUiState
import com.example.ui.WeatherMapUiState
import com.example.ui.WeatherViewModel
import com.example.ui.components.MapViewportState
import com.example.ui.components.SlippyMapUtils
import com.example.ui.screens.computeCountryViewport
import com.example.ui.screens.isDistrictStormZone
import com.example.ui.screens.isSevereDistrictStormZone
import com.example.voice.WeatherSpeechManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class WeatherLogicUnitTest {

    private val calmDay = DailyForecast(
        dateIso = "2026-12-08",
        weatherCode = 2,
        tempMaxC = 31.0,
        tempMinC = 24.0,
        sunriseIso = "2026-12-08T06:05",
        sunsetIso = "2026-12-08T18:02",
        precipitationSumMm = 0.2,
        rainSumMm = 0.2,
        precipitationHours = 0.0,
        precipitationProbabilityMax = 10,
        windSpeedMaxKmh = 18.0,
        windGustsMaxKmh = 28.0,
        windDirectionDominantDeg = 225
    )

    private val stormDay = DailyForecast(
        dateIso = "2026-12-09",
        weatherCode = 95,
        tempMaxC = 28.0,
        tempMinC = 23.0,
        sunriseIso = "2026-12-09T06:05",
        sunsetIso = "2026-12-09T18:03",
        precipitationSumMm = 54.6,
        rainSumMm = 54.6,
        precipitationHours = 8.0,
        precipitationProbabilityMax = 90,
        windSpeedMaxKmh = 48.0,
        windGustsMaxKmh = 68.0,
        windDirectionDominantDeg = 45
    )

    private fun countSentences(text: String): Int {
        val matches = Regex("(?<!\\d)\\.(?!\\d)").findAll(text.trim())
        return matches.count()
    }

    @Test
    fun dailyNarrative_hasExactlyThreeOrFourSentences_acrossAllThreeLanguages() {
        for (lang in AppLanguage.entries) {
            val calmText = ForecastNarrator.generateDailySummary(
                calmDay, lang, TemperatureUnit.CELSIUS, WindSpeedUnit.KMH
            )
            val calmCount = countSentences(calmText)
            assertTrue("Expected 3 or 4 sentences for calm day in $lang, got $calmCount: $calmText", calmCount in 3..4)

            val stormText = ForecastNarrator.generateDailySummary(
                stormDay, lang, TemperatureUnit.FAHRENHEIT, WindSpeedUnit.KNOTS
            )
            val stormCount = countSentences(stormText)
            assertTrue("Expected 3 or 4 sentences for storm day in $lang, got $stormCount: $stormText", stormCount in 3..4)
        }
    }

    @Test
    fun formatters_convertUnitsAndCompassCorrectly() {
        assertEquals("86°F", WeatherFormatters.formatTemperature(30.0, TemperatureUnit.FAHRENHEIT))
        assertEquals("30°C", WeatherFormatters.formatTemperature(30.0, TemperatureUnit.CELSIUS))
        assertEquals("10.0 m/s", WeatherFormatters.formatWindSpeed(36.0, WindSpeedUnit.MS))
        assertEquals("Southwest", WeatherFormatters.compassDirection(225, stringsFor(AppLanguage.ENGLISH)))
        assertEquals("නිරිත", WeatherFormatters.compassDirection(225, stringsFor(AppLanguage.SINHALA)))
        assertEquals("தென்மேற்கு", WeatherFormatters.compassDirection(225, stringsFor(AppLanguage.TAMIL)))
    }

    @Test
    fun mercatorProjection_placesColomboInsideSriLankaMapWindow() {
        val pos = SlippyMapUtils.projectLatLonToCanvas(
            lat = 6.9271,
            lon = 79.8612,
            window = SlippyMapUtils.WEATHER_MAP_WINDOW,
            canvasWidth = 1000f,
            canvasHeight = 1000f
        )
        assertTrue("Colombo X should be inside map canvas: ${pos.x}", pos.x in 200f..800f)
        assertTrue("Colombo Y should be inside map canvas: ${pos.y}", pos.y in 200f..800f)
    }

    @Test
    fun globalViewportProjection_andCatalogAndBranding_areAccurate() {
        val vp = MapViewportState(centerLat = 6.9271, centerLon = 79.8612, zoomFloat = 8.0f)
        val centerOffset = SlippyMapUtils.projectLatLonToViewport(
            lat = 6.9271,
            lon = 79.8612,
            viewport = vp,
            canvasWidth = 800f,
            canvasHeight = 800f,
            densityPxPerDp = 2f
        )
        assertEquals(400f, centerOffset.x, 0.5f)
        assertEquals(400f, centerOffset.y, 0.5f)

        val panned = SlippyMapUtils.panViewport(vp, Offset(-50f, 0f), 2f)
        assertTrue("Panning left should move center east", panned.centerLon > vp.centerLon)

        assertEquals(25, GeoCatalog.sriLankaAllDistricts.size)
        assertTrue(GeoCatalog.globalWeatherHubs.size >= 30)

        for (lang in AppLanguage.entries) {
            val s = stringsFor(lang)
            assertEquals("Weather Cast", s.appName)
            assertEquals("Akwaththa App Team", s.teamCreditFooter)
            assertEquals("Akwaththa App Team", s.aboutDeveloperName)
            assertEquals("akwaththa@gmail.com", s.aboutContactEmail)
            assertTrue(s.drawerPrivacyPolicy.isNotBlank())
            assertTrue(s.drawerAboutUs.isNotBlank())
            assertTrue(s.listenMapAudioButton.isNotBlank())
            assertTrue(s.shareAppMessage.contains("https://play.google.com/store/apps/details?id=com.aistudio.lankaweather.lkxwpr"))
            assertTrue(s.usbDebugBlockedTitle.isNotBlank())
            assertTrue(s.authRequiredTitle.isNotBlank())
            assertTrue(s.countryMapTitle.isNotBlank())
        }
    }

    @Test
    fun securityInspector_blocksWhenUsbOrWirelessDebugOrDebuggerIsActive() {
        val clean = SecurityInspector.evaluateFlags(
            adbGlobalValue = 0,
            adbSecureValue = 0,
            wirelessAdbValue = 0,
            debuggerAttached = false
        )
        assertFalse(clean.isBlocked)

        assertTrue(SecurityInspector.evaluateFlags(1, 0, 0, false).isBlocked)
        assertTrue(SecurityInspector.evaluateFlags(0, 1, 0, false).isBlocked)
        assertTrue(SecurityInspector.evaluateFlags(0, 0, 1, false).isBlocked)
        assertTrue(SecurityInspector.evaluateFlags(0, 0, 0, true).isBlocked)
    }

    @Test
    fun computeCountryViewport_framesSriLankaAndCustomCountriesAccurately() {
        val slVp = computeCountryViewport("Sri Lanka", emptyList())
        assertEquals(7.87, slVp.centerLat, 0.05)
        assertEquals(80.70, slVp.centerLon, 0.05)
        assertTrue(slVp.zoomFloat >= 6.0f)

        val japanSample = listOf(
            DistrictWeatherItem(
                id = "tokyo", name = "Tokyo", region = "Kanto", country = "Japan",
                latitude = 35.68, longitude = 139.76, temperatureC = 15.0,
                precipitationMm = 0.0, dailyRainSumMm = 0.0, rainProbabilityPercent = 10,
                windSpeedKmh = 12.0, windDirectionDeg = 90, weatherCode = 1
            ),
            DistrictWeatherItem(
                id = "sapporo", name = "Sapporo", region = "Hokkaido", country = "Japan",
                latitude = 43.06, longitude = 141.35, temperatureC = 4.0,
                precipitationMm = 2.0, dailyRainSumMm = 4.0, rainProbabilityPercent = 60,
                windSpeedKmh = 22.0, windDirectionDeg = 315, weatherCode = 3
            )
        )
        val jpVp = computeCountryViewport("Japan", japanSample)
        assertTrue(jpVp.centerLat in 38.0..41.0)
        assertTrue(jpVp.centerLon in 139.0..142.0)
        assertTrue(jpVp.zoomFloat in 2.6f..8.2f)
    }

    @Test
    fun adMobManager_resolvesUnitIdsAndRespectsCooldownAndSafetyGuards() {
        assertEquals(
            "ca-app-pub-2576634625134564/6756790977",
            AdMobManager.resolveAdUnitId("", AdMobManager.DEFAULT_BANNER_UNIT_ID)
        )
        assertEquals(
            "ca-app-pub-2576634625134564/2218780164",
            AdMobManager.resolveAdUnitId("  ca-app-pub-2576634625134564/2218780164 ", AdMobManager.DEFAULT_INTERSTITIAL_UNIT_ID)
        )

        assertTrue(AdMobManager.shouldShowInterstitial(0L, 1000L, isBlocked = false, isSpeaking = false, isAdmin = false))
        assertFalse(AdMobManager.shouldShowInterstitial(1000L, 60_000L, isBlocked = false, isSpeaking = false, isAdmin = false))
        assertTrue(AdMobManager.shouldShowInterstitial(1000L, 200_000L, isBlocked = false, isSpeaking = false, isAdmin = false))
        assertFalse(AdMobManager.shouldShowInterstitial(0L, 1000L, isBlocked = true, isSpeaking = false, isAdmin = false))
        assertFalse(AdMobManager.shouldShowInterstitial(0L, 1000L, isBlocked = false, isSpeaking = true, isAdmin = false))
        assertFalse(AdMobManager.shouldShowInterstitial(0L, 1000L, isBlocked = false, isSpeaking = false, isAdmin = true))
    }

    @Test
    fun apkShareHelper_buildsSanitizedFilenameAndGeneratesApkCopy() {
        assertEquals("Weather_Cast_v1.2.apk", ApkShareHelper.buildShareApkFileName("1.2"))
        assertEquals("Weather_Cast_v1.0.apk", ApkShareHelper.buildShareApkFileName("   "))

        val tempRoot = Files.createTempDirectory("weather_cast_apk_test").toFile()
        try {
            val cacheDir = File(tempRoot, "cache").apply { mkdirs() }
            val shareDir = File(cacheDir, ApkShareHelper.SHARE_DIR_NAME).apply { mkdirs() }
            val staleApk = File(shareDir, "Weather_Cast_v0.9.apk").apply { writeText("stale") }

            val fakeApkBytes = "PK\u0003\u0004WeatherCastAPK".toByteArray()
            val sourceApk = File(tempRoot, "base.apk").apply { writeBytes(fakeApkBytes) }

            val generated = ApkShareHelper.copyApkToShareCache(sourceApk, cacheDir, "1.0")
            assertNotNull(generated)
            assertEquals("Weather_Cast_v1.0.apk", generated!!.name)
            assertFalse("Stale APK should be removed", staleApk.exists())
            assertArrayEquals(fakeApkBytes, generated.readBytes())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun liveAutoRefreshAndStormCellDetection_workAccurately() {
        assertTrue(WeatherViewModel.shouldAutoRefresh(0L, 10_000L, 25_000L))
        assertFalse(WeatherViewModel.shouldAutoRefresh(50_000L, 60_000L, 25_000L))
        assertTrue(WeatherViewModel.shouldAutoRefresh(50_000L, 75_000L, 25_000L))

        val calmPoint = GridWeatherPoint(
            name = "Calm Hub",
            latitude = 7.0,
            longitude = 80.0,
            temperatureC = 29.0,
            windSpeedKmh = 10.0,
            windDirectionDeg = 210,
            pressureMslHpa = 1012.0,
            cloudCoverPercent = 25,
            precipitationMm = 0.0,
            weatherCode = 1
        )
        assertFalse(WeatherViewModel.isStormCellPoint(calmPoint))

        val thunderPoint = calmPoint.copy(weatherCode = 95)
        assertTrue(WeatherViewModel.isStormCellPoint(thunderPoint))

        val lowPressurePoint = calmPoint.copy(pressureMslHpa = 1003.5)
        assertTrue(WeatherViewModel.isStormCellPoint(lowPressurePoint))

        val galeWindPoint = calmPoint.copy(windSpeedKmh = 42.0)
        assertTrue(WeatherViewModel.isStormCellPoint(galeWindPoint))
    }

    @Test
    fun stormGeoParser_extractsCurrentPointAndFullNameFromDynamicGeoJson() {
        val polygonAndPointCollection = com.example.data.remote.GdacsFeatureCollectionDto(
            features = listOf(
                com.example.data.remote.GdacsFeatureDto(
                    properties = com.example.data.remote.GdacsPropertiesDto(
                        eventid = 9001,
                        eventtype = "TC",
                        eventname = "FENGAL",
                        name = "Tropical Cyclone FENGAL-26",
                        alertlevel = "Orange",
                        country = "Sri Lanka",
                        iscurrent = false
                    ),
                    geometry = com.example.data.remote.GdacsGeometryDto(
                        type = "Polygon",
                        coordinates = listOf(
                            listOf(
                                listOf(78.0, 6.0),
                                listOf(80.0, 6.0),
                                listOf(80.0, 8.0),
                                listOf(78.0, 8.0)
                            )
                        )
                    )
                ),
                com.example.data.remote.GdacsFeatureDto(
                    properties = com.example.data.remote.GdacsPropertiesDto(
                        eventid = 9001,
                        eventtype = "TC",
                        eventname = "FENGAL",
                        name = "Tropical Cyclone FENGAL-26",
                        alertlevel = "Red",
                        country = "Sri Lanka",
                        iscurrent = true,
                        severitydata = com.example.data.remote.GdacsSeverityDataDto(
                            severity = 115.0,
                            severityunit = "km/h",
                            severitytext = "Max wind 115 km/h"
                        )
                    ),
                    geometry = com.example.data.remote.GdacsGeometryDto(
                        type = "Point",
                        coordinates = listOf(82.45, 9.85)
                    )
                )
            )
        )

        val gdacsStorms = com.example.data.remote.StormGeoParser.parseGdacsStormMarkers(
            collection = polygonAndPointCollection,
            fallbackTitle = "Active Storm"
        )
        assertEquals(1, gdacsStorms.size)
        val storm = gdacsStorms.first()
        assertEquals("Cyclone FENGAL", storm.title)
        assertEquals(9.85, storm.latitude, 0.01)
        assertEquals(82.45, storm.longitude, 0.01)
        assertTrue(storm.description.contains("115 km/h"))

        val nhcStorms = com.example.data.remote.StormGeoParser.parseNhcStormMarkers(
            com.example.data.remote.NhcCurrentStormsDto(
                activeStorms = listOf(
                    com.example.data.remote.NhcActiveStormDto(
                        id = "al042026",
                        name = "Helene",
                        classification = "HU",
                        intensity = "85",
                        pressure = "968",
                        latitudeNumeric = 24.5,
                        longitudeNumeric = -83.2,
                        lastUpdate = "2026-12-13T05:00:00Z"
                    )
                )
            )
        )
        assertEquals(1, nhcStorms.size)
        assertEquals("Hurricane Helene", nhcStorms.first().title)

        val merged = com.example.data.remote.StormGeoParser.mergeStormMarkers(nhcStorms, gdacsStorms)
        assertEquals(2, merged.size)
    }

    @Test
    fun unprojectViewportToLatLon_reversesProjectionAccurately() {
        val vp = MapViewportState(centerLat = 7.87, centerLon = 80.70, zoomFloat = 6.8f)
        val projected = SlippyMapUtils.projectLatLonToViewport(
            lat = 6.9271,
            lon = 79.8612,
            viewport = vp,
            canvasWidth = 1000f,
            canvasHeight = 900f,
            densityPxPerDp = 2.5f
        )
        val (recoveredLat, recoveredLon) = SlippyMapUtils.unprojectViewportToLatLon(
            tapOffset = projected,
            viewport = vp,
            canvasWidth = 1000f,
            canvasHeight = 900f,
            densityPxPerDp = 2.5f
        )
        assertEquals(6.9271, recoveredLat, 0.01)
        assertEquals(79.8612, recoveredLon, 0.01)
    }

    @Test
    fun appUpdateHelper_selectsHighestPublishedVersionAndRespectsMandatoryFlag() {
        val updates = listOf(
            com.example.model.AppUpdate(id = "u1", versionName = "1.1", versionCode = 2L, published = true, mandatory = false),
            com.example.model.AppUpdate(id = "u2", versionName = "2.0", versionCode = 5L, published = false, mandatory = true),
            com.example.model.AppUpdate(id = "u3", versionName = "1.4", versionCode = 4L, published = true, mandatory = true)
        )
        val latest = com.example.share.AppUpdateHelper.findLatestAvailableUpdate(updates, currentVersionCode = 1L)
        assertNotNull(latest)
        assertEquals("u3", latest!!.id)
        assertTrue(com.example.share.AppUpdateHelper.shouldAutoPromptUpdate(latest, dismissedUpdateId = "u3"))

        val optional = updates.first()
        assertFalse(com.example.share.AppUpdateHelper.shouldAutoPromptUpdate(optional, dismissedUpdateId = "u1"))
        assertTrue(com.example.share.AppUpdateHelper.shouldAutoPromptUpdate(optional, dismissedUpdateId = null))
    }

    @Test
    fun appUpdateHelper_resolvesLatestPublishedDriveLinkForSharing() {
        val driveUrlV2 = "https://drive.google.com/file/d/1ABCxyzWeatherCastV2/view?usp=sharing"
        val updates = listOf(
            com.example.model.AppUpdate(
                id = "u1",
                versionName = "1.0.0",
                versionCode = 1L,
                updateUrl = "https://drive.google.com/file/d/old/view",
                published = true
            ),
            com.example.model.AppUpdate(
                id = "u2",
                versionName = "1.2.0",
                versionCode = 2L,
                updateUrl = driveUrlV2,
                published = true
            ),
            com.example.model.AppUpdate(
                id = "u3",
                versionName = "2.0.0",
                versionCode = 3L,
                updateUrl = "https://drive.google.com/file/d/unpublished/view",
                published = false
            )
        )

        val latestPublished = com.example.share.AppUpdateHelper.findLatestPublishedUpdate(updates)
        assertNotNull(latestPublished)
        assertEquals("u2", latestPublished!!.id)
        assertEquals(driveUrlV2, latestPublished.updateUrl)

        val shareText = com.example.share.AppUpdateHelper.buildShareMessageWithUpdateLink(
            baseMessage = "Download Weather Cast",
            latestUpdate = latestPublished,
            driveLinkLabel = "Google Drive Link"
        )
        assertTrue(shareText.contains("Download Weather Cast"))
        assertTrue(shareText.contains("Google Drive Link (v1.2.0):"))
        assertTrue(shareText.contains(driveUrlV2))

        val noUpdateShareText = com.example.share.AppUpdateHelper.buildShareMessageWithUpdateLink(
            baseMessage = "Download Weather Cast",
            latestUpdate = null,
            driveLinkLabel = "Google Drive Link"
        )
        assertEquals("Download Weather Cast", noUpdateShareText)

        assertEquals(driveUrlV2, com.example.share.AppUpdateHelper.buildDriveOnlyShareText(latestPublished))
        assertEquals("", com.example.share.AppUpdateHelper.buildDriveOnlyShareText(null))
    }

    @Test
    fun countryStormZones_andMapSpeechGenerators_workAcrossAllLanguages() {
        val calmDistrict = DistrictWeatherItem(
            id = "kandy", name = "Kandy", region = "Central", country = "Sri Lanka",
            latitude = 7.29, longitude = 80.63, temperatureC = 26.0,
            precipitationMm = 0.2, dailyRainSumMm = 1.0, rainProbabilityPercent = 20,
            windSpeedKmh = 10.0, windDirectionDeg = 90, weatherCode = 2
        )
        val stormDistrict = DistrictWeatherItem(
            id = "galle", name = "Galle", region = "Southern", country = "Sri Lanka",
            latitude = 6.05, longitude = 80.22, temperatureC = 25.0,
            precipitationMm = 18.0, dailyRainSumMm = 32.0, rainProbabilityPercent = 95,
            windSpeedKmh = 46.0, windDirectionDeg = 220, weatherCode = 95
        )
        assertFalse(isDistrictStormZone(calmDistrict))
        assertTrue(isDistrictStormZone(stormDistrict))
        assertTrue(isSevereDistrictStormZone(stormDistrict))

        val cyclone = GlobalStormMarker(
            id = "tc1",
            title = "Cyclone Burevi",
            type = WeatherAlertType.CYCLONE,
            severity = AlertSeverity.WARNING,
            country = "Sri Lanka",
            latitude = 8.4,
            longitude = 82.1,
            description = "Tropical storm moving west",
            issuedTimeText = "Now"
        )
        val farCyclone = cyclone.copy(id = "tc2", title = "Pacific Storm", country = "Japan", latitude = 34.0, longitude = 138.0)

        val nearby = WeatherSpeechManager.filterStormsNearCountry(
            countryName = "Sri Lanka",
            districts = listOf(calmDistrict, stormDistrict),
            globalStorms = listOf(cyclone, farCyclone)
        )
        assertEquals(1, nearby.size)
        assertEquals("Cyclone Burevi", nearby.first().title)

        val mapState = WeatherMapUiState(
            gridPoints = listOf(
                GridWeatherPoint(
                    name = "Colombo", latitude = 6.92, longitude = 79.86,
                    temperatureC = 28.0, windSpeedKmh = 42.0, windDirectionDeg = 210,
                    pressureMslHpa = 1003.0, cloudCoverPercent = 85, precipitationMm = 4.2, weatherCode = 95
                )
            ),
            globalStorms = listOf(cyclone)
        )
        val districtsState = DistrictsUiState(
            countryName = "Sri Lanka",
            districts = listOf(calmDistrict, stormDistrict)
        )

        for (lang in AppLanguage.entries) {
            val s = stringsFor(lang)
            val userSettings = UserSettings(language = lang)
            val globalSpeech = WeatherSpeechManager.buildGlobalMapSpeech(mapState, userSettings, s)
            val countrySpeech = WeatherSpeechManager.buildCountryDistrictsSpeech(districtsState, listOf(cyclone), userSettings, s)
            assertTrue("Global speech missing cyclone title for $lang", globalSpeech.contains("Cyclone Burevi"))
            assertTrue("Country speech missing country for $lang", countrySpeech.contains("Sri Lanka"))
            assertTrue("Country speech missing storm district for $lang", countrySpeech.contains("Galle"))
        }
    }
}
