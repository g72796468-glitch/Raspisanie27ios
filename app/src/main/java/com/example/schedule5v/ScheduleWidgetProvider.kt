package com.example.schedule5v

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        scheduleMinuteRefresh(context)
        appWidgetIds.forEach { updateSingleWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingleWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleMinuteRefresh(context)
    }

    override fun onDisabled(context: Context) {
        cancelMinuteRefresh(context)
        super.onDisabled(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_MINUTE_TICK -> {
                refreshAll(context)
                scheduleMinuteRefresh(context)
            }
            ACTION_NEXT_DAY -> {
                moveDay(context, 1)
                refreshAll(context)
            }
            ACTION_PREVIOUS_DAY -> {
                moveDay(context, -1)
                refreshAll(context)
            }
            ACTION_TODAY -> {
                val now = Calendar.getInstance()
                val today = now.get(Calendar.DAY_OF_WEEK)
                val date = if (today in SCHOOL_DAYS) {
                    ScheduleData.dateForDay(today, now)
                } else {
                    ScheduleData.dateForNextOccurrence(Calendar.MONDAY, now)
                }
                context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_WIDGET_DATE, date.timeInMillis)
                    .putInt(KEY_WIDGET_AUTO_DATE, now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR))
                    .apply()
                refreshAll(context)
            }
            ACTION_CYCLE_DAY -> {
                moveDay(context, 1)
                refreshAll(context)
            }
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        const val ACTION_CYCLE_DAY = "com.example.schedule5v.ACTION_CYCLE_DAY"
        const val EXTRA_CYCLE_DAY = "com.example.schedule5v.EXTRA_CYCLE_DAY"
        const val EXTRA_OPEN_DAY = "com.example.schedule5v.EXTRA_OPEN_DAY"
        const val EXTRA_OPEN_DATE = "com.example.schedule5v.EXTRA_OPEN_DATE"
        const val EXTRA_OPEN_LESSON_NUMBER = "com.example.schedule5v.EXTRA_OPEN_LESSON_NUMBER"
        const val ACTION_NEXT_DAY = "com.example.schedule5v.WIDGET_NEXT_DAY"
        const val ACTION_PREVIOUS_DAY = "com.example.schedule5v.WIDGET_PREVIOUS_DAY"
        const val ACTION_TODAY = "com.example.schedule5v.WIDGET_TODAY"
        private const val ACTION_MINUTE_TICK = "com.example.schedule5v.WIDGET_MINUTE_TICK"
        private const val KEY_WIDGET_DAY = "widget_selected_day"
        private const val KEY_WIDGET_DATE = "widget_selected_date"
        private const val KEY_WIDGET_AUTO_DATE = "widget_auto_today_date"

        private val SCHOOL_DAYS = listOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )

        private fun currentSchoolDay(): Int {
            val displayDay = ScheduleData.getDefaultDisplayDay()
            return if (displayDay in SCHOOL_DAYS) displayDay else Calendar.MONDAY
        }

        /**
         * Keep the widget on the current school date after a calendar-day change.
         * Manual arrow navigation is preserved during the same date and resets automatically
         * at the next local midnight (the minute refresh calls this before rendering).
         */
        private fun syncWidgetDateToToday(prefs: android.content.SharedPreferences) {
            val now = Calendar.getInstance()
            val todayKey = now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR)
            if (prefs.getInt(KEY_WIDGET_AUTO_DATE, 0) == todayKey) return

            val weekday = now.get(Calendar.DAY_OF_WEEK)
            val todaySchoolDate = if (weekday in SCHOOL_DAYS) {
                ScheduleData.dateForDay(weekday, now)
            } else {
                ScheduleData.dateForNextOccurrence(Calendar.MONDAY, now)
            }
            prefs.edit()
                .putLong(KEY_WIDGET_DATE, todaySchoolDate.timeInMillis)
                .putInt(KEY_WIDGET_AUTO_DATE, todayKey)
                .apply()
        }

        private fun selectedWidgetDate(prefs: android.content.SharedPreferences): Calendar {
            val stored = prefs.getLong(KEY_WIDGET_DATE, 0L)
            if (stored > 0L) {
                return Calendar.getInstance().apply {
                    timeInMillis = stored
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
            }
            val legacyDay = prefs.getInt(KEY_WIDGET_DAY, currentSchoolDay())
            val day = if (legacyDay in SCHOOL_DAYS) legacyDay else currentSchoolDay()
            return ScheduleData.dateForNextOccurrence(day)
        }

        private fun moveDay(context: Context, direction: Int) {
            val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            syncWidgetDateToToday(prefs)
            val date = selectedWidgetDate(prefs)
            do {
                date.add(Calendar.DAY_OF_MONTH, direction)
            } while (date.get(Calendar.DAY_OF_WEEK) !in SCHOOL_DAYS)
            prefs.edit().putLong(KEY_WIDGET_DATE, date.timeInMillis).apply()
        }

        private fun minuteTickIntent(context: Context): PendingIntent {
            val intent = Intent(context, ScheduleWidgetProvider::class.java).setAction(ACTION_MINUTE_TICK)
            return PendingIntent.getBroadcast(
                context,
                97531,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun scheduleMinuteRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = minuteTickIntent(context)
            val triggerAt = System.currentTimeMillis() + 60_000L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                // Inexact fallback avoids a permission crash; Android may delay it in Doze.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }

        private fun cancelMinuteRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(minuteTickIntent(context))
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { updateSingleWidget(context, manager, it) }
        }

        private fun broadcastIntent(
            context: Context,
            appWidgetId: Int,
            action: String
        ): PendingIntent {
            val intent = Intent(context, ScheduleWidgetProvider::class.java).setAction(action)
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 31 + action.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun openAppIntent(context: Context, appWidgetId: Int, day: Int, dateMillis: Long, lessonNumber: Int? = null): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_DAY, day)
                putExtra(EXTRA_OPEN_DATE, dateMillis)
                lessonNumber?.let { putExtra(EXTRA_OPEN_LESSON_NUMBER, it) }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId * 100 + 8000 + (lessonNumber ?: 0),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun openFocusIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_START_FOCUS, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId + 9000,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun openCalendarIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, CalendarActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId + 10000,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            val date = selectedWidgetDate(prefs)
            val day = date.get(Calendar.DAY_OF_WEEK)
            val lessons = ScheduleData.getLessonsForDay(day)
            val departure = ScheduleData.formatMinutes(ScheduleData.getDepartureMinutes(prefs))
            val streak = ScheduleData.getStreak(prefs)
            val nowCalendar = Calendar.getInstance()
            val now = nowCalendar.get(Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(Calendar.MINUTE)
            val isToday = nowCalendar.get(Calendar.YEAR) == date.get(Calendar.YEAR) &&
                nowCalendar.get(Calendar.DAY_OF_YEAR) == date.get(Calendar.DAY_OF_YEAR)

            val active = if (isToday) lessons.firstOrNull { now in it.startMin until it.endMin } else null
            val next = if (isToday) lessons.firstOrNull { it.startMin > now } else lessons.firstOrNull()
            val status: String
            val statusTime: String
            var progress: Int

            when {
                lessons.isEmpty() -> {
                    status = "Свободный день"
                    statusTime = "Отдых"
                    progress = 100
                }
                active != null -> {
                    status = "СЕЙЧАС · ${active.subject}"
                    statusTime = "до ${ScheduleData.formatMinutes(active.endMin)}"
                    progress = (((now - active.startMin) * 100f) /
                        (active.endMin - active.startMin).coerceAtLeast(1)).toInt().coerceIn(0, 100)
                }
                next != null && isToday -> {
                    status = "ДАЛЬШЕ · ${next.subject}"
                    val left = (next.startMin - now).coerceAtLeast(0)
                    statusTime = if (left >= 60) "через ${left / 60} ч ${left % 60} мин" else "через ${left} мин"
                    val previous = lessons.lastOrNull { it.endMin <= now }
                    progress = if (previous == null) 0 else {
                        val span = (next.startMin - previous.endMin).coerceAtLeast(1)
                        (((now - previous.endMin).coerceIn(0, span) * 100f) / span).toInt()
                    }
                }
                else -> {
                    status = if (isToday) "ЗАНЯТИЯ ЗАВЕРШЕНЫ" else "ПЛАН НА ДЕНЬ"
                    statusTime = if (isToday && day == Calendar.FRIDAY) "До понедельника" else if (isToday) "До завтра" else "${lessons.size} уроков"
                    progress = if (isToday) 100 else 0
                }
            }

            val dayProgress = WidgetDayProgress.calculate(lessons, now, isToday)
            progress = dayProgress.percent

            val savedWidgetTheme = prefs.getInt(MainActivity.KEY_WIDGET_THEME, 8).coerceIn(0, 8)
            // Theme 8 follows the app palette; explicit widget palettes remain independently selectable.
            val widgetTheme = if (savedWidgetTheme == 8) {
                prefs.getInt(MainActivity.KEY_APP_THEME, 0).coerceIn(0, 7)
            } else savedWidgetTheme
            val options = manager.getAppWidgetOptions(appWidgetId)
            val availableHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            val compactWidget = availableHeight in 1..229
            // On short and medium launchers, reserve vertical space for the complete seven-lesson list.
            // The live hero, departure and summary chips are restored on tall widgets.
            val mediumWidget = availableHeight in 230..359
            val showRooms = prefs.getBoolean(MainActivity.KEY_WIDGET_ROOMS, true) && !compactWidget
            val showHomework = prefs.getBoolean(MainActivity.KEY_WIDGET_HOMEWORK, true)
            val lessonRows = lessons.take(7).map { lesson ->
                val hwKey = ScheduleData.homeworkKeyForDate(date, lesson.number)
                val hw = prefs.getString(hwKey, "").orEmpty().trim()
                val done = prefs.getBoolean("${hwKey}_done", false)
                val priority = prefs.getInt("${hwKey}_priority", 1)
                val mark = if (!showHomework) "" else when {
                    done -> " ✓"
                    hw.isNotBlank() && priority == 2 -> " · ДЗ ‼"
                    hw.isNotBlank() -> " · ДЗ"
                    else -> ""
                }
                val compactSubject = when {
                    lesson.subject.contains("классный час", ignoreCase = true) -> "Кл. час"
                    lesson.subject.contains("труд", ignoreCase = true) -> "Технол."
                    lesson.subject.contains("физкультур", ignoreCase = true) -> "Физ-ра"
                    lesson.subject.contains("наг. геометр", ignoreCase = true) -> "Геометр."
                    lesson.subject.contains("англий", ignoreCase = true) -> "Англ."
                    lesson.subject.contains("русский", ignoreCase = true) -> "Русский"
                    lesson.subject.contains("литератур", ignoreCase = true) -> "Лит-ра"
                    lesson.subject.contains("информат", ignoreCase = true) -> "Инфо"
                    lesson.subject.contains("математ", ignoreCase = true) -> "Матем."
                    lesson.subject.contains("географ", ignoreCase = true) -> "Геогр."
                    else -> lesson.subject
                }
                val compactRoom = lesson.roomOrNote
                    .replace("каб.", "", ignoreCase = true)
                    .replace(", ", "/")
                    .replace(" ", "")
                val visual = WidgetLessonVisuals.resolve(lesson, active?.number, next?.number, isToday, now)
                // Keep state recognition visual, not verbose: the row must leave room
                // for the subject, time, room and homework on narrow launchers.
                val badgePrefix = when (visual.state) {
                    WidgetLessonVisuals.State.ACTIVE -> "● "
                    WidgetLessonVisuals.State.NEXT -> "◆ "
                    WidgetLessonVisuals.State.DONE -> "✓ "
                    WidgetLessonVisuals.State.UPCOMING -> ""
                }
                "${lesson.number} · $badgePrefix${ScheduleData.subjectEmoji(lesson.subject)} $compactSubject  ${lesson.timeLabel}" +
                    (if (showRooms && compactRoom.isNotBlank()) " · $compactRoom" else "") + mark
            }
            val homeworkTotal = lessons.count { lesson ->
                prefs.getString(ScheduleData.homeworkKeyForDate(date, lesson.number), "").orEmpty().isNotBlank()
            }
            val homeworkDone = lessons.count { lesson ->
                val key = ScheduleData.homeworkKeyForDate(date, lesson.number)
                prefs.getString(key, "").orEmpty().isNotBlank() && prefs.getBoolean("${key}_done", false)
            }
            val nextHomework = lessons.mapNotNull { lesson ->
                val key = ScheduleData.homeworkKeyForDate(date, lesson.number)
                val body = prefs.getString(key, "").orEmpty().trim()
                if (body.isNotBlank() && !prefs.getBoolean(key + "_done", false)) lesson to body else null
            }.firstOrNull()

            val lessonViewIds = intArrayOf(
                R.id.widget_lesson_1,
                R.id.widget_lesson_2,
                R.id.widget_lesson_3,
                R.id.widget_lesson_4,
                R.id.widget_lesson_5,
                R.id.widget_lesson_6,
                R.id.widget_lesson_7
            )
            val lessonProgressIds = intArrayOf(
                R.id.widget_segment_1, R.id.widget_segment_2, R.id.widget_segment_3,
                R.id.widget_segment_4, R.id.widget_segment_5, R.id.widget_segment_6,
                R.id.widget_segment_7
            )
            val breakProgressIds = intArrayOf(
                R.id.widget_break_1, R.id.widget_break_2, R.id.widget_break_3,
                R.id.widget_break_4, R.id.widget_break_5, R.id.widget_break_6
            )

            // The full-width vertical timeline keeps every lesson readable in the redesigned widget.
            val visibleLessonCount = 7

            val views = RemoteViews(context.packageName, R.layout.widget_schedule).apply {
                // The widget is now a compact timetable dashboard. Medium sizes keep the
                // departure chip, live progress, seven lesson rows and bottom actions.
                // Tall sizes additionally reveal the metrics and the live next-lesson hero.
                setViewVisibility(R.id.widget_departure, if (compactWidget) android.view.View.GONE else android.view.View.VISIBLE)
                setViewVisibility(R.id.widget_stats_row, if (compactWidget || mediumWidget) android.view.View.GONE else android.view.View.VISIBLE)
                setViewVisibility(R.id.widget_footer, android.view.View.GONE)
                setViewVisibility(R.id.widget_actions_row, if (compactWidget) android.view.View.GONE else android.view.View.VISIBLE)
                setViewVisibility(R.id.widget_day_progress_row, if (compactWidget) android.view.View.GONE else android.view.View.VISIBLE)
                setViewVisibility(R.id.widget_hero, if (compactWidget || mediumWidget) android.view.View.GONE else android.view.View.VISIBLE)
                setTextViewText(R.id.widget_header, "5В  ·  ${ScheduleData.dayFullName(day)}, ${ScheduleData.dateLabelForDate(date)}")
                setTextViewText(R.id.widget_departure, "↗ Выход: $departure     ·     🔥 $streak")
                val widgetBackground = when (widgetTheme) {
                    1 -> R.drawable.bg_widget_theme_ocean
                    2 -> R.drawable.bg_widget_theme_rose
                    3 -> R.drawable.bg_widget_theme_emerald
                    4 -> R.drawable.bg_widget_theme_amoled
                    5 -> R.drawable.bg_widget_theme_midnight
                    6 -> R.drawable.bg_widget_theme_pure_black
                    7 -> R.drawable.bg_widget_theme_light
                    else -> R.drawable.bg_widget_ios27_glass
                }
                val accent = when (widgetTheme) {
                    1 -> 0xFF8BDCF5.toInt()
                    2 -> 0xFFFFB5D9.toInt()
                    3 -> 0xFF9CEBC7.toInt()
                    4 -> 0xFFD8D8E5.toInt()
                    5 -> 0xFFE2E8F0.toInt()
                    6 -> 0xFFFFFFFF.toInt()
                    7 -> 0xFF5B4BB1.toInt()
                    else -> 0xFFCDBFFF.toInt()
                }
                setTextColor(R.id.widget_header, accent)
                setTextColor(R.id.widget_departure, accent)
                setInt(R.id.widget_root, "setBackgroundResource", widgetBackground)
                setTextViewText(R.id.widget_lessons_count, "${lessons.size} УРОКОВ")
                setViewVisibility(R.id.widget_hw_count, if (showHomework) android.view.View.VISIBLE else android.view.View.GONE)
                setTextViewText(R.id.widget_hw_count, "ДЗ  $homeworkDone / $homeworkTotal")
                setTextColor(R.id.widget_status, accent)
                setTextColor(R.id.widget_lessons_count, accent)
                setTextColor(R.id.widget_hw_count, accent)
                setTextColor(R.id.widget_calendar, accent)
                if (widgetTheme == 7) {
                    setTextColor(R.id.widget_prev, accent)
                    setTextColor(R.id.widget_next, accent)
                    setTextColor(R.id.widget_status_time, 0xFF34384D.toInt())
                    setTextColor(R.id.widget_footer, 0xFF51458A.toInt())
                    setTextColor(R.id.widget_today, accent)
                    setTextColor(R.id.widget_calendar, accent)
                    setTextColor(R.id.widget_focus, 0xFFFFFFFF.toInt())
                    setTextColor(R.id.widget_open, 0xFFFFFFFF.toInt())
                    setInt(R.id.widget_prev, "setBackgroundResource", R.drawable.bg_widget_control_light)
                    setInt(R.id.widget_next, "setBackgroundResource", R.drawable.bg_widget_control_light)
                    setInt(R.id.widget_lessons_count, "setBackgroundResource", R.drawable.bg_widget_control_light)
                    setInt(R.id.widget_hw_count, "setBackgroundResource", R.drawable.bg_widget_control_light)
                    setInt(R.id.widget_today, "setBackgroundResource", R.drawable.bg_widget_control_light)
                    setInt(R.id.widget_calendar, "setBackgroundResource", R.drawable.bg_widget_control_light)
                    setInt(R.id.widget_focus, "setBackgroundResource", R.drawable.bg_widget_action_light)
                    setInt(R.id.widget_open, "setBackgroundResource", R.drawable.bg_widget_action_light)
                    setInt(R.id.widget_footer, "setBackgroundResource", R.drawable.bg_widget_footer_light)
                }
                setTextViewText(R.id.widget_status, status)
                setTextViewText(R.id.widget_status_time, statusTime)
                setTextViewText(
                    R.id.widget_day_progress_label,
                    if (lessons.isEmpty()) "ПРОГРЕСС ДНЯ · СВОБОДНЫЙ ДЕНЬ"
                    else "ПРОГРЕСС ДНЯ · ${dayProgress.completedLessons}/${lessons.size} УРОКОВ"
                )
                setTextColor(R.id.widget_day_progress_label, accent)
                val visibleSegments = lessons.take(7)
                setViewVisibility(
                    R.id.widget_day_segments,
                    if (visibleSegments.isEmpty() || compactWidget) android.view.View.GONE else android.view.View.VISIBLE
                )
                lessonProgressIds.forEachIndexed { index, progressId ->
                    val lesson = visibleSegments.getOrNull(index)
                    if (lesson == null) {
                        setViewVisibility(progressId, android.view.View.GONE)
                    } else {
                        setViewVisibility(progressId, android.view.View.VISIBLE)
                        val segmentProgress = when {
                            !isToday -> 0
                            now >= lesson.endMin -> 100
                            now in lesson.startMin until lesson.endMin ->
                                (((now - lesson.startMin) * 100f) /
                                    (lesson.endMin - lesson.startMin).coerceAtLeast(1)).toInt().coerceIn(0, 100)
                            else -> 0
                        }
                        setProgressBar(progressId, 100, segmentProgress, false)
                    }
                }
                breakProgressIds.forEachIndexed { index, progressId ->
                    val previous = visibleSegments.getOrNull(index)
                    val nextLesson = visibleSegments.getOrNull(index + 1)
                    if (previous == null || nextLesson == null) {
                        setViewVisibility(progressId, android.view.View.GONE)
                    } else {
                        setViewVisibility(progressId, android.view.View.VISIBLE)
                        val isCurrentBreak = isToday && now in previous.endMin until nextLesson.startMin
                        val breakPercent = if (isCurrentBreak) {
                            (((now - previous.endMin) * 100f) /
                                (nextLesson.startMin - previous.endMin).coerceAtLeast(1)).toInt().coerceIn(0, 100)
                        } else 0
                        setProgressBar(progressId, 100, breakPercent, false)
                    }
                }
                lessonViewIds.forEachIndexed { index, viewId ->
                    val rowText = if (index >= visibleLessonCount) null else {
                        lessonRows.getOrNull(index)
                            ?: if (lessons.isEmpty() && index == 0) "На этот день уроков нет." else null
                    }
                    if (rowText == null) {
                        setViewVisibility(viewId, android.view.View.GONE)
                    } else {
                        setViewVisibility(viewId, android.view.View.VISIBLE)
                        setTextViewText(viewId, rowText)
                        // Tapping any lesson opens the app on the exact date shown by the widget.
                        setOnClickPendingIntent(viewId, openAppIntent(context, appWidgetId, day, date.timeInMillis, lessons.getOrNull(index)?.number))
                        val lesson = lessons.getOrNull(index)
                        if (lesson == null) {
                            val emptyBackground = if (widgetTheme == 7) R.drawable.bg_widget_lesson_row_light else R.drawable.bg_widget_lesson_row
                            setInt(viewId, "setBackgroundResource", emptyBackground)
                            setTextColor(viewId, if (widgetTheme == 7) 0xFF34384D.toInt() else 0xFFD8D3EA.toInt())
                        } else {
                            val lessonNumber = lesson.number
                            val isActiveRow = active?.number == lessonNumber
                            val isNextRow = active == null && next?.number == lessonNumber && isToday
                            val isCompletedRow = isToday && lesson.endMin <= now
                            val homeworkKey = ScheduleData.homeworkKeyForDate(date, lesson.number)
                            val isHomeworkDone = prefs.getString(homeworkKey, "").orEmpty().isNotBlank() &&
                                prefs.getBoolean("${homeworkKey}_done", false)
                            val rowBackground = when {
                                isActiveRow -> if (widgetTheme == 7) R.drawable.bg_widget_lesson_active_light else when (widgetTheme) {
                                    1 -> R.drawable.bg_widget_lesson_active_ocean
                                    2 -> R.drawable.bg_widget_lesson_active_rose
                                    3 -> R.drawable.bg_widget_lesson_active_emerald
                                    4, 5, 6 -> R.drawable.bg_widget_lesson_active_amoled
                                    else -> R.drawable.bg_widget_lesson_active
                                }
                                isNextRow -> if (widgetTheme == 7) R.drawable.bg_widget_lesson_next_light else when (widgetTheme) {
                                    1 -> R.drawable.bg_widget_lesson_next_ocean
                                    2 -> R.drawable.bg_widget_lesson_next_rose
                                    3 -> R.drawable.bg_widget_lesson_next_emerald
                                    4, 5, 6 -> R.drawable.bg_widget_lesson_next_amoled
                                    else -> R.drawable.bg_widget_lesson_next
                                }
                                isCompletedRow || isHomeworkDone -> if (widgetTheme == 7) R.drawable.bg_widget_lesson_done_light else R.drawable.bg_widget_lesson_done
                                else -> if (widgetTheme == 7) R.drawable.bg_widget_lesson_row_light else R.drawable.bg_widget_lesson_row
                            }
                            setInt(viewId, "setBackgroundResource", rowBackground)
                            val subjectAccent = WidgetLessonVisuals.subjectAccent(lesson.subject, widgetTheme == 7)
                            val visual = WidgetLessonVisuals.resolve(lesson, active?.number, next?.number, isToday, now)
                            setTextColor(viewId, when (visual.state) {
                                WidgetLessonVisuals.State.ACTIVE -> if (widgetTheme >= 4 && widgetTheme != 7) 0xFFFFFFFF.toInt() else subjectAccent
                                WidgetLessonVisuals.State.NEXT -> subjectAccent
                                WidgetLessonVisuals.State.DONE -> if (widgetTheme == 7) 0xFF748176.toInt() else 0xFFAAA4C1.toInt()
                                WidgetLessonVisuals.State.UPCOMING -> subjectAccent
                            })
                        }
                    }
                }
                setTextViewText(
                    R.id.widget_footer,
                    if (!showHomework) "✎  Нажми, чтобы открыть приложение"
                    else if (nextHomework != null) "✎  ${nextHomework.first.subject}: ${nextHomework.second.take(34)}"
                    else if (homeworkTotal == 0) "✎  Нажми, чтобы добавить домашнее задание"
                    else "✓  Все задания дня выполнены  ·  $homeworkDone / $homeworkTotal"
                )

                setOnClickPendingIntent(R.id.widget_prev, broadcastIntent(context, appWidgetId, ACTION_PREVIOUS_DAY))
                setOnClickPendingIntent(R.id.widget_next, broadcastIntent(context, appWidgetId, ACTION_NEXT_DAY))
                setOnClickPendingIntent(R.id.widget_today, broadcastIntent(context, appWidgetId, ACTION_TODAY))
                setOnClickPendingIntent(R.id.widget_calendar, openCalendarIntent(context, appWidgetId))
                setOnClickPendingIntent(R.id.widget_focus, openFocusIntent(context, appWidgetId))
                setOnClickPendingIntent(R.id.widget_open, openAppIntent(context, appWidgetId, day, date.timeInMillis))
                setOnClickPendingIntent(R.id.widget_footer, openAppIntent(context, appWidgetId, day, date.timeInMillis))
                setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, appWidgetId, day, date.timeInMillis))
                setOnClickPendingIntent(R.id.widget_header, openAppIntent(context, appWidgetId, day, date.timeInMillis))
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}