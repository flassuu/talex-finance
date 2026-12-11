package io.github.flassuu.talex.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.csv.CsvDataset
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SlideToConfirm
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSettingCard
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.segmentShape
import io.github.flassuu.talex.ui.component.showTalexSnackbar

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
    var pendingExport by remember { mutableStateOf<CsvItem?>(null) }
    var pendingImport by remember { mutableStateOf<CsvItem?>(null) }
    val exportCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val item = pendingExport
        pendingExport = null
        if (uri != null && item != null) {
            when (item) {
                is CsvItem.Dataset -> if (item.dataset == CsvDataset.TRANSACTIONS) {
                    viewModel.exportTransactionsCsv(uri)
                } else {
                    viewModel.exportDataset(item.dataset, uri)
                }

                CsvItem.AppSettings -> viewModel.exportAppSettings(uri)
            }
        }
    }
    val importCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val item = pendingImport
        pendingImport = null
        if (uri != null && item != null) {
            when (item) {
                is CsvItem.Dataset -> if (item.dataset == CsvDataset.TRANSACTIONS) {
                    viewModel.previewImport(uri)
                } else {
                    viewModel.importDataset(item.dataset, uri)
                }

                CsvItem.AppSettings -> viewModel.importAppSettings(uri)
            }
        }
    }

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_backup_title),
                subtitle = stringResource(R.string.settings_backup_subtitle),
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
                SectionHeading(
                    icon = Icons.Outlined.Lock,
                    title = stringResource(R.string.settings_backup_card_title),
                    hint = stringResource(R.string.settings_backup_card_hint),
                )
                Button(
                    onClick = { exportBackup.launch(BACKUP_FILE_NAME) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_export_backup),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                OutlinedButton(
                    onClick = { restoreBackup.launch(ANY_FILES) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_restore_backup),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            TalexSettingCard {
                SectionHeading(
                    icon = Icons.Outlined.Description,
                    title = stringResource(R.string.settings_csv_title),
                    hint = stringResource(R.string.settings_csv_hint),
                )
                Text(
                    text = stringResource(R.string.settings_csv_datasets),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                CsvItems.forEachIndexed { index, item ->
                    CsvItemRow(
                        item = item,
                        index = index,
                        count = CsvItems.size,
                        enabled = !state.busy,
                        onExport = {
                            pendingExport = item
                            exportCsv.launch("talex-${item.fileStem}.csv")
                        },
                        onImport = {
                            pendingImport = item
                            importCsv.launch(CSV_FILES)
                        },
                    )
                }
            }

            DangerZone(
                state = state.wipe,
                busy = state.busy,
                onConfirm = viewModel::confirmWipeStep,
                onWipe = viewModel::wipeAllData,
            )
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

/**
 * One exportable CSV. Everything is a single dataset except the merged
 * "Settings and preferences" file (ADR-0052), which carries both the database
 * settings and the plaintext preferences.
 */
private sealed interface CsvItem {
    val labelRes: Int
    val hintRes: Int
    val icon: ImageVector
    val fileStem: String

    data class Dataset(val dataset: CsvDataset) : CsvItem {
        override val labelRes: Int get() = datasetLabel(dataset)
        override val hintRes: Int get() = datasetHint(dataset)
        override val icon: ImageVector get() = datasetIcon(dataset)
        override val fileStem: String get() = dataset.fileStem
    }

    data object AppSettings : CsvItem {
        override val labelRes: Int = R.string.settings_csv_app_settings
        override val hintRes: Int = R.string.settings_csv_app_settings_hint
        override val icon: ImageVector = Icons.Outlined.Settings
        override val fileStem: String = "app-settings"
    }
}

private val CsvItems: List<CsvItem> = listOf(
    CsvItem.Dataset(CsvDataset.TRANSACTIONS),
    CsvItem.Dataset(CsvDataset.ACCOUNTS),
    CsvItem.Dataset(CsvDataset.CATEGORIES),
    CsvItem.Dataset(CsvDataset.BUDGETS),
    CsvItem.Dataset(CsvDataset.GOALS),
    CsvItem.Dataset(CsvDataset.GOAL_CONTRIBUTIONS),
    CsvItem.Dataset(CsvDataset.LABELS),
    CsvItem.AppSettings,
)

@Composable
private fun SectionHeading(
    icon: ImageVector,
    title: String,
    hint: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CsvItemRow(
    item: CsvItem,
    index: Int,
    count: Int,
    enabled: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = segmentShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(item.hintRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalIconButton(onClick = onExport, enabled = enabled) {
                Icon(
                    imageVector = Icons.Outlined.FileDownload,
                    contentDescription = stringResource(R.string.settings_csv_export),
                    modifier = Modifier.size(20.dp),
                )
            }
            FilledTonalIconButton(onClick = onImport, enabled = enabled) {
                Icon(
                    imageVector = Icons.Outlined.FileUpload,
                    contentDescription = stringResource(R.string.settings_csv_import),
                    modifier = Modifier.size(20.dp),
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

private fun datasetIcon(dataset: CsvDataset): ImageVector = when (dataset) {
    CsvDataset.TRANSACTIONS -> Icons.Outlined.SwapVert
    CsvDataset.ACCOUNTS -> Icons.Outlined.AccountBalanceWallet
    CsvDataset.CATEGORIES -> Icons.Outlined.Category
    CsvDataset.BUDGETS -> Icons.Outlined.Savings
    CsvDataset.GOALS -> Icons.Outlined.Flag
    CsvDataset.GOAL_CONTRIBUTIONS -> Icons.Outlined.Savings
    CsvDataset.LABELS -> Icons.AutoMirrored.Outlined.Label
    CsvDataset.SETTINGS -> Icons.Outlined.Settings
    CsvDataset.PREFERENCES -> Icons.Outlined.Settings
}

/**
 * The triple-confirmed wipe (ADR-0045, amended by ADR-0053): three slide-to-
 * confirm rows, one per consent, and the destructive button unlocks only after
 * every row has been dragged to its end.
 */
@Composable
private fun DangerZone(
    state: SettingsViewModel.WipeState,
    busy: Boolean,
    onConfirm: (SettingsViewModel.WipeStep) -> Unit,
    onWipe: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                shape = RoundedCornerShape(20.dp),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = stringResource(R.string.settings_wipe_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    text = stringResource(R.string.settings_wipe_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SlideToConfirm(
            label = stringResource(R.string.settings_wipe_step_understood),
            confirmed = state.understood,
            onConfirm = { onConfirm(SettingsViewModel.WipeStep.UNDERSTOOD) },
            enabled = !busy,
        )
        SlideToConfirm(
            label = stringResource(R.string.settings_wipe_step_backup),
            confirmed = state.backedUp,
            onConfirm = { onConfirm(SettingsViewModel.WipeStep.BACKED_UP) },
            enabled = !busy,
        )
        SlideToConfirm(
            label = stringResource(R.string.settings_wipe_step_irreversible),
            confirmed = state.irreversible,
            onConfirm = { onConfirm(SettingsViewModel.WipeStep.IRREVERSIBLE) },
            enabled = !busy,
        )
        Button(
            onClick = onWipe,
            enabled = state.armed && !busy,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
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
}
