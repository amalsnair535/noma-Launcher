package com.freelauncher.app

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.freelauncher.app.ui.components.*
import com.freelauncher.app.ui.screens.*
import com.freelauncher.app.ui.theme.FreeLauncherTheme
import com.freelauncher.app.ui.theme.LauncherWallpaper
import com.freelauncher.app.ui.util.BiometricHelper
import com.freelauncher.app.ui.viewmodel.LauncherScreen
import com.freelauncher.app.ui.viewmodel.LauncherViewModel
import java.io.File
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { _ ->
            loadWeather()
        }

    fun requestLocationPermission() {
        try {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        } catch (t: Throwable) {
            android.util.Log.w("MainActivity", "Failed to launch location permission request", t)
        }
    }

    private fun loadWeather() {
        lifecycleScope.launch {
            try {
                val weatherService = com.freelauncher.app.data.service.WeatherService(applicationContext)
                val weather = weatherService.fetchCurrentWeather()
                if (weather != null) {
                    android.util.Log.d("MainActivity", "${weather.tempC}°C - ${weather.condition}")
                } else {
                    android.util.Log.d("MainActivity", "Weather unavailable")
                }
            } catch (t: Throwable) {
                android.util.Log.w("MainActivity", "Error loading weather", t)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Configure for high refresh rate performance on supported devices
        window.attributes.preferredRefreshRate = 0f // Let the system choose the best rate, typically highest for foreground apps

        // Hide Status Bar for immersive minimal launcher experience
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.hide(WindowInsetsCompat.Type.statusBars())
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val scribbleState by viewModel.scribbleSearchState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(state.showWeatherBatteryGlance) {
                if (state.showWeatherBatteryGlance) {
                    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (!hasCoarse && !hasFine) {
                        requestLocationPermission()
                    }
                }
            }

            // Force Activity orientation when Landscape Mode setting is toggled
            LaunchedEffect(state.enableLandscapeMode) {
                this@MainActivity.requestedOrientation = if (state.enableLandscapeMode) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_USER
                }
            }

            // Memoized event handlers to prevent unnecessary recompositions of sheets/screens
            val onNavigate = remember { { screen: LauncherScreen ->
                if (screen == LauncherScreen.ALL_APPS) {
                    viewModel.requestAccessToAllApps()
                } else {
                    viewModel.navigateTo(screen)
                }
            } }
            val onOpenSettings = remember { { viewModel.setSettingsSheetVisible(true) } }
            val onClockStyleChanged = remember { { style: ClockStyle -> viewModel.setClockStyle(style) } }
            val onTimeCardOffsetChanged = remember { { x: Float, y: Float -> viewModel.setTimeCardOffset(x, y) } }
            val onResetTimeCardOffset = remember { { viewModel.resetTimeCardOffset() } }
            val onTimeCardScaleChanged = remember { { scale: Float -> viewModel.setTimeCardScale(scale) } }
            val onClockEditModeToggled = remember { { enabled: Boolean -> viewModel.setClockEditMode(enabled) } }
            
            val onLaunchApp = remember { { app: com.freelauncher.app.data.models.AppItem -> viewModel.launchApp(context, app) } }
            val onLongPressApp = remember { { app: com.freelauncher.app.data.models.AppItem -> viewModel.openPinDialog(app) } }
            val onToggleLock = remember { { 
                viewModel.togglePinnedOnlyLocked()
                Unit
            } }
            val onOpenMultiPin = remember { { viewModel.setMultiPinDialogVisible(true) } }
            val onClearLockFeedback = remember { { viewModel.clearPinnedLockFeedback() } }
            
            val onSearchQueryChange = remember { { query: String -> viewModel.setSearchQuery(query) } }
            val onOpenCategoryManager = remember { { viewModel.setCategoryManagerSheetVisible(true) } }
            val onOpenAddCategory = remember { { viewModel.setAddCategoryDialogVisible(true) } }
            
            val onOpenArticle = remember { { url: String -> viewModel.openWebUrl(context, url) } }
            val onManualRefresh = remember { { viewModel.syncFeeds() } }
            val onOpenRssManager = remember { { viewModel.setRssManagerVisible(true) } }

            val onSetAppCategory = remember { { pkg: String, catId: String -> viewModel.setAppCategory(pkg, catId) } }
            val onOpenWallpaperPicker = remember { { viewModel.setWallpaperPickerVisible(true) } }
            val onSelectWallpaper = remember { { id: String -> viewModel.setWallpaper(id) } }
            val saveCustomWallpaper = remember { { uri: android.net.Uri -> viewModel.saveCustomWallpaperFromUri(uri) } }
            val removeCustomWallpaper = remember { { viewModel.removeCustomWallpaper() } }
            val setWallpaperDim = remember { { dim: Float -> viewModel.setWallpaperDim(dim) } }
            val onOpenCreator = remember { { viewModel.setAtmosphericCreatorVisible(true) } }
            val onDeleteTheme = remember { { id: String -> viewModel.deleteAtmosphericTheme(id) } }

            val isSystemWallpaper = state.wallpaperId == "system_wallpaper"
            val isCustomActive = (state.wallpaperId == "custom_gallery") && !state.customWallpaperUri.isNullOrBlank()
            val currentWallpaper = remember(state.wallpaperId, state.customWallpapers) {
                state.customWallpapers.find { it.id == state.wallpaperId }
                    ?: LauncherWallpaper.getById(state.wallpaperId)
            }

            // Dynamic Window Flags for Live System Wallpaper from Settings / Gallery
            LaunchedEffect(isSystemWallpaper) {
                if (isSystemWallpaper) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                }
            }

            // Listen for system wallpaper changes (from Gallery or Settings)
            DisposableEffect(Unit) {
                @Suppress("DEPRECATION")
                val wallpaperReceiver = object : android.content.BroadcastReceiver() {
                    override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
                        if (intent?.action == android.content.Intent.ACTION_WALLPAPER_CHANGED) {
                            viewModel.refreshApps()
                        }
                    }
                }
                @Suppress("DEPRECATION")
                val filter = android.content.IntentFilter(android.content.Intent.ACTION_WALLPAPER_CHANGED)
                try {
                    ContextCompat.registerReceiver(
                        this@MainActivity,
                        wallpaperReceiver,
                        filter,
                        ContextCompat.RECEIVER_EXPORTED
                    )
                } catch (_: Exception) {}

                onDispose {
                    try {
                        unregisterReceiver(wallpaperReceiver)
                    } catch (_: Exception) {}
                }
            }

            FreeLauncherTheme(
                themeMode = state.themeMode,
                launcherFont = state.fontFamily,
            ) {
                // Outer Fullscreen Canvas with Dynamic Background Wallpaper & Dim Scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isSystemWallpaper) Color.Transparent else MaterialTheme.colorScheme.background),
                ) {
                    // Biometric Authentication Handler (Direct System Prompt)
                    LaunchedEffect(state.pendingBiometricUnlock, state.biometricAuthTrigger) {
                        if (state.pendingBiometricUnlock) {
                            if (BiometricHelper.isBiometricAvailable(this@MainActivity)) {
                                BiometricHelper.authenticate(
                                    activity = this@MainActivity,
                                    title = "Authentication Required",
                                    subtitle = "Use fingerprint or screen lock to verify identity",
                                    onSuccess = {
                                        viewModel.unlockAllApps()
                                    },
                                    onError = {
                                        viewModel.onBiometricPromptHandled()
                                    }
                                )
                            } else {
                                viewModel.unlockAllApps() // Fallback if suddenly unavailable
                            }
                        }
                    }
                    // Wallpaper Layer
                    if (isSystemWallpaper) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Transparent),
                        )
                    } else if (isCustomActive) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(File(state.customWallpaperUri!!))
                                .memoryCacheKey(state.customWallpaperUri!!)
                                .diskCacheKey(state.customWallpaperUri!!)
                                .build(),
                            contentDescription = "Device Wallpaper",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (currentWallpaper.drawableResId != null) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(currentWallpaper.drawableResId),
                            contentDescription = currentWallpaper.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(currentWallpaper.brush),
                        )
                    }

                    // Scrim Dim overlay for ultra-crisp readable typography
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = state.wallpaperDim)),
                    )

                    // Navigation and Screen switcher
                    AnimatedContent(
                        targetState = state.currentScreen,
                        transitionSpec = {
                            val animSpec = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 180, easing = FastOutSlowInEasing)
                            val fadeSpec = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)

                            when {
                                // Horizontal: Navigating to TIME_AWAY (Left screen)
                                targetState == LauncherScreen.TIME_AWAY ->
                                    (slideInHorizontally(animSpec) { -it } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutHorizontally(animSpec) { it } + fadeOut(fadeSpec))

                                // Horizontal: Returning from TIME_AWAY to Home (moving right)
                                initialState == LauncherScreen.TIME_AWAY ->
                                    (slideInHorizontally(animSpec) { it } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutHorizontally(animSpec) { -it } + fadeOut(fadeSpec))

                                // Horizontal: Navigating to RSS_FEED (Right screen)
                                targetState == LauncherScreen.RSS_FEED ->
                                    (slideInHorizontally(animSpec) { it } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutHorizontally(animSpec) { -it } + fadeOut(fadeSpec))

                                // Horizontal: Returning from RSS_FEED to Home (moving left)
                                initialState == LauncherScreen.RSS_FEED ->
                                    (slideInHorizontally(animSpec) { -it } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutHorizontally(animSpec) { it } + fadeOut(fadeSpec))

                                // Vertical: Navigating to ALL_APPS
                                targetState == LauncherScreen.ALL_APPS ->
                                    (slideInVertically(animSpec) { it } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutVertically(animSpec) { -it / 3 } + fadeOut(fadeSpec))

                                // Vertical: Returning from ALL_APPS
                                initialState == LauncherScreen.ALL_APPS ->
                                    (slideInVertically(animSpec) { -it / 3 } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutVertically(animSpec) { it } + fadeOut(fadeSpec))

                                // Vertical: Navigating to SIX_APPS
                                targetState == LauncherScreen.SIX_APPS ->
                                    (slideInVertically(animSpec) { it } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutVertically(animSpec) { -it / 3 } + fadeOut(fadeSpec))

                                // Vertical: Returning from SIX_APPS
                                initialState == LauncherScreen.SIX_APPS ->
                                    (slideInVertically(animSpec) { -it / 3 } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutVertically(animSpec) { it } + fadeOut(fadeSpec))

                                else ->
                                    (fadeIn(fadeSpec)).togetherWith(fadeOut(fadeSpec))
                            }
                        },
                        label = "screen_navigation_animation",
                        modifier = Modifier.fillMaxSize(),
                    ) { targetScreen ->
                        when (targetScreen) {
                            LauncherScreen.HOME -> {
                                HomeScreen(
                                    state = state,
                                    currentTimeFlow = viewModel.currentTime,
                                    onNavigate = onNavigate,
                                    onOpenSettings = onOpenSettings,
                                    scribbleState = scribbleState,
                                    onScribbleStrokeStarted = { pt -> viewModel.onScribbleStrokeStarted(pt) },
                                    onScribbleStrokeUpdated = { pt -> viewModel.onScribbleStrokeUpdated(pt) },
                                    onScribbleStrokeCompleted = { points, action, recognizer ->
                                        viewModel.onScribbleStrokeCompleted(points, action, recognizer)
                                    },
                                    onClearScribble = { viewModel.clearScribbleSearch() },
                                    onBackspaceScribble = { viewModel.onBackspaceScribble() },
                                    onLaunchApp = onLaunchApp,
                                    onLongPressApp = onLongPressApp,
                                    onOpenSearch = { viewModel.openSearchFromHome() },
                                    onOpenSearchWithQuery = { query -> viewModel.openSearchWithQuery(query) },
                                    onOpenDialer = { viewModel.openDialerApp(context) },
                                    onOpenClock = { viewModel.openClockApp(context) },
                                    onOpenCalendar = { viewModel.openCalendarApp(context) },
                                    onClockStyleChanged = onClockStyleChanged,
                                    onTimeCardOffsetChanged = onTimeCardOffsetChanged,
                                    onResetTimeCardOffset = onResetTimeCardOffset,
                                    onTimeCardScaleChanged = onTimeCardScaleChanged,
                                    onClockEditModeToggled = { onClockEditModeToggled(it) },
                                    onToggleUltraFocus = { onToggleLock() },
                                    onOpenMusicPlayer = { viewModel.setShowMusicPlayerOverlay(true) },
                                    onTogglePlayPause = { viewModel.toggleMediaPlayPause() },
                                    onSkipNext = { viewModel.skipMediaNext() },
                                    onSkipPrevious = { viewModel.skipMediaPrevious() },
                                    onDismissMusicPlayer = { viewModel.setShowMusicPlayerOverlay(false) },
                                    onDoubleTapLock = { viewModel.triggerDoubleTapLock(context) },
                                    onToggleDayHourMinuteStyle = { viewModel.cycleDayHourMinuteStyle() },
                                    onShortcut1OffsetChanged = { x, y -> viewModel.setShortcut1Offset(x, y) },
                                    onShortcut2OffsetChanged = { x, y -> viewModel.setShortcut2Offset(x, y) },
                                    onResetShortcutOffsets = { viewModel.resetShortcutOffsets() },
                                    iconPackManager = viewModel.iconPackManager
                                )
                            }
                            LauncherScreen.SIX_APPS -> {
                                SixAppsView(
                                    state = state,
                                    currentTimeFlow = viewModel.currentTime,
                                    onLaunchApp = onLaunchApp,
                                    onLongPressApp = onLongPressApp,
                                    onNavigate = onNavigate,
                                    onToggleLock = onToggleLock,
                                    onOpenMultiPin = onOpenMultiPin,
                                    onOpenRearrangePinned = { viewModel.setRearrangePinnedDialogVisible(true) },
                                    onClearLockFeedback = onClearLockFeedback,
                                    onToggleUltraFocus = { onToggleLock() },
                                    iconPackManager = viewModel.iconPackManager
                                )
                            }
                            LauncherScreen.ALL_APPS -> {
                                AllAppsScreen(
                                    state = state,
                                    onLaunchApp = onLaunchApp,
                                    onLongPressApp = onLongPressApp,
                                    onNavigate = onNavigate,
                                    onSearchQueryChange = onSearchQueryChange,
                                    iconPackManager = viewModel.iconPackManager
                                )
                            }
                            LauncherScreen.RSS_FEED -> {
                                RssFeedScreen(
                                    state = state,
                                    onNavigate = onNavigate,
                                    onOpenArticle = onOpenArticle,
                                    onManualRefresh = onManualRefresh,
                                    onOpenAddFeedDialog = onOpenRssManager,
                                    onOpenSettings = onOpenSettings,
                                )
                            }
                            LauncherScreen.TIME_AWAY -> {
                                TimeAwayScreen(
                                    state = state,
                                    onNavigate = onNavigate,
                                    onOpenUsageSettings = { viewModel.openUsageAccessSettings(context) },
                                )
                            }
                        }
                    }

                    // Dialog 1.5: Multi-App Selection Dialog
                    if (state.showMultiPinDialog) {
                        MultiAppPinDialog(
                            installedApps = state.installedApps,
                            initiallyPinnedIds = state.pinnedApps.map { it.id },
                            onDismiss = { viewModel.setMultiPinDialogVisible(false) },
                            onConfirm = { ids ->
                                viewModel.updatePinnedApps(ids)
                                viewModel.setMultiPinDialogVisible(false)
                            }
                        )
                    }

                    // Dialog 1.7: Rearrange Pinned Apps Dialog
                    if (state.showRearrangePinnedDialog) {
                        RearrangePinnedDialog(
                            pinnedApps = state.pinnedApps,
                            currentAlignment = state.sixAppsAlignment,
                            onSixAppsAlignmentChanged = { viewModel.setSixAppsAlignment(it) },
                            onMoveUp = { viewModel.movePinnedAppUp(it) },
                            onMoveDown = { viewModel.movePinnedAppDown(it) },
                            onUnpin = { viewModel.unpinApp(it) },
                            onDismiss = { viewModel.setRearrangePinnedDialogVisible(false) }
                        )
                    }

                    // Dialog 1.6: Single App Pin & Category Customization Dialog
                    if (state.selectedAppForPinning != null) {
                        val selectedApp = state.selectedAppForPinning!!
                        PinAppDialog(
                            app = selectedApp,
                            isAlreadyPinned = selectedApp.isPinned,
                            pinnedCount = state.pinnedApps.size,
                            maxSlots = 6,
                            categories = state.categories,
                            appScale = state.allAppsScale,
                            onAppScaleChanged = { viewModel.setAllAppsScale(it) },
                            onUninstallApp = { app -> viewModel.uninstallApp(context, app) },
                            onAddCategory = { title -> viewModel.addCategory(title, selectedApp.packageName) },
                            allAppsAlignment = state.allAppsAlignment,
                            onAllAppsAlignmentChanged = { viewModel.setAllAppsAlignment(it) },
                            onDismiss = { viewModel.closePinDialog() },
                            onConfirmPin = { viewModel.pinApp(it) },
                            onConfirmUnpin = { viewModel.unpinApp(it) },
                            onSetCategory = onSetAppCategory
                        )
                    }

                    // Dialog 2: RSS Manager Dialog
                    if (state.showRssManagerDialog) {
                        RssManagerDialog(
                            feeds = state.feeds,
                            onAddFeed = { title, url -> viewModel.addFeed(title, url) },
                            onToggleFeed = { viewModel.toggleFeed(it) },
                            onDeleteFeed = { viewModel.deleteFeed(it) },
                            onManualRefresh = onManualRefresh,
                        ) { viewModel.setRssManagerVisible(visible = false) }
                    }

                    // Dialog 3: Add Custom Category Dialog
                    if (state.showAddCategoryDialog) {
                        AddCategoryDialog(
                            existingCategories = state.categories,
                            onDismiss = { viewModel.setAddCategoryDialogVisible(visible = false) },
                        ) { title ->
                            viewModel.addCategory(title)
                        }
                    }

                    // Sheet 1: Comprehensive Launcher Settings Sheet
                    if (state.showSettingsSheet) {
                        SettingsSheet(
                            currentClockStyle = state.clockStyle,
                            currentFont = state.fontFamily,
                            currentTheme = state.themeMode,
                            currentWallpaperId = state.wallpaperId,
                            customWallpaperUri = state.customWallpaperUri,
                            userWallpapers = state.customWallpapers,
                            showMonograms = state.showMonograms,
                            showGestureHints = state.showGestureHints,
                            showNewsFeed = state.showNewsFeed,
                            showTimeAway = state.showTimeAway,
                            showWeatherBatteryGlance = state.showWeatherBatteryGlance,
                            showDayHourMinuteWidget = state.showDayHourMinuteWidget,
                            dayHourMinuteStyle = state.dayHourMinuteStyle,
                            enableSwipeDownSearch = state.enableSwipeDownSearch,
                            enableScribbleSearch = state.enableScribbleSearch,
                            scribbleSpeedMs = state.scribbleSpeedMs,
                            enableMindfulPause = state.enableMindfulPause,
                            sixAppsScale = state.sixAppsScale,
                            temperatureUnit = state.temperatureUnit,
                            currentGreeting = state.customGreeting,
                            isBiometricLockEnabled = state.isBiometricLockEnabled,
                            lockMethod = state.lockMethod,
                            customPin = state.customPin,
                            onClockStyleChanged = onClockStyleChanged,
                            onFontChanged = { viewModel.setFontFamily(it) },
                            onThemeChanged = { viewModel.setThemeMode(it) },
                            onOpenWallpaperPicker = onOpenWallpaperPicker,
                            onMonogramsToggled = { viewModel.setShowMonograms(it) },
                            onGestureHintsToggled = { viewModel.setShowGestureHints(it) },
                            onSwipeDownSearchToggled = { viewModel.setSwipeDownSearchEnabled(it) },
                            onScribbleSearchToggled = { viewModel.setScribbleSearchEnabled(it) },
                            onScribbleSpeedChanged = { viewModel.setScribbleSpeedMs(it) },
                            onMindfulPauseToggled = { viewModel.setMindfulPauseEnabled(it) },
                            onSixAppsScaleChanged = { viewModel.setSixAppsScale(it) },
                            onNewsFeedToggled = { viewModel.setShowNewsFeed(it) },
                            onTimeAwayToggled = { viewModel.setShowTimeAway(it) },
                            onWeatherBatteryGlanceToggled = { viewModel.toggleWeatherBatteryGlance(it) },
                            onDayHourMinuteWidgetToggled = { viewModel.toggleDayHourMinuteWidget(it) },
                            onDayHourMinuteStyleChanged = { viewModel.setDayHourMinuteStyle(it) },
                            onTemperatureUnitChanged = { viewModel.setTemperatureUnit(it) },
                            onGreetingChanged = { viewModel.setCustomGreeting(it) },
                            onBiometricLockToggled = { viewModel.setBiometricLockEnabled(it) },
                            onLockMethodChanged = { viewModel.setLockMethod(it) },
                            onOpenSetPinDialog = { viewModel.setSetPinDialogVisible(true) },
                            onOpenCategoryManager = onOpenCategoryManager,
                            onOpenRssManager = onOpenRssManager,
                            onOpenOnboardingGuide = { viewModel.setOnboardingGuideVisible(true) },
                            onOpenAboutSheet = { viewModel.setAboutSheetVisible(true) },
                            onOpenBackupSheet = { viewModel.setBackupSheetVisible(true) },
                            isDefaultLauncher = state.isDefaultLauncher,
                            onOpenDefaultLauncherChooser = { viewModel.openDefaultLauncherChooser(this@MainActivity) },
                            onOpenBatteryOptimizationSettings = { viewModel.openBatteryOptimizationSettings(this@MainActivity) },
                            enableDoubleTapLock = state.enableDoubleTapLock,
                            isAccessibilityServiceActive = state.isAccessibilityServiceActive,
                            onDoubleTapLockToggled = { enabled -> viewModel.setDoubleTapLockEnabled(enabled, context) },
                            enableLandscapeMode = state.enableLandscapeMode,
                            onLandscapeModeToggled = { viewModel.setLandscapeModeEnabled(it) },
                            iconDisplayMode = state.iconDisplayMode,
                            selectedIconPackPackage = state.selectedIconPackPackage,
                            installedIconPacks = state.installedIconPacks,
                            minimalIconPackConfig = state.minimalIconPackConfig,
                            onIconDisplayModeChanged = { viewModel.setIconDisplayMode(it) },
                            onSelectedIconPackChanged = { viewModel.setSelectedIconPack(it) },
                            onOpenMinimalIconPackCreator = { viewModel.setShowMinimalIconPackCreator(true) },
                            hideEverythingOnHome = state.hideEverythingOnHome,
                            onHideEverythingOnHomeToggled = { viewModel.setHideEverythingOnHome(it) },
                            disableSixAppsView = state.disableSixAppsView,
                            onDisableSixAppsViewToggled = { viewModel.setDisableSixAppsView(it) },
                            homeCustomShortcut = state.homeCustomShortcut,
                            installedApps = state.installedApps,
                            iconPackManager = viewModel.iconPackManager,
                            onHomeCustomShortcutChanged = { viewModel.setHomeCustomShortcut(it) },
                        ) { viewModel.setSettingsSheetVisible(visible = false) }
                    }

                    // Minimal Icon Pack Creator Dialog
                    if (state.showMinimalIconPackCreator) {
                        MinimalIconPackCreatorDialog(
                            initialConfig = state.minimalIconPackConfig,
                            onDismiss = { viewModel.setShowMinimalIconPackCreator(false) },
                            onSaveConfig = { viewModel.saveMinimalIconPackConfig(it) },
                            iconPackManager = viewModel.iconPackManager
                        )
                    }

                    // About noma & Support Sheet
                    if (state.showAboutSheet) {
                        AboutSheet(
                            onOpenUrl = { url -> viewModel.openWebUrl(this@MainActivity, url) },
                            onCheckForUpdates = { viewModel.checkForUpdates(this@MainActivity) },
                            onDismiss = { viewModel.setAboutSheetVisible(false) }
                        )
                    }

                    // Mindful Pause Dialog
                    if (state.appPendingMindfulPause != null) {
                        MindfulPauseDialog(
                            app = state.appPendingMindfulPause!!,
                            onContinue = { viewModel.confirmMindfulPause(this@MainActivity) },
                            onCancel = { viewModel.cancelMindfulPause() }
                        )
                    }

                    // Set/Change 4-Digit PIN Dialog
                    if (state.showSetPinDialog) {
                        SetPinDialog(
                            existingPin = state.customPin,
                            onDismiss = { viewModel.setSetPinDialogVisible(false) },
                            onConfirmPin = { pin ->
                                viewModel.setCustomPin(pin)
                            }
                        )
                    }

                    // Backup & Restore Sheet
                    if (state.showBackupSheet) {
                        BackupRestoreSheet(
                            onExportBackupJson = { viewModel.exportBackupJson() },
                            onImportBackupJson = { json -> viewModel.importBackupJson(json) },
                            onDismiss = { viewModel.setBackupSheetVisible(false) }
                        )
                    }

                    // 4-Digit PIN Unlock Numpad Sheet
                    if (state.showPinUnlockSheet) {
                        PinUnlockSheet(
                            targetPin = state.customPin,
                            lockoutSeconds = state.pinLockoutSeconds,
                            onVerifyPin = { pin -> viewModel.verifyEnteredPin(pin) },
                            onPinCorrect = {
                                viewModel.unlockAllApps()
                            },
                            onSwitchToBiometric = {
                                viewModel.setPinUnlockSheetVisible(false)
                                viewModel.setLockMethod("biometric")
                                viewModel.requestAccessToAllApps()
                            },
                            onDismiss = {
                                viewModel.setPinUnlockSheetVisible(false)
                                viewModel.onBiometricPromptHandled()
                            }
                        )
                    }

                    // Onboarding & Gesture Guide Sheet
                    if (state.showOnboardingGuide) {
                        OnboardingSheet(
                            onSetDefaultLauncher = {
                                viewModel.openDefaultLauncherChooser(this@MainActivity)
                            },
                            onCompleteOnboarding = {
                                viewModel.completeOnboarding()
                            },
                            onDismiss = {
                                viewModel.completeOnboarding()
                            }
                        )
                    }

                    // AccessibilityService API Prominent Disclosure Dialog
                    if (state.showAccessibilityDisclosureDialog) {
                        com.freelauncher.app.ui.components.AccessibilityDisclosureDialog(
                            onDismiss = { viewModel.onAccessibilityConsentDeclined() },
                            onConfirmEnable = { viewModel.onAccessibilityConsentAgreed(this@MainActivity) }
                        )
                    }

                    // Sheet 2: Transparent Atmosphere & Wallpaper Selector
                    if (state.showWallpaperPicker) {
                        TransparentWallpaperSheet(
                            currentWallpaperId = state.wallpaperId,
                            customWallpaperUri = state.customWallpaperUri,
                            userWallpapers = state.customWallpapers,
                            wallpaperDim = state.wallpaperDim,
                            onSelectWallpaper = onSelectWallpaper,
                            onSelectCustomWallpaperUri = saveCustomWallpaper,
                            onRemoveCustomWallpaper = removeCustomWallpaper,
                            onWallpaperDimChange = setWallpaperDim,
                            onOpenCreator = onOpenCreator,
                            onDeleteTheme = onDeleteTheme,
                        ) { viewModel.setWallpaperPickerVisible(visible = false) }
                    }



                    // Atmospheric Theme Creator Dialog
                    if (state.showAtmosphericCreator) {
                        AtmosphericThemeCreatorDialog(
                            onSave = { name, colors, isDark ->
                                viewModel.saveAtmosphericTheme(name, colors, isDark)
                            },
                            onDismiss = { viewModel.setAtmosphericCreatorVisible(false) }
                        )
                    }

                    // Sheet 3: Full Category Manager & Restructuring Sheet
                    if (state.showCategoryManagerSheet) {
                        CategoryManagerSheet(
                            categories = state.categories,
                            installedApps = state.installedApps,
                            onAddCategory = { title ->
                                viewModel.addCategory(title)
                            },
                            onRenameCategory = { id, title ->
                                viewModel.renameCategory(id, title)
                            },
                            onDeleteCategory = { id ->
                                viewModel.deleteCategory(id)
                            },
                            onToggleCategoryVisibility = { id ->
                                viewModel.toggleCategoryVisibility(id)
                            },
                            onMoveCategoryUp = { id ->
                                viewModel.moveCategoryUp(id)
                            },
                            onMoveCategoryDown = { id ->
                                viewModel.moveCategoryDown(id)
                            },
                            onResetToDefaults = {
                                viewModel.resetCategoriesToDefault()
                            },
                        ) { viewModel.setCategoryManagerSheetVisible(visible = false) }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(android.content.Intent.CATEGORY_HOME) || intent.action == android.content.Intent.ACTION_MAIN) {
            viewModel.handleHomeButtonPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.hide(WindowInsetsCompat.Type.statusBars())
        viewModel.refreshApps(forceRefresh = true)
        viewModel.refreshDigitalWellbeingStats()
        viewModel.refreshAccessibilityState(this)
        viewModel.refreshDefaultLauncherStatus(this)
    }
}
