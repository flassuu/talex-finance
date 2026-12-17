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
import androidx.compose.material.icons.outlined.Add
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
import kotlin.math.roundToInt
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings
import io.github.flassuu.talex.core.appearance.TalexPaddings
import io.github.flassuu.talex.core.navigation.QuickAddType
import io.github.flassuu.talex.data.preferences.FanPreferences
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

/** The flat rows rendered by the reorderable list; only [Sector] rows drag. */
private sealed interface FanSlot {
    val key: String

    data class Intro(val placeholder: Boolean = false) : FanSlot {
        override val key = "intro"
    }

    data class Header(val title: String) : FanSlot {
        override val key = "header-$title"
    }

    data class Sector(val type: QuickAddType) : FanSlot {
        override val key = "sector-${type.key}"
    }

    data class Available(val type: QuickAddType) : FanSlot {
        override val key = "available-${type.key}"
    }

    data class Placeholder(val placeholder: Boolean = false) : FanSlot {
        override val key = "placeholder-available"
    }

    data class Reset(val placeholder: Boolean = false) : FanSlot {
        override val key = "reset"
    }

    data class Limits(val placeholder: Boolean = false) : FanSlot {
        override val key = "limits"
    }
}

private fun buildFanSlots(active: List<QuickAddType>): List<FanSlot> = buildList {
    add(FanSlot.Intro())
    add(FanSlot.Header("sectors"))
    active.forEach { add(FanSlot.Sector(it)) }
    add(FanSlot.Header("available"))
    val available = QuickAddType.entries.filter { it !in active }
    if (available.isEmpty()) {
        add(FanSlot.Placeholder())
    } else {
        available.forEach { add(FanSlot.Available(it)) }
    }
    add(FanSlot.Limits())
    add(FanSlot.Reset())
}

private fun sectorsOf(slots: List<FanSlot>): List<QuickAddType> =
    slots.filterIsInstance<FanSlot.Sector>().map { it.type }

/**
 * Applies a drag only when both ends are sector rows, so a row can be reordered
 * inside the fan but never dragged into the "add" list or over a header.
 */
private fun applyFanMove(
    slots: List<FanSlot>,
    from: LazyListItemInfo,
    to: LazyListItemInfo,
): List<FanSlot> {
    if (from.index == to.index) return slots
    val fromSlot = slots.getOrNull(from.index) as? FanSlot.Sector ?: return slots
    if (slots.getOrNull(to.index) !is FanSlot.Sector) return slots
    val mutable = slots.toMutableList()
    mutable.removeAt(from.index)
    mutable.add(to.index.coerceIn(0, mutable.size), fromSlot)
    return mutable
}

@Composable
fun FanSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val active by viewModel.fanSectors.collectAsStateWithLifecycle()
    val haptics = LocalTalexHaptics.current
    val paddings = LocalTalexPaddings.current
    val rowHeight = 42.dp + paddings.medium
    val headerHeight = 36.dp + paddings.medium
    val lazyListState = rememberLazyListState()

    val slotsState = remember { mutableStateOf(buildFanSlots(active)) }
    val dragging = remember { mutableStateOf(false) }
    var sectorsAlert by remember { mutableStateOf(0) }
    LaunchedEffect(active) {
        if (!dragging.value) slotsState.value = buildFanSlots(active)
    }
    val currentActive = sectorsOf(slotsState.value)
    val available = QuickAddType.entries.filter { it !in currentActive }

    fun commitSlots(next: List<FanSlot>) {
        slotsState.value = next
        viewModel.setFan(sectorsOf(next))
    }

    fun moveBy(type: QuickAddType, delta: Int) {
        val current = sectorsOf(slotsState.value).toMutableList()
        val index = current.indexOf(type)
        if (index < 0) return
        val target = (index + delta).coerceIn(0, current.lastIndex)
        if (target == index) return
        current.add(target, current.removeAt(index))
        slotsState.value = buildFanSlots(current)
        viewModel.setFan(current)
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
                        val sectorsHeader = slot.title == "sectors"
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

                    is FanSlot.Sector -> {
                        val index = currentActive.indexOf(slot.type)
                        ReorderableItem(reorderState, key = slot.key) { isDragging ->
                            FanSectorRow(
                                type = slot.type,
                                height = rowHeight,
                                shape = fanRowShape(index, currentActive.size),
                                isDragging = isDragging,
                                paddings = paddings,
                                onMoveUp = { moveBy(slot.type, -1) },
                                onMoveDown = { moveBy(slot.type, 1) },
                                onRemove = {
                                    haptics?.perform(Feel.Fall)
                                    viewModel.toggleFan(slot.type)
                                },
                                removeEnabled = currentActive.size > QuickAddType.MIN_SECTORS,
                                handleModifier = Modifier
                                    .draggableHandle(
                                        onDragStarted = {
                                            dragging.value = true
                                            haptics?.perform(Feel.Press)
                                        },
                                        onDragStopped = {
                                            dragging.value = false
                                            commitSlots(slotsState.value)
                                            haptics?.perform(Feel.Confirm)
                                        },
                                    )
                                    .clearAndSetSemantics { },
                            )
                        }
                    }

                    is FanSlot.Available -> {
                        val index = available.indexOf(slot.type)
                        AvailableTypeRow(
                            type = slot.type,
                            height = rowHeight,
                            shape = fanRowShape(index, available.size),
                            paddings = paddings,
                            enabled = currentActive.size < QuickAddType.MAX_SECTORS,
                            onClick = {
                                if (currentActive.size < QuickAddType.MAX_SECTORS) {
                                    haptics?.perform(Feel.Tap)
                                    viewModel.toggleFan(slot.type)
                                } else {
                                    sectorsAlert++
                                    haptics?.perform(Feel.Reject)
                                }
                            },
                        )
                    }

                    is FanSlot.Placeholder -> FanPlaceholderRow(
                        height = rowHeight,
                        paddings = paddings,
                    )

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
private fun FanSectorRow(
    type: QuickAddType,
    height: Dp,
    shape: Shape,
    isDragging: Boolean,
    paddings: TalexPaddings,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    removeEnabled: Boolean,
    handleModifier: Modifier = Modifier,
) {
    val label = stringResource(type.labelRes)
    val removeLabel = stringResource(R.string.settings_fan_remove)
    val moveUp = stringResource(R.string.settings_navigation_move_up)
    val moveDown = stringResource(R.string.settings_navigation_move_down)
    val actions = buildList {
        if (removeEnabled) {
            add(CustomAccessibilityAction(removeLabel) { onRemove(); true })
        }
        add(CustomAccessibilityAction(moveUp) { onMoveUp(); true })
        add(CustomAccessibilityAction(moveDown) { onMoveDown(); true })
    }
    Surface(
        onClick = onRemove,
        enabled = removeEnabled,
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

@Composable
private fun AvailableTypeRow(
    type: QuickAddType,
    height: Dp,
    shape: Shape,
    paddings: TalexPaddings,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(type.labelRes)
    val addLabel = stringResource(R.string.settings_fan_add)
    val content = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(height),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = paddings.medium, end = paddings.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = type.icon,
                contentDescription = null,
                tint = if (enabled) type.accent() else content,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(paddings.small + paddings.tiny))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = content,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = addLabel,
                    tint = content,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
