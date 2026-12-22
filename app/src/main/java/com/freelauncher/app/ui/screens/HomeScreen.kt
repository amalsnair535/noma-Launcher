package com.freelauncher.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freelauncher.app.data.models.AppItem
import com.freelauncher.app.data.models.HomeLayoutStyle
import com.freelauncher.app.data.service.IconPackManager
import com.freelauncher.app.data.service.ScribbleRecognizer
import com.freelauncher.app.ui.components.ClockStyle
import com.freelauncher.app.ui.components.MinimalistClock
import com.freelauncher.app.ui.components.ScribbleSearchOverlay
import com.freelauncher.app.ui.components.getContextualGreeting
import com.freelauncher.app.ui.util.DateTimeUtils
import com.freelauncher.app.ui.util.GesturalAction
import com.freelauncher.app.ui.util.LauncherHaptics
import com.freelauncher.app.ui.util.ScribblePoint
import com.freelauncher.app.ui.util.ScribbleSearchState
import com.freelauncher.app.ui.util.scribbleInputHandler
import com.freelauncher.app.ui.viewmodel.LauncherScreen
import com.freelauncher.app.ui.viewmodel.LauncherUiState
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: LauncherUiState,
    currentTimeFlow: kotlinx.coroutines.flow.StateFlow<Date>,
    onNavigate: (LauncherScreen) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    scribbleState: ScribbleSearchState = ScribbleSearchState(),
    onScribbleStrokeStarted: (ScribblePoint) -> Unit = {},
    onScribbleStrokeUpdated: (ScribblePoint) -> Unit = {},
    onScribbleStrokeCompleted: (List<ScribblePoint>, GesturalAction, ScribbleRecognizer) -> Unit = { _, _, _ -> },
    onClearScribble: () -> Unit = {},
    onBackspaceScribble: () -> Unit = {},
    onLaunchApp: (AppItem) -> Unit = {},
    onLongPressApp: (AppItem) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenSearchWithQuery: (String) -> Unit = {},
    onOpenDialer: () -> Unit = {},
    onOpenClock: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onClockStyleChanged: (ClockStyle) -> Unit = {},
    onTimeCardOffsetChanged: (Float, Float) -> Unit = { _, _ -> },
    onResetTimeCardOffset: () -> Unit = {},
    onTimeCardScaleChanged: (Float) -> Unit = {},
    onClockEditModeToggled: (Boolean) -> Unit = {},
    onToggleUltraFocus: () -> Unit = {},
    onOpenMusicPlayer: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    onDismissMusicPlayer: () -> Unit = {},
    onDoubleTapLock: () -> Unit = {},
    iconPackManager: IconPackManager? = null
) {
    BackHandler(enabled = true) {
        if (state.isClockEditMode) {
            onClockEditModeToggled(false)
        } else if (scribbleState.isActive) {
            onClearScribble()
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    // On-Device ML Kit Scribble Recognizer Setup
    val scribbleRecognizer = remember(context) { ScribbleRecognizer(context) }
    DisposableEffect(scribbleRecognizer) {
        onDispose { scribbleRecognizer.close() }
    }

    var lastScribbleTime by remember { mutableLongStateOf(0L) }

    val dateText by produceState(
        initialValue = DateTimeUtils.format(Calendar.getInstance().time, DateTimeUtils.Patterns.DATE_EEEE_MMMM_D),
        currentTimeFlow
    ) {
        currentTimeFlow.collect { time ->
            value = DateTimeUtils.format(time, DateTimeUtils.Patterns.DATE_EEEE_MMMM_D)
        }
    }
    
    val greetingText by produceState(
        initialValue = if (state.customGreeting == "auto") getContextualGreeting(Calendar.getInstance()) else state.customGreeting,
        currentTimeFlow, state.customGreeting
    ) {
        if (state.customGreeting == "auto") {
            currentTimeFlow.collect { timeVal ->
                value = getContextualGreeting(Calendar.getInstance().apply { time = timeVal })
            }
        } else {
            value = state.customGreeting
        }
    }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    // Realtime draggable coordinates for the Time Card
    var localOffsetX by remember(state.timeCardOffsetX) { mutableFloatStateOf(state.timeCardOffsetX) }
    var localOffsetY by remember(state.timeCardOffsetY) { mutableFloatStateOf(state.timeCardOffsetY) }
    var isDraggingCard by remember { mutableStateOf(value = false) }

    // Clock swipe tracking in Edit Mode (Style carousel)
    var clockSwipeAccumulator by remember { mutableFloatStateOf(0f) }
    val allClockStyles = remember { ClockStyle.entries.toList() }
    val currentStyleIndex = allClockStyles.indexOf(state.clockStyle).coerceAtLeast(0)
    val latestStyleIndex by rememberUpdatedState(currentStyleIndex)

    val isEditMode = state.isClockEditMode
    val rawClockAnimScale by animateFloatAsState(
        targetValue = state.timeCardScale * (if (isDraggingCard) 1.06f else if (isEditMode) 1.02f else 1f),
        animationSpec = spring(),
        label = "clock_edit_scale",
    )
    val clockAnimScale = if (isLandscape) rawClockAnimScale.coerceAtMost(0.85f) else rawClockAnimScale

    // Active edit tab state in edit mode (0: Style, 1: Resize)
    var editTab by remember { mutableIntStateOf(0) }

    // Request high refresh rate for smooth transitions when this screen is active
    val currentView = LocalView.current
    SideEffect {
        if (android.os.Build.VERSION.SDK_INT >= 35) { // Android 15+
            try {
                currentView.requestedFrameRate = 120f
            } catch (_: Exception) { /* Fallback */ }
        }
    }

    val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
    val screenWidthPx = windowInfo.containerSize.width.toFloat()

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .pointerInput(isEditMode, scribbleState.isActive) {
                detectTapGestures(
                    onTap = {
                        if (isEditMode) {
                            onClockEditModeToggled(false)
                        } else if (scribbleState.isActive) {
                            onClearScribble()
                        }
                    },
                    onDoubleTap = {
                        if (!isEditMode && !scribbleState.isActive && state.enableDoubleTapLock) {
                            onDoubleTapLock()
                        }
                    },
                    onLongPress = {
                        val now = System.currentTimeMillis()
                        val isDrawingOrRecent = scribbleState.isDrawing || scribbleState.isActive || (now - lastScribbleTime < 800L)
                        if (!isEditMode && !isDrawingOrRecent) {
                            onOpenSettings()
                        }
                    }
                )
            }
            .scribbleInputHandler(
                enabled = !isEditMode,
                screenWidthPx = screenWidthPx,
                isResultViewActive = scribbleState.isActive,
                onStrokeStarted = { pt ->
                    if (state.enableScribbleSearch) {
                        lastScribbleTime = System.currentTimeMillis()
                        onScribbleStrokeStarted(pt)
                    }
                },
                onStrokeUpdated = { pt ->
                    if (state.enableScribbleSearch) {
                        lastScribbleTime = System.currentTimeMillis()
                        onScribbleStrokeUpdated(pt)
                    }
                },
                onStrokeCompleted = { completedPoints, action ->
                    lastScribbleTime = System.currentTimeMillis()
                    if (completedPoints.isNotEmpty()) {
                        when (action) {
                            GesturalAction.SWIPE_UP -> {
                                onClearScribble()
                                onNavigate(LauncherScreen.SIX_APPS)
                            }
                            GesturalAction.SWIPE_DOWN -> {
                                onClearScribble()
                                if (state.enableSwipeDownSearch) onOpenSearch()
                            }
                            GesturalAction.SWIPE_LEFT -> {
                                if (scribbleState.isActive) {
                                    onBackspaceScribble()
                                } else if (state.enableScribbleSearch) {
                                    onScribbleStrokeCompleted(completedPoints, GesturalAction.HANDWRITING_STROKE, scribbleRecognizer)
                                } else {
                                    onClearScribble()
                                }
                            }
                            GesturalAction.SWIPE_RIGHT -> {
                                if (state.enableScribbleSearch) {
                                    onScribbleStrokeCompleted(completedPoints, GesturalAction.HANDWRITING_STROKE, scribbleRecognizer)
                                } else {
                                    onClearScribble()
                                }
                            }
                            GesturalAction.HANDWRITING_STROKE -> {
                                if (state.enableScribbleSearch) {
                                    onScribbleStrokeCompleted(completedPoints, action, scribbleRecognizer)
                                } else {
                                    onClearScribble()
                                }
                            }
                            GesturalAction.NONE -> {
                                onClearScribble()
                            }
                        }
                    } else if (scribbleState.isActive) {
                        when (action) {
                            GesturalAction.SWIPE_UP,
                            GesturalAction.SWIPE_DOWN,
                            GesturalAction.SWIPE_LEFT,
                            GesturalAction.SWIPE_RIGHT -> {
                                LauncherHaptics.playClick(context)
                                onClearScribble()
                            }
                            else -> { /* List scroll or tap inside results */ }
                        }
                    } else {
                        onClearScribble()
                    }
                }
            )
            .testTag("home_screen_root")
    ) {
        // Top Edit Mode Header Badge & Drag Indicator
        if (isEditMode) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .testTag("clock_edit_mode_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenWith,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "DRAG TO MOVE • CUSTOMIZE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Main Home Layout Content Container
        if ((!state.hideEverythingOnHome && !scribbleState.isActive) || isEditMode) {
            if (!isEditMode && state.homeLayoutStyle == HomeLayoutStyle.AMBIENT) {
                com.freelauncher.app.ui.components.AmbientHomeLayout(
                    state = state,
                    currentTimeFlow = currentTimeFlow,
                    greetingText = greetingText,
                    onOpenClock = onOpenClock
                )
            } else {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset {
                        IntOffset(localOffsetX.roundToInt(), localOffsetY.roundToInt())
                    }
                    .pointerInput(isEditMode) {
                        if (isEditMode) {
                            detectDragGestures(
                                onDragStart = {
                                    isDraggingCard = true
                                },
                                onDragEnd = {
                                    isDraggingCard = false
                                    onTimeCardOffsetChanged(localOffsetX, localOffsetY)
                                },
                                onDragCancel = {
                                    isDraggingCard = false
                                    onTimeCardOffsetChanged(localOffsetX, localOffsetY)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                localOffsetX += dragAmount.x
                                localOffsetY += dragAmount.y
                            }
                        }
                    }
                    .testTag("time_card_moveable_container")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .wrapContentSize()
                        .padding(horizontal = 12.dp)
                ) {
                    // Interactive Clock Card
                    Box(
                        modifier = Modifier
                            .scale(clockAnimScale)
                            .clip(RoundedCornerShape(28.dp))
                            .then(
                                if (isEditMode) {
                                    Modifier
                                        .background(
                                            if (isDraggingCard)
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            else
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        )
                                        .border(
                                            if (isDraggingCard) 2.5.dp else 1.5.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(28.dp)
                                        )
                                        .padding(vertical = 16.dp, horizontal = 18.dp)
                                } else {
                                    Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                                }
                            )
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        clockSwipeAccumulator = 0f
                                    },
                                    onDragEnd = {
                                        val swipeThreshold = 50f
                                            if (clockSwipeAccumulator < -swipeThreshold) {
                                                val nextIndex = (latestStyleIndex + 1) % allClockStyles.size
                                                val targetStyle = allClockStyles[nextIndex]
                                                onClockStyleChanged(targetStyle)
                                            } else if (clockSwipeAccumulator > swipeThreshold) {
                                                val prevIndex = if ((latestStyleIndex - 1) < 0) allClockStyles.size - 1 else latestStyleIndex - 1
                                                val targetStyle = allClockStyles[prevIndex]
                                                onClockStyleChanged(targetStyle)
                                            }
                                            clockSwipeAccumulator = 0f
                                        }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        clockSwipeAccumulator += dragAmount
                                    }
                            }
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (!isEditMode) {
                                        onOpenClock()
                                    }
                                },
                                onLongClick = {
                                    onClockEditModeToggled(true)
                                }
                            )
                            .testTag("minimalist_clock_container"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            MinimalistClock(
                                timeFlow = currentTimeFlow,
                                clockStyle = state.clockStyle,
                                modifier = Modifier.testTag("minimalist_clock")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Date
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp,
                            shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 2f), blurRadius = 6f)
                        ),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.95f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .scale(clockAnimScale.coerceAtMost(1.2f))
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (!isEditMode) {
                                    onOpenCalendar()
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("home_date_text")
                    )

                    // Weather & Battery Glance Button (Refined Translucent Pill)
                    if (state.showWeatherBatteryGlance) {
                        val batteryStr = if (state.isBatteryCharging) "⚡ ${state.batteryLevel}%" else "${state.batteryLevel}%"
                        val weatherPart = state.weatherText ?: if (state.temperatureUnit == "C") "22°C Clear" else "72°F Clear"
                        val glanceText = "$weatherPart • $batteryStr"

                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = {
                                LauncherHaptics.playClick(context)
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                            border = androidx.compose.foundation.BorderStroke(
                                0.75.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                            ),
                            modifier = Modifier
                                .scale(clockAnimScale.coerceAtMost(1.15f))
                                .testTag("home_weather_battery_glance")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = glanceText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 0.6.sp,
                                        fontSize = 12.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.90f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Quick Action Icons Row: Configurable Shortcut & Dialer Icon (Refined Glassmorphism Buttons)
                    if (!isEditMode) {
                        val whatsappApp = remember(state.installedApps) {
                            state.installedApps.find { it.packageName == "com.whatsapp" || it.packageName == "com.whatsapp.w4b" || it.label.equals("whatsapp", ignoreCase = true) }
                        }
                        val cameraApp = remember(state.installedApps) {
                            state.installedApps.find { it.packageName.contains("camera") || it.label.equals("camera", ignoreCase = true) }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .scale(clockAnimScale.coerceAtMost(1.1f))
                                .padding(vertical = 4.dp)
                        ) {
                            // Configurable Shortcut Icon Button (Music / WhatsApp / Camera / Search)
                            Surface(
                                onClick = {
                                    LauncherHaptics.playClick(context)
                                    when (state.homeCustomShortcut) {
                                        "music" -> onOpenMusicPlayer()
                                        "search" -> onOpenSearch()
                                        "whatsapp" -> {
                                            if (whatsappApp != null) {
                                                onLaunchApp(whatsappApp)
                                            } else {
                                                try {
                                                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://api.whatsapp.com")).apply {
                                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    context.startActivity(intent)
                                                } catch (_: Exception) {
                                                    onOpenSearch()
                                                }
                                            }
                                        }
                                        "camera" -> {
                                            if (cameraApp != null) {
                                                onLaunchApp(cameraApp)
                                            } else {
                                                try {
                                                    val intent = android.content.Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    context.startActivity(intent)
                                                } catch (_: Exception) {
                                                    onOpenSearch()
                                                }
                                            }
                                        }
                                        else -> onOpenMusicPlayer()
                                    }
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = androidx.compose.foundation.BorderStroke(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                                ),
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("home_custom_shortcut_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (state.homeCustomShortcut) {
                                        "music" -> Icon(
                                            imageVector = Icons.Outlined.MusicNote,
                                            contentDescription = "Music Shortcut",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        "search" -> Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search Lens",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        "whatsapp" -> Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                                            contentDescription = "WhatsApp Shortcut",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        "camera" -> Icon(
                                            imageVector = Icons.Outlined.CameraAlt,
                                            contentDescription = "Camera Shortcut",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        else -> Icon(
                                            imageVector = Icons.Outlined.MusicNote,
                                            contentDescription = "Music Shortcut",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Dialer Icon Button
                            Surface(
                                onClick = {
                                    LauncherHaptics.playClick(context)
                                    onOpenDialer()
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = androidx.compose.foundation.BorderStroke(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                                ),
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("home_dialer_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Call,
                                        contentDescription = "Open Dialer",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Contextual Greeting
                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.2.sp,
                            fontSize = 14.5.sp,
                            shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 2f), blurRadius = 6f)
                        ),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .scale(clockAnimScale.coerceAtMost(1.15f))
                            .testTag("contextual_greeting_text")
                    )

                    // Phone-Free Today Time Indicator
                    if (state.showTimeAway && state.hasUsagePermission && state.timeAwayStats != null) {
                        val todayMins = state.timeAwayStats.todayPhoneFreeMinutes
                        val hrs = todayMins / 60
                        val mins = todayMins % 60
                        val timeFormatted = if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$timeFormatted phone-free today",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.5.sp,
                                shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 2f), blurRadius = 6f)
                            ),
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .scale(clockAnimScale.coerceAtMost(1.1f))
                                .testTag("home_phone_free_today_text")
                        )
                    }
                }
            }
            }
        }

        // Clock & Time Card Edit Overlay Panel at Bottom
        if (isEditMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("time_card_editor_panel"),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                tonalElevation = 6.dp,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = editTab,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {}
                    ) {
                        Tab(
                            selected = editTab == 0,
                            onClick = { editTab = 0 },
                            text = { Text("Style", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)) }
                        )
                        Tab(
                            selected = editTab == 1,
                            onClick = { editTab = 1 },
                            text = { Text("Resize", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)) }
                        )
                    }

                    when (editTab) {
                        0 -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            val prevIndex = if ((latestStyleIndex - 1) < 0) allClockStyles.size - 1 else latestStyleIndex - 1
                                            onClockStyleChanged(allClockStyles[prevIndex])
                                        }
                                    ) {
                                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Style")
                                    }
                                    Text(
                                        text = "${state.clockStyle.displayName} (${latestStyleIndex + 1}/${allClockStyles.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    IconButton(
                                        onClick = {
                                            val nextIndex = (latestStyleIndex + 1) % allClockStyles.size
                                            onClockStyleChanged(allClockStyles[nextIndex])
                                        }
                                    ) {
                                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Style")
                                    }
                                }
                                Text(
                                    text = "Swipe horizontally on the clock or use arrows to change style",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        1 -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val sizePresets = listOf(
                                        "75%" to 0.75f,
                                        "100%" to 1.0f,
                                        "125%" to 1.25f,
                                        "150%" to 1.5f
                                    )
                                    sizePresets.forEach { (label, scale) ->
                                        val isSelected = abs(state.timeCardScale - scale) < 0.05f
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onTimeCardScaleChanged(scale) },
                                            label = { Text(label, fontSize = 12.sp) },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Scale:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Slider(
                                        value = state.timeCardScale,
                                        onValueChange = { onTimeCardScaleChanged(it) },
                                        valueRange = 0.6f..1.6f,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${(state.timeCardScale * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(44.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Touch & drag clock to place anywhere",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontSize = 11.sp
                                    )
                                    TextButton(
                                        onClick = {
                                            localOffsetX = 0f
                                            localOffsetY = 0f
                                            onResetTimeCardOffset()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Center Card", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onClockEditModeToggled(false) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("exit_clock_edit_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Apply & Save Setup", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // 5. Dedicated Home Screen Scribble Search Result Screen & Ink Canvas
        if (!isEditMode && state.enableScribbleSearch) {
            ScribbleSearchOverlay(
                strokes = scribbleState.strokes,
                currentStroke = scribbleState.currentStroke,
                recognizedText = scribbleState.recognizedQuery,
                matchingApps = scribbleState.matchingApps,
                isRecognizing = scribbleState.isRecognizing,
                onLaunchApp = { app ->
                    onClearScribble()
                    onLaunchApp(app)
                },
                onLongPressApp = { app ->
                    onClearScribble()
                    onLongPressApp(app)
                },
                onClearScribble = onClearScribble,
                iconPackManager = iconPackManager,
                appDrawerStyle = state.appDrawerStyle,
                showMonograms = state.showMonograms,
                iconDisplayMode = state.iconDisplayMode,
                selectedIconPackPackage = state.selectedIconPackPackage,
                minimalConfig = state.minimalIconPackConfig,
                allAppsAlignment = state.allAppsAlignment,
                sixAppsScale = state.sixAppsScale
            )
        }

        // Bottom gesture hint when not in edit mode or searching (Only shown if gesture hints setting is enabled)
        if (!isEditMode && !scribbleState.isActive && state.showGestureHints) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "Tap for apps • Draw on screen to search • Long press settings",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 6. Floating Minimalist Music Player Overlay
        if (state.showMusicPlayerOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(onClick = onDismissMusicPlayer),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.clickable(enabled = false, onClick = {})) {
                    com.freelauncher.app.ui.components.MinimalistMusicPlayerOverlay(
                        playbackInfo = state.mediaPlaybackInfo,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        onDismiss = onDismissMusicPlayer
                    )
                }
            }
        }
    }
}
