package com.example.schedule5v

/** Centralized background selection for ordinary and completed widget lesson rows. */
object WidgetThemeResources {
    fun lessonRow(theme: Int): Int = when (theme) {
        1 -> R.drawable.bg_widget_lesson_row_ocean
        2 -> R.drawable.bg_widget_lesson_row_rose
        3 -> R.drawable.bg_widget_lesson_row_emerald
        4, 5, 6 -> R.drawable.bg_widget_lesson_row_amoled
        7 -> R.drawable.bg_widget_lesson_row_light
        else -> R.drawable.bg_widget_lesson_row
    }

    fun lessonDone(theme: Int): Int = when (theme) {
        1 -> R.drawable.bg_widget_lesson_done_ocean
        2 -> R.drawable.bg_widget_lesson_done_rose
        3 -> R.drawable.bg_widget_lesson_done_emerald
        4, 5, 6 -> R.drawable.bg_widget_lesson_done_amoled
        7 -> R.drawable.bg_widget_lesson_done_light
        else -> R.drawable.bg_widget_lesson_done
    }
}
