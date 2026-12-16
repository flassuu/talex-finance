package io.github.flassuu.talex.feature.settings

import androidx.annotation.StringRes
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.core.csv.TransactionCsvCodec
import io.github.flassuu.talex.core.locale.AppLanguage
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.security.LockTimeout
import io.github.flassuu.talex.domain.repository.ImportReport
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.FlagIcon
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSheet
import io.github.flassuu.talex.ui.component.errorMessage

/**
 * The Settings hub. Each row opens a dedicated sub-screen; the demo profile
 * card stays here because it belongs to the profile, not to a setting group.
 */
@Composable
fun SettingsScreen(
    onOpenAppearance: () -> Unit = {},
    onOpenNavigation: () -> Unit = {},
    onOpenFan: () -> Unit = {},
    onOpenCurrency: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenLabels: () -> Unit = {},
    onOpenSecurity: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hostState = remember { SnackbarHostState() }
    val activity = LocalActivity.current
    var languageSheetOpen by remember { mutableStateOf(false) }
    val messageText = state.message?.let { message ->
        message.successRes?.let { stringResource(it) } ?: message.error?.let { errorMessage(it) }
    }
    LaunchedEffect(state.message?.id) {
        messageText?.let {
            hostState.showTalexSnackbar(it)
            viewModel.clearMessage()
        }
    }

    TalexScreen(
        title = stringResource(R.string.settings_title),
        snackbarHost = { TalexSnackbarHost(hostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + DockClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.isDemo) {
                DemoCard(
                    enabled = !state.busy,
                    onSetPassphrase = viewModel::startDemoPassphraseChange,
                    onDelete = viewModel::requestDeleteDemo,
                )
            }

            SettingsSection(stringResource(R.string.settings_group_experience))
            HubGroup(
                listOf(
                    HubItem(
                        R.string.settings_appearance_title,
                        R.string.settings_appearance_hint,
                        Icons.Outlined.Palette,
                        onOpenAppearance,
                    ),
                    HubItem(
                        R.string.settings_navigation_title,
                        R.string.settings_navigation_hint,
                        Icons.Outlined.ViewCarousel,
                        onOpenNavigation,
                    ),
                    HubItem(
                        R.string.settings_fan_title,
                        R.string.settings_fan_hint,
                        Icons.Outlined.PieChart,
                        onOpenFan,
                    ),
                    HubItem(
                        R.string.settings_currency_title,
                        R.string.settings_currency_hint,
                        Icons.Outlined.CurrencyExchange,
                        onOpenCurrency,
                    ),
                    HubItem(
                        R.string.categories_title,
                        R.string.settings_categories_hint,
                        Icons.Outlined.Category,
                        onOpenCategories,
                    ),
                    HubItem(
                        R.string.labels_title,
                        R.string.settings_labels_hint,
                        Icons.AutoMirrored.Outlined.Label,
                        onOpenLabels,
                    ),
                ),
            )

            SettingsSection(stringResource(R.string.settings_group_protection))
            HubGroup(
                listOf(
                    HubItem(
                        R.string.settings_security_title,
                        R.string.settings_security_group_hint,
                        Icons.Outlined.Security,
                        onOpenSecurity,
                    ),
                    HubItem(
                        R.string.settings_insights_title,
                        R.string.settings_insights_hint,
                        Icons.Outlined.Insights,
                        onOpenInsights,
                    ),
                    HubItem(
                        R.string.settings_backup_title,
                        R.string.settings_backup_hint,
                        Icons.Outlined.Backup,
                        onOpenBackup,
                    ),
                ),
            )

            SettingsSection(stringResource(R.string.settings_group_system))
            HubGroup(
                listOf(
                    HubItem(
                        R.string.settings_language_title,
                        R.string.settings_language_hint,
                        Icons.Outlined.Language,
                        { languageSheetOpen = true },
                        showChevron = false,
                    ),
                    HubItem(
                        R.string.settings_about_title,
                        R.string.settings_about_hint,
                        Icons.Outlined.Info,
                        onOpenAbout,
                    ),
                ),
            )
        }
    }

    state.changePassphrase?.let { dialog ->
        if (dialog.demo) {
            ChangePassphraseDialog(
                state = dialog,
                onCurrentChange = viewModel::changePassphraseCurrent,
                onNewChange = viewModel::changePassphraseNew,
                onConfirmChange = viewModel::changePassphraseConfirm,
                onConfirm = viewModel::submitChangePassphrase,
                onDismiss = viewModel::cancelChangePassphrase,
            )
        }
    }
    if (state.showDeleteDemoDialog) {
        TalexDialog(
            onDismissRequest = viewModel::cancelDeleteDemo,
            title = { Text(stringResource(R.string.settings_demo_delete)) },
            text = { Text(stringResource(R.string.settings_demo_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteDemo) {
                    Text(stringResource(R.string.delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDeleteDemo) {
                    Text(stringResource(R.string.cancel_action))
                }
            },
        )
    }

    if (languageSheetOpen) {
        TalexSheet(
            onDismiss = { languageSheetOpen = false },
            title = stringResource(R.string.choose_language),
            fullHeight = true,
        ) {
            TalexSegmentedGroup {
                AppLanguage.entries.forEachIndexed { index, language ->
                    SegmentedListItem(
                        title = stringResource(language.labelRes()),
                        index = index,
                        count = AppLanguage.entries.size,
                        leadingContent = { FlagIcon(language) },
                        trailingContent = if (state.language == language) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            null
                        },
                        showChevron = false,
                        onClick = {
                            languageSheetOpen = false
                            if (state.language != language) {
                                viewModel.setLanguage(language)
                                activity?.recreate()
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoCard(
    enabled: Boolean,
    onSetPassphrase: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_demo_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_demo_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onSetPassphrase,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.settings_demo_set_passphrase))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onDelete,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.settings_demo_delete))
            }
        }
    }
}

private data class HubItem(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val showChevron: Boolean = true,
)

@Composable
private fun HubGroup(items: List<HubItem>) {
    TalexSegmentedGroup {
        items.forEachIndexed { index, item ->
            SegmentedListItem(
                title = stringResource(item.titleRes),
                subtitle = stringResource(item.subtitleRes),
                leadingIcon = item.icon,
                index = index,
                count = items.size,
                showChevron = item.showChevron,
                onClick = item.onClick,
            )
        }
    }
}

@Composable
internal fun ChangePassphraseDialog(
    state: SettingsViewModel.ChangePassphraseState,
    onCurrentChange: (String) -> Unit,
    onNewChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (state.demo) R.string.settings_demo_set_passphrase
                    else R.string.settings_change_passphrase_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(
                        if (state.demo) R.string.settings_demo_set_passphrase_hint
                        else R.string.settings_change_passphrase_hint,
                    ),
                )
                if (!state.demo) {
                    OutlinedTextField(
                        value = state.current,
                        onValueChange = onCurrentChange,
                        label = { Text(stringResource(R.string.passphrase_current_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = state.error == AppError.WRONG_PASSPHRASE,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = state.new,
                    onValueChange = onNewChange,
                    label = { Text(stringResource(R.string.passphrase_new_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = state.error == AppError.PASSPHRASE_TOO_SHORT ||
                        state.error == AppError.PASSPHRASE_UNCHANGED,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.confirm,
                    onValueChange = onConfirmChange,
                    label = { Text(stringResource(R.string.passphrase_confirm_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = state.error == AppError.PASSPHRASE_MISMATCH,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.error?.let { error ->
                    Text(
                        text = errorMessage(error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !state.busy &&
                    (state.demo || state.current.isNotEmpty()) &&
                    state.new.isNotEmpty() &&
                    state.confirm.isNotEmpty(),
            ) {
                Text(stringResource(R.string.settings_change_passphrase_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) }
        },
    )
}

@Composable
internal fun RestoreDialog(
    state: SettingsViewModel.RestoreState,
    onPassphraseChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_restore_passphrase_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.settings_restore_passphrase_hint))
                OutlinedTextField(
                    value = state.passphrase,
                    onValueChange = onPassphraseChange,
                    label = { Text(stringResource(R.string.passphrase_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = state.error != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.error?.let { error ->
                    Text(
                        text = errorMessage(error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = state.passphrase.isNotEmpty() && !state.busy,
            ) {
                Text(stringResource(R.string.settings_restore_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) }
        },
    )
}

@Composable
internal fun CsvMappingDialog(
    state: SettingsViewModel.CsvMappingState,
    onChange: (String, String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_csv_mapping_title)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_csv_mapping_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TransactionCsvCodec.HEADERS.forEach { field ->
                    CsvColumnSelector(
                        field = field,
                        required = field in TransactionCsvCodec.REQUIRED,
                        headers = state.headers,
                        selected = state.mapping[field].orEmpty(),
                        onSelect = { onChange(field, it) },
                    )
                }
                state.error?.let {
                    Text(
                        text = if (state.missing.isNotEmpty()) {
                            stringResource(R.string.settings_csv_mapping_missing)
                        } else {
                            stringResource(R.string.settings_csv_mapping_invalid)
                        },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = state.missing.isEmpty()) {
                Text(stringResource(R.string.settings_csv_mapping_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) }
        },
    )
}

@Composable
private fun CsvColumnSelector(
    field: String,
    required: Boolean,
    headers: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = if (required) "$field *" else field
    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "$label: " + selected.ifEmpty {
                    stringResource(R.string.settings_csv_not_mapped)
                },
            )
        }
        TalexMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_csv_not_mapped)) },
                onClick = {
                    onSelect("")
                    expanded = false
                },
            )
            headers.forEach { header ->
                DropdownMenuItem(
                    text = { Text(header) },
                    onClick = {
                        onSelect(header)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun ImportPreviewDialog(
    rowCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_import_preview_title)) },
        text = { Text(stringResource(R.string.settings_import_preview_message, rowCount)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.settings_import_action)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) }
        },
    )
}

@Composable
internal fun ImportReportDialog(report: ImportReport, onDismiss: () -> Unit) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_import_report_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(
                        R.string.settings_import_report_summary,
                        report.imported,
                        report.skipped.size,
                    ),
                )
                if (report.skipped.isEmpty()) {
                    Text(stringResource(R.string.settings_import_report_none))
                } else {
                    Text(
                        text = stringResource(R.string.settings_import_report_skipped),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    report.skipped.forEach { skip ->
                        Text(
                            text = "Line ${skip.line}: ${errorMessage(skip.reason)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok_action)) }
        },
    )
}

@Composable
internal fun SettingsSection(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
internal fun InsightNumberRow(label: String, value: String, onValueChange: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(104.dp),
        )
    }
}

@StringRes
internal fun LockTimeout.labelRes(): Int = when (this) {
    LockTimeout.IMMEDIATELY -> R.string.lock_timeout_immediately
    LockTimeout.THIRTY_SECONDS -> R.string.lock_timeout_30s
    LockTimeout.ONE_MINUTE -> R.string.lock_timeout_1m
    LockTimeout.FIVE_MINUTES -> R.string.lock_timeout_5m
    LockTimeout.FIFTEEN_MINUTES -> R.string.lock_timeout_15m
    LockTimeout.NEVER -> R.string.lock_timeout_never
}

@StringRes
internal fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.language_system
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.UKRAINIAN -> R.string.language_ukrainian
    AppLanguage.GERMAN -> R.string.language_german
}
