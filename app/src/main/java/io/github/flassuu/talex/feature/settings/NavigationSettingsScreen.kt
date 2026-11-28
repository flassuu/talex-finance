package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.NavDestination
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pickingSlot by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_navigation_title),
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
        ) {
            Text(
                text = stringResource(R.string.settings_navigation_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            TalexSegmentedGroup {
                state.navigationSlots.forEachIndexed { index, route ->
                    val destination = NavDestination.fromRoute(route)
                        ?: NavDestination.defaults[index]
                    SegmentedListItem(
                        title = stringResource(R.string.settings_slot_label, index + 1) +
                            ": " + stringResource(destination.labelRes),
                        index = index,
                        count = state.navigationSlots.size,
                        leadingIcon = destination.icon,
                        onClick = { pickingSlot = index },
                    )
                }
            }
        }
    }

    val slot = pickingSlot
    if (slot != null) {
        ModalBottomSheet(
            onDismissRequest = { pickingSlot = null },
            sheetState = rememberModalBottomSheetState(),
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_navigation_pick),
                    style = MaterialTheme.typography.titleLarge,
                )
                TalexSegmentedGroup(modifier = Modifier.padding(top = 12.dp)) {
                    NavDestination.allowed.forEachIndexed { index, destination ->
                        SegmentedListItem(
                            title = stringResource(destination.labelRes),
                            index = index,
                            count = NavDestination.allowed.size,
                            leadingIcon = destination.icon,
                            onClick = {
                                viewModel.setNavigationSlot(slot, destination.route)
                                pickingSlot = null
                            },
                        )
                    }
                }
            }
        }
    }
}
