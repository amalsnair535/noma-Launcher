package com.freelauncher.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freelauncher.app.data.models.AppItem
import com.freelauncher.app.ui.util.DateTimeUtils
import com.freelauncher.app.ui.util.LauncherHaptics
import com.freelauncher.app.ui.viewmodel.LauncherUiState
import java.util.Calendar
import java.util.Date

/**
 * Reusable frosted-glass container surface with low opacity, subtle light border, and rounded corners.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    backgroundColor: Color = Color.White.copy(alpha = 0.12f),
    borderColor: Color = Color.White.copy(alpha = 0.22f),
    borderWidth: Dp = 0.75.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val baseModifier = modifier
        .clip(shape)
        .background(backgroundColor)
        .border(BorderStroke(borderWidth, borderColor), shape)

    val finalModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Box(
        modifier = finalModifier,
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * MINIMAL DEFAULT LIST LAYOUT
 * Full-screen wallpaper, top-left clock, date/weather below, vertical text-only app shortcuts, bottom-right search lens.
 */
@Composable
fun MinimalListHomeLayout(
    state: LauncherUiState,
    currentTimeFlow: kotlinx.coroutines.flow.StateFlow<Date>,
    dateText: String,
    onLaunchApp: (AppItem) -> Unit,
    onLongPressApp: (AppItem) -> Unit,
    onOpenClock: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pinnedApps = remember(state.pinnedApps) { state.pinnedApps.take(6) }

    val cal = Calendar.getInstance()
    val hourMinStr = DateTimeUtils.format(cal.time, "h:mm")
    val weatherPart = state.weatherText ?: if (state.temperatureUnit == "C") "32°C ☀️" else "32° ☀️"
    val dateWeatherText = "$dateText • $weatherPart"

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Left Clock & Date/Weather Subtitle
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .clickable(onClick = onOpenClock)
            ) {
                Text(
                    text = hourMinStr,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = 62.sp,
                        shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), offset = Offset(0f, 2f), blurRadius = 8f)
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dateWeatherText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), offset = Offset(0f, 2f), blurRadius = 6f)
                    ),
                    color = Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.clickable(onClick = onOpenCalendar)
                )
            }

            // Middle Left: 6 Vertically Arranged Text-Only App Shortcuts
            Column(
                modifier = Modifier.padding(bottom = 60.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (pinnedApps.isNotEmpty()) {
                    pinnedApps.forEach { app ->
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 26.sp,
                                shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 2f), blurRadius = 8f)
                            ),
                            color = Color.White,
                            modifier = Modifier
                                .combinedClickable(
                                    onClick = {
                                        LauncherHaptics.playClick(context)
                                        onLaunchApp(app)
                                    },
                                    onLongClick = {
                                        LauncherHaptics.playClick(context)
                                        onLongPressApp(app)
                                    }
                                )
                        )
                    }
                } else {
                    val defaultLabels = listOf("Phone", "Messages", "WhatsApp", "Camera", "Files", "Notes")
                    defaultLabels.forEach { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 26.sp,
                                shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 2f), blurRadius = 8f)
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Bottom Right Floating Translucent Search Button
        GlassSurface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(52.dp),
            shape = CircleShape,
            onClick = {
                LauncherHaptics.playClick(context)
                onOpenSearch()
            }
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search Lens",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * AMBIENT HOME LAYOUT
 * Wallpaper-first uncluttered layout with bottom-right aligned clock, greeting, and weather.
 */
@Composable
fun AmbientHomeLayout(
    state: LauncherUiState,
    currentTimeFlow: kotlinx.coroutines.flow.StateFlow<Date>,
    greetingText: String,
    onOpenClock: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .clickable(onClick = onOpenClock),
            horizontalAlignment = Alignment.End
        ) {
            MinimalistClock(
                timeFlow = currentTimeFlow,
                clockStyle = state.clockStyle
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = greetingText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp,
                    fontSize = 18.sp,
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 2f), blurRadius = 6f)
                ),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "☀️ ${state.weatherText ?: "32° • Sunny"}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), offset = Offset(0f, 2f), blurRadius = 6f)
                ),
                color = Color.White.copy(alpha = 0.90f)
            )
        }
    }
}
