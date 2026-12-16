package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.data.preferences.CalculatorKeypad
import io.github.flassuu.talex.data.preferences.CalculatorPreferences
import io.github.flassuu.talex.data.preferences.CalculatorSettings
import io.github.flassuu.talex.data.preferences.CalculatorSize
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedSwitchItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
import io.github.flassuu.talex.ui.component.TalexSettingCard
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class CalculatorSettingsViewModel @Inject constructor(
    private val preferences: CalculatorPreferences,
) : ViewModel() {
    val state: StateFlow<CalculatorSettings> = preferences.settings

    fun setKeypad(value: CalculatorKeypad) = preferences.setKeypad(value)

    fun setDefaultSize(value: CalculatorSize) = preferences.setDefaultSize(value)

    fun setAutoOpen(value: Boolean) = preferences.setAutoOpen(value)
}

/** Calculator layout choices: keypad order, opening size and auto-open. */
@Composable
fun CalculatorSettingsScreen(
    onBack: () -> Unit,
    viewModel: CalculatorSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_calculator_title),
                subtitle = stringResource(R.string.settings_calculator_subtitle),
                onBack = onBack,
            )
        },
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
            SettingsSection(stringResource(R.string.calculator_section_keypad))

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.calculator_layout_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.calculator_layout_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TalexSegmentedPicker(
                    options = CalculatorKeypad.entries,
                    selected = state.keypad,
                    label = {
                        stringResource(
                            when (it) {
                                CalculatorKeypad.NORMAL -> R.string.calculator_layout_normal
                                CalculatorKeypad.REVERSED -> R.string.calculator_layout_reversed
                            },
                        )
                    },
                    onSelect = viewModel::setKeypad,
                )
            }

            SettingsSection(stringResource(R.string.calculator_section_behaviour))

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.calculator_size_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.calculator_size_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TalexSegmentedPicker(
                    options = CalculatorSize.entries,
                    selected = state.defaultSize,
                    label = {
                        stringResource(
                            when (it) {
                                CalculatorSize.COMPACT -> R.string.calculator_size_compact
                                CalculatorSize.EXPANDED -> R.string.calculator_size_expanded
                            },
                        )
                    },
                    onSelect = viewModel::setDefaultSize,
                )
            }

            TalexSegmentedGroup {
                SegmentedSwitchItem(
                    title = stringResource(R.string.calculator_auto_open_title),
                    subtitle = stringResource(R.string.calculator_auto_open_hint),
                    checked = state.autoOpen,
                    onCheckedChange = viewModel::setAutoOpen,
                    index = 0,
                    count = 1,
                )
            }
        }
    }
}
