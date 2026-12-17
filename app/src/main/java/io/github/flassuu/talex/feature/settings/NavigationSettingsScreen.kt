package io.github.flassuu.talex.feature.settings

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
import io.github.flassuu.talex.core.navigation.RouteKeys
import io.github.flassuu.talex.data.preferences.NavZone
import io.github.flassuu.talex.data.preferences.NavigationSetup
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.NavDestination
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.navigation.LocalDockScrollState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val SegmentGap = 2.dp
private const val DOCK_CAPACITY = 3

/**
 * A single flat list of the items rendered in the reorderable [LazyColumn], in
 * exact order. The `reorderable` library reports `from.index`/`to.index` as flat
 * `LazyColumn` indices, so the rendered list and this list must match one to
 * one. Headers, the hint and the reset button are not wrapped in
 * [ReorderableItem] and are therefore never valid drag targets.
 */
private sealed interface NavSlot {
    val key: String

    object Hint : NavSlot {
        override val key = "hint"
    }

    object Reset : NavSlot {
        override val key = "reset"
    }

    data class Header(val zone: NavZone) : NavSlot {
        override val key = "header-${zone.name.lowercase()}"
    }

    data class Route(val route: String) : NavSlot {
        override val key = route
    }

    data class Placeholder(val zone: NavZone) : NavSlot {
        override val key = "placeholder-${zone.name.lowercase()}"
    }
}

private data class RouteContext(val zone: NavZone, val index: Int, val count: Int)

/** Builds the canonical flat slot list for a persisted setup. */
private fun buildSlots(setup: NavigationSetup): List<NavSlot> = buildList {
    add(NavSlot.Hint)
    add(NavSlot.Header(NavZone.DOCK))
    setup.dock.forEach { add(NavSlot.Route(it)) }
    add(NavSlot.Header(NavZone.FAB))
    if (setup.fab.isEmpty()) {
        add(NavSlot.Placeholder(NavZone.FAB))
    } else {
        setup.fab.forEach { add(NavSlot.Route(it)) }
    }
    add(NavSlot.Header(NavZone.HIDDEN))
    if (setup.hidden.isEmpty()) {
        add(NavSlot.Placeholder(NavZone.HIDDEN))
    } else {
        setup.hidden.forEach { add(NavSlot.Route(it)) }
    }
    add(NavSlot.Reset)
}

/** Derives the zone lists from a flat slot list by reading the fixed headers. */
private fun slotsToSetup(slots: List<NavSlot>): NavigationSetup {
    val dock = mutableListOf<String>()
    val fab = mutableListOf<String>()
    val hidden = mutableListOf<String>()
    var current = dock
    for (slot in slots) {
        when (slot) {
            is NavSlot.Header -> current = when (slot.zone) {
                NavZone.DOCK -> dock
                NavZone.FAB -> fab
                NavZone.HIDDEN -> hidden
            }

            is NavSlot.Route -> current.add(slot.route)
            else -> Unit
        }
    }
    return NavigationSetup(dock = dock, fab = fab, hidden = hidden)
}

/** Per-route (zone, index, count) derived from the flat slot list. */
private fun routeContext(slots: List<NavSlot>): Map<String, RouteContext> {
    val counts = mutableMapOf<NavZone, Int>()
    var zone = NavZone.DOCK
    for (slot in slots) {
        when (slot) {
            is NavSlot.Header -> zone = slot.zone
            is NavSlot.Route -> counts[zone] = (counts[zone] ?: 0) + 1
            else -> Unit
        }
    }
    val result = mutableMapOf<String, RouteContext>()
    val seen = mutableMapOf<NavZone, Int>()
    zone = NavZone.DOCK
    for (slot in slots) {
        when (slot) {
            is NavSlot.Header -> zone = slot.zone
            is NavSlot.Route -> {
                val index = seen[zone] ?: 0
                result[slot.route] = RouteContext(zone, index, counts[zone] ?: 0)
                seen[zone] = index + 1
            }

            else -> Unit
        }
    }
    return result
}

/**
 * Keeps the dock at exactly three routes and Settings out of Hidden. The dock
 * keeps its first three routes; overflow moves to the front of the FAB. A dock
 * that loses a route is refilled from the FAB (then Hidden), never pulling back
 * the route that was just dragged out ([movingRoute]).
 */
private fun normalize(
    dock: List<String>,
    fab: List<String>,
    hidden: List<String>,
    movingRoute: String?,
): NavigationSetup {
    val d = dock.toMutableList()
    val f = fab.toMutableList()
    val h = hidden.toMutableList()
    while (d.size > DOCK_CAPACITY) {
        f.add(0, d.removeAt(d.lastIndex))
    }
    while (d.size < DOCK_CAPACITY) {
        val candidate = f.firstOrNull { it != movingRoute }
            ?: h.firstOrNull { it != movingRoute }
            ?: break
        f.remove(candidate)
        h.remove(candidate)
        d.add(candidate)
    }
    if (RouteKeys.SETTINGS in h) {
        h.remove(RouteKeys.SETTINGS)
        f.add(RouteKeys.SETTINGS)
    }
    return NavigationSetup(dock = d, fab = f, hidden = h)
}

/**
 * Applies the library's move to the flat slot list. Matches the library's
 * `add(to.index, removeAt(from.index))` semantics exactly, except that dropping
 * onto a placeholder replaces that placeholder with the dragged route.
 */
private fun applyMove(slots: List<NavSlot>, from: LazyListItemInfo, to: LazyListItemInfo): List<NavSlot> {
    val fromIndex = from.index
    val toIndex = to.index
    if (fromIndex == toIndex) return slots
    if (fromIndex !in slots.indices || toIndex !in slots.indices) return slots
    val fromSlot = slots[fromIndex]
    if (fromSlot !is NavSlot.Route) return slots

    val toSlot = slots[toIndex]
    val targetZone = when (toSlot) {
        is NavSlot.Placeholder -> toSlot.zone
        is NavSlot.Route -> zoneOf(slots, toIndex)
        else -> null
    }
    if (fromSlot.route == RouteKeys.SETTINGS && targetZone == NavZone.HIDDEN) return slots

    val mutable = slots.toMutableList()
    mutable.removeAt(fromIndex)
    if (toSlot is NavSlot.Placeholder) {
        val placeholderIndex = if (fromIndex < toIndex) toIndex - 1 else toIndex
        if (placeholderIndex in mutable.indices) {
            mutable[placeholderIndex] = fromSlot
        }
    } else {
        mutable.add(toIndex, fromSlot)
    }
    return mutable
}

private fun zoneOf(slots: List<NavSlot>, index: Int): NavZone? {
    for (i in index downTo 0) {
        when (val slot = slots[i]) {
            is NavSlot.Header -> return slot.zone
            is NavSlot.Placeholder -> return slot.zone
            else -> Unit
        }
    }
    return null
}

@Composable
fun NavigationSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val setup = state.navigationSetup
    val dockScroll = LocalDockScrollState.current
    // Reordering the zones brings the dock back if it was hidden by a scroll.
    LaunchedEffect(setup) { dockScroll?.show() }
    val haptics = LocalTalexHaptics.current
    val paddings = LocalTalexPaddings.current
    val rowHeight = 42.dp + paddings.medium
    val headerHeight = 36.dp + paddings.medium
    val lazyListState = rememberLazyListState()

    // The flat slot list is the authority while a drag is in progress; it is
    // otherwise rebuilt from the persisted setup.
    val slotsState = remember { mutableStateOf(buildSlots(setup)) }
    val dragging = remember { mutableStateOf(false) }
    var dockAlert by remember { mutableStateOf(0) }

    // Resync on initial load or external changes (reset) when not dragging.
    LaunchedEffect(setup) {
        if (!dragging.value) {
            slotsState.value = buildSlots(setup)
        }
    }

    val snapshot = remember(slotsState.value) { slotsToSetup(slotsState.value) }
    val contexts = remember(slotsState.value) { routeContext(slotsState.value) }
    val zoneCounts = mapOf(
        NavZone.DOCK to snapshot.dock.size,
        NavZone.FAB to snapshot.fab.size,
        NavZone.HIDDEN to snapshot.hidden.size,
    )

    fun commit(
        dock: List<String>,
        fab: List<String>,
        hidden: List<String>,
        movingRoute: String? = null,
    ): Boolean {
        val overflow = dock.size > DOCK_CAPACITY
        if (overflow) dockAlert++
        val normalized = normalize(dock, fab, hidden, movingRoute)
        viewModel.setNavigation(normalized.dock, normalized.fab, normalized.hidden)
        slotsState.value = buildSlots(normalized)
        return overflow
    }

    fun moveWithin(zone: NavZone, route: String, delta: Int) {
        val current = slotsToSetup(slotsState.value)
        val list = when (zone) {
            NavZone.DOCK -> current.dock.toMutableList()
            NavZone.FAB -> current.fab.toMutableList()
            NavZone.HIDDEN -> current.hidden.toMutableList()
        }
        val index = list.indexOf(route)
        if (index < 0) return
        val target = (index + delta).coerceIn(0, list.lastIndex)
        if (target == index) return
        list.add(target, list.removeAt(index))
        when (zone) {
            NavZone.DOCK -> commit(list, current.fab, current.hidden, route)
            NavZone.FAB -> commit(current.dock, list, current.hidden, route)
            NavZone.HIDDEN -> commit(current.dock, current.fab, list, route)
        }
    }

    fun moveToZone(route: String, target: NavZone) {
        if (route == RouteKeys.SETTINGS && target == NavZone.HIDDEN) return
        val current = slotsToSetup(slotsState.value)
        val dock = current.dock.toMutableList()
        val fab = current.fab.toMutableList()
        val hidden = current.hidden.toMutableList()
        dock.remove(route)
        fab.remove(route)
        hidden.remove(route)
        when (target) {
            NavZone.DOCK -> dock.add(route)
            NavZone.FAB -> fab.add(route)
            NavZone.HIDDEN -> hidden.add(route)
        }
        val overflow = commit(dock, fab, hidden, route)
        haptics?.perform(if (overflow) Feel.Reject else Feel.Confirm)
    }

    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val next = applyMove(slotsState.value, from, to)
        if (next !== slotsState.value) {
            slotsState.value = next
        }
    }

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
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = paddings.medium,
                end = paddings.medium,
                top = paddings.small,
                bottom = DockClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(SegmentGap),
        ) {
            items(slotsState.value, key = { it.key }) { slot ->
                when (slot) {
                    NavSlot.Hint -> {
                        Text(
                            text = stringResource(R.string.settings_navigation_drag_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = paddings.small),
                        )
                    }

                    is NavSlot.Header -> {
                        ZoneHeader(
                            zone = slot.zone,
                            count = zoneCounts[slot.zone] ?: 0,
                            limit = if (slot.zone == NavZone.DOCK) DOCK_CAPACITY else null,
                            alertKey = if (slot.zone == NavZone.DOCK) dockAlert else 0,
                            height = headerHeight,
                            paddings = paddings,
                            modifier = Modifier.padding(
                                top = if (slot.zone == NavZone.DOCK) 0.dp else 14.dp,
                            ),
                        )
                    }

                    is NavSlot.Route -> {
                        val destination = NavDestination.fromRoute(slot.route)
                        val context = contexts[slot.route]
                        if (destination != null && context != null) {
                            ReorderableItem(reorderState, key = slot.key) { isDragging ->
                                DestinationRow(
                                    destination = destination,
                                    zone = context.zone,
                                    index = context.index,
                                    count = context.count,
                                    height = rowHeight,
                                    isDragging = isDragging,
                                    paddings = paddings,
                                    handleModifier = Modifier
                                        .draggableHandle(
                                            onDragStarted = {
                                                dragging.value = true
                                                haptics?.perform(Feel.Press)
                                            },
                                            onDragStopped = {
                                                dragging.value = false
                                                val current = slotsToSetup(slotsState.value)
                                                val overflow = commit(
                                                    current.dock,
                                                    current.fab,
                                                    current.hidden,
                                                    slot.route,
                                                )
                                                haptics?.perform(if (overflow) Feel.Reject else Feel.Confirm)
                                            },
                                        )
                                        .clearAndSetSemantics { },
                                    onMoveUp = { moveWithin(context.zone, slot.route, -1) },
                                    onMoveDown = { moveWithin(context.zone, slot.route, 1) },
                                    onMoveTo = { moveToZone(slot.route, it) },
                                )
                            }
                        }
                    }

                    is NavSlot.Placeholder -> {
                        ReorderableItem(reorderState, key = slot.key) {
                            EmptyZoneRow(height = rowHeight, paddings = paddings)
                        }
                    }

                    NavSlot.Reset -> {
                        FilledTonalButton(
                            onClick = {
                                haptics?.perform(Feel.Confirm)
                                viewModel.resetNavigation()
                                slotsState.value = buildSlots(NavigationSetup())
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
                            Text(stringResource(R.string.settings_navigation_reset))
                        }
                    }
                }
            }
        }
    }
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
private fun ZoneHeader(
    zone: NavZone,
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
                text = zoneLabel(zone),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            LayoutCountBadge(count = count, limit = limit, alertKey = alertKey)
        }
    }
}

@Composable
private fun EmptyZoneRow(height: Dp, paddings: TalexPaddings) {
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
                text = stringResource(R.string.settings_nav_zone_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DestinationRow(
    destination: NavDestination,
    zone: NavZone,
    index: Int,
    count: Int,
    height: Dp,
    isDragging: Boolean,
    paddings: TalexPaddings,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveTo: (NavZone) -> Unit,
) {
    val label = stringResource(destination.labelRes)
    val moveUp = stringResource(R.string.settings_navigation_move_up)
    val moveDown = stringResource(R.string.settings_navigation_move_down)
    val moveZone = stringResource(R.string.settings_navigation_move_zone)
    val actions = buildList {
        add(CustomAccessibilityAction(moveUp) { onMoveUp(); true })
        add(CustomAccessibilityAction(moveDown) { onMoveDown(); true })
        NavZone.entries.forEach { targetZone ->
            if (targetZone != zone) {
                if (!(targetZone == NavZone.HIDDEN && destination.route == RouteKeys.SETTINGS)) {
                    add(
                        CustomAccessibilityAction(moveZone + ": " + zoneLabel(targetZone)) {
                            onMoveTo(targetZone)
                            true
                        },
                    )
                }
            }
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth().height(height),
        shape = rowShape(index, count),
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
                imageVector = destination.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(paddings.small + paddings.tiny))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {},
                modifier = handleModifier,
            ) {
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
private fun zoneLabel(zone: NavZone): String = stringResource(
    when (zone) {
        NavZone.DOCK -> R.string.settings_nav_zone_dock
        NavZone.FAB -> R.string.settings_nav_zone_fab
        NavZone.HIDDEN -> R.string.settings_nav_zone_hidden
    },
)
