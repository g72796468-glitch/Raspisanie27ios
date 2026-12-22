package com.example.schedule5v

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ScheduleDataDateKeyTest {
    private fun berlinDate(day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("Europe/Berlin"), Locale.US).apply {
            clear()
            set(2026, Calendar.MARCH, day, hour, minute, 0)
        }

    @Test
    fun sameLocalDateKeepsSameKeyAcrossSpringDstJump() {
        val beforeJump = berlinDate(day = 29, hour = 0, minute = 30)
        val afterJump = berlinDate(day = 29, hour = 3, minute = 30)

        assertEquals(
            ScheduleData.localDayKey(beforeJump),
            ScheduleData.localDayKey(afterJump)
        )
    }

    @Test
    fun nextLocalDateGetsDifferentKey() {
        val march29 = berlinDate(day = 29, hour = 12, minute = 0)
        val march30 = berlinDate(day = 30, hour = 12, minute = 0)

        assertNotEquals(
            ScheduleData.localDayKey(march29),
            ScheduleData.localDayKey(march30)
        )
    }
}
