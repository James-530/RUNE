package com.rune.companion.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.rune.companion.R
import com.rune.companion.backup.BackupController
import com.rune.companion.backup.BackupNotice
import com.rune.companion.backup.BackupOperation
import com.rune.companion.backup.BackupSummary
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun RuneBackupSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uiState by BackupController.uiState.collectAsState()

    LaunchedEffect(uiState.notice) {
        if (uiState.notice == BackupNotice.RESTORE_RECOVERY_REQUIRED) {
            (context as? Activity)?.recreate()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            BackupController.export(context, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            BackupController.readImport(context, uri)
        }
    }

    val operation = uiState.operation
    val workingLabel = stringResource(R.string.backup_working)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.backup_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = RuneSilver,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.backup_description),
            style = MaterialTheme.typography.bodyMedium,
            color = RuneSilver.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = RuneSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.5f)),
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TextButton(
                    onClick = {
                        BackupController.clearNotice()
                        exportLauncher.launch("rune-backup-${LocalDate.now()}.json")
                    },
                    enabled = operation == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    if (operation == BackupOperation.EXPORTING) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(18.dp)
                                .semantics { contentDescription = workingLabel },
                            color = RuneCyan,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.backup_export),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                TextButton(
                    onClick = {
                        BackupController.clearNotice()
                        importLauncher.launch(
                            arrayOf(
                                "application/json",
                                "text/plain",
                                "application/octet-stream",
                                "*/*",
                            ),
                        )
                    },
                    enabled = operation == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    if (operation == BackupOperation.READING) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(18.dp)
                                .semantics { contentDescription = workingLabel },
                            color = RuneCyan,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.backup_import),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (operation != null) {
                    Text(
                        text = workingLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = RuneSilver.copy(alpha = 0.72f),
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }
        }

        uiState.notice?.let { notice ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(noticeStringRes(notice)),
                style = MaterialTheme.typography.bodySmall,
                color = if (notice.isSuccess()) RuneCyan else RuneSilver,
                textAlign = TextAlign.Center,
            )
        }
    }

    val pending = uiState.pendingImport
    if (pending != null) {
        RestoreConfirmationDialog(
            summary = pending.summary,
            restoring = operation == BackupOperation.RESTORING,
            onConfirm = {
                BackupController.confirmRestore(context)
            },
            onDismiss = {
                if (operation == null) {
                    BackupController.cancelPendingImport()
                }
            },
        )
    }
}

@Composable
private fun RestoreConfirmationDialog(
    summary: BackupSummary,
    restoring: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val reminderText = if (summary.reminderEnabled) {
        val time = LocalTime.of(summary.reminderHour, summary.reminderMinute)
            .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
        stringResource(R.string.backup_summary_reminder_on, time)
    } else {
        stringResource(R.string.backup_summary_reminder_off)
    }
    val workingLabel = stringResource(R.string.backup_working)

    AlertDialog(
        onDismissRequest = { if (!restoring) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.backup_confirm_title),
                color = RuneSilver,
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.backup_confirm_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(
                        R.string.backup_summary_claims,
                        summary.claimCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver.copy(alpha = 0.86f),
                )
                Text(
                    text = stringResource(
                        R.string.backup_summary_xp,
                        summary.totalXp,
                        summary.level,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver.copy(alpha = 0.86f),
                )
                Text(
                    text = stringResource(
                        R.string.backup_summary_achievements,
                        summary.unlockedAchievementCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver.copy(alpha = 0.86f),
                )
                Text(
                    text = stringResource(
                        R.string.backup_summary_bond,
                        summary.bondPoints,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver.copy(alpha = 0.86f),
                )
                Text(
                    text = stringResource(
                        R.string.backup_summary_cosmetics,
                        summary.equippedCosmeticCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver.copy(alpha = 0.86f),
                )
                Text(
                    text = stringResource(
                        R.string.backup_summary_memories,
                        summary.memoryCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver.copy(alpha = 0.86f),
                )
                Text(
                    text = reminderText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RuneSilver.copy(alpha = 0.86f),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.backup_summary_quick_ball),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.72f),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !restoring,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 156.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RuneCyan,
                    contentColor = RuneAbyss,
                ),
            ) {
                if (restoring) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(18.dp)
                            .semantics { contentDescription = workingLabel },
                        color = RuneAbyss,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.backup_confirm_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !restoring,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
            ) {
                Text(
                    text = stringResource(R.string.backup_confirm_cancel),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        containerColor = RuneSurface,
    )
}

private fun noticeStringRes(notice: BackupNotice): Int = when (notice) {
    BackupNotice.EXPORT_SUCCESS -> R.string.backup_export_success
    BackupNotice.EXPORT_FAILED -> R.string.backup_export_failed
    BackupNotice.EXPORT_TOO_LARGE -> R.string.backup_export_too_large
    BackupNotice.IMPORT_FILE_TOO_LARGE -> R.string.backup_import_too_large
    BackupNotice.IMPORT_INVALID -> R.string.backup_import_invalid
    BackupNotice.IMPORT_UNSUPPORTED_VERSION -> R.string.backup_import_unsupported_version
    BackupNotice.IMPORT_FAILED -> R.string.backup_import_failed
    BackupNotice.RESTORE_SUCCESS -> R.string.backup_restore_success
    BackupNotice.RESTORE_NOT_STARTED -> R.string.backup_restore_not_started
    BackupNotice.RESTORE_FAILED_ROLLED_BACK -> R.string.backup_restore_failed_rolled_back
    BackupNotice.RESTORE_RECOVERY_REQUIRED -> R.string.backup_restore_recovery_required
}

private fun BackupNotice.isSuccess(): Boolean =
    this == BackupNotice.EXPORT_SUCCESS || this == BackupNotice.RESTORE_SUCCESS
