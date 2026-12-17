package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings
import io.github.flassuu.talex.core.appearance.TalexPaddings
import io.github.flassuu.talex.core.navigation.QuickAddType
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.navigation.accent
import io.github.flassuu.talex.ui.navigation.icon
import io.github.flassuu.talex.ui.navigation.labelRes
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val FanSegmentGap = 2.dp

private enum class FanZone { ACTIVE, AVAILABLE }

/**
 * A single flat list of the items rendered in the reorderable [LazyColumn], in
 * exact order. The `reorderable` library reports flat `LazyColumn` indices, so
 * the rendered list and this list match one to one. Headers, the intro, limits
 * and reset button are not wrapped in [ReorderableItem] and never accept drops.
 */
private sealed interface FanSlot {
    val key: String

    data class Intro(val placeholder: Boolean = false) : FanSlot {
        override val key = "intro"
    }

    data class Header(val zone: FanZone) : FanSlot {
        override val key = "header-${zone.name.lowercase()}"
    }

    data class Type(val type: QuickAddType, val zone: FanZone) : FanSlot {
        override val key = "type-${type.key}"
    }

    data class Placeholder(val zone: FanZone = FanZone.AVAILABLE) : FanSlot {
        override val key = "placeholder-${zone.name.lowercase()}"
    }

    data class Reset(val placeholder: Boolean = false) : FanSlot {
        override val key = "reset"
    }

    data class Limits(val placeholder: Boolean = false) : FanSlot {
        override val key = "limits"
    }
}

private data class FanLists(
    val active: List<QuickAddType>,
    val available: List<QuickAddType>,
)

private fun buildFanSlots(
    active: List<QuickAddType>,
    available: List<QuickAddType> = QuickAddType.entries.filter { it !in active },
): List<FanSlot> = buildList {
    add(FanSlot.Intro())
    add(FanSlot.Header(FanZone.ACTIVE))
    active.forEach { add(FanSlot.Type(it, FanZone.ACTIVE)) }
    add(FanSlot.Header(FanZone.AVAILABLE))
    if (available.isEmpty()) {
        add(FanSlot.Placeholder(FanZone.AVAILABLE))
    } else {
        available.forEach { add(FanSlot.Type(it, FanZone.AVAILABLE)) }
    }
    add(FanSlot.Limits())
    add(FanSlot.Reset())
}

private fun slotsToLists(slots: List<FanSlot>): FanLists {
    val active = mutableListOf<QuickAddType>()
    val available = mutableListOf<QuickAddType>()
    var zone = FanZone.ACTIVE
    for (slot in slots) {
        when (slot) {
            is FanSlot.Header -> zone = slot.zone
            is FanSlot.Type -> {
                if (zone == FanZone.ACTIVE) active.add(slot.type) else available.add(slot.type)
            }

            else -> Unit
        }
    }
    return FanLists(active = active, available = available)
}

/**
 * Applies the library's move to the flat slot list, matching
 * `add(to.index, removeAt(from.index))` semantics. A row dragged across the
 * headers switches zones; dropping onto the placeholder fills that zone.
 */
private fun applyFanMove(
    slots: List<FanSlot>,
    from: LazyListItemInfo,
    to: LazyListItemInfo,
): List<FanSlot> {
    val fromIndex = from.index
    val toIndex = to.index
    if (fromIndex == toIndex) return slots
    if (fromIndex !in slots.indices || toIndex !in slots.indices) return slots
    val fromSlot = slots[fromIndex] as? FanSlot.Type ?: return slots
    val toSlot = slots[toIndex]
    val targetZone = when (toSlot) {
        is FanSlot.Type -> toSlot.zone
        is FanSlot.Placeholder -> toSlot.zone
        else -> return slots
    }
    if (fromSlot.zone == targetZone && toSlot is FanSlot.Type && toSlot.type == fromSlot.type) {
        return slots
    }
    val moved = fromSlot.copy(zone = targetZone)
    val mutable = slots.toMutableList()
    mutable.removeAt(fromIndex)
    if (toSlot is FanSlot.Placeholder) {
        val placeholderIndex = if (fromIndex < toIndex) toIndex - 1 else toIndex
        if (placeholderIndex in mutable.indices) {
            mutable[placeholderIndex] = moved
        }
    } else {
        mutable.add(toIndex, moved)
    }
    return mutable
}

private fun isFanCountValid(active: List<QuickAddType>): Boolean =
    active.size in QuickAddType.MIN_SECTORS..QuickAddType.MAX_SECTORS

@Composable
fun FanSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val activeSectors by viewModel.fanSectors.collectAsStateWithLifecycle()
    val haptics = LocalTalexHaptics.current
    val paddings = LocalTalexPaddings.current
    val rowHeight = 42.dp + paddings.medium
    val headerHeight = 36.dp + paddings.medium
    val lazyListState = rememberLazyListState()

    val slotsState = remember { mutableStateOf(buildFanSlots(activeSectors)) }
    val dragging = remember { mutableStateOf(false) }
    var sectorsAlert by remember { mutableStateOf(0) }
    LaunchedEffect(activeSectors) {
        if (!dragging.value && slotsToLists(slotsState.value).active != activeSectors) {
            slotsState.value = buildFanSlots(activeSectors)
        }
    }
    val current = slotsToLists(slotsState.value)
    val currentActive = current.active
    val available = current.available

    fun commitSlots(next: List<FanSlot>) {
        slotsState.value = next
        viewModel.setFan(slotsToLists(next).active)
    }

    fun moveWithin(zone: FanZone, type: QuickAddType, delta: Int) {
        val lists = slotsToLists(slotsState.value)
        val list = (if (zone == FanZone.ACTIVE) lists.active else lists.available).toMutableList()
        val index = list.indexOf(type)
        if (index < 0) return
        val target = (index + delta).coerceIn(0, list.lastIndex)
        if (target == index) return
        list.add(target, list.removeAt(index))
        val nextActive = if (zone == FanZone.ACTIVE) list else lists.active
        val nextAvailable = if (zone == FanZone.AVAILABLE) list else lists.available
        commitSlots(buildFanSlots(nextActive, nextAvailable))
    }

    fun moveToZone(type: QuickAddType, target: FanZone) {
        val lists = slotsToLists(slotsState.value)
        val nextActive = lists.active.toMutableList()
        val nextAvailable = lists.available.toMutableList()
        nextActive.remove(type)
        nextAvailable.remove(type)
        if (target == FanZone.ACTIVE) nextActive.add(type) else nextAvailable.add(type)
        if (!isFanCountValid(nextActive)) {
            sectorsAlert++
            haptics?.perform(Feel.Reject)
            return
        }
        haptics?.perform(Feel.Confirm)
        commitSlots(buildFanSlots(nextActive, nextAvailable))
    }

    fun finishDrag() {
        dragging.value = false
        val next = slotsState.value
        if (!isFanCountValid(slotsToLists(next).active)) {
            sectorsAlert++
            slotsState.value = buildFanSlots(activeSectors)
            haptics?.perform(Feel.Reject)
        } else {
            commitSlots(next)
            haptics?.perform(Feel.Confirm)
        }
    }

    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val next = applyFanMove(slotsState.value, from, to)
        if (next !== slotsState.value) slotsState.value = next
    }

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_fan_title),
                subtitle = stringResource(R.string.settings_fan_subtitle),
                onBack = onBack,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = paddings.medium,
                end = paddings.medium,
                top = paddings.small,
                bottom = DockClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(FanSegmentGap),
        ) {
            items(slotsState.value, key = { it.key }) { slot ->
                when (slot) {
                    is FanSlot.Intro -> Column(
                        modifier = Modifier.padding(bottom = paddings.small),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_fan_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is FanSlot.Header -> {
                        val sectorsHeader = slot.zone == FanZone.ACTIVE
                        FanHeader(
                            title = if (sectorsHeader) {
                                stringResource(R.string.settings_fan_sectors)
                            } else {
                                stringResource(R.string.settings_fan_available)
                            },
                            count = if (sectorsHeader) currentActive.size else available.size,
                            limit = if (sectorsHeader) QuickAddType.MAX_SECTORS else null,
                            alertKey = if (sectorsHeader) sectorsAlert else 0,
                            height = headerHeight,
                            paddings = paddings,
                            modifier = Modifier.padding(
                                top = if (sectorsHeader) 0.dp else 14.dp,
                            ),
                        )
                    }

                    is FanSlot.Type -> {
                        val zoneList = if (slot.zone == FanZone.ACTIVE) currentActive else available
                        val index = zoneList.indexOf(slot.type)
                        ReorderableItem(reorderState, key = slot.key) { isDragging ->
                            FanTypeRow(
                                type = slot.type,
                                zone = slot.zone,
                                height = rowHeight,
                                shape = fanRowShape(index, zoneList.size),
                                isDragging = isDragging,
                                paddings = paddings,
                                onMoveUp = { moveWithin(slot.zone, slot.type, -1) },
                                onMoveDown = { moveWithin(slot.zone, slot.type, 1) },
                                onMoveToZone = {
                                    moveToZone(
                                        slot.type,
                                        if (slot.zone == FanZone.ACTIVE) {
                                            FanZone.AVAILABLE
                                        } else {
                                            FanZone.ACTIVE
                                        },
                                    )
                                },
                                handleModifier = Modifier
                                    .draggableHandle(
                                        onDragStarted = {
                                            dragging.value = true
                                            haptics?.perform(Feel.Press)
                                        },
                                        onDragStopped = { finishDrag() },
                                    )
                                    .clearAndSetSemantics { },
                            )
                        }
                    }

                    is FanSlot.Placeholder -> ReorderableItem(reorderState, key = slot.key) {
                        FanPlaceholderRow(
                            height = rowHeight,
                            paddings = paddings,
                        )
                    }

                    is FanSlot.Limits -> Text(
                        text = stringResource(R.string.settings_fan_limits),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = paddings.small),
                    )

                    is FanSlot.Reset -> FilledTonalButton(
                        onClick = {
                            haptics?.perform(Feel.Confirm)
                            viewModel.resetFan()
                            slotsState.value = buildFanSlots(QuickAddType.DEFAULT_ORDER)
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(paddings.small))
                        Text(stringResource(R.string.settings_fan_reset))
                    }
                }
            }
        }
    }
}

private fun fanRowShape(index: Int, count: Int): Shape = when {
    count <= 1 || index == count - 1 -> RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp,
    )

    else -> RoundedCornerShape(4.dp)
}

@Composable
private fun FanHeader(
    title: String,
    count: Int,
    limit: Int?,
    alertKey: Int,
    height: Dp,
    paddings: TalexPaddings,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomStart = 4.dp,
            bottomEnd = 4.dp,
        ),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = paddings.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            LayoutCountBadge(count = count, limit = limit, alertKey = alertKey)
        }
    }
}

@Composable
private fun FanPlaceholderRow(height: Dp, paddings: TalexPaddings) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(
            topStart = 4.dp,
            topEnd = 4.dp,
            bottomStart = 24.dp,
            bottomEnd = 24.dp,
        ),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = paddings.medium),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = stringResource(R.string.settings_fan_all_active),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FanTypeRow(
    type: QuickAddType,
    zone: FanZone,
    height: Dp,
    shape: Shape,
    isDragging: Boolean,
    paddings: TalexPaddings,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveToZone: () -> Unit,
    handleModifier: Modifier = Modifier,
) {
    val label = stringResource(type.labelRes)
    val moveUp = stringResource(R.string.settings_navigation_move_up)
    val moveDown = stringResource(R.string.settings_navigation_move_down)
    val zoneAction = stringResource(
        if (zone == FanZone.ACTIVE) R.string.settings_fan_remove else R.string.settings_fan_add,
    )
    val actions = listOf(
        CustomAccessibilityAction(zoneAction) { onMoveToZone(); true },
        CustomAccessibilityAction(moveUp) { onMoveUp(); true },
        CustomAccessibilityAction(moveDown) { onMoveDown(); true },
    )
    Surface(
        modifier = Modifier.fillMaxWidth().height(height),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (isDragging) 6.dp else 0.dp,
        shadowElevation = if (isDragging) 10.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .semantics { customActions = actions }
                .padding(start = paddings.medium, end = paddings.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = type.icon,
                contentDescription = null,
                tint = type.accent(),
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(paddings.small + paddings.tiny))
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
