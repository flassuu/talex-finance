package io.github.flassuu.talex.feature.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.data.preferences.OverviewBlock
import io.github.flassuu.talex.data.preferences.OverviewLayout
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings
import io.github.flassuu.talex.core.appearance.TalexPaddings
import io.github.flassuu.talex.data.preferences.OverviewPreferences
import io.github.flassuu.talex.feature.settings.LayoutCountBadge
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import kotlinx.coroutines.flow.StateFlow
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import javax.inject.Inject

@HiltViewModel
class OverviewLayoutViewModel @Inject constructor(
    private val preferences: OverviewPreferences,
) : ViewModel() {
    val layout: StateFlow<OverviewLayout> = preferences.layout

    fun setLayout(order: List<OverviewBlock>, hidden: Set<OverviewBlock>) =
        preferences.setLayout(order, hidden)

    fun reset() = preferences.reset()
}

private enum class BlockZone { ACTIVE, INACTIVE }

/** The flat rows rendered by the reorderable list; only [Block] rows drag. */
private sealed interface BlockSlot {
    val key: String

    object Hint : BlockSlot {
        override val key = "hint"
    }

    object Reset : BlockSlot {
        override val key = "reset"
    }

    data class Header(val zone: BlockZone) : BlockSlot {
        override val key = "header-${zone.name.lowercase()}"
    }

    data class Block(val block: OverviewBlock) : BlockSlot {
        override val key = "block-${block.key}"
    }

    data class Placeholder(val zone: BlockZone) : BlockSlot {
        override val key = "placeholder-${zone.name.lowercase()}"
    }
}

private data class BlockContext(val zone: BlockZone, val index: Int, val count: Int)

private data class LayoutState(
    val active: List<OverviewBlock>,
    val inactive: List<OverviewBlock>,
)

private fun buildSlots(layout: OverviewLayout): List<BlockSlot> = buildList {
    val active = layout.visible
    val inactive = layout.order.filter { it in layout.hidden }
    add(BlockSlot.Hint)
    add(BlockSlot.Header(BlockZone.ACTIVE))
    if (active.isEmpty()) add(BlockSlot.Placeholder(BlockZone.ACTIVE)) else active.forEach { add(BlockSlot.Block(it)) }
    add(BlockSlot.Header(BlockZone.INACTIVE))
    if (inactive.isEmpty()) add(BlockSlot.Placeholder(BlockZone.INACTIVE)) else inactive.forEach { add(BlockSlot.Block(it)) }
    add(BlockSlot.Reset)
}

private fun slotsToLayout(slots: List<BlockSlot>): LayoutState {
    val active = mutableListOf<OverviewBlock>()
    val inactive = mutableListOf<OverviewBlock>()
    var zone = BlockZone.ACTIVE
    for (slot in slots) {
        when (slot) {
            is BlockSlot.Header -> zone = slot.zone
            is BlockSlot.Block -> if (zone == BlockZone.ACTIVE) active.add(slot.block) else inactive.add(slot.block)
            else -> Unit
        }
    }
    return LayoutState(active, inactive)
}

private fun blockContexts(slots: List<BlockSlot>): Map<OverviewBlock, BlockContext> {
    val counts = mutableMapOf<BlockZone, Int>()
    var zone = BlockZone.ACTIVE
    for (slot in slots) {
        when (slot) {
            is BlockSlot.Header -> zone = slot.zone
            is BlockSlot.Block -> counts[zone] = (counts[zone] ?: 0) + 1
            else -> Unit
        }
    }
    val result = mutableMapOf<OverviewBlock, BlockContext>()
    val seen = mutableMapOf<BlockZone, Int>()
    zone = BlockZone.ACTIVE
    for (slot in slots) {
        when (slot) {
            is BlockSlot.Header -> zone = slot.zone
            is BlockSlot.Block -> {
                val index = seen[zone] ?: 0
                result[slot.block] = BlockContext(zone, index, counts[zone] ?: 0)
                seen[zone] = index + 1
            }

            else -> Unit
        }
    }
    return result
}

/** Applies the library's move to the flat slot list. */
private fun applyMove(slots: List<BlockSlot>, from: LazyListItemInfo, to: LazyListItemInfo): List<BlockSlot> {
    val fromIndex = from.index
    val toIndex = to.index
    if (fromIndex == toIndex) return slots
    if (fromIndex !in slots.indices || toIndex !in slots.indices) return slots
    val fromSlot = slots[fromIndex] as? BlockSlot.Block ?: return slots
    val toSlot = slots[toIndex]
    if (toSlot is BlockSlot.Block && toSlot.block == fromSlot.block) return slots

    val mutable = slots.toMutableList()
    mutable.removeAt(fromIndex)
    if (toSlot is BlockSlot.Placeholder) {
        val placeholderIndex = if (fromIndex < toIndex) toIndex - 1 else toIndex
        if (placeholderIndex in mutable.indices) {
            mutable[placeholderIndex] = fromSlot
        }
    } else {
        mutable.add(toIndex, fromSlot)
    }
    return mutable
}

private fun rowShape(index: Int, count: Int): Shape = when {
    count <= 1 || index == count - 1 -> RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp,
    )

    else -> RoundedCornerShape(4.dp)
}

@Composable
fun OverviewLayoutScreen(
    onBack: () -> Unit,
    viewModel: OverviewLayoutViewModel = hiltViewModel(),
) {
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val haptics = LocalTalexHaptics.current
    val paddings = LocalTalexPaddings.current
    val rowHeight = 42.dp + paddings.medium
    val headerHeight = 36.dp + paddings.medium
    val listState = rememberLazyListState()
    val slotsState = remember { mutableStateOf(buildSlots(layout)) }
    val dragging = remember { mutableStateOf(false) }
    LaunchedEffect(layout) {
        if (!dragging.value) slotsState.value = buildSlots(layout)
    }
    val current = slotsToLayout(slotsState.value)

    fun commit(next: LayoutState, moving: OverviewBlock?) {
        val order = next.active + next.inactive
        viewModel.setLayout(order, next.inactive.toSet())
        slotsState.value = buildSlots(OverviewLayout(order = order, hidden = next.inactive.toSet()))
    }

    fun moveWithin(zone: BlockZone, block: OverviewBlock, delta: Int) {
        val current = slotsToLayout(slotsState.value)
        val list = (if (zone == BlockZone.ACTIVE) current.active else current.inactive).toMutableList()
        val index = list.indexOf(block)
        if (index < 0) return
        val target = (index + delta).coerceIn(0, list.lastIndex)
        if (target == index) return
        list.add(target, list.removeAt(index))
        commit(
            if (zone == BlockZone.ACTIVE) current.copy(active = list) else current.copy(inactive = list),
            block,
        )
    }

    fun moveTo(block: OverviewBlock, zone: BlockZone) {
        val current = slotsToLayout(slotsState.value)
        val active = current.active.toMutableList()
        val inactive = current.inactive.toMutableList()
        active.remove(block)
        inactive.remove(block)
        if (zone == BlockZone.ACTIVE) active.add(block) else inactive.add(block)
        commit(LayoutState(active, inactive), block)
    }

    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val next = applyMove(slotsState.value, from, to)
        if (next !== slotsState.value) slotsState.value = next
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
            contentPadding = PaddingValues(
                start = paddings.medium,
                end = paddings.medium,
                top = paddings.small,
                bottom = DockClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(slotsState.value, key = { it.key }) { slot ->
                when (slot) {
                    BlockSlot.Hint -> Text(
                        text = stringResource(R.string.overview_layout_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = paddings.small),
                    )

                    is BlockSlot.Header -> ZoneHeader(
                        zone = slot.zone,
                        count = if (slot.zone == BlockZone.ACTIVE) {
                            current.active.size
                        } else {
                            current.inactive.size
                        },
                        height = headerHeight,
                        paddings = paddings,
                        modifier = Modifier.padding(
                            top = if (slot.zone == BlockZone.ACTIVE) 0.dp else 14.dp,
                        ),
                    )

                    is BlockSlot.Block -> {
                        val context = blockContexts(slotsState.value)[slot.block]
                        if (context != null) {
                            ReorderableItem(reorderState, key = slot.key) { isDragging ->
                                BlockRow(
                                    block = slot.block,
                                    zone = context.zone,
                                    index = context.index,
                                    count = context.count,
                                    height = rowHeight,
                                    paddings = paddings,
                                    isDragging = isDragging,
                                    onMoveUp = { moveWithin(context.zone, slot.block, -1) },
                                    onMoveDown = { moveWithin(context.zone, slot.block, 1) },
                                    onMoveTo = { moveTo(slot.block, it) },
                                    handleModifier = Modifier
                                        .draggableHandle(
                                            onDragStarted = {
                                                dragging.value = true
                                                haptics?.perform(Feel.Press)
                                            },
                                            onDragStopped = {
                                                dragging.value = false
                                                commit(slotsToLayout(slotsState.value), slot.block)
                                                haptics?.perform(Feel.Confirm)
                                            },
                                        ),
                                )
                            }
                        }
                    }

                    is BlockSlot.Placeholder -> ReorderableItem(reorderState, key = slot.key) {
                        EmptyZoneRow(zone = slot.zone, height = rowHeight, paddings = paddings)
                    }

                    BlockSlot.Reset -> FilledTonalButton(
                        onClick = {
                            haptics?.perform(Feel.Confirm)
                            viewModel.reset()
                            slotsState.value = buildSlots(OverviewLayout())
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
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
}

@Composable
private fun ZoneHeader(
    zone: BlockZone,
    count: Int,
    height: Dp,
    paddings: TalexPaddings,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = paddings.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (zone == BlockZone.ACTIVE) R.string.overview_layout_active
                    else R.string.overview_layout_inactive,
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            LayoutCountBadge(count = count)
        }
    }
}

@Composable
private fun EmptyZoneRow(zone: BlockZone, height: Dp, paddings: TalexPaddings) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = paddings.medium),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = stringResource(
                    if (zone == BlockZone.ACTIVE) R.string.overview_layout_active_empty
                    else R.string.overview_layout_inactive_empty,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BlockRow(
    block: OverviewBlock,
    zone: BlockZone,
    index: Int,
    count: Int,
    height: Dp,
    paddings: TalexPaddings,
    isDragging: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveTo: (BlockZone) -> Unit,
    handleModifier: Modifier,
) {
    val label = stringResource(overviewBlockLabel(block))
    val up = stringResource(R.string.settings_navigation_move_up)
    val down = stringResource(R.string.settings_navigation_move_down)
    val move = stringResource(R.string.settings_navigation_move_zone)
    val actions = buildList {
        add(CustomAccessibilityAction(up) { onMoveUp(); true })
        add(CustomAccessibilityAction(down) { onMoveDown(); true })
        val target = if (zone == BlockZone.ACTIVE) BlockZone.INACTIVE else BlockZone.ACTIVE
        add(
            CustomAccessibilityAction(
                move + ": " + stringResource(
                    if (target == BlockZone.ACTIVE) R.string.overview_layout_active
                    else R.string.overview_layout_inactive,
                ),
            ) { onMoveTo(target); true },
        )
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = rowShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (isDragging) 6.dp else 0.dp,
        shadowElevation = if (isDragging) 8.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .semantics { customActions = actions }
                .padding(start = paddings.medium, end = paddings.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {}, modifier = handleModifier) {
                Icon(
                    imageVector = Icons.Outlined.DragHandle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
