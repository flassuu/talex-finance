package io.github.flassuu.talex.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSettingCard
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.segmentShape
import io.github.flassuu.talex.core.csv.CsvDataset
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color

@Composable
fun BackupSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hostState = remember { SnackbarHostState() }
    val messageText = state.message?.let { message ->
        message.successRes?.let { stringResource(it) } ?: message.error?.let { errorMessage(it) }
    }
    LaunchedEffect(state.message?.id) {
        messageText?.let {
            hostState.showTalexSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> uri?.let(viewModel::exportBackup) }
    val restoreBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::restoreStart) }
    var pendingExport by remember { mutableStateOf<CsvDataset?>(null) }
    var pendingImport by remember { mutableStateOf<CsvDataset?>(null) }
    val exportCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val dataset = pendingExport
        pendingExport = null
        if (uri != null && dataset != null) {
            when (dataset) {
                CsvDataset.TRANSACTIONS -> viewModel.exportTransactionsCsv(uri)
                CsvDataset.PREFERENCES -> viewModel.exportPreferences(uri)
                else -> viewModel.exportDataset(dataset, uri)
            }
        }
    }
    val importCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val dataset = pendingImport
        pendingImport = null
        if (uri != null && dataset != null) {
            when (dataset) {
                CsvDataset.TRANSACTIONS -> viewModel.previewImport(uri)
                CsvDataset.PREFERENCES -> viewModel.importPreferences(uri)
                else -> viewModel.importDataset(dataset, uri)
            }
        }
    }

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_backup_title),
                subtitle = stringResource(R.string.settings_appearance_subtitle),
                onBack = onBack,
            )
        },
        snackbarHost = { TalexSnackbarHost(hostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = DockClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TalexSettingCard {
                Text(
                    text = stringResource(R.string.settings_backup_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.settings_backup_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { exportBackup.launch(BACKUP_FILE_NAME) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.settings_export_backup))
                }
                OutlinedButton(
                    onClick = { restoreBackup.launch(ANY_FILES) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.settings_restore_backup))
                }
            }

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.settings_csv_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.settings_csv_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.settings_csv_datasets),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                val datasets = listOf(
                    CsvDataset.TRANSACTIONS,
                    CsvDataset.ACCOUNTS,
                    CsvDataset.CATEGORIES,
                    CsvDataset.BUDGETS,
                    CsvDataset.GOALS,
                    CsvDataset.GOAL_CONTRIBUTIONS,
                    CsvDataset.LABELS,
                    CsvDataset.SETTINGS,
                    CsvDataset.PREFERENCES,
                )
                datasets.forEachIndexed { index, dataset ->
                    DatasetRow(
                        title = stringResource(datasetLabel(dataset)),
                        subtitle = stringResource(datasetHint(dataset)),
                        index = index,
                        count = datasets.size,
                        enabled = !state.busy,
                        onExport = {
                            pendingExport = dataset
                            exportCsv.launch("talex-${dataset.fileStem}.csv")
                        },
                        onImport = {
                            pendingImport = dataset
                            importCsv.launch(CSV_FILES)
                        },
                    )
                }
            }

            if (!state.isDemo) {
                DangerZone(
                    state = state.wipe,
                    busy = state.busy,
                    onToggle = viewModel::toggleWipeStep,
                    onWipe = viewModel::wipeAllData,
                )
            }
        }
    }

    state.restore?.let { restore ->
        RestoreDialog(
            state = restore,
            onPassphraseChange = viewModel::restorePassphraseChange,
            onConfirm = viewModel::restore,
            onDismiss = viewModel::restoreCancel,
        )
    }
    state.importPreview?.let { preview ->
        ImportPreviewDialog(
            rowCount = preview.rowCount,
            onConfirm = viewModel::confirmImport,
            onDismiss = viewModel::cancelImport,
        )
    }
    state.csvMapping?.let { mapping ->
        CsvMappingDialog(
            state = mapping,
            onChange = viewModel::onCsvMappingChange,
            onConfirm = viewModel::confirmCsvMapping,
            onDismiss = viewModel::cancelCsvMapping,
        )
    }
    state.importReport?.let { report ->
        ImportReportDialog(report = report, onDismiss = viewModel::dismissImportReport)
    }
}

private const val BACKUP_FILE_NAME = "talex-backup.talex"
private val ANY_FILES = arrayOf("application/zip", "application/octet-stream", "*/*")
private val CSV_FILES = arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")

@Composable
private fun DatasetRow(
    title: String,
    subtitle: String,
    index: Int,
    count: Int,
    enabled: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = segmentShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onExport, enabled = enabled) {
                Icon(
                    imageVector = Icons.Outlined.FileDownload,
                    contentDescription = stringResource(R.string.settings_csv_export),
                )
            }
            IconButton(onClick = onImport, enabled = enabled) {
                Icon(
                    imageVector = Icons.Outlined.FileUpload,
                    contentDescription = stringResource(R.string.settings_csv_import),
                )
            }
        }
    }
}

private fun datasetLabel(dataset: CsvDataset): Int = when (dataset) {
    CsvDataset.TRANSACTIONS -> R.string.settings_csv_transactions
    CsvDataset.ACCOUNTS -> R.string.settings_csv_accounts
    CsvDataset.CATEGORIES -> R.string.settings_csv_categories
    CsvDataset.BUDGETS -> R.string.settings_csv_budgets
    CsvDataset.GOALS -> R.string.settings_csv_goals
    CsvDataset.GOAL_CONTRIBUTIONS -> R.string.settings_csv_goal_contributions
    CsvDataset.LABELS -> R.string.settings_csv_labels
    CsvDataset.SETTINGS -> R.string.settings_csv_settings
    CsvDataset.PREFERENCES -> R.string.settings_csv_preferences
}

private fun datasetHint(dataset: CsvDataset): Int = when (dataset) {
    CsvDataset.TRANSACTIONS -> R.string.settings_csv_transactions_hint
    CsvDataset.ACCOUNTS -> R.string.settings_csv_accounts_hint
    CsvDataset.CATEGORIES -> R.string.settings_csv_categories_hint
    CsvDataset.BUDGETS -> R.string.settings_csv_budgets_hint
    CsvDataset.GOALS -> R.string.settings_csv_goals_hint
    CsvDataset.GOAL_CONTRIBUTIONS -> R.string.settings_csv_goal_contributions_hint
    CsvDataset.LABELS -> R.string.settings_csv_labels_hint
    CsvDataset.SETTINGS -> R.string.settings_csv_settings_hint
    CsvDataset.PREFERENCES -> R.string.settings_csv_preferences_hint
}

/**
 * The triple-confirmed wipe (ADR-0045), styled as large tonal rows: each switch
 * is a full-width card with a leading state icon, and the destructive action
 * only unlocks when all three are on.
 */
@Composable
private fun DangerZone(
    state: SettingsViewModel.WipeState,
    busy: Boolean,
    onToggle: (SettingsViewModel.WipeStep) -> Unit,
    onWipe: () -> Unit,
) {
    Text(
        text = stringResource(R.string.settings_wipe_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(top = 10.dp),
    )
    Text(
        text = stringResource(R.string.settings_wipe_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    WipeRow(
        title = stringResource(R.string.settings_wipe_step_understood),
        checked = state.understood,
        onClick = { onToggle(SettingsViewModel.WipeStep.UNDERSTOOD) },
    )
    WipeRow(
        title = stringResource(R.string.settings_wipe_step_backup),
        checked = state.backedUp,
        onClick = { onToggle(SettingsViewModel.WipeStep.BACKED_UP) },
    )
    WipeRow(
        title = stringResource(R.string.settings_wipe_step_irreversible),
        checked = state.irreversible,
        onClick = { onToggle(SettingsViewModel.WipeStep.IRREVERSIBLE) },
    )
    Button(
        onClick = onWipe,
        enabled = state.armed && !busy,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        ),
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.WarningAmber,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(R.string.settings_wipe_action),
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun WipeRow(
    title: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (checked) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (checked) Icons.Outlined.CheckCircle
                else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}
