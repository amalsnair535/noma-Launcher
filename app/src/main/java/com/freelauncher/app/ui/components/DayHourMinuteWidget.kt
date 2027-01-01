package com.freelauncher.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DayHourMinuteStyle(val id: String, val displayName: String) {
    PILL_PROGRESS("pill_progress", "Glassmorphism Pill"),
    MINIMAL_TYPOGRAPHY("minimal_typography", "Ultra Minimal Typography"),
    COMPACT_CHIP("compact_chip", "Compact Clean Chip");

    companion object {
        fun fromId(id: String): DayHourMinuteStyle {
            return entries.find { it.id == id } ?: PILL_PROGRESS
        }
    }
}

object DayHourMinuteCalculator {
    data class TimeProgressData(
        val dayOfYear: Int,
        val totalDaysInYear: Int,
        val dayProgress: Float,
        val hourOfDay: Int,
        val hourProgress: Float,
        val minuteOfHour: Int,
        val minuteProgress: Float
    )

    fun calculate(date: Date): TimeProgressData {
        val cal = Calendar.getInstance().apply { time = date }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val totalDaysInYear = cal.getActualMaximum(Calendar.DAY_OF_YEAR)
        val hourOfDay = cal.get(Calendar.HOUR_OF_DAY)
        val minuteOfHour = cal.get(Calendar.MINUTE)
        val secondOfMinute = cal.get(Calendar.SECOND)

        val dayProgress = (dayOfYear.toFloat() / totalDaysInYear.toFloat()).coerceIn(0f, 1f)
        val hourProgress = ((hourOfDay * 60 + minuteOfHour) / 1440f).coerceIn(0f, 1f)
        val minuteProgress = ((minuteOfHour * 60 + secondOfMinute) / 3600f).coerceIn(0f, 1f)

        return TimeProgressData(
            dayOfYear = dayOfYear,
            totalDaysInYear = totalDaysInYear,
            dayProgress = dayProgress,
            hourOfDay = hourOfDay,
            hourProgress = hourProgress,
            minuteOfHour = minuteOfHour,
            minuteProgress = minuteProgress
        )
    }
}

@Composable
fun DayHourMinuteWidget(
    currentTimeFlow: StateFlow<Date>,
    style: DayHourMinuteStyle = DayHourMinuteStyle.PILL_PROGRESS,
    onToggleStyle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentTime by currentTimeFlow.collectAsStateWithLifecycle()
    val data = DayHourMinuteCalculator.calculate(currentTime)

    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onToggleStyle)
            .testTag("day_hour_minute_widget"),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = style,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "day_hour_min_style_anim"
        ) { targetStyle ->
            when (targetStyle) {
                DayHourMinuteStyle.PILL_PROGRESS -> GlassmorphismPillWidget(data = data)
                DayHourMinuteStyle.MINIMAL_TYPOGRAPHY -> MinimalTypographyWidget(data = data)
                DayHourMinuteStyle.COMPACT_CHIP -> CompactChipWidget(data = data)
            }
        }
    }
}

@Composable
private fun GlassmorphismPillWidget(data: DayHourMinuteCalculator.TimeProgressData) {
    val dayStr = String.format(Locale.ROOT, "DAY %03d", data.dayOfYear)
    val hourStr = String.format(Locale.ROOT, "HR %02d", data.hourOfDay)
    val minStr = String.format(Locale.ROOT, "MIN %02d", data.minuteOfHour)

    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(
            0.75.dp,
            Color.White.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WidgetMetricPill(label = dayStr, progress = data.dayProgress)
            Text(
                text = "•",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
            WidgetMetricPill(label = hourStr, progress = data.hourProgress)
            Text(
                text = "•",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
            WidgetMetricPill(label = minStr, progress = data.minuteProgress)
        }
    }
}

@Composable
private fun MinimalTypographyWidget(data: DayHourMinuteCalculator.TimeProgressData) {
    val formattedText = String.format(Locale.ROOT, "Day %03d  ·  %02dh %02dm", data.dayOfYear, data.hourOfDay, data.minuteOfHour)

    Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = formattedText,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Normal,
                letterSpacing = 1.2.sp,
                fontSize = 12.sp,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.85f),
                    offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
                    blurRadius = 5f
                )
            ),
            color = MaterialTheme.colorScheme.onBackground
        )

        // Subtle 3-dot progress indicator
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(
                modifier = Modifier
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = (0.3f + data.dayProgress * 0.7f)))
            )
            Box(
                modifier = Modifier
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = (0.3f + data.hourProgress * 0.7f)))
            )
            Box(
                modifier = Modifier
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = (0.3f + data.minuteProgress * 0.7f)))
            )
        }
    }
}

@Composable
private fun CompactChipWidget(data: DayHourMinuteCalculator.TimeProgressData) {
    val formatted = String.format(Locale.ROOT, "D%03d • %02d:%02d", data.dayOfYear, data.hourOfDay, data.minuteOfHour)

    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.50f),
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            Color.White.copy(alpha = 0.30f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = formatted,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    fontSize = 11.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.8f),
                        offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                        blurRadius = 4f
                    )
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun WidgetMetricPill(
    label: String,
    progress: Float
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                fontSize = 11.5.sp,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.7f),
                    offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                    blurRadius = 4f
                )
            ),
            color = MaterialTheme.colorScheme.onBackground
        )

        // Mini horizontal progress line
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .width(22.dp)
                .height(4.dp)
        ) {
            val w = size.width
            val h = size.height
            val cap = androidx.compose.ui.graphics.StrokeCap.Round

            // Track
            drawLine(
                color = Color.White.copy(alpha = 0.30f),
                start = androidx.compose.ui.geometry.Offset(0f, h / 2),
                end = androidx.compose.ui.geometry.Offset(w, h / 2),
                strokeWidth = h,
                cap = cap
            )

            // Fill
            if (progress > 0f) {
                drawLine(
                    color = Color.White.copy(alpha = 0.95f),
                    start = androidx.compose.ui.geometry.Offset(0f, h / 2),
                    end = androidx.compose.ui.geometry.Offset(w * progress, h / 2),
                    strokeWidth = h,
                    cap = cap
                )
            }
        }
    }
}
