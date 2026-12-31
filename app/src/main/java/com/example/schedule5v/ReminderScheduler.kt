package com.example.schedule5v

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import java.util.Calendar

object ReminderScheduler {
    const val ACTION_LESSON_REMINDER = "com.example.schedule5v.LESSON_REMINDER"
    const val EXTRA_SUBJECT = "reminder_subject"
    const val EXTRA_LESSON = "reminder_lesson"
    const val EXTRA_ROOM = "reminder_room"
    const val EXTRA_DATE = "reminder_date"

    const val KEY_ENABLED = "reminders_enabled"
    const val KEY_MINUTES = "reminders_minutes"
    const val KEY_SOUND = "reminders_sound"
    const val KEY_VIBRATION = "reminders_vibration"
    const val KEY_BYPASS_DND = "reminders_bypass_dnd"

    private const val CHANNEL_PREFIX = "lesson_reminders"

    fun canUseExactAlarms(context: Context): Boolean {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
    }

    fun hasDndAccess(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || manager.isNotificationPolicyAccessGranted
    }

    fun scheduleUpcoming(context: Context) {
        val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val enabled = prefs.getBoolean(KEY_ENABLED, true)
        val minutesBefore = prefs.getInt(KEY_MINUTES, 4).coerceIn(1, 30)
        val now = Calendar.getInstance()

        // Cancel this scheduler's upcoming window first, so changed settings never leave duplicates.
        for (offset in 0..8) {
            val date = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            // Clear every supported lesson slot, not only lessons still present in the timetable.
            // Otherwise removing or renumbering a lesson can leave its old alarm active.
            for (lessonNumber in 1..7) {
                val requestCode = requestCode(date, lessonNumber)
                val pending = pendingIntent(context, date, lessonNumber, requestCode)
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
        if (!enabled) return

        for (offset in 0..8) {
            val date = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val lessons = ScheduleData.getLessonsForDay(date.get(Calendar.DAY_OF_WEEK))
            lessons.forEach { lesson ->
                val trigger = (date.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, lesson.startMin / 60)
                    set(Calendar.MINUTE, lesson.startMin % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.MINUTE, -minutesBefore)
                }
                if (trigger.timeInMillis <= System.currentTimeMillis()) return@forEach
                val requestCode = requestCode(date, lesson.number)
                val intent = Intent(context, ReminderReceiver::class.java).apply {
                    action = ACTION_LESSON_REMINDER
                    putExtra(EXTRA_SUBJECT, lesson.subject)
                    putExtra(EXTRA_LESSON, lesson.number)
                    putExtra(EXTRA_ROOM, lesson.roomOrNote)
                    putExtra(EXTRA_DATE, date.get(Calendar.YEAR) * 1000 + date.get(Calendar.DAY_OF_YEAR))
                }
                val pending = PendingIntent.getBroadcast(
                    context, requestCode, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                try {
                    if (canUseExactAlarms(context)) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pending)
                    } else {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pending)
                    }
                } catch (_: SecurityException) {
                    // Permission may be revoked between the check and scheduling.
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pending)
                }
            }
        }
    }

    private fun requestCode(date: Calendar, lesson: Int): Int {
        val dateKey = date.get(Calendar.YEAR) * 1000 + date.get(Calendar.DAY_OF_YEAR)
        return dateKey * 10 + lesson
    }

    private fun pendingIntent(context: Context, date: Calendar, lesson: Int, code: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_LESSON_REMINDER
            putExtra(EXTRA_DATE, date.get(Calendar.YEAR) * 1000 + date.get(Calendar.DAY_OF_YEAR))
            putExtra(EXTRA_LESSON, lesson)
        }
        return PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showNotification(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(ScheduleData.PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, true)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val sound = prefs.getBoolean(KEY_SOUND, true)
        val vibration = prefs.getBoolean(KEY_VIBRATION, true)
        val bypassDnd = prefs.getBoolean(KEY_BYPASS_DND, true) && hasDndAccess(context)
        val channelId = "${CHANNEL_PREFIX}_${sound}_${vibration}_${bypassDnd}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "Уроки · напоминания",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Напоминания за несколько минут до начала урока"
                setSound(
                    if (sound) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) else null,
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                )
                enableVibration(vibration)
                if (vibration) vibrationPattern = longArrayOf(0, 250, 120, 250)
                setBypassDnd(bypassDnd)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }

        val lessonNumber = intent.getIntExtra(EXTRA_LESSON, 0)
        val subject = intent.getStringExtra(EXTRA_SUBJECT).orEmpty().ifBlank { "Следующий урок" }
        val room = intent.getStringExtra(EXTRA_ROOM).orEmpty()
        val dateKey = intent.getIntExtra(EXTRA_DATE, 0)
        val reminderDate = Calendar.getInstance().apply {
            if (dateKey > 0) {
                clear()
                set(Calendar.YEAR, dateKey / 1000)
                set(Calendar.DAY_OF_YEAR, dateKey % 1000)
            }
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(ScheduleWidgetProvider.EXTRA_OPEN_DAY, reminderDate.get(Calendar.DAY_OF_WEEK))
            putExtra(ScheduleWidgetProvider.EXTRA_OPEN_DATE, reminderDate.timeInMillis)
            putExtra(ScheduleWidgetProvider.EXTRA_OPEN_LESSON_NUMBER, lessonNumber)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openApp = PendingIntent.getActivity(
            context, requestCode(reminderDate, lessonNumber), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = buildString {
            append("До начала осталось ")
            append(prefs.getInt(KEY_MINUTES, 4).coerceIn(1, 30))
            append(" мин")
            if (room.isNotBlank()) append(" · $room")
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            Notification.Builder(context)
                .setSound(if (sound) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) else null)
                .setVibrate(if (vibration) longArrayOf(0, 250, 120, 250) else null)
                .setPriority(Notification.PRIORITY_MAX)
        }
        val notification = builder
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Через ${prefs.getInt(KEY_MINUTES, 4).coerceIn(1, 30)} мин · урок №$lessonNumber")
            .setContentText(subject + if (room.isNotBlank()) " · $room" else "")
            .setStyle(Notification.BigTextStyle().bigText("$subject\n$text"))
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        manager.notify(lessonNumber + (intent.getIntExtra(EXTRA_DATE, 0) % 100000) * 10, notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> ReminderScheduler.scheduleUpcoming(context)
            ReminderScheduler.ACTION_LESSON_REMINDER -> {
                ReminderScheduler.showNotification(context, intent)
                ReminderScheduler.scheduleUpcoming(context)
            }
        }
    }
}
