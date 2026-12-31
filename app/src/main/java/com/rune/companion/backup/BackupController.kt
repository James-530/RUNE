package com.rune.companion.backup

import android.content.Context
import android.net.Uri
import android.util.Log
import com.rune.companion.RuneApplication
import com.rune.companion.achievements.AchievementController
import com.rune.companion.bond.BondController
import com.rune.companion.collection.CollectionController
import com.rune.companion.customization.CustomizationController
import com.rune.companion.memory.EchoArchiveController
import com.rune.companion.progression.ProgressionController
import com.rune.companion.quickball.QuickBallController
import com.rune.companion.quests.QuestController
import com.rune.companion.reminder.ReminderController
import com.rune.companion.rituals.DailyRitualController
import com.rune.companion.ui.customization.CustomizationArtwork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

enum class BackupOperation {
    EXPORTING,
    READING,
    RESTORING,
}

enum class BackupNotice {
    EXPORT_SUCCESS,
    EXPORT_FAILED,
    EXPORT_TOO_LARGE,
    IMPORT_FILE_TOO_LARGE,
    IMPORT_INVALID,
    IMPORT_UNSUPPORTED_VERSION,
    IMPORT_FAILED,
    RESTORE_SUCCESS,
    RESTORE_NOT_STARTED,
    RESTORE_FAILED_ROLLED_BACK,
    RESTORE_RECOVERY_REQUIRED,
}

data class PendingBackupImport(
    val target: BackupData,
    val summary: BackupSummary,
)

data class BackupUiState(
    val operation: BackupOperation? = null,
    val notice: BackupNotice? = null,
    val pendingImport: PendingBackupImport? = null,
)

object BackupController {
    private const val TAG = "BackupController"
    private val operationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun clearNotice() {
        if (_uiState.value.operation == null) {
            _uiState.value = _uiState.value.copy(notice = null)
        }
    }

    fun cancelPendingImport() {
        if (_uiState.value.operation == null) {
            _uiState.value = _uiState.value.copy(
                pendingImport = null,
                notice = null,
            )
        }
    }

    fun export(context: Context, uri: Uri) {
        if (!begin(BackupOperation.EXPORTING, clearPending = true)) return
        val appContext = context.applicationContext
        operationScope.launch {
            val notice = performExport(appContext, uri)
            _uiState.value = _uiState.value.copy(
                operation = null,
                notice = notice,
            )
        }
    }

    fun readImport(context: Context, uri: Uri) {
        if (!begin(BackupOperation.READING, clearPending = true)) return
        val appContext = context.applicationContext
        operationScope.launch {
            val outcome = performImportRead(appContext, uri)
            _uiState.value = when (outcome) {
                is ImportReadOutcome.Valid -> BackupUiState(
                    operation = null,
                    notice = null,
                    pendingImport = PendingBackupImport(
                        target = outcome.target,
                        summary = outcome.summary,
                    ),
                )
                is ImportReadOutcome.Failed -> BackupUiState(
                    operation = null,
                    notice = outcome.notice,
                    pendingImport = null,
                )
            }
        }
    }

    fun confirmRestore(context: Context) {
        val pending = _uiState.value.pendingImport ?: return
        if (!begin(BackupOperation.RESTORING, clearPending = false)) return
        val appContext = context.applicationContext
        operationScope.launch {
            val outcome = try {
                BackupRestoreCoordinator(
                    store = AndroidBackupStateStore(appContext),
                    journalStore = FileRestoreJournalStore(appContext.filesDir),
                ).restore(pending.target)
            } catch (error: Exception) {
                Log.w(TAG, "Unable to start restore", error)
                RestoreResult.ABORTED
            }
            if (outcome == RestoreResult.SUCCESS) {
                refreshControllers(appContext)
            }
            if (outcome == RestoreResult.FAILED_ROLLBACK_PENDING) {
                RuneApplication.markRecoveryRequired()
                if (QuickBallController.isRunning.value) {
                    runCatching { QuickBallController.hide(appContext) }
                }
            }
            val notice = when (outcome) {
                RestoreResult.SUCCESS -> BackupNotice.RESTORE_SUCCESS
                RestoreResult.ABORTED -> BackupNotice.RESTORE_NOT_STARTED
                RestoreResult.FAILED_ROLLED_BACK -> BackupNotice.RESTORE_FAILED_ROLLED_BACK
                RestoreResult.FAILED_ROLLBACK_PENDING -> BackupNotice.RESTORE_RECOVERY_REQUIRED
            }
            _uiState.value = BackupUiState(
                operation = null,
                notice = notice,
                pendingImport = null,
            )
        }
    }

    internal fun refreshControllers(context: Context) {
        runCatching { QuestController.reload(context) }
            .onFailure { Log.w(TAG, "Unable to reload quest state", it) }
        runCatching { ProgressionController.reload(context) }
            .onFailure { Log.w(TAG, "Unable to reload progression state", it) }
        runCatching { AchievementController.reload(context) }
            .onFailure { Log.w(TAG, "Unable to reload achievement state", it) }
        runCatching { BondController.reload(context) }
            .onFailure { Log.w(TAG, "Unable to reload bond state", it) }
        runCatching { DailyRitualController.reload(context) }
            .onFailure { Log.w(TAG, "Unable to reload daily ritual state", it) }
        runCatching { CustomizationController.reload(context) }
            .onFailure { Log.w(TAG, "Unable to reload customization state", it) }
        runCatching { EchoArchiveController.reload(context) }
            .onFailure { Log.w(TAG, "Unable to reload Echo Archive state", it) }
        runCatching { CollectionController.refresh(context) }
            .onFailure { Log.w(TAG, "Unable to reload collection state", it) }
        runCatching { ReminderController.reload(context) }
            .onFailure { Log.w(TAG, "Unable to reload reminder state", it) }
    }

    private fun begin(operation: BackupOperation, clearPending: Boolean): Boolean {
        val current = _uiState.value
        if (current.operation != null) return false
        _uiState.value = current.copy(
            operation = operation,
            notice = null,
            pendingImport = if (clearPending) null else current.pendingImport,
        )
        return true
    }

    private fun performExport(context: Context, uri: Uri): BackupNotice {
        return try {
            val data = BackupValidator.validateData(AndroidBackupStateStore(context).capture())
            val backup = RuneBackup(
                exportedAtEpochMillis = System.currentTimeMillis(),
                data = data,
            )
            val encoded = BackupCodec.encode(backup).toByteArray(Charsets.UTF_8)
            if (encoded.size > BackupValidator.MAX_BACKUP_BYTES) {
                return BackupNotice.EXPORT_TOO_LARGE
            }
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Unable to open export destination")
            output.use { stream ->
                stream.write(encoded)
                stream.flush()
            }
            BackupNotice.EXPORT_SUCCESS
        } catch (error: Exception) {
            Log.w(TAG, "Unable to export backup", error)
            BackupNotice.EXPORT_FAILED
        }
    }

    private fun performImportRead(context: Context, uri: Uri): ImportReadOutcome {
        return try {
            val bytes = readBounded(context, uri)
            val text = decodeStrictUtf8(bytes)
            val backup = BackupCodec.decode(text)
            val target = BackupValidator.validate(backup)
            val availableItemIds = CustomizationArtwork.availableItemIds(context)
            val normalizedTarget = target.copy(
                customization = BackupValidator.normalizeCosmeticAvailability(
                    target.customization,
                    availableItemIds,
                ),
            )
            ImportReadOutcome.Valid(
                target = normalizedTarget,
                summary = BackupValidator.summarize(normalizedTarget),
            )
        } catch (_: BackupFileTooLargeException) {
            ImportReadOutcome.Failed(BackupNotice.IMPORT_FILE_TOO_LARGE)
        } catch (_: UnsupportedBackupVersionException) {
            ImportReadOutcome.Failed(BackupNotice.IMPORT_UNSUPPORTED_VERSION)
        } catch (_: BackupFormatException) {
            ImportReadOutcome.Failed(BackupNotice.IMPORT_INVALID)
        } catch (_: BackupValidationException) {
            ImportReadOutcome.Failed(BackupNotice.IMPORT_INVALID)
        } catch (error: Exception) {
            Log.w(TAG, "Unable to read backup", error)
            ImportReadOutcome.Failed(BackupNotice.IMPORT_FAILED)
        }
    }

    private fun readBounded(context: Context, uri: Uri): ByteArray {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open backup file")
        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > BackupValidator.MAX_BACKUP_BYTES) {
                    throw BackupFileTooLargeException()
                }
                output.write(buffer, 0, read)
            }
            return output.toByteArray()
        }
    }

    private fun decodeStrictUtf8(bytes: ByteArray): String {
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (error: CharacterCodingException) {
            throw BackupFormatException("Backup is not valid UTF-8", error)
        }
    }

    private sealed interface ImportReadOutcome {
        data class Valid(
            val target: BackupData,
            val summary: BackupSummary,
        ) : ImportReadOutcome

        data class Failed(val notice: BackupNotice) : ImportReadOutcome
    }

    private class BackupFileTooLargeException : Exception()
}
