package com.rune.companion.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rune.companion.RuneApplication

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (RuneApplication.recoveryBlocked) return
        val action = intent?.action ?: return
        if (action !in HANDLED_ACTIONS) return
        val appContext = context.applicationContext
        val settings = ReminderSettingsStore(appContext).load()
        if (!settings.enabled) return

        DailyReminderScheduler(appContext).schedule(settings)
    }

    private companion object {
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
