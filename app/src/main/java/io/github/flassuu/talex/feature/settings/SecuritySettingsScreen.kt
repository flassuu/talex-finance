package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.activity.compose.LocalActivity
import android.view.WindowManager
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.core.security.LockTimeout
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.SegmentedSwitchItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSettingCard
import io.github.flassuu.talex.ui.component.errorMessage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecuritySettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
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

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_security_title),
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
            if (!state.isDemo) {
                TalexSegmentedGroup {
                    SegmentedListItem(
                        title = stringResource(R.string.settings_change_passphrase),
                        index = 0,
                        count = 1,
                        onClick = viewModel::startChangePassphrase,
                    )
                }
            }

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.settings_lock_timeout),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.settings_lock_timeout_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockTimeout.entries.forEach { timeout ->
                        FilterChip(
                            selected = state.lockTimeout == timeout,
                            onClick = { viewModel.setLockTimeout(timeout) },
                            label = { Text(stringResource(timeout.labelRes())) },
                        )
                    }
                }
            }

            if (state.biometricAvailable) {
                TalexSegmentedGroup {
                    SegmentedSwitchItem(
                        title = stringResource(R.string.settings_biometric_title),
                        subtitle = stringResource(R.string.settings_biometric_hint),
                        checked = state.biometricEnabled,
                        onCheckedChange = viewModel::setBiometric,
                        index = 0,
                        count = 1,
                    )
                }
            }

            TalexSegmentedGroup {
                SegmentedSwitchItem(
                    title = stringResource(R.string.settings_hide_amounts),
                    subtitle = stringResource(R.string.settings_hide_amounts_hint),
                    checked = state.hideAmounts,
                    onCheckedChange = viewModel::setHideAmounts,
                    index = 0,
                    count = 1,
                )
            }

            TalexSegmentedGroup {
                SegmentedSwitchItem(
                    title = stringResource(R.string.settings_allow_screenshots),
                    subtitle = stringResource(R.string.settings_allow_screenshots_hint),
                    checked = state.allowScreenshots,
                    onCheckedChange = { enabled ->
                        viewModel.setAllowScreenshots(enabled)
                        activity?.window?.let { window ->
                            if (enabled) {
                                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            } else {
                                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            }
                        }
                    },
                    index = 0,
                    count = 1,
                )
            }

            if (!state.isDemo) {
                // Destructive reset behind three explicit switches (ADR-0047).
                Text(
                    text = stringResource(R.string.settings_wipe_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = stringResource(R.string.settings_wipe_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TalexSegmentedGroup {
                    SegmentedSwitchItem(
                        title = stringResource(R.string.settings_wipe_step_understood),
                        subtitle = null,
                        checked = state.wipe.understood,
                        onCheckedChange = {
                            viewModel.toggleWipeStep(SettingsViewModel.WipeStep.UNDERSTOOD)
                        },
                        index = 0,
                        count = 3,
                    )
                    SegmentedSwitchItem(
                        title = stringResource(R.string.settings_wipe_step_backup),
                        subtitle = null,
                        checked = state.wipe.backedUp,
                        onCheckedChange = {
                            viewModel.toggleWipeStep(SettingsViewModel.WipeStep.BACKED_UP)
                        },
                        index = 1,
                        count = 3,
                    )
                    SegmentedSwitchItem(
                        title = stringResource(R.string.settings_wipe_step_irreversible),
                        subtitle = null,
                        checked = state.wipe.irreversible,
                        onCheckedChange = {
                            viewModel.toggleWipeStep(SettingsViewModel.WipeStep.IRREVERSIBLE)
                        },
                        index = 2,
                        count = 3,
                    )
                }
                Button(
                    onClick = viewModel::wipeAllData,
                    enabled = state.wipe.armed && !state.busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.settings_wipe_action))
                }
            }
        }
    }

    state.changePassphrase?.let { dialog ->
        if (!dialog.demo) {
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
}
