package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
                KeypadLayoutPicker(
                    selected = state.keypad,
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

/** Horizontal list of keypad schematics; each card selects one digit order. */
@Composable
private fun KeypadLayoutPicker(
    selected: CalculatorKeypad,
    onSelect: (CalculatorKeypad) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CalculatorKeypad.entries.forEach { option ->
            KeypadPreviewCard(
                keypad = option,
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.width(176.dp),
            )
        }
    }
}

@Composable
private fun KeypadPreviewCard(
    keypad: CalculatorKeypad,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val outline = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val container = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val label = stringResource(
        when (keypad) {
            CalculatorKeypad.NORMAL -> R.string.calculator_layout_normal
            CalculatorKeypad.REVERSED -> R.string.calculator_layout_reversed
        },
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(container)
            .border(if (selected) 2.dp else 1.dp, outline, shape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KeypadSchematic(keypad = keypad)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** A miniature schematic of the keypad, drawn from app shapes and colors. */
@Composable
private fun KeypadSchematic(keypad: CalculatorKeypad) {
    val rows = remember(keypad) {
        val top = listOf("AC", "()", "%", "÷")
        val bottom = listOf(",", "0", "⌫", "✓")
        val numbers = when (keypad) {
            CalculatorKeypad.NORMAL -> listOf(
                listOf("1", "2", "3", "+"),
                listOf("4", "5", "6", "−"),
                listOf("7", "8", "9", "×"),
            )
            CalculatorKeypad.REVERSED -> listOf(
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
            )
        }
        listOf(top) + numbers + listOf(bottom)
    }
    val fontSize = with(LocalDensity.current) { 8.dp.toSp() }
    Column(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                row.forEach { key ->
                    val accent = key == "AC" || key == "✓"
                    val keyBackground = if (accent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                    val keyContent = if (accent) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(50))
                            .background(keyBackground),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = key,
                            fontSize = fontSize,
                            color = keyContent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
