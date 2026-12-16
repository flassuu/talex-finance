package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup

/** The Layouts hub: overview blocks, navigation, quick-add fan and calculator. */
@Composable
fun LayoutsSettingsScreen(
    onBack: () -> Unit,
    onOpenOverviewLayout: () -> Unit,
    onOpenNavigation: () -> Unit,
    onOpenFan: () -> Unit,
    onOpenCalculator: () -> Unit,
) {
    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_layouts_title),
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
            SettingsSection(stringResource(R.string.settings_layouts_title))

            TalexSegmentedGroup {
                SegmentedListItem(
                    title = stringResource(R.string.overview_layout_title),
                    subtitle = stringResource(R.string.settings_layouts_overview_hint),
                    index = 0,
                    count = 4,
                    leadingIcon = Icons.Outlined.ViewCarousel,
                    onClick = onOpenOverviewLayout,
                )
                SegmentedListItem(
                    title = stringResource(R.string.settings_navigation_title),
                    subtitle = stringResource(R.string.settings_navigation_hint),
                    index = 1,
                    count = 4,
                    leadingIcon = Icons.Outlined.SwapHoriz,
                    onClick = onOpenNavigation,
                )
                SegmentedListItem(
                    title = stringResource(R.string.settings_fan_title),
                    subtitle = stringResource(R.string.settings_fan_hint),
                    index = 2,
                    count = 4,
                    leadingIcon = Icons.Outlined.PieChart,
                    onClick = onOpenFan,
                )
                SegmentedListItem(
                    title = stringResource(R.string.settings_calculator_title),
                    subtitle = stringResource(R.string.settings_calculator_hint),
                    index = 3,
                    count = 4,
                    leadingIcon = Icons.Outlined.Tune,
                    onClick = onOpenCalculator,
                )
            }
        }
    }
}
