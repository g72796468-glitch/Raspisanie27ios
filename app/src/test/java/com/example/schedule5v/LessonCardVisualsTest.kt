package com.example.schedule5v

import org.junit.Assert.assertEquals
import org.junit.Test

class LessonCardVisualsTest {
    private val math = LessonItem(1, "Математика", "08:00–08:40", 480, 520)

    @Test
    fun lessonIsActiveAtItsStartAndBeforeItsEnd() {
        assertEquals(LessonCardVisuals.State.ACTIVE, LessonCardVisuals.state(true, 480, math))
        assertEquals(LessonCardVisuals.State.ACTIVE, LessonCardVisuals.state(true, 519, math))
    }

    @Test
    fun lessonIsCompletedExactlyAtItsEnd() {
        assertEquals(LessonCardVisuals.State.COMPLETED, LessonCardVisuals.state(true, 520, math))
    }

    @Test
    fun lessonOnAnotherDateIsUpcomingRegardlessOfCurrentClock() {
        assertEquals(LessonCardVisuals.State.UPCOMING, LessonCardVisuals.state(false, 900, math))
    }

    @Test
    fun subjectAccentsAreStableAndRecognizeCommonSubjects() {
        assertEquals(0xFFB69CFF.toInt(), LessonCardVisuals.subjectAccent("Математика", false))
        assertEquals(0xFF77D8F2.toInt(), LessonCardVisuals.subjectAccent("Английский язык", false))
        assertEquals(0xFFFF9EAE.toInt(), LessonCardVisuals.subjectAccent("Русский язык", false))
        assertEquals(0xFF63D6B2.toInt(), LessonCardVisuals.subjectAccent("География", false))
        assertEquals(
            LessonCardVisuals.subjectAccent("Неизвестный предмет", false),
            LessonCardVisuals.subjectAccent("Неизвестный предмет", false)
        )
    }

    @Test
    fun lightThemeUsesReadableAccentPalette() {
        assertEquals(0xFF6550B5.toInt(), LessonCardVisuals.subjectAccent("Математика", true))
    }
}
