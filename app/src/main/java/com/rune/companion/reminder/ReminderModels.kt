package com.rune.companion.reminder

data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = ReminderSchedule.DEFAULT_HOUR,
    val minute: Int = ReminderSchedule.DEFAULT_MINUTE,
)

enum class ReminderError {
    SCHEDULE_FAILED,
    SAVE_FAILED,
}

data class ReminderUiState(
    val loaded: Boolean = false,
    val settings: ReminderSettings = ReminderSettings(),
    val error: ReminderError? = null,
)
