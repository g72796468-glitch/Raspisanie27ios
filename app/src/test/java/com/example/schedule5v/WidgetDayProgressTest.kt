package com.example.schedule5v

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetDayProgressTest {
    private val monday = ScheduleData.getLessonsForDay(java.util.Calendar.MONDAY)

    @Test
    fun beforeFirstLessonShowsZeroProgress() {
        val result = WidgetDayProgress.calculate(monday, nowMinutes = 7 * 60 + 50, isToday = true)
        assertEquals(0, result.completedLessons)
        assertEquals(0, result.percent)
    }

    @Test
    fun activeLessonCountsItsElapsedFraction() {
        val result = WidgetDayProgress.calculate(monday, nowMinutes = 8 * 60 + 20, isToday = true)
        assertEquals(0, result.completedLessons)
        assertEquals(7, result.percent)
    }

    @Test
    fun completedLessonsAdvanceWholeDayProgress() {
        val result = WidgetDayProgress.calculate(monday, nowMinutes = 9 * 60 + 45, isToday = true)
        assertEquals(2, result.completedLessons)
        assertEquals(29, result.percent)
    }

    @Test
    fun futureSelectedDayStartsAtZero() {
        val result = WidgetDayProgress.calculate(monday, nowMinutes = 12 * 60, isToday = false)
        assertEquals(0, result.completedLessons)
        assertEquals(0, result.percent)
    }

    @Test
    fun schoolDayAfterLastLessonIsComplete() {
        val result = WidgetDayProgress.calculate(monday, nowMinutes = 15 * 60, isToday = true)
        assertEquals(7, result.completedLessons)
        assertEquals(100, result.percent)
    }
}
