package com.jyotish.sakha.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jyotish.sakha.core.common.StringKeyBackup
import com.jyotish.sakha.data.backup.BackupManager
import com.jyotish.sakha.data.backup.BackupPreview
import com.jyotish.sakha.data.backup.BackupSummary
import com.jyotish.sakha.data.backup.BackupValidationError
import com.jyotish.sakha.data.backup.JyotishBackupArchive
import com.jyotish.sakha.data.backup.RestoreMode
import com.jyotish.sakha.data.localization.LocalizationManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class BackupUiState {
    object Idle : BackupUiState()
    data class Working(val message: String) : BackupUiState()
    data class ConfirmRestore(
        val preview: BackupPreview,
        val archive: JyotishBackupArchive
    ) : BackupUiState()
    data class Success(val message: String) : BackupUiState()
    data class Error(val message: String) : BackupUiState()
}

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupManager: BackupManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun suggestedFileName(): String = backupManager.suggestedBackupFileName()

    fun createBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = BackupUiState.Working(
                localizationManager.getString(StringKeyBackup.BACKUP_CREATING)
            )
            val result = backupManager.writeBackupToUri(uri)
            result.fold(
                onSuccess = { summary ->
                    _uiState.value = BackupUiState.Success(formatCreatedMessage(summary))
                },
                onFailure = { error ->
                    _uiState.value = BackupUiState.Error(mapErrorMessage(error))
                }
            )
        }
    }

    fun inspectBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = BackupUiState.Working(
                localizationManager.getString(StringKeyBackup.BACKUP_READING)
            )
            val result = backupManager.inspectBackupUri(uri)
            result.fold(
                onSuccess = { (preview, archive) ->
                    _uiState.value = BackupUiState.ConfirmRestore(preview, archive)
                },
                onFailure = { error ->
                    _uiState.value = BackupUiState.Error(mapErrorMessage(error))
                }
            )
        }
    }

    fun confirmRestore(
        archive: JyotishBackupArchive,
        mode: RestoreMode,
        onRestored: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = BackupUiState.Working(
                localizationManager.getString(StringKeyBackup.BACKUP_RESTORING)
            )
            val result = backupManager.restoreFromArchive(archive, mode)
            result.fold(
                onSuccess = { summary ->
                    onRestored()
                    _uiState.value = BackupUiState.Success(formatRestoredMessage(summary))
                },
                onFailure = { error ->
                    _uiState.value = BackupUiState.Error(mapErrorMessage(error))
                }
            )
        }
    }

    fun dismissDialog() {
        _uiState.value = BackupUiState.Idle
    }

    private fun formatCreatedMessage(summary: BackupSummary): String =
        localizationManager.getString(
            StringKeyBackup.BACKUP_CREATED_SUCCESS,
            summary.chartCount,
            summary.conversationCount,
            summary.messageCount
        )

    private fun formatRestoredMessage(summary: BackupSummary): String =
        localizationManager.getString(
            StringKeyBackup.BACKUP_RESTORED_SUCCESS,
            summary.chartCount,
            summary.conversationCount,
            summary.messageCount
        )

    private fun mapErrorMessage(error: Throwable): String = when (error) {
        is BackupValidationError.UnsupportedSchemaVersion ->
            localizationManager.getString(
                StringKeyBackup.BACKUP_ERROR_UNSUPPORTED_VERSION,
                error.foundVersion
            )
        is BackupValidationError.CorruptData ->
            localizationManager.getString(
                StringKeyBackup.BACKUP_ERROR_CORRUPT_DATA,
                error.reason
            )
        is BackupValidationError.InvalidJson ->
            localizationManager.getString(StringKeyBackup.BACKUP_ERROR_INVALID_JSON)
        else ->
            localizationManager.getString(StringKeyBackup.BACKUP_ERROR_IO)
    }
}
