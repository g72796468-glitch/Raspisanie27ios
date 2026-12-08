package com.example.schedule5v

import android.content.SharedPreferences
import java.util.Calendar

data class LessonItem(
    val number: Int,
    val subject: String,
    val timeLabel: String,
    val startMin: Int,
    val endMin: Int,
    val roomOrNote: String = ""
)

object ScheduleData {
    const val PREFS_NAME = "schedule_5v_prefs"
    const val KEY_DEPARTURE_MIN = "departure_min"
    const val KEY_HW_PREFIX = "hw_"

    fun getDepartureMinutes(prefs: SharedPreferences): Int {
        return prefs.getInt(KEY_DEPARTURE_MIN, 7 * 60 + 40)
    }

    fun formatMinutes(totalMin: Int): String {
        val h = totalMin / 60
        val m = totalMin % 60
        return String.format("%02d:%02d", h, m)
    }

    fun dayShortName(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Пн"
        Calendar.TUESDAY -> "Вт"
        Calendar.WEDNESDAY -> "Ср"
        Calendar.THURSDAY -> "Чт"
        Calendar.FRIDAY -> "Пт"
        Calendar.SATURDAY -> "Сб"
        else -> "Вс"
    }

    fun dayFullName(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Понедельник"
        Calendar.TUESDAY -> "Вторник"
        Calendar.WEDNESDAY -> "Среда"
        Calendar.THURSDAY -> "Четверг"
        Calendar.FRIDAY -> "Пятница"
        Calendar.SATURDAY -> "Суббота"
        else -> "Воскресенье"
    }

    fun subjectEmoji(subject: String): String {
        val s = subject.lowercase()
        return when {
            "матем" in s -> "📐"
            "русск" in s -> "✍️"
            "литер" in s -> "📖"
            "истор" in s -> "🏛️"
            "англ" in s -> "🇬🇧"
            "биол" in s -> "🌿"
            "геогр" in s -> "🌍"
            "физк" in s -> "🏃"
            "изо" in s -> "🎨"
            "музык" in s -> "🎵"
            "труд" in s || "технол" in s -> "🛠️"
            else -> "📘"
        }
    }

    fun getLessonsForDay(dayOfWeek: Int): List<LessonItem> = when (dayOfWeek) {
        Calendar.MONDAY -> listOf(
            LessonItem(1, "Разговоры о важном", "08:00–08:40", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "Математика", "08:50–09:30", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "Русский язык", "09:45–10:25", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "История", "10:40–11:20", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "Английский язык", "11:30–12:10", 11 * 60 + 30, 12 * 60 + 10),
            LessonItem(6, "Литература", "12:20–13:00", 12 * 60 + 20, 13 * 60),
            LessonItem(7, "Физкультура", "13:10–13:50", 13 * 60 + 10, 13 * 60 + 50)
        )
        Calendar.TUESDAY -> listOf(
            LessonItem(1, "Математика", "08:00–08:40", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "Русский язык", "08:50–09:30", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "Биология", "09:45–10:25", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "История", "10:40–11:20", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "Английский язык", "11:30–12:10", 11 * 60 + 30, 12 * 60 + 10),
            LessonItem(6, "ИЗО", "12:20–13:00", 12 * 60 + 20, 13 * 60)
        )
        Calendar.WEDNESDAY -> listOf(
            LessonItem(1, "Математика", "08:00–08:40", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "Русский язык", "08:50–09:30", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "Литература", "09:45–10:25", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "География", "10:40–11:20", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "Физкультура", "11:30–12:10", 11 * 60 + 30, 12 * 60 + 10)
        )
        Calendar.THURSDAY -> listOf(
            LessonItem(1, "Математика", "08:00–08:40", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "Русский язык", "08:50–09:30", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "Английский язык", "09:45–10:25", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "Музыка", "10:40–11:20", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "Труд (технология)", "11:30–12:10", 11 * 60 + 30, 12 * 60 + 10)
        )
        Calendar.FRIDAY -> listOf(
            LessonItem(1, "Математика", "08:00–08:40", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "Русский язык", "08:50–09:30", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "Литература", "09:45–10:25", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "История", "10:40–11:20", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "Физкультура", "11:30–12:10", 11 * 60 + 30, 12 * 60 + 10),
            LessonItem(6, "Классный час", "12:20–13:00", 12 * 60 + 20, 13 * 60)
        )
        else -> emptyList()
    }
}
