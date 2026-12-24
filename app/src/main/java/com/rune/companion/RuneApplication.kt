package com.rune.companion

import android.app.Application
import com.rune.companion.backup.AndroidBackupStateStore
import com.rune.companion.backup.BackupController
import com.rune.companion.backup.BackupRestoreCoordinator
import com.rune.companion.backup.FileRestoreJournalStore
import com.rune.companion.backup.RecoveryResult
import com.rune.companion.reminder.DailyReminderScheduler
import com.rune.companion.reminder.ReminderSettingsStore

class RuneApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runRecovery()
    }

    fun retryRecovery(): Boolean {
        runRecovery()
        if (!recoveryBlocked) {
            BackupController.clearNotice()
            BackupController.refreshControllers(this)
        }
        return !recoveryBlocked
    }

    private fun runRecovery() {
        val result = runCatching {
            BackupRestoreCoordinator(
                store = AndroidBackupStateStore(this),
                journalStore = FileRestoreJournalStore(filesDir),
            ).recover()
        }.getOrDefault(RecoveryResult.BLOCKED)

        recoveryBlocked = result == RecoveryResult.BLOCKED
        when (result) {
            RecoveryResult.COMPLETED_TARGET,
            RecoveryResult.PREVIOUS_INTACT,
            RecoveryResult.ROLLED_BACK,
            -> reconcileReminder()
            RecoveryResult.NO_JOURNAL,
            RecoveryResult.BLOCKED,
            -> Unit
        }
    }

    private fun reconcileReminder() {
        runCatching {
            val settings = ReminderSettingsStore(applicationContext).load()
            val scheduler = DailyReminderScheduler(applicationContext)
            if (settings.enabled) {
                scheduler.schedule(settings)
            } else {
                scheduler.cancel()
            }
        }
    }

    companion object {
        @Volatile
        var recoveryBlocked: Boolean = false
            private set

        fun markRecoveryRequired() {
            recoveryBlocked = true
        }
    }
}
