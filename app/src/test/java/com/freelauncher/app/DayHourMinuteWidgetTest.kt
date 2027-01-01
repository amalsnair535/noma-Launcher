package com.freelauncher.app

import com.freelauncher.app.ui.components.DayHourMinuteCalculator
import com.freelauncher.app.ui.components.DayHourMinuteStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DayHourMinuteWidgetTest {

    @Test
    fun testDayHourMinuteCalculation_ValidMetrics() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2027)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 15) // Day 15 of year
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
        }

        val result = DayHourMinuteCalculator.calculate(cal.time)

        assertEquals(15, result.dayOfYear)
        assertEquals(365, result.totalDaysInYear)
        assertEquals(14, result.hourOfDay)
        assertEquals(30, result.minuteOfHour)

        assertTrue(result.dayProgress > 0f && result.dayProgress < 1f)
        assertTrue(result.hourProgress > 0f && result.hourProgress < 1f)
        assertTrue(result.minuteProgress >= 0.5f)
    }

    @Test
    fun testLeapYearCalculation() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2028) // Leap year
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }

        val result = DayHourMinuteCalculator.calculate(cal.time)

        assertEquals(366, result.dayOfYear)
        assertEquals(366, result.totalDaysInYear)
        assertEquals(1.0f, result.dayProgress, 0.01f)
    }

    @Test
    fun testDayHourMinuteStyle_FromId() {
        assertEquals(DayHourMinuteStyle.PILL_PROGRESS, DayHourMinuteStyle.fromId("pill_progress"))
        assertEquals(DayHourMinuteStyle.MINIMAL_TYPOGRAPHY, DayHourMinuteStyle.fromId("minimal_typography"))
        assertEquals(DayHourMinuteStyle.COMPACT_CHIP, DayHourMinuteStyle.fromId("compact_chip"))
        assertEquals(DayHourMinuteStyle.PILL_PROGRESS, DayHourMinuteStyle.fromId("unknown"))
    }
}
