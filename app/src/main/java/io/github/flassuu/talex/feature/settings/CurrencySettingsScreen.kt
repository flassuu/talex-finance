package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup

@Composable
fun CurrencySettingsScreen(
    onBack: () -> Unit,
    onOpenRates: () -> Unit,
    onOpenChangeBase: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_currency_title),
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
            SettingsSection(stringResource(R.string.settings_section_currency))

            TalexSegmentedGroup {
                SegmentedListItem(
                    title = stringResource(R.string.settings_base_currency),
                    index = 0,
                    count = 2,
                    leadingIcon = Icons.Outlined.Payments,
                    trailingText = state.baseCurrency,
                    onClick = onOpenChangeBase,
                )
                SegmentedListItem(
                    title = stringResource(R.string.settings_exchange_rates),
                    subtitle = stringResource(R.string.settings_exchange_rates_hint),
                    index = 1,
                    count = 2,
                    leadingIcon = Icons.Outlined.CurrencyExchange,
                    onClick = onOpenRates,
                )
            }
        }
    }
}
