package io.github.flassuu.talex.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.NavDestination
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.haptics.TalexHaptics
import io.github.flassuu.talex.ui.motion.TalexMotion
import io.github.flassuu.talex.ui.theme.frostedGlass

/** An overflow destination shown in the `=FABs` speed-dial. */
data class DockDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private fun NavDestination.toDockDestination(): DockDestination =
    DockDestination(route = route, labelRes = labelRes, icon = icon)

/** Destinations that live outside [NavDestination] but belong in the menu. */
val dockExtras: List<DockDestination> = listOf(
    DockDestination(Routes.REPORTS, R.string.reports_title, Icons.Outlined.BarChart),
    DockDestination(Routes.TAGS, R.string.tags_title, Icons.AutoMirrored.Outlined.Label),
)

/**
 * Hides the dock on downward scroll and restores it on upward scroll
 * (`product/ux.md` 7.3). Attach [connection] to an ancestor of the scrollable.
 */
class DockScrollState {
    var visible by mutableStateOf(true)
        private set

    private var accumulated = 0f

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            when {
                available.y < 0f -> {
                    // A direction change restarts the gesture so a short upward
                    // flick always brings the dock back.
                    accumulated = (accumulated + available.y).coerceAtMost(0f)
                    if (accumulated < -HIDE_THRESHOLD) visible = false
                }

                available.y > 0f -> {
                    accumulated = (accumulated + available.y).coerceAtLeast(0f)
                    if (accumulated > SHOW_THRESHOLD) visible = true
                }
            }
            return Offset.Zero
        }
    }

    fun show() {
        visible = true
        accumulated = 0f
    }

    private companion object {
        const val HIDE_THRESHOLD = 48f
        const val SHOW_THRESHOLD = 24f
    }
}

@Composable
fun rememberDockScrollState(): DockScrollState = remember { DockScrollState() }

/**
 * The two-island floating dock: a pill with three configurable slots around the
 * quick-add button, plus a detached `=FABs` speed-dial (`product/ux.md` 7).
 */
@Composable
fun TalexFloatingDock(
    currentRoute: String?,
    slots: List<String>,
    hazeState: HazeState,
    dockScroll: DockScrollState,
    onNavigate: (String) -> Unit,
    onQuickAdd: () -> Unit,
    calculatorOpen: Boolean = false,
    modifier: Modifier = Modifier,
    extras: List<DockDestination> = dockExtras,
) {
    val destinations = remember(slots) {
        val configured = slots.mapNotNull { NavDestination.fromRoute(it) }
        if (configured.size >= 3) configured.take(3) else NavDestination.defaults
    }
    val overflow = remember(slots, extras) {
        val inSlots = slots.toSet()
        NavDestination.allowed
            .filter { it.route !in inSlots }
            .map { it.toDockDestination() } + extras
    }
    val menuState = rememberFabMenuState()
    val haptics = LocalTalexHaptics.current
    val activeIndex = destinations.indexOfFirst { isSelected(it, currentRoute) }
    val dockVisible = dockScroll.visible || menuState.isOpen

    Box(modifier = modifier.fillMaxSize()) {
        if (menuState.isOpen) {
            val closeLabel = stringResource(R.string.cd_close_menu)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) {
                        menuState.closeMenu()
                        haptics?.perform(Feel.Fall)
                    }
                    .semantics { contentDescription = closeLabel },
            )
        }
        AnimatedVisibility(
            visible = dockVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
            ) + fadeIn(animationSpec = tween(180)) + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
            ),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 260f),
            ) + fadeOut(animationSpec = tween(120)) + scaleOut(
                targetScale = 0.88f,
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 260f),
            ),
        ) {
            BoxWithConstraints {
                val menuMaxHeight = (maxHeight - 96.dp).coerceAtLeast(180.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                AnimatedVisibility(visible = menuState.isOpen) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = menuMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        overflow.asReversed().forEachIndexed { visualIndex, destination ->
                            val overflowIndex = overflow.lastIndex - visualIndex
                            AnimatedVisibility(
                                visible = menuState.isOpen,
                                enter = fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 140,
                                        delayMillis = overflowIndex * 40,
                                    ),
                                ) + slideInVertically(
                                    initialOffsetY = { it / 2 },
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 680f),
                                ) + scaleIn(
                                    initialScale = 0.85f,
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 680f),
                                ),
                                exit = fadeOut(animationSpec = tween(80)) + scaleOut(
                                    targetScale = 0.85f,
                                ),
                            ) {
                                DockMenuItem(
                                    destination = destination,
                                    hovered = menuState.hoveredIndex == overflowIndex,
                                    hazeState = hazeState,
                                    onClick = {
                                        menuState.closeMenu()
                                        haptics?.perform(Feel.Confirm)
                                        onNavigate(destination.route)
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LeftPill(
                        destinations = destinations,
                        activeIndex = activeIndex,
                        hazeState = hazeState,
                        haptics = haptics,
                        onNavigate = onNavigate,
                        onQuickAdd = onQuickAdd,
                        calculatorOpen = calculatorOpen,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(4.dp))
                    FabIsland(
                        currentRoute = currentRoute,
                        overflow = overflow,
                        menuState = menuState,
                        hazeState = hazeState,
                        haptics = haptics,
                        onNavigate = onNavigate,
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun RowScope.LeftPill(
    destinations: List<NavDestination>,
    activeIndex: Int,
    hazeState: HazeState,
    haptics: TalexHaptics?,
    onNavigate: (String) -> Unit,
    onQuickAdd: () -> Unit,
    calculatorOpen: Boolean,
    modifier: Modifier = Modifier,
) {
    val bounds = remember { mutableStateListOf<Rect?>(null, null, null) }
    var pillCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var stretch by remember { mutableStateOf(0f) }
    val active = dragIndex ?: activeIndex

    Row(
        modifier = modifier
            .height(64.dp)
            .graphicsLayer { scaleX = 1f + stretch }
            .frostedGlass(hazeState = hazeState, shape = CircleShape)
            .padding(6.dp)
            .onGloballyPositioned { pillCoordinates = it }
            .pointerInput(destinations) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        haptics?.perform(Feel.Press)
                        stretch = 0f
                        val root = pillCoordinates?.localToRoot(offset) ?: offset
                        val index = slotIndexAt(root.x, bounds)
                        if (index != null) {
                            dragIndex = index
                            haptics?.perform(Feel.Tick)
                        }
                    },
                    onHorizontalDrag = { change, delta ->
                        stretch = (stretch + delta / 900f).coerceIn(-0.06f, 0.06f)
                        val root = pillCoordinates?.localToRoot(change.position) ?: change.position
                        val index = slotIndexAt(root.x, bounds)
                        if (index != null && index != dragIndex) {
                            dragIndex = index
                            haptics?.perform(Feel.Tick)
                        }
                    },
                    onDragEnd = {
                        stretch = 0f
                        dragIndex?.let { index -> onNavigate(destinations[index].route) }
                        dragIndex = null
                    },
                    onDragCancel = {
                        stretch = 0f
                        dragIndex = null
                    },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.weight(2f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DockSlot(
                destination = destinations[0],
                selected = activeIndex == 0,
                highlighted = active == 0,
                onClick = {
                    haptics?.perform(Feel.Tap)
                    onNavigate(destinations[0].route)
                },
                modifier = Modifier
                    .weight(slotWeight(active == 0))
                    .widthIn(min = 48.dp)
                    .onGloballyPositioned { bounds[0] = it.boundsInRoot() },
            )
            DockSlot(
                destination = destinations[1],
                selected = activeIndex == 1,
                highlighted = active == 1,
                onClick = {
                    haptics?.perform(Feel.Tap)
                    onNavigate(destinations[1].route)
                },
                modifier = Modifier
                    .weight(slotWeight(active == 1))
                    .widthIn(min = 48.dp)
                    .onGloballyPositioned { bounds[1] = it.boundsInRoot() },
            )
        }
        QuickAddButton(
            onClick = onQuickAdd,
            haptics = haptics,
            calculatorOpen = calculatorOpen,
        )
        Row(
            modifier = Modifier.weight(1.2f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DockSlot(
                destination = destinations[2],
                selected = activeIndex == 2,
                highlighted = active == 2,
                onClick = {
                    haptics?.perform(Feel.Tap)
                    onNavigate(destinations[2].route)
                },
                modifier = Modifier
                    .weight(slotWeight(active == 2))
                    .widthIn(min = 48.dp)
                    .onGloballyPositioned { bounds[2] = it.boundsInRoot() },
            )
        }
    }
}

@Composable
private fun slotWeight(selected: Boolean): Float {
    val weight by animateFloatAsState(
        targetValue = if (selected) 3f else 1f,
        animationSpec = TalexMotion.SpatialDefault,
        label = "slotWeight",
    )
    return weight
}

@Composable
private fun DockSlot(
    destination: NavDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = selected,
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .then(
                if (highlighted) {
                    Modifier
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            shape = CircleShape,
                        )
                } else {
                    Modifier
                },
            )
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = if (highlighted) null else stringResource(destination.labelRes),
            tint = if (highlighted) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(16.dp),
        )
        AnimatedVisibility(
            visible = highlighted,
            enter = expandHorizontally(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
            ) + fadeIn(animationSpec = tween(160)),
            exit = shrinkHorizontally(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
            ) + fadeOut(animationSpec = tween(110)),
        ) {
            val label = stringResource(destination.labelRes)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = if (label.contains(' ')) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun QuickAddButton(
    onClick: () -> Unit,
    haptics: TalexHaptics?,
    calculatorOpen: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
        if (!calculatorOpen) {
            FilledIconButton(
                onClick = {
                    haptics?.perform(Feel.Tap)
                    onClick()
                },
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add),
                )
            }
        }
    }
}

@Composable
private fun FabIsland(
    currentRoute: String?,
    overflow: List<DockDestination>,
    menuState: FabMenuState,
    hazeState: HazeState,
    haptics: TalexHaptics?,
    onNavigate: (String) -> Unit,
) {
    val activeOverflow = overflow.firstOrNull { it.route == currentRoute }
    val baseIcon = activeOverflow?.icon ?: Icons.Rounded.Apps
    val showLabel = !menuState.isOpen && activeOverflow != null
    val corner by animateDpAsState(
        targetValue = if (menuState.isOpen) 28.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 680f),
        label = "fabCorner",
    )
    val rotation by animateFloatAsState(
        targetValue = if (menuState.isOpen) 90f else 0f,
        animationSpec = TalexMotion.SpatialFast,
        label = "fabRotation",
    )
    val tint = if (menuState.isOpen) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    }
    val iconTint = if (menuState.isOpen) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    LaunchedEffect(menuState.isOpen) {
        if (menuState.isOpen) {
            haptics?.perform(Feel.Rise)
            haptics?.cascade(overflow.size)
        }
    }

    Row(
        modifier = Modifier
            .heightIn(min = 64.dp)
            .widthIn(min = 64.dp)
            .animateContentSize()
            .clip(RoundedCornerShape(corner))
            .frostedGlass(
                hazeState = hazeState,
                shape = RoundedCornerShape(corner),
                tint = tint,
            )
            .pointerInput(overflow.size) {
                val layout = FabMenuLayout(
                    itemCount = overflow.size,
                    bottomItemTop = 0f,
                    itemHeight = 48.dp.toPx(),
                    gap = 8.dp.toPx(),
                )
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startY = down.position.y
                    val startTime = down.uptimeMillis
                    var dragMode = false
                    var moved = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val upDistance = startY - change.position.y
                        val elapsed = change.uptimeMillis - startTime
                        if (!dragMode && !menuState.isOpen &&
                            (upDistance > viewConfiguration.touchSlop ||
                                elapsed >= LONG_PRESS_MILLIS)
                        ) {
                            dragMode = true
                            menuState.openMenu()
                            haptics?.perform(Feel.Press)
                        }
                        if (dragMode && upDistance > viewConfiguration.touchSlop) {
                            moved = true
                            val index = layout.indexAt(-upDistance)
                            if (index != menuState.hoveredIndex) {
                                menuState.setHovered(index)
                                haptics?.perform(Feel.Tick)
                            }
                            change.consume()
                        }
                        if (!change.pressed) {
                            when {
                                dragMode && moved -> {
                                    val index = menuState.hoveredIndex
                                    menuState.closeMenu()
                                    if (index != null && index in overflow.indices) {
                                        haptics?.perform(Feel.Confirm)
                                        onNavigate(overflow[index].route)
                                    } else {
                                        haptics?.perform(Feel.Fall)
                                    }
                                }

                                dragMode -> Unit
                                menuState.isOpen -> {
                                    menuState.closeMenu()
                                    haptics?.perform(Feel.Fall)
                                }

                                else -> menuState.openMenu()
                            }
                            break
                        }
                    }
                }
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick {
                    if (menuState.isOpen) {
                        menuState.closeMenu()
                    } else {
                        menuState.openMenu()
                    }
                    true
                }
            }
            .padding(horizontal = if (showLabel) 16.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.rotate(rotation), contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = menuState.isOpen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(120)) togetherWith
                        fadeOut(animationSpec = tween(90))
                },
                label = "fabIcon",
            ) { open ->
                Icon(
                    imageVector = if (open) Icons.Rounded.Close else baseIcon,
                    contentDescription = stringResource(activeOverflow?.labelRes ?: R.string.cd_more),
                    tint = iconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        AnimatedVisibility(visible = showLabel) {
            Text(
                text = activeOverflow?.let { stringResource(it.labelRes) }.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                color = iconTint,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun DockMenuItem(
    destination: DockDestination,
    hovered: Boolean,
    hazeState: HazeState,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.06f else 1f,
        animationSpec = TalexMotion.SpatialFast,
        label = "menuScale",
    )
    val corner by animateDpAsState(
        targetValue = if (hovered) 26.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 680f),
        label = "menuCorner",
    )
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .frostedGlass(
                hazeState = hazeState,
                shape = RoundedCornerShape(corner),
                tint = if (hovered) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                },
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(destination.labelRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun slotIndexAt(x: Float, bounds: List<Rect?>): Int? {
    val index = bounds.indexOfFirst { rect -> rect != null && x >= rect.left && x <= rect.right }
    return index.takeIf { it >= 0 }
}

private fun isSelected(destination: NavDestination, currentRoute: String?): Boolean =
    currentRoute == destination.route ||
        (destination == NavDestination.TRANSACTIONS &&
            currentRoute?.startsWith(Routes.TRANSACTIONS) == true)

private const val LONG_PRESS_MILLIS = 300L
