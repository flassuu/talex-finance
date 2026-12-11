package io.github.flassuu.talex.feature.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.data.preferences.OverviewBlock
import io.github.flassuu.talex.data.preferences.OverviewPreferences
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import kotlinx.coroutines.flow.StateFlow
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import javax.inject.Inject

/** The Overview layout editor, a full screen so the reorder library keeps its
 * own window coordinates (a bottom sheet lives in a separate window and made the
 * dragged rows fly off screen). */
@HiltViewModel
class OverviewLayoutViewModel @Inject constructor(
    private val preferences: OverviewPreferences,
) : ViewModel() {

    val layout: StateFlow<io.github.flassuu.talex.data.preferences.OverviewLayout> =
        preferences.layout

    fun setVisible(block: OverviewBlock, visible: Boolean) =
        preferences.setVisible(block, visible)

    fun setOrder(order: List<OverviewBlock>) = preferences.setOrder(order)

    fun moveBy(block: OverviewBlock, delta: Int) = preferences.moveBy(block, delta)

    fun reset() = preferences.reset()
}

@Composable
fun OverviewLayoutScreen(
    onBack: () -> Unit,
    viewModel: OverviewLayoutViewModel = hiltViewModel(),
) {
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val haptics = LocalTalexHaptics.current
    val listState = rememberLazyListState()
    val orderState = remember { mutableStateOf(layout.order) }
    val dragging = remember { mutableStateOf(false) }
    LaunchedEffect(layout.order) {
        if (!dragging.value) orderState.value = layout.order
    }
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val next = orderState.value.toMutableList()
        val moved = next.removeAt(from.index)
        next.add(to.index.coerceIn(0, next.size), moved)
        orderState.value = next
    }

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.overview_layout_title),
                subtitle = stringResource(R.string.settings_appearance_subtitle),
                onBack = onBack,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = DockClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "hint") {
                Text(
                    text = stringResource(R.string.overview_layout_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            items(orderState.value, key = { it.key }) { block ->
                ReorderableItem(reorderState, key = block.key) { isDragging ->
                    OverviewBlockRow(
                        block = block,
                        visible = block !in layout.hidden,
                        dragging = isDragging,
                        onVisibleChange = { viewModel.setVisible(block, it) },
                        onMoveUp = { viewModel.moveBy(block, -1) },
                        onMoveDown = { viewModel.moveBy(block, 1) },
                        dragHandle = Modifier.draggableHandle(
                            onDragStarted = {
                                dragging.value = true
                                haptics?.perform(Feel.Press)
                            },
                            onDragStopped = {
                                dragging.value = false
                                viewModel.setOrder(orderState.value)
                                haptics?.perform(Feel.Confirm)
                            },
                        ),
                    )
                }
            }
            item(key = "reset") {
                FilledTonalButton(
                    onClick = {
                        haptics?.perform(Feel.Confirm)
                        viewModel.reset()
                        orderState.value = OverviewPreferences.DEFAULT_ORDER
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.overview_layout_reset))
                }
            }
        }
    }
}

@Composable
private fun OverviewBlockRow(
    block: OverviewBlock,
    visible: Boolean,
    dragging: Boolean,
    onVisibleChange: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    dragHandle: Modifier,
) {
    val label = stringResource(overviewBlockLabel(block))
    val up = stringResource(R.string.settings_navigation_move_up)
    val down = stringResource(R.string.settings_navigation_move_down)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (dragging) 6.dp else 0.dp,
        shadowElevation = if (dragging) 8.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp)
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(up) { onMoveUp(); true },
                        CustomAccessibilityAction(down) { onMoveDown(); true },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = visible, onCheckedChange = onVisibleChange)
            IconButton(onClick = {}, modifier = dragHandle) {
                Icon(
                    imageVector = Icons.Outlined.DragHandle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal fun overviewBlockLabel(block: OverviewBlock): Int = when (block) {
    OverviewBlock.NET_WORTH -> R.string.overview_block_net_worth
    OverviewBlock.CAPITAL -> R.string.overview_block_capital
    OverviewBlock.CAPITAL_PROFILE -> R.string.overview_block_profile
    OverviewBlock.CASH_FLOW -> R.string.overview_block_cash_flow
    OverviewBlock.CATEGORIES -> R.string.overview_block_categories
    OverviewBlock.INVESTMENTS -> R.string.overview_block_investments
    OverviewBlock.BUDGETS -> R.string.overview_block_budgets
    OverviewBlock.GOALS -> R.string.overview_block_goals
    OverviewBlock.ASSETS -> R.string.overview_block_assets
    OverviewBlock.SUBSCRIPTIONS -> R.string.overview_block_subscriptions
    OverviewBlock.INSIGHTS -> R.string.overview_block_insights
}
