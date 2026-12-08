package com.example.schedule5v

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE &&
            intent.getBooleanExtra(EXTRA_CYCLE_DAY, false)
        ) {
            cycleToNextDay(context)
            refreshAll(context)
            return
        }
        if (intent.action == ACTION_CYCLE_DAY) {
            cycleToNextDay(context)
            refreshAll(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_CYCLE_DAY = "com.example.schedule5v.ACTION_CYCLE_DAY"
        const val EXTRA_CYCLE_DAY = "com.example.schedule5v.EXTRA_CYCLE_DAY"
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

        private fun cycleToNextDay(context: Context) {
            val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getInt(KEY_WIDGET_DAY, currentSchoolDay())
            val idx = SCHOOL_DAYS.indexOf(current)
            val nextIdx = if (idx >= 0) (idx + 1) % SCHOOL_DAYS.size else 0
            val nextDay = SCHOOL_DAYS[nextIdx]
            prefs.edit().putInt(KEY_WIDGET_DAY, nextDay).commit()
        }

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val cn = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = mgr.getAppWidgetIds(cn)
            for (id in ids) {
                updateSingleWidget(context, mgr, id)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            val storedDay = prefs.getInt(KEY_WIDGET_DAY, currentSchoolDay())
            val day = if (storedDay in SCHOOL_DAYS) storedDay else Calendar.MONDAY
            val depStr = ScheduleData.formatMinutes(ScheduleData.getDepartureMinutes(prefs))
            val streak = ScheduleData.getStreak(prefs)
            val lessons = ScheduleData.getLessonsForDay(day)

            val bodyText = if (lessons.isEmpty()) {
                "Выходной · нажми, чтобы сменить день"
            } else {
                lessons.joinToString("\n") { item ->
                    val em = ScheduleData.subjectEmoji(item.subject)
                    val room = if (item.roomOrNote.isNotBlank()) " · ${item.roomOrNote}" else ""
                    val hw = prefs.getString("${ScheduleData.KEY_HW_PREFIX}${day}_${item.number}", "")
                        .orEmpty().trim()
                    val hwMark = if (hw.isNotEmpty()) "\n    ↳ ДЗ: $hw" else ""
                    "${item.number}. $em ${item.subject}$room (${item.timeLabel})$hwMark"
                }
            }

            val firstTime = lessons.firstOrNull()?.timeLabel?.substringBefore("–") ?: "--:--"
            val lastTime = lessons.lastOrNull()?.timeLabel?.substringAfter("–") ?: "--:--"
            val footerText = if (lessons.isNotEmpty()) {
                "🕒 $firstTime–$lastTime  ·  🔥 $streak дн.  ·  тап — след. день"
            } else {
                "🔥 $streak дн.  ·  тап — след. день"
            }

            val cycleIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                component = ComponentName(context, ScheduleWidgetProvider::class.java)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
                putExtra(EXTRA_CYCLE_DAY, true)
                putExtra("cycle_tick", System.currentTimeMillis())
            }

            val pendingCycle = PendingIntent.getBroadcast(
                context,
                appWidgetId,
                cycleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_schedule).apply {
                setTextViewText(R.id.widget_header, "🧊 5В · ${ScheduleData.dayFullName(day)}")
                setTextViewText(R.id.widget_departure, "🧤 Выход: $depStr  ·  Уроков: ${lessons.size}")
                setTextViewText(R.id.widget_lessons, "$bodyText\n\n$footerText")
                setOnClickPendingIntent(R.id.widget_root, pendingCycle)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
