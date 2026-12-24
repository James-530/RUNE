package com.rune.companion.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.format.DateFormat
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.reminder.ReminderController
import com.rune.companion.reminder.ReminderError
import com.rune.companion.reminder.ReminderSchedule
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun RuneReminderSection(
    canPostNotifications: Boolean,
    onNotificationPermissionChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by ReminderController.uiState.collectAsState()
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingEnable by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ReminderController.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        ReminderController.refresh(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onNotificationPermissionChanged(granted)
        if (granted && pendingEnable) {
            permissionDenied = false
            ReminderController.setEnabled(context, true)
        } else if (!granted && pendingEnable) {
            permissionDenied = true
        }
        pendingEnable = false
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.reminder_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = RuneSilver,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.reminder_description),
            style = MaterialTheme.typography.bodyMedium,
            color = RuneSilver.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))

        if (!uiState.loaded) {
            Text(
                text = stringResource(R.string.reminder_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = RuneSilver.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
        } else {
            val settings = uiState.settings
            val toggleLabel = stringResource(R.string.reminder_toggle_label)
            val permissionWarning = when {
                settings.enabled && !canPostNotifications -> R.string.reminder_permission_revoked
                permissionDenied -> R.string.reminder_permission_denied
                else -> null
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = RuneSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.5f)),
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = toggleLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = RuneSilver,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = settings.enabled,
                            onCheckedChange = { checked ->
                                permissionDenied = false
                                if (checked && !canPostNotifications) {
                                    pendingEnable = true
                                    permissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    )
                                } else {
                                    pendingEnable = false
                                    ReminderController.setEnabled(context, checked)
                                }
                            },
                            modifier = Modifier.semantics {
                                contentDescription = toggleLabel
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = RuneAbyss,
                                checkedTrackColor = RuneCyan,
                                uncheckedThumbColor = RuneSilver,
                                uncheckedTrackColor = RuneViolet.copy(alpha = 0.35f),
                            ),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            R.string.reminder_time_format,
                            formatReminderTime(settings.hour, settings.minute),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RuneCyan,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                    ) {
                        Text(
                            text = stringResource(R.string.reminder_change_time),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (permissionWarning != null) {
                        Text(
                            text = stringResource(permissionWarning),
                            style = MaterialTheme.typography.bodySmall,
                            color = RuneCyan,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(
                            onClick = { openNotificationSettings(context) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                        ) {
                            Text(
                                text = stringResource(R.string.reminder_open_notification_settings),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    uiState.error?.let { error ->
                        val errorRes = when (error) {
                            ReminderError.SCHEDULE_FAILED -> R.string.reminder_error_schedule
                            ReminderError.SAVE_FAILED -> R.string.reminder_error_save
                        }
                        Text(
                            text = stringResource(errorRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = RuneCyan,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            if (showTimePicker) {
                NativeTimePickerDialog(
                    initialHour = settings.hour,
                    initialMinute = settings.minute,
                    onTimeSelected = { hour, minute ->
                        showTimePicker = false
                        ReminderController.setTime(context, hour, minute)
                    },
                    onDismiss = { showTimePicker = false },
                )
            }
        }
    }
}

@Composable
private fun NativeTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnSelected = rememberUpdatedState(onTimeSelected)
    val currentOnDismiss = rememberUpdatedState(onDismiss)

    DisposableEffect(initialHour, initialMinute) {
        val dialog = TimePickerDialog(
            context,
            { _, hour, minute -> currentOnSelected.value(hour, minute) },
            initialHour,
            initialMinute,
            DateFormat.is24HourFormat(context),
        )
        dialog.setOnDismissListener { currentOnDismiss.value() }
        dialog.show()
        onDispose {
            dialog.setOnDismissListener(null)
            dialog.dismiss()
        }
    }
}

private fun formatReminderTime(hour: Int, minute: Int): String {
    val safeHour = ReminderSchedule.normalizeHour(hour)
    val safeMinute = ReminderSchedule.normalizeMinute(minute)
    return LocalTime.of(safeHour, safeMinute)
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    try {
        context.startActivity(intent)
    } catch (error: RuntimeException) {
        Log.w("RuneReminderSection", "Unable to open notification settings", error)
    }
}
