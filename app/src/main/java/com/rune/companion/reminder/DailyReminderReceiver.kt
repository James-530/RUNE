package com.rune.companion.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rune.companion.RuneApplication

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (RuneApplication.recoveryBlocked) return
        if (intent?.action != DailyReminderScheduler.ACTION_DAILY_REMINDER) return
        val appContext = context.applicationContext
        val settings = ReminderSettingsStore(appContext).load()
        if (!settings.enabled) return

        DailyReminderNotifier.show(appContext)
        DailyReminderScheduler(appContext).schedule(settings)
    }
}
