package com.example.schedule5v

import android.content.SharedPreferences
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale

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
    private const val KEY_STREAK_COUNT = "streak_count"
    private const val KEY_STREAK_LAST_DAY = "streak_last_day"

    private const val KEY_HW_DATE_MIGRATED = "homework_date_migration_v1"

    /** Resolve a weekday to its actual date in the Monday–Sunday week containing reference. */
    fun dateForDay(dayOfWeek: Int, reference: Calendar = Calendar.getInstance()): Calendar {
        val result = (reference.clone() as Calendar)
        val currentOffset = (result.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val targetOffset = (dayOfWeek + 5) % 7
        result.add(Calendar.DAY_OF_MONTH, targetOffset - currentOffset)
        result.set(Calendar.HOUR_OF_DAY, 0)
        result.set(Calendar.MINUTE, 0)
        result.set(Calendar.SECOND, 0)
        result.set(Calendar.MILLISECOND, 0)
        return result
    }

    /** Resolve a weekday to its next occurrence, including today when it matches. */
    fun dateForNextOccurrence(dayOfWeek: Int, reference: Calendar = Calendar.getInstance()): Calendar {
        val result = (reference.clone() as Calendar)
        val currentOffset = (result.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val targetOffset = (dayOfWeek + 5) % 7
        val daysAhead = (targetOffset - currentOffset + 7) % 7
        result.add(Calendar.DAY_OF_MONTH, daysAhead)
        result.set(Calendar.HOUR_OF_DAY, 0)
        result.set(Calendar.MINUTE, 0)
        result.set(Calendar.SECOND, 0)
        result.set(Calendar.MILLISECOND, 0)
        return result
    }

    fun homeworkKey(dayOfWeek: Int, lessonNumber: Int, reference: Calendar = Calendar.getInstance()): String {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(dateForDay(dayOfWeek, reference).time)
        return "${KEY_HW_PREFIX}${stamp}_${lessonNumber}"
    }

    fun homeworkKeyForDate(date: Calendar, lessonNumber: Int): String {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(date.time)
        return "${KEY_HW_PREFIX}${stamp}_${lessonNumber}"
    }

    fun homeworkKeyForNextOccurrence(
        dayOfWeek: Int,
        lessonNumber: Int,
        reference: Calendar = Calendar.getInstance()
    ): String = homeworkKeyForDate(dateForNextOccurrence(dayOfWeek, reference), lessonNumber)

    fun dateLabelForDate(date: Calendar): String =
        SimpleDateFormat("d MMMM", Locale("ru")).format(date.time)

    fun dateLabelForDay(dayOfWeek: Int, reference: Calendar = Calendar.getInstance()): String {
        return dateLabelForDate(dateForDay(dayOfWeek, reference))
    }

    fun dateLabelForNextOccurrence(dayOfWeek: Int, reference: Calendar = Calendar.getInstance()): String {
        return dateLabelForDate(dateForNextOccurrence(dayOfWeek, reference))
    }

    /**
     * Copy old weekday-based homework into the week of the next displayed school day.
     * Legacy entries are intentionally retained so this migration never deletes user data.
     */
    fun migrateLegacyHomework(prefs: SharedPreferences) {
        if (prefs.getBoolean(KEY_HW_DATE_MIGRATED, false)) return
        val editor = prefs.edit()
        val weekReference = dateForNextOccurrence(getDefaultDisplayDay())
        for (day in Calendar.MONDAY..Calendar.FRIDAY) {
            for (lesson in getLessonsForDay(day)) {
                val legacyKey = "${KEY_HW_PREFIX}${day}_${lesson.number}"
                val newKey = homeworkKey(day, lesson.number, weekReference)
                val oldText = prefs.getString(legacyKey, "").orEmpty()
                val oldDone = prefs.getBoolean("${legacyKey}_done", false)
                val oldExpanded = prefs.getBoolean("${legacyKey}_expanded", false)
                if ((oldText.isNotBlank() || oldDone || oldExpanded) && !prefs.contains(newKey)) {
                    editor.putString(newKey, oldText)
                    editor.putBoolean("${newKey}_done", oldDone)
                    editor.putBoolean("${newKey}_expanded", oldExpanded)
                }
            }
        }
        editor.putBoolean(KEY_HW_DATE_MIGRATED, true).apply()
    }

    /** Stable day identifier based on the calendar's local date, independent of UTC offset and DST. */
    fun localDayKey(calendar: Calendar): Long {
        return calendar.get(Calendar.YEAR).toLong() * 1_000L +
            calendar.get(Calendar.DAY_OF_YEAR).toLong()
    }

    private fun todayDayKey(): Long {
        return localDayKey(Calendar.getInstance())
    }

    fun getStreak(prefs: SharedPreferences): Int {
        val today = todayDayKey()
        val last = prefs.getLong(KEY_STREAK_LAST_DAY, -1L)
        val count = prefs.getInt(KEY_STREAK_COUNT, 0)
        return when {
            last == today -> count
            last == today - 1L -> count
            else -> 0
        }
    }

    fun recordActivity(prefs: SharedPreferences): Int {
        val today = todayDayKey()
        val last = prefs.getLong(KEY_STREAK_LAST_DAY, -1L)
        val current = prefs.getInt(KEY_STREAK_COUNT, 0)
        val next = when {
            last == today -> maxOf(1, current)
            last == today - 1L -> maxOf(1, current) + 1
            else -> 1
        }
        prefs.edit()
            .putInt(KEY_STREAK_COUNT, next)
            .putLong(KEY_STREAK_LAST_DAY, today)
            .apply()
        return next
    }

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

    fun isWeekend(dayOfWeek: Int): Boolean {
        return dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
    }

    fun subjectEmoji(subject: String): String {
        val s = subject.lowercase()
        return when {
            "наг.гео" in s || "геогр" in s -> "🌍"
            "матем" in s -> "📐"
            "русск" in s -> "✍️"
            "литер" in s -> "📖"
            "истор" in s -> "🏛️"
            "англ" in s -> "🇬🇧"
            "биол" in s -> "🌿"
            "инф" in s -> "💻"
            "физ" in s -> "🏃"
            "изо" in s -> "🎨"
            "музык" in s -> "🎵"
            "труд" in s -> "🛠️"
            else -> "📘"
        }
    }

    private fun slot(num: Int): Pair<String, Pair<Int, Int>> = when (num) {
        1 -> "08:00–08:40" to (8 * 60 to 8 * 60 + 40)
        2 -> "09:00–09:40" to (9 * 60 to 9 * 60 + 40)
        3 -> "10:00–10:40" to (10 * 60 to 10 * 60 + 40)
        4 -> "11:00–11:40" to (11 * 60 to 11 * 60 + 40)
        5 -> "12:00–12:40" to (12 * 60 to 12 * 60 + 40)
        6 -> "12:50–13:30" to (12 * 60 + 50 to 13 * 60 + 30)
        else -> "13:40–14:20" to (13 * 60 + 40 to 14 * 60 + 20)
    }

    private fun lesson(num: Int, subject: String, room: String = ""): LessonItem {
        val (label, bounds) = slot(num)
        return LessonItem(num, subject, label, bounds.first, bounds.second, room)
    }

    /**
     * После окончания занятий показываем следующий учебный день.
     * В выходные сразу открываем понедельник.
     */
    fun getDefaultDisplayDay(now: Calendar = Calendar.getInstance()): Int {
        val today = now.get(Calendar.DAY_OF_WEEK)
        val hour = now.get(Calendar.HOUR_OF_DAY)
        if (today == Calendar.SATURDAY || today == Calendar.SUNDAY) return Calendar.MONDAY
        if (hour < 15) return today
        return when (today) {
            Calendar.MONDAY -> Calendar.TUESDAY
            Calendar.TUESDAY -> Calendar.WEDNESDAY
            Calendar.WEDNESDAY -> Calendar.THURSDAY
            Calendar.THURSDAY, Calendar.FRIDAY -> Calendar.MONDAY.takeIf { today == Calendar.FRIDAY } ?: Calendar.FRIDAY
            else -> Calendar.MONDAY
        }
    }

    fun getLessonsForDay(dayOfWeek: Int): List<LessonItem> = when (dayOfWeek) {
        Calendar.MONDAY -> listOf(
            lesson(1, "Русский язык", "каб. 41"),
            lesson(2, "Классный час"),
            lesson(3, "История", "каб. 79"),
            lesson(4, "Литература", "каб. 41"),
            lesson(5, "ИЗО", "каб. 75"),
            lesson(6, "Физкультура", "каб. 18"),
            lesson(7, "Биология", "каб. 50")
        )
        Calendar.TUESDAY -> listOf(
            lesson(1, "Русский язык", "каб. 41"),
            lesson(2, "История", "каб. 79"),
            lesson(3, "Русский язык", "каб. 41"),
            lesson(4, "Английский язык", "каб. 63, 28"),
            lesson(5, "Информатика", "каб. 74"),
            lesson(6, "Математика", "каб. 49")
        )
        Calendar.WEDNESDAY -> listOf(
            lesson(1, "Математика", "каб. 49"),
            lesson(2, "География", "каб. 51"),
            lesson(3, "Труд (технология)", "каб. 56, 27"),
            lesson(4, "Труд (технология)", "каб. 56, 27"),
            lesson(5, "История", "каб. 79"),
            lesson(6, "Литература", "каб. 41")
        )
        Calendar.THURSDAY -> listOf(
            lesson(1, "Литература", "каб. 41"),
            lesson(2, "Английский язык", "каб. 63, 28"),
            lesson(3, "Русский язык", "каб. 41"),
            lesson(4, "Музыка", "каб. 22"),
            lesson(5, "Математика", "каб. 49")
        )
        Calendar.FRIDAY -> listOf(
            lesson(1, "Наг. геометрия", "каб. 75"),
            lesson(2, "Английский язык", "каб. 63, 28"),
            lesson(3, "Математика", "каб. 49"),
            lesson(4, "Математика", "каб. 49"),
            lesson(5, "Русский язык", "каб. 41"),
            lesson(6, "Физкультура", "каб. 18")
        )
        else -> emptyList()
    }
}
