package com.example.schedule5v

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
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
            ACTION_MINUTE_TICK -> refreshAll(context)
            ACTION_NEXT_DAY -> {
                moveDay(context, 1)
                refreshAll(context)
            }
            ACTION_PREVIOUS_DAY -> {
                moveDay(context, -1)
                refreshAll(context)
            }
            ACTION_TODAY -> {
                val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
                val schoolDay = if (today in SCHOOL_DAYS) today else Calendar.MONDAY
                context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putInt(KEY_WIDGET_DAY, schoolDay).apply()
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
        const val ACTION_NEXT_DAY = "com.example.schedule5v.WIDGET_NEXT_DAY"
        const val ACTION_PREVIOUS_DAY = "com.example.schedule5v.WIDGET_PREVIOUS_DAY"
        const val ACTION_TODAY = "com.example.schedule5v.WIDGET_TODAY"
        private const val ACTION_MINUTE_TICK = "com.example.schedule5v.WIDGET_MINUTE_TICK"
        private const val KEY_WIDGET_DAY = "widget_selected_day"

        private val SCHOOL_DAYS = listOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )

        private fun currentSchoolDay(): Int {
            val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return if (dow in SCHOOL_DAYS) dow else Calendar.MONDAY
        }

        private fun moveDay(context: Context, direction: Int) {
            val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getInt(KEY_WIDGET_DAY, currentSchoolDay())
            val index = SCHOOL_DAYS.indexOf(current).coerceAtLeast(0)
            val nextIndex = (index + direction + SCHOOL_DAYS.size) % SCHOOL_DAYS.size
            prefs.edit().putInt(KEY_WIDGET_DAY, SCHOOL_DAYS[nextIndex]).apply()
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
            alarmManager.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + 60_000L,
                60_000L,
                pendingIntent
            )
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

        private fun openAppIntent(context: Context, appWidgetId: Int, day: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_DAY, day)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId + 8000,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun openHomeworkIntent(
            context: Context,
            appWidgetId: Int,
            day: Int? = null,
            lessonNumber: Int? = null
        ): PendingIntent {
            val intent = Intent(context, HomeworkActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (day != null && lessonNumber != null) {
                    putExtra(HomeworkActivity.EXTRA_WIDGET_DAY, day)
                    putExtra(HomeworkActivity.EXTRA_WIDGET_LESSON, lessonNumber)
                }
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId * 100 + (lessonNumber ?: 0) + 10000,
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

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            val storedDay = prefs.getInt(KEY_WIDGET_DAY, currentSchoolDay())
            val day = if (storedDay in SCHOOL_DAYS) storedDay else Calendar.MONDAY
            val lessons = ScheduleData.getLessonsForDay(day)
            val departureMin = ScheduleData.getDepartureMinutes(prefs)
            val departure = ScheduleData.formatMinutes(departureMin)
            val streak = ScheduleData.getStreak(prefs)
            val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            val now = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) * 60 +
                Calendar.getInstance().get(Calendar.MINUTE)
            val isToday = today == day

            val active = if (isToday) lessons.firstOrNull { now in it.startMin until it.endMin } else null
            val next = if (isToday) lessons.firstOrNull { it.startMin > now } else lessons.firstOrNull()
            val status: String
            val statusTime: String
            val progress: Int

            when {
                lessons.isEmpty() -> {
                    status = "Свободный день"
                    statusTime = "Отдых"
                    progress = 100
                }
                active != null -> {
                    status = "ИДЁТ УРОК №${active.number}"
                    val left = (active.endMin - now).coerceAtLeast(0)
                    statusTime = "осталось ${left} мин"
                    progress = (((now - active.startMin) * 100f) /
                        (active.endMin - active.startMin).coerceAtLeast(1)).toInt().coerceIn(0, 100)
                }
                isToday && now < departureMin -> {
                    status = "ДО ВЫХОДА · ${departure}"
                    val left = (departureMin - now).coerceAtLeast(0)
                    statusTime = if (left >= 60) "через ${left / 60} ч ${left % 60} мин" else "через ${left} мин"
                    progress = 0
                }
                next != null && isToday -> {
                    status = "ДАЛЬШЕ · УРОК №${next.number}"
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
                    statusTime = if (isToday && day == Calendar.FRIDAY) "До понедельника" else if (isToday) "До завтра" else "Первый · ${lessons.first().timeLabel.substringBefore("–").trim()}"
                    progress = if (isToday) 100 else 0
                }
            }

            val widgetTheme = prefs.getInt(MainActivity.KEY_WIDGET_THEME, 0).coerceIn(0, 16)
            val showRooms = prefs.getBoolean(MainActivity.KEY_WIDGET_ROOMS, true)
            val showHomework = prefs.getBoolean(MainActivity.KEY_WIDGET_HOMEWORK, true)
            val lessonRows = lessons.take(7).map { lesson ->
                val hwKey = ScheduleData.homeworkKey(day, lesson.number)
                val hw = prefs.getString(hwKey, "").orEmpty().trim()
                val done = prefs.getBoolean("${hwKey}_done", false)
                val mark = if (!showHomework) "" else when {
                    done -> "  ✓"
                    hw.isNotBlank() -> "  · ДЗ"
                    else -> ""
                }
                val compactSubject = when {
                    lesson.subject.contains("труд", ignoreCase = true) -> "Технология"
                    lesson.subject.contains("физкультур", ignoreCase = true) -> "Физ-ра"
                    lesson.subject.contains("наг. геометр", ignoreCase = true) -> "Геометрия"
                    lesson.subject.contains("англий", ignoreCase = true) -> "Англ. язык"
                    lesson.subject.contains("окружающ", ignoreCase = true) -> "Окр. мир"
                    lesson.subject.contains("русский", ignoreCase = true) -> "Русский"
                    lesson.subject.contains("литератур", ignoreCase = true) -> "Литература"
                    lesson.subject.contains("информат", ignoreCase = true) -> "Информатика"
                    lesson.subject.contains("математ", ignoreCase = true) -> "Математика"
                    else -> lesson.subject
                }
                val left = "${lesson.number}  ${ScheduleData.subjectEmoji(lesson.subject)} $compactSubject$mark"
                val room = if (showRooms && lesson.roomOrNote.isNotBlank()) " · ${lesson.roomOrNote}" else ""
                val right = "${lesson.timeLabel}$room"
                left to right
            }
            val homeworkLessons = lessons.filter { lesson ->
                prefs.getString(ScheduleData.homeworkKey(day, lesson.number), "").orEmpty().isNotBlank()
            }
            val homeworkTotal = homeworkLessons.size
            val homeworkDone = homeworkLessons.count { lesson ->
                val key = ScheduleData.homeworkKey(day, lesson.number)
                prefs.getBoolean("${key}_done", false)
            }

            val lessonViewIds = intArrayOf(
                R.id.widget_lesson_1,
                R.id.widget_lesson_2,
                R.id.widget_lesson_3,
                R.id.widget_lesson_4,
                R.id.widget_lesson_5,
                R.id.widget_lesson_6,
                R.id.widget_lesson_7
            )
            val lessonSubjectIds = intArrayOf(
                R.id.widget_lesson_1_subject, R.id.widget_lesson_2_subject,
                R.id.widget_lesson_3_subject, R.id.widget_lesson_4_subject,
                R.id.widget_lesson_5_subject, R.id.widget_lesson_6_subject,
                R.id.widget_lesson_7_subject
            )
            val lessonTimeIds = intArrayOf(
                R.id.widget_lesson_1_time, R.id.widget_lesson_2_time,
                R.id.widget_lesson_3_time, R.id.widget_lesson_4_time,
                R.id.widget_lesson_5_time, R.id.widget_lesson_6_time,
                R.id.widget_lesson_7_time
            )

            val views = RemoteViews(context.packageName, R.layout.widget_schedule).apply {
                setTextViewText(R.id.widget_header, "5В  ·  ${ScheduleData.dayFullName(day)}  ·  ${ScheduleData.dateLabelForDay(day)}")
                setTextViewText(R.id.widget_departure, "↗ Выход: $departure     ·     🔥 $streak")
                val widgetBackground = when (widgetTheme) {
                    1 -> R.drawable.bg_widget_theme_ocean
                    2 -> R.drawable.bg_widget_theme_rose
                    3 -> R.drawable.bg_widget_theme_emerald
                    4 -> R.drawable.bg_widget_theme_amoled
                    5 -> R.drawable.bg_widget_theme_midnight
                    6 -> R.drawable.bg_widget_theme_pure_black
                    7 -> R.drawable.bg_widget_theme_sunset
                    8 -> R.drawable.bg_widget_theme_cyber
                    9 -> R.drawable.bg_widget_theme_arctic
                    10 -> R.drawable.bg_widget_theme_cherry
                    11 -> R.drawable.bg_widget_theme_lavender
                    12 -> R.drawable.bg_widget_theme_solar
                    13 -> R.drawable.bg_widget_theme_mint
                    14 -> R.drawable.bg_widget_theme_crimson
                    15 -> R.drawable.bg_widget_theme_sand
                    16 -> R.drawable.bg_widget_theme_cloud
                    else -> R.drawable.bg_widget_ios27_glass
                }
                val accent = when (widgetTheme) {
                    1 -> 0xFF8BDCF5.toInt()
                    2 -> 0xFFFFB5D9.toInt()
                    3 -> 0xFF9CEBC7.toInt()
                    4 -> 0xFFD8D8E5.toInt()
                    5 -> 0xFFE2E8F0.toInt()
                    6 -> 0xFFFFFFFF.toInt()
                    7 -> 0xFFFFC49A.toInt()
                    8 -> 0xFFDCB8FF.toInt()
                    9 -> 0xFFBDEEFF.toInt()
                    10 -> 0xFFFFC0D6.toInt()
                    11 -> 0xFFE0C8FF.toInt()
                    12 -> 0xFFFFE0A3.toInt()
                    13 -> 0xFF9DEBD8.toInt()
                    14 -> 0xFFFFB5BC.toInt()
                    15 -> 0xFFE9D0AE.toInt()
                    16 -> 0xFFDCE8F5.toInt()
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
                setTextViewText(R.id.widget_status, status)
                setTextViewText(R.id.widget_status_time, statusTime)
                val inLessonBreak = isToday && lessons.zipWithNext().any { (previous, following) ->
                    now >= previous.endMin && now < following.startMin
                }
                val showProgress = active != null || inLessonBreak
                setViewVisibility(R.id.widget_progress, if (showProgress) android.view.View.VISIBLE else android.view.View.GONE)
                if (showProgress) setProgressBar(R.id.widget_progress, 100, progress, false)
                lessonViewIds.forEachIndexed { index, viewId ->
                    val rowText = lessonRows.getOrNull(index)
                        ?: if (lessons.isEmpty() && index == 0) ("На этот день уроков нет." to "") else null
                    if (rowText == null) {
                        setViewVisibility(viewId, android.view.View.GONE)
                    } else {
                        setViewVisibility(viewId, android.view.View.VISIBLE)
                        setTextViewText(lessonSubjectIds[index], rowText.first)
                        setTextViewText(lessonTimeIds[index], rowText.second)
                        val lesson = lessons.getOrNull(index)
                        val lessonNumber = lesson?.number ?: -1
                        val isActiveRow = lesson != null && active?.number == lessonNumber
                        val isNextRow = lesson != null && active == null && next?.number == lessonNumber && isToday
                        val isCompletedRow = lesson != null && isToday && lesson.endMin <= now
                        val isHomeworkDone = lesson?.let {
                            prefs.getBoolean("${ScheduleData.homeworkKey(day, it.number)}_done", false)
                        } ?: false
                        val rowBackground = when {
                            isActiveRow -> when (widgetTheme) {
                                1 -> R.drawable.bg_widget_lesson_active_ocean
                                2 -> R.drawable.bg_widget_lesson_active_rose
                                3 -> R.drawable.bg_widget_lesson_active_emerald
                                4, 5, 6 -> R.drawable.bg_widget_lesson_active_amoled
                                else -> R.drawable.bg_widget_lesson_active
                            }
                            isNextRow -> when (widgetTheme) {
                                1 -> R.drawable.bg_widget_lesson_next_ocean
                                2 -> R.drawable.bg_widget_lesson_next_rose
                                3 -> R.drawable.bg_widget_lesson_next_emerald
                                4, 5, 6 -> R.drawable.bg_widget_lesson_next_amoled
                                else -> R.drawable.bg_widget_lesson_next
                            }
                            isCompletedRow || isHomeworkDone -> R.drawable.bg_widget_lesson_done
                            else -> R.drawable.bg_widget_lesson_row
                        }
                        setInt(viewId, "setBackgroundResource", rowBackground)
                        val rowTextColor = when {
                            isActiveRow -> if (widgetTheme >= 4) 0xFFFFFFFF.toInt() else accent
                            isNextRow -> accent
                            isCompletedRow -> 0xFFAAA4C1.toInt()
                            else -> 0xFFD8D3EA.toInt()
                        }
                        setTextColor(lessonSubjectIds[index], rowTextColor)
                        setTextColor(lessonTimeIds[index], if (isActiveRow || isNextRow) rowTextColor else 0xFFAAA3C4.toInt())
                    }
                }
                setViewVisibility(R.id.widget_footer, android.view.View.GONE)

                setOnClickPendingIntent(R.id.widget_prev, broadcastIntent(context, appWidgetId, ACTION_PREVIOUS_DAY))
                setOnClickPendingIntent(R.id.widget_next, broadcastIntent(context, appWidgetId, ACTION_NEXT_DAY))
                setOnClickPendingIntent(R.id.widget_today, broadcastIntent(context, appWidgetId, ACTION_TODAY))
                setOnClickPendingIntent(R.id.widget_homework, openHomeworkIntent(context, appWidgetId))
                setOnClickPendingIntent(R.id.widget_focus, openFocusIntent(context, appWidgetId))
                setOnClickPendingIntent(R.id.widget_open, openAppIntent(context, appWidgetId, day))
                setOnClickPendingIntent(R.id.widget_footer, openHomeworkIntent(context, appWidgetId))
                lessonViewIds.forEachIndexed { index, viewId ->
                    val lesson = lessons.getOrNull(index)
                    if (lesson != null) {
                        setOnClickPendingIntent(viewId, openHomeworkIntent(context, appWidgetId, day, lesson.number))
                    }
                }
                setOnClickPendingIntent(R.id.widget_root, openAppIntent(context, appWidgetId, day))
                setOnClickPendingIntent(R.id.widget_header, openAppIntent(context, appWidgetId, day))
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
