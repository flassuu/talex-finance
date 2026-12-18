package io.github.flassuu.talex.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.csv.CsvDataset
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SlideToConfirm
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSettingCard
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.segmentShape
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BackupSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dangerOpen by remember { mutableStateOf(false) }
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
            SettingsSection(stringResource(R.string.settings_backup_card_title))

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.settings_backup_card_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            SettingsSection(stringResource(R.string.settings_csv_title))

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.settings_csv_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.settings_csv_datasets),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                TalexSegmentedGroup {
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
            }

            SettingsSection(stringResource(R.string.settings_wipe_title))

            Button(
                onClick = { dangerOpen = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp),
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

    if (dangerOpen) {
        DangerZoneDialog(
            state = state.wipe,
            busy = state.busy,
            onConfirm = viewModel::confirmWipeStep,
            onWipe = viewModel::wipeAllData,
            onDismiss = {
                dangerOpen = false
                viewModel.resetWipe()
            },
        )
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
    CsvItem.Dataset(CsvDataset.BUDGETS),
    CsvItem.Dataset(CsvDataset.GOALS),
    CsvItem.Dataset(CsvDataset.TRANSACTIONS),
    CsvItem.Dataset(CsvDataset.ACCOUNTS),
    CsvItem.Dataset(CsvDataset.CATEGORIES),
    CsvItem.Dataset(CsvDataset.LABELS),
    CsvItem.AppSettings,
)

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
 * confirm rows, one per consent, and a press-and-hold button that unlocks only
 * after every row has been dragged to its end.
 */
@Composable
private fun DangerZoneDialog(
    state: SettingsViewModel.WipeState,
    busy: Boolean,
    onConfirm: (SettingsViewModel.WipeStep) -> Unit,
    onWipe: () -> Unit,
    onDismiss: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_wipe_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_wipe_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp),
                    )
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
                HoldToDeleteButton(
                    enabled = state.armed && !busy,
                    onComplete = onWipe,
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action))
            }
        },
    )
}

/**
 * A destructive button that fills while pressed for five seconds and buzzes
 * with rising intensity; releasing early resets the timer and the fill.
 */
@Composable
private fun HoldToDeleteButton(
    enabled: Boolean,
    onComplete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalTalexHaptics.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var holdJob by remember { mutableStateOf<Job?>(null) }
    var completed by remember { mutableStateOf(false) }
    val currentEnabled by rememberUpdatedState(enabled)
    val currentComplete by rememberUpdatedState(onComplete)
    val shape = RoundedCornerShape(18.dp)
    val label = stringResource(R.string.settings_wipe_hold_action)

    fun startHold() {
        if (!currentEnabled || holdJob != null) return
        completed = false
        haptics?.perform(Feel.Press)
        holdJob = scope.launch {
            try {
                progress.snapTo(0f)
                val animation = launch {
                    progress.animateTo(1f, tween(durationMillis = 5_000, easing = LinearEasing))
                }
                while (progress.value < 1f) {
                    delay(80)
                    val fraction = progress.value.coerceIn(0f, 1f)
                    if (fraction > 0f) haptics?.hold(0.2f + 0.8f * fraction)
                }
                animation.join()
                completed = true
                haptics?.perform(Feel.Warning)
                currentComplete()
            } finally {
                holdJob = null
            }
        }
    }

    fun cancelHold() {
        val job = holdJob
        holdJob = null
        job?.cancel()
        if (!completed) {
            scope.launch { progress.animateTo(0f, tween(durationMillis = 160)) }
        }
    }

    val fraction = progress.value.coerceIn(0f, 1f)
    val baseContainer = if (enabled) {
        scheme.surfaceContainerHighest
    } else {
        scheme.surfaceContainerHighest.copy(alpha = 0.55f)
    }
    val baseContent = if (enabled) {
        scheme.onSurface
    } else {
        scheme.onSurfaceVariant.copy(alpha = 0.6f)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(baseContainer)
            .drawBehind {
                if (fraction > 0f) {
                    drawRoundRect(
                        color = scheme.errorContainer,
                        size = Size(size.width * fraction, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        startHold()
                        tryAwaitRelease()
                        cancelHold()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = baseContent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                color = baseContent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clearAndSetSemantics { }
                .drawWithContent {
                    if (fraction > 0f) {
                        clipRect(
                            left = 0f,
                            top = 0f,
                            right = size.width * fraction,
                            bottom = size.height,
                        ) {
                            this@drawWithContent.drawContent()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = scheme.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = label,
                    color = scheme.onErrorContainer,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}
