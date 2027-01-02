package com.example.schedule5v

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetThemeResourcesTest {
    @Test
    fun lessonRowBackgroundFollowsSelectedWidgetTheme() {
        assertEquals(R.drawable.bg_widget_lesson_row, WidgetThemeResources.lessonRow(0))
        assertEquals(R.drawable.bg_widget_lesson_row_ocean, WidgetThemeResources.lessonRow(1))
        assertEquals(R.drawable.bg_widget_lesson_row_rose, WidgetThemeResources.lessonRow(2))
        assertEquals(R.drawable.bg_widget_lesson_row_emerald, WidgetThemeResources.lessonRow(3))
        assertEquals(R.drawable.bg_widget_lesson_row_amoled, WidgetThemeResources.lessonRow(4))
        assertEquals(R.drawable.bg_widget_lesson_row_amoled, WidgetThemeResources.lessonRow(5))
        assertEquals(R.drawable.bg_widget_lesson_row_amoled, WidgetThemeResources.lessonRow(6))
        assertEquals(R.drawable.bg_widget_lesson_row_light, WidgetThemeResources.lessonRow(7))
    }

    @Test
    fun completedLessonBackgroundFollowsSelectedWidgetTheme() {
        assertEquals(R.drawable.bg_widget_lesson_done, WidgetThemeResources.lessonDone(0))
        assertEquals(R.drawable.bg_widget_lesson_done_ocean, WidgetThemeResources.lessonDone(1))
        assertEquals(R.drawable.bg_widget_lesson_done_rose, WidgetThemeResources.lessonDone(2))
        assertEquals(R.drawable.bg_widget_lesson_done_emerald, WidgetThemeResources.lessonDone(3))
        assertEquals(R.drawable.bg_widget_lesson_done_amoled, WidgetThemeResources.lessonDone(4))
        assertEquals(R.drawable.bg_widget_lesson_done_amoled, WidgetThemeResources.lessonDone(5))
        assertEquals(R.drawable.bg_widget_lesson_done_amoled, WidgetThemeResources.lessonDone(6))
        assertEquals(R.drawable.bg_widget_lesson_done_light, WidgetThemeResources.lessonDone(7))
    }

    @Test
    fun invalidThemeFallsBackToViolet() {
        assertEquals(R.drawable.bg_widget_lesson_row, WidgetThemeResources.lessonRow(-1))
        assertEquals(R.drawable.bg_widget_lesson_done, WidgetThemeResources.lessonDone(8))
    }
}
