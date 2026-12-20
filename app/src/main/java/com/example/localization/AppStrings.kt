package com.example.localization

data class LocalizedStrings(
    val appName: String,
    val appTagline: String,
    // Bottom Navigation
    val navHome: String,
    val navForecast: String,
    val navSatellite: String,
    val navWeatherMap: String,
    val navSettings: String,
    // Status & Data Reliability
    val observationBadge: String,
    val forecastBadge: String,
    val offlineCachedBadge: String,
    val lastUpdatedLabel: String,
    val sourceLabel: String,
    val refreshLabel: String,
    val retryLabel: String,
    val loadingWeather: String,
    val errorLoadingWeather: String,
    val offlineFallbackNotice: String,
    // Home Screen Metrics
    val feelsLike: String,
    val minMaxTemp: String,
    val highLabel: String,
    val lowLabel: String,
    val humidity: String,
    val wind: String,
    val windSpeed: String,
    val windDirection: String,
    val windGusts: String,
    val pressure: String,
    val visibility: String,
    val sunrise: String,
    val sunset: String,
    val currentRainfall: String,
    val rainProbability: String,
    val cloudCover: String,
    val hourlyForecastTitle: String,
    val quickStormMonitor: String,
    val quickWindFlow: String,
    val quickSearchCities: String,
    // 7-Day Forecast
    val sevenDayTitle: String,
    val sevenDaySubtitle: String,
    val todayLabel: String,
    val tomorrowLabel: String,
    val expectedRainLabel: String,
    val rainHoursLabel: String,
    val maxWindLabel: String,
    val expandDetails: String,
    val collapseDetails: String,
    val hourlyBreakdown: String,
    // Satellite Imagery
    val satelliteTitle: String,
    val satelliteSubtitle: String,
    val satelliteInfrared: String,
    val satelliteVisible: String,
    val satelliteRadarOverlay: String,
    val captureTimeLabel: String,
    val dataUpdateTimeLabel: String,
    val satelliteDelayedNotice: String,
    val satelliteUnavailableNotice: String,
    val satelliteLiveNotice: String,
    val playLabel: String,
    val pauseLabel: String,
    val resetZoomLabel: String,
    val cityMarkersLabel: String,
    val zoomInLabel: String,
    val zoomOutLabel: String,
    val visiblePassInfo: String,
    // Live Weather Map & Wind Visualization
    val weatherMapTitle: String,
    val mapLayersTitle: String,
    val layerCloudCover: String,
    val layerRainfallRadar: String,
    val layerTemperature: String,
    val layerWindSpeed: String,
    val layerWindDirection: String,
    val layerPressure: String,
    val windMovementTitle: String,
    val windTimelineLabel: String,
    val nowLabel: String,
    val tapCityHint: String,
    val bayOfBengalLabel: String,
    val indianOceanLabel: String,
    val arabianSeaLabel: String,
    // Rainfall, Storm & Alerts
    val stormMonitorTitle: String,
    val stormMonitorSubtitle: String,
    val activeAlertsTitle: String,
    val noActiveAlertsTitle: String,
    val noActiveAlertsBody: String,
    val cycloneStatusTitle: String,
    val noActiveCyclones: String,
    val rainfallOutlookTitle: String,
    val next24hRainTitle: String,
    val advisoryLabel: String,
    val watchLabel: String,
    val warningLabel: String,
    val officialExternalSource: String,
    val modelThresholdSource: String,
    // Location Search & Favorites
    val locationSearchTitle: String,
    val searchHint: String,
    val detectGpsButton: String,
    val detectingGps: String,
    val gpsPermissionRequired: String,
    val gpsUnavailableError: String,
    val favoriteLocationsTitle: String,
    val searchResultsTitle: String,
    val noSearchResults: String,
    val addToFavorites: String,
    val removeFromFavorites: String,
    val activeLocationTag: String,
    val sriLankaCitiesTitle: String,
    // Settings
    val settingsTitle: String,
    val languageSection: String,
    val unitsSection: String,
    val temperatureUnitLabel: String,
    val celsiusLabel: String,
    val fahrenheitLabel: String,
    val windSpeedUnitLabel: String,
    val locationSection: String,
    val autoLocationLabel: String,
    val autoLocationDesc: String,
    val appearanceSection: String,
    val darkModeLabel: String,
    val lightModeLabel: String,
    val notificationsSection: String,
    val enableAlertsLabel: String,
    val enableAlertsDesc: String,
    val heavyRainAlertsLabel: String,
    val thunderstormAlertsLabel: String,
    val strongWindAlertsLabel: String,
    val cycloneAlertsLabel: String,
    val testNotificationButton: String,
    val notificationPermissionNeeded: String,
    val dataSourcesSection: String,
    val dataSourcesBody: String,
    // Weather Conditions (WMO)
    val condClearSky: String,
    val condMainlyClear: String,
    val condPartlyCloudy: String,
    val condOvercast: String,
    val condFog: String,
    val condLightDrizzle: String,
    val condDenseDrizzle: String,
    val condLightRain: String,
    val condModerateRain: String,
    val condHeavyRain: String,
    val condShowers: String,
    val condHeavyShowers: String,
    val condThunderstorm: String,
    val condSevereThunderstorm: String,
    // Compass Directions
    val dirN: String,
    val dirNE: String,
    val dirE: String,
    val dirSE: String,
    val dirS: String,
    val dirSW: String,
    val dirW: String,
    val dirNW: String,
    // Alert Notification Strings
    val notifHeavyRainTitle: String,
    val notifThunderstormTitle: String,
    val notifStrongWindTitle: String,
    val notifCycloneTitle: String,
    val notifTestTitle: String,
    val notifTestBody: String,
    val closeLabel: String,
    // Voice Readout (TTS)
    val listenLabel: String,
    val stopVoiceLabel: String,
    val voiceReadoutTitle: String,
    val voiceReadCurrentWeather: String,
    val voiceReadSevenDaySummary: String,
    val voiceUnavailableNotice: String,
    // Side Menu & Account Auth
    val menuButtonDesc: String,
    val signInWithGoogle: String,
    val signOutLabel: String,
    val signingInLabel: String,
    val accountActiveBadge: String,
    val accountDisabledBadge: String,
    val accountDisabledNotice: String,
    val adminRoleBadge: String,
    val userRoleBadge: String,
    val drawerAnnouncements: String,
    val drawerAdminPanel: String,
    val drawerVoiceAssistant: String,
    // Admin Panel, Users, Messaging & Announcements
    val adminDashboardTitle: String,
    val totalUsersLabel: String,
    val activeUsersLabel: String,
    val disabledUsersLabel: String,
    val userManagementTitle: String,
    val publishAnnouncementTitle: String,
    val announcementTitleHint: String,
    val announcementBodyHint: String,
    val urgentNoticeToggle: String,
    val publishButton: String,
    val sendMessageTitle: String,
    val recipientLabel: String,
    val recipientAllUsers: String,
    val messageTitleHint: String,
    val messageBodyHint: String,
    val sendMessageButton: String,
    val announcementsAndMessagesTitle: String,
    val noticesTabLabel: String,
    val messagesTabLabel: String,
    val noAnnouncementsYet: String,
    val noMessagesYet: String,
    val signInToViewNotices: String,
    val deleteLabel: String,
    val publishedSuccess: String,
    val messageSentSuccess: String,
    // Enhanced Satellite Cloud & Storm Analysis
    val satelliteStormCloudLayer: String,
    val cloudFormationTitle: String,
    val avgCloudCoverLabel: String,
    val stormCellsDetectedLabel: String,
    val lowestPressureLabel: String,
    val legendTitle: String,
    val legendThinCloud: String,
    val legendDenseCloud: String,
    val legendLightRain: String,
    val legendHeavyStorm: String,
    val stormCellAlertNote: String,
    val noStormCellsNote: String,
    val extra: ExtraStrings
) {
    val mapStyleRoad: String get() = extra.mapStyleRoad
    val mapStyleSatellite: String get() = extra.mapStyleSatellite
    val layerStormCells: String get() = extra.layerStormCells
    val listenForecastBigButton: String get() = extra.listenForecastBigButton
    val stopForecastBigButton: String get() = extra.stopForecastBigButton
    val attachPhotoButton: String get() = extra.attachPhotoButton
    val removePhotoButton: String get() = extra.removePhotoButton
    val photoAttachedLabel: String get() = extra.photoAttachedLabel
    val sendDirectMessageShort: String get() = extra.sendDirectMessageShort
    val publishAppUpdateTitle: String get() = extra.publishAppUpdateTitle
    val updateVersionNameHint: String get() = extra.updateVersionNameHint
    val updateVersionCodeHint: String get() = extra.updateVersionCodeHint
    val updateReleaseNotesHint: String get() = extra.updateReleaseNotesHint
    val updateUrlHint: String get() = extra.updateUrlHint
    val mandatoryUpdateToggle: String get() = extra.mandatoryUpdateToggle
    val publishUpdateButton: String get() = extra.publishUpdateButton
    val updatePublishedSuccess: String get() = extra.updatePublishedSuccess
    val appUpdateAvailableTitle: String get() = extra.appUpdateAvailableTitle
    val downloadUpdateButton: String get() = extra.downloadUpdateButton
    val mandatoryBadge: String get() = extra.mandatoryBadge
    val updatesTabLabel: String get() = extra.updatesTabLabel
    val noUpdatesYet: String get() = extra.noUpdatesYet
    val drawerUserGuide: String get() = extra.drawerUserGuide
    val userGuideTitle: String get() = extra.userGuideTitle
    val userGuideIntro: String get() = extra.userGuideIntro
    val guideStepHomeTitle: String get() = extra.guideStepHomeTitle
    val guideStepHomeBody: String get() = extra.guideStepHomeBody
    val guideStepForecastTitle: String get() = extra.guideStepForecastTitle
    val guideStepForecastBody: String get() = extra.guideStepForecastBody
    val guideStepMapTitle: String get() = extra.guideStepMapTitle
    val guideStepMapBody: String get() = extra.guideStepMapBody
    val guideStepGpsTitle: String get() = extra.guideStepGpsTitle
    val guideStepGpsBody: String get() = extra.guideStepGpsBody
    val guideStepNoticesTitle: String get() = extra.guideStepNoticesTitle
    val guideStepNoticesBody: String get() = extra.guideStepNoticesBody
    val guideStepVoiceTitle: String get() = extra.guideStepVoiceTitle
    val guideStepVoiceBody: String get() = extra.guideStepVoiceBody
    val teamCreditFooter: String get() = extra.teamCreditFooter
    val districtsHeaderSuffix: String get() = extra.districtsHeaderSuffix
    val districtsSubtitle: String get() = extra.districtsSubtitle
    val searchDistrictHint: String get() = extra.searchDistrictHint
    val sortByName: String get() = extra.sortByName
    val sortByRain: String get() = extra.sortByRain
    val sortByTemp: String get() = extra.sortByTemp
    val sortByWind: String get() = extra.sortByWind
    val districtTapHint: String get() = extra.districtTapHint
    val loadingDistricts: String get() = extra.loadingDistricts
    val worldMapTitle: String get() = extra.worldMapTitle
    val worldMapSubtitle: String get() = extra.worldMapSubtitle
    val globalStormsTitle: String get() = extra.globalStormsTitle
    val noGlobalStorms: String get() = extra.noGlobalStorms
    val presetWorld: String get() = extra.presetWorld
    val presetSriLanka: String get() = extra.presetSriLanka
    val presetAsia: String get() = extra.presetAsia
    val presetEurope: String get() = extra.presetEurope
    val presetAmericas: String get() = extra.presetAmericas
    val zoomLevelShort: String get() = extra.zoomLevelShort
    val shareAppLabel: String get() = extra.shareAppLabel
    val shareAppMessage: String get() = extra.shareAppMessage
    val authRequiredTitle: String get() = extra.authRequiredTitle
    val authRequiredBody: String get() = extra.authRequiredBody
    val authSecurityNote: String get() = extra.authSecurityNote
    val usbDebugBlockedTitle: String get() = extra.usbDebugBlockedTitle
    val usbDebugBlockedBody: String get() = extra.usbDebugBlockedBody
    val openDevOptionsButton: String get() = extra.openDevOptionsButton
    val recheckSecurityButton: String get() = extra.recheckSecurityButton
    val securityActiveBadge: String get() = extra.securityActiveBadge
    val countryMapTitle: String get() = extra.countryMapTitle
    val countryMapAllMetrics: String get() = extra.countryMapAllMetrics
    val countryMapOpenForecast: String get() = extra.countryMapOpenForecast
    val pinDropHint: String get() = extra.pinDropHint
    val pinnedLocationTitle: String get() = extra.pinnedLocationTitle
    val clearPinLabel: String get() = extra.clearPinLabel
    val loadingPinWeather: String get() = extra.loadingPinWeather
    val setAsLocationLabel: String get() = extra.setAsLocationLabel
    val stormCurrentPosLabel: String get() = extra.stormCurrentPosLabel
    val instantUpdateNowButton: String get() = extra.instantUpdateNowButton
    val instantUpdateLaterButton: String get() = extra.instantUpdateLaterButton
    val instantUpdateBannerNote: String get() = extra.instantUpdateBannerNote
    val pinEmptyStateBody: String get() = extra.pinEmptyStateBody
    val shareDriveLinkLabel: String get() = extra.shareDriveLinkLabel
    val shareNoDriveLinkNote: String get() = extra.shareNoDriveLinkNote
    val shareApkAndLinkButton: String get() = extra.shareApkAndLinkButton
    val shareLinkOnlyButton: String get() = extra.shareLinkOnlyButton
    val copyLinkButton: String get() = extra.copyLinkButton
    val copiedLinkFeedback: String get() = extra.copiedLinkFeedback
    val drawerPrivacyPolicy: String get() = extra.drawerPrivacyPolicy
    val drawerAboutUs: String get() = extra.drawerAboutUs
    val privacyPolicyTitle: String get() = extra.privacyPolicyTitle
    val privacyPolicyUpdated: String get() = extra.privacyPolicyUpdated
    val privacyPolicyIntro: String get() = extra.privacyPolicyIntro
    val privacySectionDataTitle: String get() = extra.privacySectionDataTitle
    val privacySectionDataBody: String get() = extra.privacySectionDataBody
    val privacySectionLocationTitle: String get() = extra.privacySectionLocationTitle
    val privacySectionLocationBody: String get() = extra.privacySectionLocationBody
    val privacySectionAdsTitle: String get() = extra.privacySectionAdsTitle
    val privacySectionAdsBody: String get() = extra.privacySectionAdsBody
    val privacySectionThirdPartyTitle: String get() = extra.privacySectionThirdPartyTitle
    val privacySectionThirdPartyBody: String get() = extra.privacySectionThirdPartyBody
    val privacySectionRightsTitle: String get() = extra.privacySectionRightsTitle
    val privacySectionRightsBody: String get() = extra.privacySectionRightsBody
    val aboutUsTitle: String get() = extra.aboutUsTitle
    val aboutDeveloperLabel: String get() = extra.aboutDeveloperLabel
    val aboutDeveloperName: String get() = extra.aboutDeveloperName
    val aboutContactEmailLabel: String get() = extra.aboutContactEmailLabel
    val aboutContactEmail: String get() = extra.aboutContactEmail
    val aboutVersionLabel: String get() = extra.aboutVersionLabel
    val aboutAppSummary: String get() = extra.aboutAppSummary
    val aboutDisclaimerTitle: String get() = extra.aboutDisclaimerTitle
    val aboutDisclaimerBody: String get() = extra.aboutDisclaimerBody
    val sendEmailButton: String get() = extra.sendEmailButton
    val copyEmailButton: String get() = extra.copyEmailButton
    val copiedEmailFeedback: String get() = extra.copiedEmailFeedback
    val requestDataDeletionButton: String get() = extra.requestDataDeletionButton
    val listenMapAudioButton: String get() = extra.listenMapAudioButton
    val stopMapAudioButton: String get() = extra.stopMapAudioButton
    val countryStormZonesTitle: String get() = extra.countryStormZonesTitle
    val countryStormZoneChip: String get() = extra.countryStormZoneChip
    val stormZoneLegendLabel: String get() = extra.stormZoneLegendLabel
    val cycloneBadgeLabel: String get() = extra.cycloneBadgeLabel
    val noCountryStormZonesNote: String get() = extra.noCountryStormZonesNote
}

data class ExtraStrings(
    val mapStyleRoad: String,
    val mapStyleSatellite: String,
    val layerStormCells: String,
    val listenForecastBigButton: String,
    val stopForecastBigButton: String,
    val attachPhotoButton: String,
    val removePhotoButton: String,
    val photoAttachedLabel: String,
    val sendDirectMessageShort: String,
    val publishAppUpdateTitle: String,
    val updateVersionNameHint: String,
    val updateVersionCodeHint: String,
    val updateReleaseNotesHint: String,
    val updateUrlHint: String,
    val mandatoryUpdateToggle: String,
    val publishUpdateButton: String,
    val updatePublishedSuccess: String,
    val appUpdateAvailableTitle: String,
    val downloadUpdateButton: String,
    val mandatoryBadge: String,
    val updatesTabLabel: String,
    val noUpdatesYet: String,
    val drawerUserGuide: String,
    val userGuideTitle: String,
    val userGuideIntro: String,
    val guideStepHomeTitle: String,
    val guideStepHomeBody: String,
    val guideStepForecastTitle: String,
    val guideStepForecastBody: String,
    val guideStepMapTitle: String,
    val guideStepMapBody: String,
    val guideStepGpsTitle: String,
    val guideStepGpsBody: String,
    val guideStepNoticesTitle: String,
    val guideStepNoticesBody: String,
    val guideStepVoiceTitle: String,
    val guideStepVoiceBody: String,
    val teamCreditFooter: String,
    val districtsHeaderSuffix: String,
    val districtsSubtitle: String,
    val searchDistrictHint: String,
    val sortByName: String,
    val sortByRain: String,
    val sortByTemp: String,
    val sortByWind: String,
    val districtTapHint: String,
    val loadingDistricts: String,
    val worldMapTitle: String,
    val worldMapSubtitle: String,
    val globalStormsTitle: String,
    val noGlobalStorms: String,
    val presetWorld: String,
    val presetSriLanka: String,
    val presetAsia: String,
    val presetEurope: String,
    val presetAmericas: String,
    val zoomLevelShort: String,
    val shareAppLabel: String,
    val shareAppMessage: String,
    val authRequiredTitle: String,
    val authRequiredBody: String,
    val authSecurityNote: String,
    val usbDebugBlockedTitle: String,
    val usbDebugBlockedBody: String,
    val openDevOptionsButton: String,
    val recheckSecurityButton: String,
    val securityActiveBadge: String,
    val countryMapTitle: String,
    val countryMapAllMetrics: String,
    val countryMapOpenForecast: String,
    val pinDropHint: String,
    val pinnedLocationTitle: String,
    val clearPinLabel: String,
    val loadingPinWeather: String,
    val setAsLocationLabel: String,
    val stormCurrentPosLabel: String,
    val instantUpdateNowButton: String,
    val instantUpdateLaterButton: String,
    val instantUpdateBannerNote: String,
    val pinEmptyStateBody: String,
    val shareDriveLinkLabel: String,
    val shareNoDriveLinkNote: String,
    val shareApkAndLinkButton: String,
    val shareLinkOnlyButton: String,
    val copyLinkButton: String,
    val copiedLinkFeedback: String,
    val drawerPrivacyPolicy: String,
    val drawerAboutUs: String,
    val privacyPolicyTitle: String,
    val privacyPolicyUpdated: String,
    val privacyPolicyIntro: String,
    val privacySectionDataTitle: String,
    val privacySectionDataBody: String,
    val privacySectionLocationTitle: String,
    val privacySectionLocationBody: String,
    val privacySectionAdsTitle: String,
    val privacySectionAdsBody: String,
    val privacySectionThirdPartyTitle: String,
    val privacySectionThirdPartyBody: String,
    val privacySectionRightsTitle: String,
    val privacySectionRightsBody: String,
    val aboutUsTitle: String,
    val aboutDeveloperLabel: String,
    val aboutDeveloperName: String,
    val aboutContactEmailLabel: String,
    val aboutContactEmail: String,
    val aboutVersionLabel: String,
    val aboutAppSummary: String,
    val aboutDisclaimerTitle: String,
    val aboutDisclaimerBody: String,
    val sendEmailButton: String,
    val copyEmailButton: String,
    val copiedEmailFeedback: String,
    val requestDataDeletionButton: String,
    val listenMapAudioButton: String,
    val stopMapAudioButton: String,
    val countryStormZonesTitle: String,
    val countryStormZoneChip: String,
    val stormZoneLegendLabel: String,
    val cycloneBadgeLabel: String,
    val noCountryStormZonesNote: String
)

fun stringsFor(language: AppLanguage): LocalizedStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.SINHALA -> SinhalaStrings
    AppLanguage.TAMIL -> TamilStrings
}
