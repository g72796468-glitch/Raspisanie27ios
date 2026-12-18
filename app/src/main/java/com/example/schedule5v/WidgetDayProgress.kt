package com.example.schedule5v

import kotlin.math.roundToInt

data class WidgetDayProgressResult(
    val completedLessons: Int,
    val percent: Int
)

/**
 * Calculates progress across the whole school day, not just the current lesson or break.
 * Each lesson contributes an equal share; the active lesson contributes its elapsed fraction.
 */
object WidgetDayProgress {
    fun calculate(
        lessons: List<LessonItem>,
        nowMinutes: Int,
        isToday: Boolean
    ): WidgetDayProgressResult {
        if (lessons.isEmpty()) {
            return WidgetDayProgressResult(completedLessons = 0, percent = if (isToday) 100 else 0)
        }
        if (!isToday) return WidgetDayProgressResult(completedLessons = 0, percent = 0)

        val completed = lessons.count { it.endMin <= nowMinutes }
        val active = lessons.firstOrNull { nowMinutes in it.startMin until it.endMin }
        val activeFraction = active?.let {
            (nowMinutes - it.startMin).toFloat() /
                (it.endMin - it.startMin).coerceAtLeast(1).toFloat()
        } ?: 0f
        val percent = (((completed + activeFraction) / lessons.size) * 100f)
            .roundToInt()
            .coerceIn(0, 100)

        return WidgetDayProgressResult(completedLessons = completed, percent = percent)
    }
}
