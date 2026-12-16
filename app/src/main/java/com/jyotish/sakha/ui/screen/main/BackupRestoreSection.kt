package com.jyotish.sakha.ui.screen.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyBackup
import com.jyotish.sakha.data.backup.RestoreMode
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.components.common.KitGroup
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.pressableCard
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.viewmodel.BackupUiState
import com.jyotish.sakha.ui.viewmodel.BackupViewModel

/**
 * Backup & Restore section in Settings.
 * Always visible regardless of whether an active chart is selected, and uses Android
 * Storage Access Framework (CreateDocument / OpenDocument) with zero extra permissions.
 */
@Composable
fun BackupRestoreSection(
    onBackupRestored: () -> Unit,
    backupViewModel: BackupViewModel = hiltViewModel()
) {
    val uiState by backupViewModel.uiState.collectAsState()
    val isWorking = uiState is BackupUiState.Working

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            backupViewModel.createBackup(uri)
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            backupViewModel.inspectBackup(uri)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        KitGroup {
            BackupActionRow(
                first = true,
                icon = Icons.Outlined.Backup,
                title = stringResource(StringKeyBackup.BACKUP_CREATE),
                subtitle = stringResource(StringKeyBackup.BACKUP_CREATE_DESC),
                enabled = !isWorking,
                onClick = {
                    createBackupLauncher.launch(backupViewModel.suggestedFileName())
                }
            )
            BackupActionRow(
                first = false,
                icon = Icons.Outlined.Restore,
                title = stringResource(StringKeyBackup.BACKUP_RESTORE),
                subtitle = stringResource(StringKeyBackup.BACKUP_RESTORE_DESC),
                enabled = !isWorking,
                onClick = {
                    openBackupLauncher.launch(
                        arrayOf("application/json", "application/octet-stream", "*/*")
                    )
                }
            )
        }

        when (val state = uiState) {
            is BackupUiState.Working -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = JyotishTokens.SpaceSM, vertical = JyotishTokens.SpaceXS),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = AppTheme.AccentPrimary
                    )
                    Text(
                        text = state.message,
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextSecondary
                    )
                }
            }
            is BackupUiState.Success -> {
                KitNote(
                    text = state.message,
                    icon = Icons.Outlined.CheckCircle
                )
            }
            is BackupUiState.Error -> {
                KitNote(
                    text = state.message,
                    icon = Icons.Outlined.ErrorOutline
                )
            }
            else -> {
                KitNote(
                    text = stringResource(StringKeyBackup.BACKUP_API_KEY_NOTE),
                    icon = Icons.Outlined.Shield
                )
            }
        }
    }

    when (val state = uiState) {
        is BackupUiState.ConfirmRestore -> {
            RestoreModeDialog(
                chartCount = state.preview.chartCount,
                conversationCount = state.preview.conversationCount,
                messageCount = state.preview.messageCount,
                onConfirm = { mode ->
                    backupViewModel.confirmRestore(
                        archive = state.archive,
                        mode = mode,
                        onRestored = onBackupRestored
                    )
                },
                onDismiss = { backupViewModel.dismissDialog() }
            )
        }
        is BackupUiState.Error -> {
            AlertDialog(
                onDismissRequest = { backupViewModel.dismissDialog() },
                containerColor = AppTheme.CardBackground,
                titleContentColor = AppTheme.TextPrimary,
                textContentColor = AppTheme.TextSecondary,
                shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
                title = {
                    Text(
                        text = stringResource(StringKeyBackup.BACKUP_ERROR_TITLE),
                        style = JyotishTypeScale.SectionTitle,
                        color = AppTheme.TextPrimary
                    )
                },
                text = {
                    Text(
                        text = state.message,
                        style = JyotishTypeScale.DataValue,
                        color = AppTheme.TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { backupViewModel.dismissDialog() }) {
                        Text(
                            text = stringResource(StringKey.BTN_OK),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.AccentPrimary
                        )
                    }
                }
            )
        }
        else -> Unit
    }
}

@Composable
private fun BackupActionRow(
    first: Boolean,
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!first) {
            KitInnerDivider()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (enabled) {
                        Modifier.pressableCard(indication = null, onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .padding(
                    horizontal = JyotishTokens.SpaceLG,
                    vertical = JyotishTokens.SpaceSM + 2.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) AppTheme.TextSecondary else AppTheme.TextSubtle,
                modifier = Modifier.size(JyotishTokens.IconRow)
            )
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceMD))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = JyotishTypeScale.RowTitle,
                    color = if (enabled) AppTheme.TextPrimary else AppTheme.TextSubtle
                )
                Text(
                    text = subtitle,
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
            }
            Spacer(modifier = Modifier.width(ScreenSpacing.HairGap))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = AppTheme.TextSubtle,
                modifier = Modifier.size(JyotishTokens.IconRow)
            )
        }
    }
}

@Composable
private fun RestoreModeDialog(
    chartCount: Int,
    conversationCount: Int,
    messageCount: Int,
    onConfirm: (RestoreMode) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(RestoreMode.MERGE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.CardBackground,
        titleContentColor = AppTheme.TextPrimary,
        textContentColor = AppTheme.TextSecondary,
        shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
        title = {
            Text(
                text = stringResource(StringKeyBackup.BACKUP_RESTORE_DIALOG_TITLE),
                style = JyotishTypeScale.SectionTitle,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                Text(
                    text = stringResource(
                        StringKeyBackup.BACKUP_RESTORE_SUMMARY,
                        chartCount,
                        conversationCount,
                        messageCount
                    ),
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = stringResource(StringKeyBackup.BACKUP_MODE_PROMPT),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextSecondary
                )

                RestoreModeOption(
                    selected = selectedMode == RestoreMode.MERGE,
                    title = stringResource(StringKeyBackup.BACKUP_MODE_MERGE),
                    description = stringResource(StringKeyBackup.BACKUP_MODE_MERGE_DESC),
                    onSelect = { selectedMode = RestoreMode.MERGE }
                )
                RestoreModeOption(
                    selected = selectedMode == RestoreMode.REPLACE,
                    title = stringResource(StringKeyBackup.BACKUP_MODE_REPLACE),
                    description = stringResource(StringKeyBackup.BACKUP_MODE_REPLACE_DESC),
                    onSelect = { selectedMode = RestoreMode.REPLACE }
                )

                Text(
                    text = stringResource(StringKeyBackup.BACKUP_API_KEY_NOTE),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedMode) }) {
                Text(
                    text = stringResource(StringKeyBackup.BACKUP_CONFIRM_RESTORE),
                    style = JyotishTypeScale.RowTitle,
                    color = if (selectedMode == RestoreMode.REPLACE) {
                        AppTheme.ErrorColor
                    } else {
                        AppTheme.AccentPrimary
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKey.BTN_CANCEL),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextSecondary
                )
            }
        }
    )
}

@Composable
private fun RestoreModeOption(
    selected: Boolean,
    title: String,
    description: String,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.RadioButton
            )
            .padding(vertical = JyotishTokens.SpaceXS),
        verticalAlignment = Alignment.Top
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = AppTheme.AccentPrimary,
                unselectedColor = AppTheme.TextMuted
            )
        )
        Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary
            )
            Text(
                text = description,
                style = JyotishTypeScale.Meta,
                color = AppTheme.TextMuted
            )
        }
    }
}
