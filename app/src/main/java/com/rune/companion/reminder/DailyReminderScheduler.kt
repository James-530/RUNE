package com.rune.companion.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import java.time.ZonedDateTime

class DailyReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(
        settings: ReminderSettings,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Boolean {
        if (!settings.enabled) {
            cancel()
            return true
        }
        return try {
            val triggerAtMillis = ReminderSchedule.nextTrigger(
                now = now,
                hour = settings.hour,
                minute = settings.minute,
            ).toInstant().toEpochMilli()
            val pendingIntent = alarmPendingIntent(appContext)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
            true
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to schedule daily reminder", error)
            false
        }
    }

    fun cancel() {
        try {
            val pendingIntent = alarmPendingIntent(appContext)
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to cancel daily reminder", error)
        }
    }

    companion object {
        private const val TAG = "DailyReminderScheduler"
        private const val REQUEST_CODE = 2001
        internal const val ACTION_DAILY_REMINDER =
            "com.rune.companion.reminder.action.DAILY_REMINDER"

        private fun alarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, DailyReminderReceiver::class.java)
                .setAction(ACTION_DAILY_REMINDER)
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
