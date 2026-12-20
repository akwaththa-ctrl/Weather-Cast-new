package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ads.AdMobManager
import com.example.ads.findActivity
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.repository.AdminRepository
import com.example.localization.stringsFor
import com.example.model.AdminMessage
import com.example.model.Announcement
import com.example.model.AppUpdate
import com.example.model.SavedLocation
import com.example.model.ThemeMode
import com.example.model.UserAccount
import com.example.notifications.MessageSyncWorker
import com.example.notifications.WeatherNotificationHelper
import com.example.security.SecurityInspector
import com.example.share.ApkShareHelper
import com.example.share.AppUpdateHelper
import com.example.ui.AdminViewModel
import com.example.ui.FirestoreUiState
import com.example.ui.WeatherUiState
import com.example.ui.WeatherViewModel
import com.example.ui.components.AboutUsSheet
import com.example.ui.components.AdminDashboardSheet
import com.example.ui.components.AlertsMonitoringSheet
import com.example.ui.components.LocationSearchSheet
import com.example.ui.components.NoticesMessagesSheet
import com.example.ui.components.PrivacyPolicySheet
import com.example.ui.components.SideMenuContent
import com.example.ui.components.SplashOverlay
import com.example.ui.components.UserGuideSheet
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.CountryDistrictsScreen
import com.example.ui.screens.ForecastScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SecurityBlockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherMapScreen
import com.example.ui.theme.LankaWeatherTheme
import com.example.voice.WeatherSpeechManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object NavRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_FORECAST = "forecast"
    const val ROUTE_WEATHER_MAP = "weather_map"
    const val ROUTE_COUNTRY_DISTRICTS = "country_districts"
    const val ROUTE_SETTINGS = "settings"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    private var openNoticesOnLaunch by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openNoticesOnLaunch = intent?.getBooleanExtra(WeatherNotificationHelper.EXTRA_OPEN_NOTICES, false) == true
        setContent {
            LankaWeatherLiveApp(
                openNoticesRequested = openNoticesOnLaunch,
                onConsumeOpenNotices = { openNoticesOnLaunch = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(WeatherNotificationHelper.EXTRA_OPEN_NOTICES, false)) {
            openNoticesOnLaunch = true
        }
    }
}

@Composable
fun LankaWeatherLiveApp(
    openNoticesRequested: Boolean = false,
    onConsumeOpenNotices: () -> Unit = {},
    weatherViewModel: WeatherViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val settings by weatherViewModel.settings.collectAsStateWithLifecycle()
    val strings = remember(settings.language) { stringsFor(settings.language) }

    var securityStatus by remember { mutableStateOf(SecurityInspector.inspect(context)) }
    var showStartupSplash by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val updatedSecurity = SecurityInspector.inspect(context)
                securityStatus = updatedSecurity
                if (!updatedSecurity.isBlocked) {
                    weatherViewModel.refreshOnResumeIfStale()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    val speechManager = remember(context) { WeatherSpeechManager(context) }
    DisposableEffect(speechManager) {
        onDispose { speechManager.shutdown() }
    }

    LaunchedEffect(Unit) {
        delay(850L)
        showStartupSplash = false
    }

    LaunchedEffect(securityStatus.isBlocked) {
        if (!securityStatus.isBlocked) {
            MessageSyncWorker.schedule(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope
            )
        }
    }

    val startGoogleSignIn: () -> Unit = {
        if (!isSigningIn && !securityStatus.isBlocked) {
            isSigningIn = true
            authErrorMessage = null
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    isSigningIn = false
                    authErrorMessage = null
                    MessageSyncWorker.schedule(context)
                },
                onAuthError = { msg ->
                    isSigningIn = false
                    authErrorMessage = msg
                },
                onAuthCancelled = {
                    isSigningIn = false
                }
            )
        }
    }

    val startSignOut: () -> Unit = {
        speechManager.stop()
        signOutUser(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    var isGeneratingShareApk by remember { mutableStateOf(false) }

    val shareAppApk: (String) -> Unit = { customShareMessage ->
        if (!isGeneratingShareApk) {
            isGeneratingShareApk = true
            scope.launch {
                try {
                    val chooser = ApkShareHelper.createShareApkChooserIntent(
                        context = context,
                        title = strings.shareAppLabel,
                        shareMessage = customShareMessage
                    )
                    runCatching { context.startActivity(chooser) }
                } finally {
                    isGeneratingShareApk = false
                }
            }
        }
    }

    LankaWeatherTheme(
        darkTheme = settings.themeMode == ThemeMode.DARK,
        language = settings.language
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                securityStatus.isBlocked -> {
                    SecurityBlockScreen(
                        currentLanguage = settings.language,
                        strings = strings,
                        onLanguageChange = weatherViewModel::setLanguage,
                        onOpenDeveloperSettings = { SecurityInspector.openDeveloperSettings(context) },
                        onRecheckSecurity = { securityStatus = SecurityInspector.inspect(context) }
                    )
                }

                currentUser == null -> {
                    var showAuthPrivacySheet by remember { mutableStateOf(false) }
                    var showAuthAboutSheet by remember { mutableStateOf(false) }
                    val isSpeakingAuth by speechManager.isSpeaking.collectAsStateWithLifecycle()
                    val activeSpeechAuth by speechManager.activeSpeechId.collectAsStateWithLifecycle()

                    AuthGateScreen(
                        currentLanguage = settings.language,
                        strings = strings,
                        isSigningIn = isSigningIn,
                        authErrorMessage = authErrorMessage,
                        onLanguageChange = weatherViewModel::setLanguage,
                        onSignInClick = startGoogleSignIn,
                        onOpenPrivacyPolicy = { showAuthPrivacySheet = true },
                        onOpenAboutUs = { showAuthAboutSheet = true }
                    )

                    if (showAuthPrivacySheet) {
                        PrivacyPolicySheet(
                            strings = strings,
                            activeSpeechId = activeSpeechAuth,
                            isSpeaking = isSpeakingAuth,
                            onSpeakToggle = { id, text -> speechManager.toggleSpeak(id, text, settings.language) },
                            onDismiss = { showAuthPrivacySheet = false }
                        )
                    }

                    if (showAuthAboutSheet) {
                        AboutUsSheet(
                            strings = strings,
                            onOpenPrivacyPolicy = { showAuthPrivacySheet = true },
                            onDismiss = { showAuthAboutSheet = false }
                        )
                    }
                }

                else -> {
                    val activeUser = currentUser!!
                    val uid = activeUser.uid
                    key(uid) {
                        val adminViewModel: AdminViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    AdminViewModel(
                                        repository = AdminRepository(context.applicationContext),
                                        currentUserId = uid
                                    )
                                }
                            }
                        )
                        val profileState by adminViewModel.currentUserProfile.collectAsStateWithLifecycle()
                        val announcementsState by adminViewModel.announcements.collectAsStateWithLifecycle()
                        val messagesState by adminViewModel.messages.collectAsStateWithLifecycle()
                        val appUpdatesState by adminViewModel.appUpdates.collectAsStateWithLifecycle()
                        val allUsersState by adminViewModel.allUsers.collectAsStateWithLifecycle()
                        val actionFeedback by adminViewModel.actionFeedback.collectAsStateWithLifecycle()

                        val profile = (profileState as? FirestoreUiState.Success)?.data
                        LankaWeatherShell(
                            weatherViewModel = weatherViewModel,
                            speechManager = speechManager,
                            openNoticesRequested = openNoticesRequested,
                            onConsumeOpenNotices = onConsumeOpenNotices,
                            currentUser = activeUser,
                            userProfile = profile,
                            isAdmin = adminViewModel.isAdminAccount,
                            isSigningIn = isSigningIn,
                            authErrorMessage = authErrorMessage,
                            isGeneratingShareApk = isGeneratingShareApk,
                            announcementsState = announcementsState,
                            messagesState = messagesState,
                            appUpdatesState = appUpdatesState,
                            allUsersState = allUsersState,
                            actionFeedback = actionFeedback,
                            onSignInClick = startGoogleSignIn,
                            onSignOutClick = startSignOut,
                            onShareApkWithMessage = shareAppApk,
                            onToggleUserEnabled = adminViewModel::toggleUserEnabled,
                            onPublishAnnouncement = adminViewModel::publishAnnouncement,
                            onDeleteAnnouncement = adminViewModel::deleteAnnouncement,
                            onSendMessage = adminViewModel::sendMessage,
                            onPublishAppUpdate = adminViewModel::publishAppUpdate,
                            onDeleteAppUpdate = adminViewModel::deleteAppUpdate,
                            onClearAdminFeedback = adminViewModel::clearFeedback
                        )
                    }
                }
            }

            SplashOverlay(
                visible = showStartupSplash,
                strings = strings
            )
        }
    }
}

@Composable
private fun LankaWeatherShell(
    weatherViewModel: WeatherViewModel,
    speechManager: WeatherSpeechManager,
    openNoticesRequested: Boolean,
    onConsumeOpenNotices: () -> Unit,
    currentUser: FirebaseUser?,
    userProfile: UserAccount?,
    isAdmin: Boolean,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    isGeneratingShareApk: Boolean,
    announcementsState: FirestoreUiState<List<Announcement>>,
    messagesState: FirestoreUiState<List<AdminMessage>>,
    appUpdatesState: FirestoreUiState<List<AppUpdate>>,
    allUsersState: FirestoreUiState<List<UserAccount>>,
    actionFeedback: String?,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onShareApkWithMessage: (String) -> Unit,
    onToggleUserEnabled: (targetUid: String, enabled: Boolean) -> Unit,
    onPublishAnnouncement: (title: String, body: String, imageBase64: String?, isUrgent: Boolean, onSuccess: () -> Unit) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onSendMessage: (targetUid: String, targetLabel: String, title: String, body: String, imageBase64: String?, onSuccess: () -> Unit) -> Unit,
    onPublishAppUpdate: (versionName: String, versionCode: Long, releaseNotes: String, updateUrl: String, mandatory: Boolean, onSuccess: () -> Unit) -> Unit,
    onDeleteAppUpdate: (String) -> Unit,
    onClearAdminFeedback: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val settings by weatherViewModel.settings.collectAsStateWithLifecycle()
    val weatherState by weatherViewModel.weatherState.collectAsStateWithLifecycle()
    val mapState by weatherViewModel.mapState.collectAsStateWithLifecycle()
    val districtsState by weatherViewModel.districtsState.collectAsStateWithLifecycle()
    val alerts by weatherViewModel.alerts.collectAsStateWithLifecycle()
    val savedLocations by weatherViewModel.savedLocations.collectAsStateWithLifecycle()
    val searchState by weatherViewModel.searchState.collectAsStateWithLifecycle()
    val worldMapPin by weatherViewModel.worldMapPin.collectAsStateWithLifecycle()
    val countryMapPin by weatherViewModel.countryMapPin.collectAsStateWithLifecycle()
    val notifiedIds by weatherViewModel.notifiedIds.collectAsStateWithLifecycle()

    val isSpeaking by speechManager.isSpeaking.collectAsStateWithLifecycle()
    val activeSpeechId by speechManager.activeSpeechId.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { stringsFor(settings.language) }
    var showLocationSearch by remember { mutableStateOf(false) }
    var showStormMonitor by remember { mutableStateOf(false) }
    var showNoticesSheet by remember { mutableStateOf(false) }
    var showAdminSheet by remember { mutableStateOf(false) }
    var showUserGuideSheet by remember { mutableStateOf(false) }
    var showPrivacyPolicySheet by remember { mutableStateOf(false) }
    var showAboutUsSheet by remember { mutableStateOf(false) }
    var dismissedUpdateId by remember { mutableStateOf<String?>(null) }

    val latestAvailableUpdate = remember(appUpdatesState) {
        val updates = (appUpdatesState as? FirestoreUiState.Success)?.data ?: emptyList()
        AppUpdateHelper.findLatestAvailableUpdate(
            updates = updates,
            currentVersionCode = BuildConfig.VERSION_CODE.toLong()
        )
    }

    val latestPublishedUpdate = remember(appUpdatesState) {
        val updates = (appUpdatesState as? FirestoreUiState.Success)?.data ?: emptyList()
        AppUpdateHelper.findLatestPublishedUpdate(updates)
    }

    val notificationHelper = remember(context) { WeatherNotificationHelper(context) }

    // Startup automatic Location + Notification permission launcher
    val startupPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted || weatherViewModel.hasLocationPermission()) {
            weatherViewModel.refreshAutoGpsIfEnabled()
        }
    }

    LaunchedEffect(Unit) {
        delay(250L)
        AdMobManager.initialize(context)
        val permissionsToAsk = mutableListOf<String>()
        if (settings.useAutoLocation && !weatherViewModel.hasLocationPermission()) {
            permissionsToAsk += Manifest.permission.ACCESS_COARSE_LOCATION
            permissionsToAsk += Manifest.permission.ACCESS_FINE_LOCATION
        } else if (settings.useAutoLocation) {
            weatherViewModel.refreshAutoGpsIfEnabled()
        }
        if (settings.notificationsEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !weatherViewModel.hasNotificationPermission()
        ) {
            permissionsToAsk += Manifest.permission.POST_NOTIFICATIONS
        }
        if (permissionsToAsk.isNotEmpty()) {
            startupPermissionLauncher.launch(permissionsToAsk.toTypedArray())
        }
    }

    LaunchedEffect(openNoticesRequested) {
        if (openNoticesRequested) {
            showNoticesSheet = true
            onConsumeOpenNotices()
        }
    }

    // Dispatch foreground notifications for any unseen Admin messages, notices, or app updates
    LaunchedEffect(announcementsState, messagesState, appUpdatesState, settings.language, currentUser?.uid) {
        if (currentUser == null) return@LaunchedEffect
        val anns = (announcementsState as? FirestoreUiState.Success)?.data ?: return@LaunchedEffect
        val msgs = (messagesState as? FirestoreUiState.Success)?.data ?: return@LaunchedEffect
        val upds = (appUpdatesState as? FirestoreUiState.Success)?.data ?: return@LaunchedEffect

        val newlySeen = notificationHelper.dispatchAdminUpdateNotifications(
            announcements = anns,
            messages = msgs,
            appUpdates = upds,
            alreadyNotifiedIds = notifiedIds,
            language = settings.language,
            postSystemNotifications = true
        )
        if (newlySeen.isNotEmpty()) {
            weatherViewModel.addNotifiedIds(newlySeen)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavRoutes.ROUTE_HOME

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }

    val speakToggle: (String, String) -> Unit = { speechId, text ->
        val ok = speechManager.toggleSpeak(speechId, text, settings.language)
        if (!ok) {
            scope.launch { snackbarHostState.showSnackbar(strings.voiceUnavailableNotice) }
        }
    }

    val speakCurrentWeather: () -> Unit = {
        val bundle = (weatherState as? WeatherUiState.Success)?.bundle
        if (bundle != null) {
            val text = WeatherSpeechManager.buildCurrentWeatherSpeech(bundle, settings, strings)
            speakToggle("home_current", text)
        }
    }

    val speakSevenDaySummary: () -> Unit = {
        val bundle = (weatherState as? WeatherUiState.Success)?.bundle
        if (bundle != null) {
            val text = WeatherSpeechManager.buildSevenDaySummarySpeech(bundle, settings, strings)
            speakToggle("forecast_summary", text)
        }
    }

    val openExternalUpdateUrl: (String) -> Unit = { rawUrl ->
        if (!AppUpdateHelper.safeOpenUpdateUrl(context, rawUrl)) {
            scope.launch { snackbarHostState.showSnackbar(rawUrl) }
        }
    }

    val activeCountryName = remember(weatherState, districtsState.countryName) {
        (weatherState as? WeatherUiState.Success)?.bundle?.location?.country?.takeIf { it.isNotBlank() }
            ?: districtsState.countryName.takeIf { it.isNotBlank() }
            ?: "Sri Lanka"
    }

    // 4 bottom destinations: Home, Forecast, World Weather Map, and active Country Districts (Settings is in Side Menu)
    val destinations = remember(strings, activeCountryName) {
        listOf(
            NavDestinationItem(
                route = NavRoutes.ROUTE_HOME,
                label = strings.navHome,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home"
            ),
            NavDestinationItem(
                route = NavRoutes.ROUTE_FORECAST,
                label = strings.navForecast,
                selectedIcon = Icons.Filled.CalendarMonth,
                unselectedIcon = Icons.Outlined.CalendarMonth,
                testTag = "nav_forecast"
            ),
            NavDestinationItem(
                route = NavRoutes.ROUTE_WEATHER_MAP,
                label = strings.navWeatherMap,
                selectedIcon = Icons.Filled.Map,
                unselectedIcon = Icons.Outlined.Map,
                testTag = "nav_weather_map"
            ),
            NavDestinationItem(
                route = NavRoutes.ROUTE_COUNTRY_DISTRICTS,
                label = activeCountryName,
                selectedIcon = Icons.Filled.Public,
                unselectedIcon = Icons.Outlined.Public,
                testTag = "nav_country_districts"
            )
        )
    }

    var tabTransitionCount by remember { mutableIntStateOf(0) }

    val navigateToTab: (String) -> Unit = { route ->
        val performNavigate = {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
        val isAdEligibleRoute = route == NavRoutes.ROUTE_FORECAST ||
            route == NavRoutes.ROUTE_WEATHER_MAP ||
            route == NavRoutes.ROUTE_COUNTRY_DISTRICTS
        if (currentRoute != route && isAdEligibleRoute) {
            tabTransitionCount += 1
            if (tabTransitionCount >= 2) {
                AdMobManager.maybeShowInterstitial(
                    activity = context.findActivity(),
                    isBlocked = false,
                    isSpeaking = isSpeaking,
                    isAdmin = isAdmin,
                    onFinished = performNavigate
                )
            } else {
                performNavigate()
            }
        } else {
            performNavigate()
        }
    }

    val noticeCount = remember(announcementsState, messagesState, appUpdatesState) {
        val aCount = (announcementsState as? FirestoreUiState.Success)?.data?.size ?: 0
        val mCount = (messagesState as? FirestoreUiState.Success)?.data?.size ?: 0
        val uCount = (appUpdatesState as? FirestoreUiState.Success)?.data?.size ?: 0
        aCount + mCount + uCount
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen || (currentRoute != NavRoutes.ROUTE_WEATHER_MAP),
        drawerContent = {
            SideMenuContent(
                currentUser = currentUser,
                userProfile = userProfile,
                isAdmin = isAdmin,
                isSigningIn = isSigningIn,
                authErrorMessage = authErrorMessage,
                noticeCount = noticeCount,
                alertCount = alerts.size,
                isSpeaking = isSpeaking,
                currentLanguage = settings.language,
                strings = strings,
                onLanguageChange = weatherViewModel::setLanguage,
                onSignInClick = onSignInClick,
                onSignOutClick = {
                    scope.launch { drawerState.close() }
                    onSignOutClick()
                },
                onOpenNotices = {
                    scope.launch { drawerState.close() }
                    showNoticesSheet = true
                },
                onOpenAdminPanel = {
                    scope.launch { drawerState.close() }
                    showAdminSheet = true
                },
                onSpeakCurrentWeather = {
                    scope.launch { drawerState.close() }
                    speakCurrentWeather()
                },
                onSpeakSevenDay = {
                    scope.launch { drawerState.close() }
                    speakSevenDaySummary()
                },
                onStopVoice = {
                    speechManager.stop()
                },
                onOpenStormMonitor = {
                    scope.launch { drawerState.close() }
                    showStormMonitor = true
                },
                onOpenLocationSearch = {
                    scope.launch { drawerState.close() }
                    showLocationSearch = true
                },
                onOpenUserGuide = {
                    scope.launch { drawerState.close() }
                    showUserGuideSheet = true
                },
                onOpenPrivacyPolicy = {
                    scope.launch { drawerState.close() }
                    showPrivacyPolicySheet = true
                },
                onOpenAboutUs = {
                    scope.launch { drawerState.close() }
                    showAboutUsSheet = true
                },
                onShareApp = {
                    scope.launch { drawerState.close() }
                    onShareApkWithMessage(AppUpdateHelper.buildDriveOnlyShareText(latestPublishedUpdate))
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    navigateToTab(NavRoutes.ROUTE_SETTINGS)
                }
            )
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.ROUTE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(NavRoutes.ROUTE_HOME) {
                            HomeScreen(
                                weatherState = weatherState,
                                settings = settings,
                                strings = strings,
                                alerts = alerts,
                                isSpeakingCurrent = isSpeaking && activeSpeechId == "home_current",
                                onRefresh = weatherViewModel::refreshAll,
                                onOpenMenu = openDrawer,
                                onSpeakCurrentWeather = speakCurrentWeather,
                                onOpenLocationSearch = { showLocationSearch = true },
                                onOpenStormMonitor = { showStormMonitor = true },
                                onOpenWindFlow = { navigateToTab(NavRoutes.ROUTE_WEATHER_MAP) }
                            )
                        }

                        composable(NavRoutes.ROUTE_FORECAST) {
                            ForecastScreen(
                                weatherState = weatherState,
                                settings = settings,
                                strings = strings,
                                activeSpeechId = activeSpeechId,
                                isSpeaking = isSpeaking,
                                onRefresh = weatherViewModel::refreshAll,
                                onOpenMenu = openDrawer,
                                onSpeakToggle = speakToggle,
                                onSpeakSevenDaySummary = speakSevenDaySummary
                            )
                        }

                        composable(NavRoutes.ROUTE_WEATHER_MAP) {
                            WeatherMapScreen(
                                mapState = mapState,
                                quickCities = weatherViewModel.quickCities,
                                settings = settings,
                                strings = strings,
                                onRefresh = weatherViewModel::refreshMapGridOnly,
                                onOpenMenu = openDrawer,
                                pinnedLocation = worldMapPin,
                                onDropPin = weatherViewModel::dropWorldMapPin,
                                onClearPin = weatherViewModel::clearWorldMapPin,
                                onUsePinnedLocation = { loc ->
                                    weatherViewModel.selectLocation(loc)
                                    navigateToTab(NavRoutes.ROUTE_HOME)
                                },
                                isSpeaking = isSpeaking,
                                activeSpeechId = activeSpeechId,
                                onSpeakToggle = speakToggle
                            )
                        }

                        composable(NavRoutes.ROUTE_COUNTRY_DISTRICTS) {
                            CountryDistrictsScreen(
                                districtsState = districtsState,
                                settings = settings,
                                strings = strings,
                                onRefresh = weatherViewModel::refreshDistrictsOnly,
                                onSelectDistrict = { district ->
                                    weatherViewModel.selectLocation(
                                        SavedLocation(
                                            id = district.id,
                                            name = district.name,
                                            region = district.region,
                                            country = district.country,
                                            latitude = district.latitude,
                                            longitude = district.longitude
                                        )
                                    )
                                    navigateToTab(NavRoutes.ROUTE_HOME)
                                },
                                onOpenMenu = openDrawer,
                                globalStorms = mapState.globalStorms,
                                pinnedLocation = countryMapPin,
                                onDropPin = weatherViewModel::dropCountryMapPin,
                                onClearPin = weatherViewModel::clearCountryMapPin,
                                onUsePinnedLocation = { loc ->
                                    weatherViewModel.selectLocation(loc)
                                    navigateToTab(NavRoutes.ROUTE_HOME)
                                },
                                isSpeaking = isSpeaking,
                                activeSpeechId = activeSpeechId,
                                onSpeakToggle = speakToggle
                            )
                        }

                        composable(NavRoutes.ROUTE_SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                strings = strings,
                                hasNotificationPermission = weatherViewModel.hasNotificationPermission(),
                                onLanguageChange = weatherViewModel::setLanguage,
                                onTempUnitChange = weatherViewModel::setTemperatureUnit,
                                onWindUnitChange = weatherViewModel::setWindSpeedUnit,
                                onThemeModeChange = weatherViewModel::setThemeMode,
                                onAutoLocationChange = weatherViewModel::setUseAutoLocation,
                                onNotificationsEnabledChange = weatherViewModel::setNotificationsEnabled,
                                onAlertHeavyRainChange = weatherViewModel::setAlertHeavyRain,
                                onAlertThunderstormChange = weatherViewModel::setAlertThunderstorm,
                                onAlertStrongWindChange = weatherViewModel::setAlertStrongWind,
                                onAlertCycloneChange = weatherViewModel::setAlertCyclone,
                                onSendTestNotification = weatherViewModel::sendTestNotification,
                                onOpenLocationSearch = { showLocationSearch = true },
                                onOpenMenu = openDrawer
                            )
                        }
                    }
                }
            }

            if (showLocationSearch) {
                val activeId = (weatherState as? WeatherUiState.Success)?.bundle?.location?.id
                LocationSearchSheet(
                    searchState = searchState,
                    savedLocations = savedLocations,
                    quickCities = weatherViewModel.quickCities,
                    activeLocationId = activeId,
                    hasLocationPermission = weatherViewModel.hasLocationPermission(),
                    strings = strings,
                    onQueryChange = weatherViewModel::updateSearchQuery,
                    onSelectLocation = weatherViewModel::selectLocation,
                    onToggleFavorite = weatherViewModel::toggleFavorite,
                    onDetectGps = {
                        weatherViewModel.detectGpsLocation {
                            showLocationSearch = false
                        }
                    },
                    onDismiss = { showLocationSearch = false }
                )
            }

            if (showStormMonitor) {
                val activeBundle = (weatherState as? WeatherUiState.Success)?.bundle
                AlertsMonitoringSheet(
                    bundle = activeBundle,
                    alerts = alerts,
                    strings = strings,
                    onDismiss = { showStormMonitor = false }
                )
            }

            if (showNoticesSheet) {
                NoticesMessagesSheet(
                    isSignedIn = currentUser != null,
                    isSigningIn = isSigningIn,
                    isAdmin = isAdmin,
                    userProfile = userProfile,
                    announcementsState = announcementsState,
                    messagesState = messagesState,
                    appUpdatesState = appUpdatesState,
                    strings = strings,
                    activeSpeechId = activeSpeechId,
                    isSpeaking = isSpeaking,
                    onSignInClick = onSignInClick,
                    onSpeakToggle = speakToggle,
                    onDeleteAnnouncement = onDeleteAnnouncement,
                    onOpenUpdateUrl = openExternalUpdateUrl,
                    onDismiss = { showNoticesSheet = false }
                )
            }

            if (showUserGuideSheet) {
                UserGuideSheet(
                    strings = strings,
                    activeSpeechId = activeSpeechId,
                    isSpeaking = isSpeaking,
                    onSpeakToggle = speakToggle,
                    onDismiss = { showUserGuideSheet = false }
                )
            }

            if (showPrivacyPolicySheet) {
                PrivacyPolicySheet(
                    strings = strings,
                    activeSpeechId = activeSpeechId,
                    isSpeaking = isSpeaking,
                    onSpeakToggle = speakToggle,
                    onDismiss = { showPrivacyPolicySheet = false }
                )
            }

            if (showAboutUsSheet) {
                AboutUsSheet(
                    strings = strings,
                    onOpenPrivacyPolicy = { showPrivacyPolicySheet = true },
                    onDismiss = { showAboutUsSheet = false }
                )
            }

            if (showAdminSheet && isAdmin && currentUser != null) {
                AdminDashboardSheet(
                    usersState = allUsersState,
                    appUpdatesState = appUpdatesState,
                    currentAdminUid = currentUser.uid,
                    actionFeedback = actionFeedback,
                    strings = strings,
                    onToggleUserEnabled = onToggleUserEnabled,
                    onPublishAnnouncement = onPublishAnnouncement,
                    onSendMessage = onSendMessage,
                    onPublishAppUpdate = onPublishAppUpdate,
                    onDeleteAppUpdate = onDeleteAppUpdate,
                    onClearFeedback = onClearAdminFeedback,
                    onDismiss = { showAdminSheet = false }
                )
            }

            // Instant Real-Time In-App Update Prompt whenever a newer AppUpdate is published
            val activePromptUpdate = latestAvailableUpdate
            if (AppUpdateHelper.shouldAutoPromptUpdate(activePromptUpdate, dismissedUpdateId) &&
                activePromptUpdate != null &&
                !isAdmin
            ) {
                AlertDialog(
                    onDismissRequest = {
                        if (!activePromptUpdate.mandatory) {
                            dismissedUpdateId = activePromptUpdate.id
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = strings.appUpdateAvailableTitle,
                            tint = Color(0xFFF59E0B)
                        )
                    },
                    title = {
                        Text(
                            text = "${strings.appUpdateAvailableTitle} • v${activePromptUpdate.versionName}",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        androidx.compose.foundation.layout.Column(
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.instantUpdateBannerNote,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = activePromptUpdate.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { openExternalUpdateUrl(activePromptUpdate.updateUrl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("instant_update_now_button")
                        ) {
                            Text(strings.instantUpdateNowButton)
                        }
                    },
                    dismissButton = {
                        if (!activePromptUpdate.mandatory) {
                            TextButton(
                                onClick = { dismissedUpdateId = activePromptUpdate.id },
                                modifier = Modifier.testTag("instant_update_later_button")
                            ) {
                                Text(strings.instantUpdateLaterButton)
                            }
                        }
                    }
                )
            }
        }
    }
}
