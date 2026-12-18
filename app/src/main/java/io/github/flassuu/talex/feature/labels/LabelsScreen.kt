package io.github.flassuu.talex.feature.labels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexLoadingScreen
import io.github.flassuu.talex.ui.component.TalexTextField
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexTopBarActionButton
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.TalexIconField
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.talexIconVector

@Composable
fun LabelsScreen(
    onOpenTransactions: (labelName: String) -> Unit = {},
    viewModel: LabelsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hostState = remember { SnackbarHostState() }
    val messageText = state.message?.let { message ->
        message.res?.let { stringResource(it) } ?: message.error?.let { errorMessage(it) }
    }
    LaunchedEffect(state.message?.id) {
        messageText?.let {
            hostState.showTalexSnackbar(it)
            viewModel.clearMessage()
        }
    }

    TalexScreen(
        title = stringResource(R.string.labels_title),
        actions = {
            TalexTopBarActionButton(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.add_action_title),
                onClick = viewModel::startCreate,
                showBackground = true,
            )
        },
        snackbarHost = { TalexSnackbarHost(hostState) },
    ) { padding ->
        if (state.loading) {
            TalexLoadingScreen(modifier = Modifier.padding(padding))
        } else if (state.labels.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.labels_empty),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.labels_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).fillMaxWidth(),
                contentPadding = dockContentPadding(),
            ) {
                items(state.labels, key = { it.id }) { label ->
                    ListItem(
                        modifier = Modifier.clickable { onOpenTransactions(label.name) },
                        leadingContent = {
                            val glyph = talexIconVector(label.icon)
                            if (glyph != null) {
                                Icon(
                                    imageVector = glyph,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Label,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        headlineContent = { Text(label.name) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { viewModel.startRename(label) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.label_rename),
                                    )
                                }
                                IconButton(onClick = { viewModel.requestDelete(label) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.delete_action),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    state.rename?.let { rename ->
        RenameLabelDialog(
            state = rename,
            onNameChange = viewModel::onNameChange,
            onIconChange = viewModel::onRenameIconChange,
            onConfirm = viewModel::confirmRename,
            onDismiss = viewModel::cancelRename,
        )
    }

    state.create?.let { create ->
        CreateLabelDialog(
            state = create,
            onNameChange = viewModel::onCreateNameChange,
            onIconChange = viewModel::onCreateIconChange,
            onConfirm = viewModel::confirmCreate,
            onDismiss = viewModel::cancelCreate,
        )
    }

    state.delete?.let { label ->
        TalexDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(stringResource(R.string.label_delete_title)) },
            text = { Text(stringResource(R.string.label_delete_confirm, label.name)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(stringResource(R.string.delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text(stringResource(R.string.cancel_action))
                }
            },
        )
    }
}

@Composable
private fun CreateLabelDialog(
    state: LabelsViewModel.CreateState,
    onNameChange: (String) -> Unit,
    onIconChange: (String?) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_label_action)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TalexTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.label_name_label),
                    singleLine = true,
                    isError = state.error != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.category_icon_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TalexIconField(
                    selected = state.icon,
                    accent = MaterialTheme.colorScheme.primary,
                    onSelect = onIconChange,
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
            TextButton(onClick = onConfirm, enabled = !state.busy && state.name.isNotBlank()) {
                Text(stringResource(R.string.create_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) }
        },
    )
}

@Composable
private fun RenameLabelDialog(
    state: LabelsViewModel.RenameState,
    onNameChange: (String) -> Unit,
    onIconChange: (String?) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.label_rename)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TalexTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.label_name_label),
                    singleLine = true,
                    isError = state.error != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.category_icon_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TalexIconField(
                    selected = state.icon,
                    accent = MaterialTheme.colorScheme.primary,
                    onSelect = onIconChange,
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
            TextButton(onClick = onConfirm, enabled = !state.busy && state.name.isNotBlank()) {
                Text(stringResource(R.string.rename_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) }
        },
    )
}
