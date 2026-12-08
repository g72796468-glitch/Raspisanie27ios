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
        super.onReceive(context, intent)
        if (intent.action == ACTION_CYCLE_DAY) {
            val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
            val days = listOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY
            )
            val current = prefs.getInt(KEY_WIDGET_DAY, currentSchoolDay())
            val idx = days.indexOf(current)
            val next = days[(idx + 1) % days.size]
            prefs.edit().putInt(KEY_WIDGET_DAY, next).apply()
            refreshAll(context)
        }
    }

    companion object {
        const val ACTION_CYCLE_DAY = "com.example.schedule5v.ACTION_CYCLE_DAY"
        private const val KEY_WIDGET_DAY = "widget_selected_day"

        private fun currentSchoolDay(): Int {
            val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return when (dow) {
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY -> dow
                else -> Calendar.MONDAY
            }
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
            val day = prefs.getInt(KEY_WIDGET_DAY, currentSchoolDay())
            val depStr = ScheduleData.formatMinutes(ScheduleData.getDepartureMinutes(prefs))
            val lessons = ScheduleData.getLessonsForDay(day)

            val bodyText = if (lessons.isEmpty()) {
                "Выходной · нажми, чтобы сменить день"
            } else {
                lessons.take(5).joinToString("\n") { item ->
                    val em = ScheduleData.subjectEmoji(item.subject)
                    val room = if (item.roomOrNote.isNotBlank()) " (${item.roomOrNote.removePrefix("каб. ")})" else ""
                    val hw = prefs.getString("${ScheduleData.KEY_HW_PREFIX}${day}_${item.number}", "")
                        .orEmpty().trim()
                    val hwMark = if (hw.isNotEmpty()) " · ДЗ: $hw" else ""
                    "${item.number}. $em ${item.subject}$room$hwMark"
                }
            }

            val views = RemoteViews(context.packageName, R.layout.widget_schedule).apply {
                setTextViewText(R.id.widget_header, "5В · ${ScheduleData.dayFullName(day)} (тап — день)")
                setTextViewText(R.id.widget_departure, "🧤 Выход: $depStr · Уроков: ${lessons.size}")
                setTextViewText(R.id.widget_lessons, bodyText)

                val cycleIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_CYCLE_DAY
                }
                val pendingCycle = PendingIntent.getBroadcast(
                    context,
                    appWidgetId,
                    cycleIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pendingCycle)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
