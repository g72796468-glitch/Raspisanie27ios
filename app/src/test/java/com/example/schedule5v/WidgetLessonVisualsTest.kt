package com.example.schedule5v

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLessonVisualsTest {
    @Test
    fun mapsCurrentNextAndCompletedRowsToShortBadges() {
        val lesson = LessonItem(1, "Математика", "08:00–08:40", 480, 520)
        assertEquals(WidgetLessonVisuals.State.ACTIVE, WidgetLessonVisuals.resolve(lesson, 1, 2, true, 490).state)
        assertEquals("СЕЙЧАС", WidgetLessonVisuals.resolve(lesson, 1, 2, true, 490).badge)
        assertEquals(WidgetLessonVisuals.State.NEXT, WidgetLessonVisuals.resolve(lesson, null, 1, true, 470).state)
        assertEquals("СЛЕДУЮЩИЙ", WidgetLessonVisuals.resolve(lesson, null, 1, true, 470).badge)
        assertEquals(WidgetLessonVisuals.State.DONE, WidgetLessonVisuals.resolve(lesson, null, 2, true, 530).state)
        assertEquals("ГОТОВО", WidgetLessonVisuals.resolve(lesson, null, 2, true, 530).badge)
    }

    @Test
    fun futureDayNeverMarksLessonsCompleted() {
        val lesson = LessonItem(1, "Русский язык", "08:00–08:40", 480, 520)
        val result = WidgetLessonVisuals.resolve(lesson, null, 1, false, 900)
        assertEquals(WidgetLessonVisuals.State.UPCOMING, result.state)
        assertEquals("", result.badge)
    }

    @Test
    fun subjectsReceiveStableDistinctAccents() {
        assertEquals(0xFFB69CFF.toInt(), WidgetLessonVisuals.subjectAccent("Математика", false))
        assertEquals(0xFF77D8F2.toInt(), WidgetLessonVisuals.subjectAccent("Английский язык", false))
        assertEquals(0xFFFF9EAE.toInt(), WidgetLessonVisuals.subjectAccent("Русский язык", false))
        assertEquals(0xFF63D6B2.toInt(), WidgetLessonVisuals.subjectAccent("География", false))
    }

    @Test
    fun lightThemeUsesReadableAccentPalette() {
        assertEquals(0xFF6550B5.toInt(), WidgetLessonVisuals.subjectAccent("Математика", true))
    }
}
