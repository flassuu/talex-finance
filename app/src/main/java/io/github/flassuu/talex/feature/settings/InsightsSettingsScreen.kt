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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedSwitchItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSettingCard

@Composable
fun InsightsSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_insights_title),
                subtitle = stringResource(R.string.settings_appearance_subtitle),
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
            SettingsSection(stringResource(R.string.settings_section_feed))

            Text(
                text = stringResource(R.string.settings_insights_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TalexSegmentedGroup {
                SegmentedSwitchItem(
                    title = stringResource(R.string.settings_alerts_enabled),
                    subtitle = null,
                    checked = state.insights.alertsEnabled,
                    onCheckedChange = viewModel::setAlertsEnabled,
                    index = 0,
                    count = 4,
                )
                SegmentedSwitchItem(
                    title = stringResource(R.string.settings_advice_enabled),
                    subtitle = null,
                    checked = state.insights.adviceEnabled,
                    onCheckedChange = viewModel::setAdviceEnabled,
                    index = 1,
                    count = 4,
                )
                SegmentedSwitchItem(
                    title = stringResource(R.string.settings_motivation_enabled),
                    subtitle = null,
                    checked = state.insights.motivationEnabled,
                    onCheckedChange = viewModel::setMotivationEnabled,
                    index = 2,
                    count = 4,
                )
                SegmentedSwitchItem(
                    title = stringResource(R.string.settings_predictions_enabled),
                    subtitle = null,
                    checked = state.insights.predictionsEnabled,
                    onCheckedChange = viewModel::setPredictionsEnabled,
                    index = 3,
                    count = 4,
                )
            }

            SettingsSection(stringResource(R.string.settings_section_thresholds))

            TalexSettingCard {
                InsightNumberRow(
                    label = stringResource(R.string.settings_cash_flow_months),
                    value = state.insights.negativeCashFlowMonths.toString(),
                    onValueChange = { it.toIntOrNull()?.let(viewModel::setNegativeCashFlowMonths) },
                )
                InsightNumberRow(
                    label = stringResource(R.string.settings_net_worth_months),
                    value = state.insights.netWorthDeclineMonths.toString(),
                    onValueChange = { it.toIntOrNull()?.let(viewModel::setNetWorthDeclineMonths) },
                )
                InsightNumberRow(
                    label = stringResource(R.string.settings_risky_percent),
                    value = state.insights.riskyShareLimitPercent.toString(),
                    onValueChange = { it.toIntOrNull()?.let(viewModel::setRiskyShareLimitPercent) },
                )
                InsightNumberRow(
                    label = stringResource(R.string.settings_idle_amount),
                    value = state.insights.idleCashThresholdMajor.toString(),
                    onValueChange = { it.toLongOrNull()?.let(viewModel::setIdleCashThreshold) },
                )
                InsightNumberRow(
                    label = stringResource(R.string.settings_idle_days),
                    value = state.insights.idleDays.toString(),
                    onValueChange = { it.toIntOrNull()?.let(viewModel::setIdleDays) },
                )
                InsightNumberRow(
                    label = stringResource(R.string.settings_rising_percent),
                    value = state.insights.risingCategoryPercent.toString(),
                    onValueChange = { it.toIntOrNull()?.let(viewModel::setRisingCategoryPercent) },
                )
                InsightNumberRow(
                    label = stringResource(R.string.settings_savings_points),
                    value = state.insights.savingsRatePoints.toString(),
                    onValueChange = { it.toIntOrNull()?.let(viewModel::setSavingsRatePoints) },
                )
            }
        }
    }
}
