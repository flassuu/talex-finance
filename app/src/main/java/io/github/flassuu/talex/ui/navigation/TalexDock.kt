package io.github.flassuu.talex.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.sp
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
 *
 * Only *consumed* scroll moves the dock: a screen whose content fits (or a drag
 * on a non-scrollable surface) cannot consume a scroll, so the dock stays put.
 */
class DockScrollState {
    var visible by mutableStateOf(true)
        private set

    private var accumulated = 0f
    private var direction = 0

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            val y = consumed.y
            if (y == 0f) return Offset.Zero
            val movingDown = y < 0f
            val nextDirection = if (movingDown) -1 else 1
            if (nextDirection != direction) {
                accumulated = 0f
                direction = nextDirection
            }
            accumulated += y
            if (movingDown && accumulated < -HIDE_THRESHOLD) visible = false
            if (!movingDown && accumulated > SHOW_THRESHOLD) visible = true
            return Offset.Zero
        }
    }

    fun show() {
        visible = true
        accumulated = 0f
        direction = 0
    }

    private companion object {
        const val HIDE_THRESHOLD = 48f
        const val SHOW_THRESHOLD = 24f
    }
}

@Composable
fun rememberDockScrollState(): DockScrollState = remember { DockScrollState() }

/**
 * Hit-testing geometry measured in root coordinates. Measuring the real bounds
 * avoids the off-by-one that layout arithmetic produced when the speed-dial sat
 * above the button.
 */
private class DockGeometry {
    var pillCoordinates: LayoutCoordinates? = null
    var fabCoordinates: LayoutCoordinates? = null
    val slots = arrayOfNulls<Rect>(3)
    val bands = HashMap<Int, ItemBand>()

    fun pillToRoot(position: Offset): Offset = pillCoordinates.toRoot(position)

    fun fabToRoot(position: Offset): Offset = fabCoordinates.toRoot(position)

    fun slotLayout(): DockSlotLayout =
        DockSlotLayout(slots.map { rect -> rect?.let { SlotBounds(it.left, it.right) } })

    fun bandIndexAt(y: Float): Int? =
        bands.entries.firstOrNull { y >= it.value.top && y <= it.value.bottom }?.key

    private fun LayoutCoordinates?.toRoot(position: Offset): Offset =
        if (this != null && isAttached) localToRoot(position) else position
}

/**
 * The two-island floating dock: a pill with three configurable slots around the
 * quick-add button, plus a detached `=FABs` speed-dial (`product/ux.md` 7).
 *
 * The pill keeps its own horizontal drag over the slots, while the FAB handles a
 * tap, a stationary long-press and an upward hold-and-slide.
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
    val geometry = remember { DockGeometry() }
    val haptics = LocalTalexHaptics.current
    val activeIndex = destinations.indexOfFirst { isSelected(it, currentRoute) }
    val dockVisible = dockScroll.visible || menuState.isOpen
    var dragIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(menuState.isOpen) {
        if (!menuState.isOpen) geometry.bands.clear()
    }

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
                // The dock row sits inside 16 dp side padding, so its real width
                // is the constraint minus 32 dp. Six dp of pill padding, a 2 dp
                // gap and half of the 48 dp add button keep the add button
                // dead-centre on the screen.
                val dockWidth = (maxWidth - 32.dp).coerceAtLeast(0.dp)
                val leftWidth = (dockWidth / 2 - 32.dp).coerceAtLeast(48.dp)
                // The FAB may grow until the right slot reaches its 44 dp
                // minimum; a longer label then ellipsizes.
                val maxFabWidth = (dockWidth / 2 - 80.dp).coerceAtLeast(64.dp)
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
                                        animationSpec = spring(
                                            dampingRatio = 0.62f,
                                            stiffness = 680f,
                                        ),
                                    ) + scaleIn(
                                        initialScale = 0.85f,
                                        animationSpec = spring(
                                            dampingRatio = 0.62f,
                                            stiffness = 680f,
                                        ),
                                    ),
                                    exit = fadeOut(animationSpec = tween(80)) + scaleOut(
                                        targetScale = 0.85f,
                                    ),
                                ) {
                                    DockMenuItem(
                                        destination = destination,
                                        hovered = menuState.hoveredIndex == overflowIndex,
                                        hazeState = hazeState,
                                        onPlaced = { band ->
                                            geometry.bands[overflowIndex] = band
                                        },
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
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .frostedGlass(hazeState = hazeState, shape = CircleShape)
                                .onGloballyPositioned { geometry.pillCoordinates = it }
                                .pointerInput(destinations) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            haptics?.perform(Feel.Press)
                                            val index = geometry.slotLayout()
                                                .indexAt(geometry.pillToRoot(offset).x)
                                            if (index != null) {
                                                dragIndex = index
                                                haptics?.perform(Feel.Tick)
                                            }
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            val index = geometry.slotLayout()
                                                .indexAt(geometry.pillToRoot(change.position).x)
                                            if (index != null && index != dragIndex) {
                                                dragIndex = index
                                                haptics?.perform(Feel.Tick)
                                            }
                                        },
                                        onDragEnd = {
                                            dragIndex?.let { index ->
                                                if (index in destinations.indices) {
                                                    onNavigate(destinations[index].route)
                                                }
                                            }
                                            dragIndex = null
                                            haptics?.perform(Feel.Confirm)
                                        },
                                        onDragCancel = { dragIndex = null },
                                    )
                                }
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.width(leftWidth),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                DockSlot(
                                    destination = destinations[0],
                                    selected = activeIndex == 0,
                                    highlighted = (dragIndex ?: activeIndex) == 0,
                                    onClick = {
                                        haptics?.perform(Feel.Tap)
                                        onNavigate(destinations[0].route)
                                    },
                                    modifier = Modifier
                                        .weight(slotWeight(activeIndex == 0))
                                        .widthIn(min = 44.dp)
                                        .onGloballyPositioned { geometry.slots[0] = it.boundsInRoot() },
                                )
                                DockSlot(
                                    destination = destinations[1],
                                    selected = activeIndex == 1,
                                    highlighted = (dragIndex ?: activeIndex) == 1,
                                    onClick = {
                                        haptics?.perform(Feel.Tap)
                                        onNavigate(destinations[1].route)
                                    },
                                    modifier = Modifier
                                        .weight(slotWeight(activeIndex == 1))
                                        .widthIn(min = 44.dp)
                                        .onGloballyPositioned { geometry.slots[1] = it.boundsInRoot() },
                                )
                            }
                            QuickAddButton(
                                onClick = onQuickAdd,
                                haptics = haptics,
                                calculatorOpen = calculatorOpen,
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DockSlot(
                                    destination = destinations[2],
                                    selected = activeIndex == 2,
                                    highlighted = (dragIndex ?: activeIndex) == 2,
                                    onClick = {
                                        haptics?.perform(Feel.Tap)
                                        onNavigate(destinations[2].route)
                                    },
                                    modifier = Modifier
                                        .weight(slotWeight(activeIndex == 2))
                                        .widthIn(min = 44.dp)
                                        .onGloballyPositioned { geometry.slots[2] = it.boundsInRoot() },
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        FabIsland(
                            currentRoute = currentRoute,
                            overflow = overflow,
                            menuState = menuState,
                            hazeState = hazeState,
                            haptics = haptics,
                            geometry = geometry,
                            onNavigate = onNavigate,
                            modifier = Modifier
                                .widthIn(min = 64.dp, max = maxFabWidth)
                                .onGloballyPositioned { geometry.fabCoordinates = it },
                        )
                    }
                }
            }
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val iconScale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = TalexMotion.SpatialFast,
        label = "slotIconScale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            Color.Transparent
        },
        animationSpec = tween<Color>(durationMillis = 160),
        label = "slotContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            Color.Transparent
        },
        animationSpec = tween<Color>(durationMillis = 160),
        label = "slotBorder",
    )
    // Read the target, not the animated background: when the highlight leaves,
    // the label switches to the light colour at once so it never fades out as
    // dark text over the frosted surface.
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = if (highlighted) null else stringResource(destination.labelRes),
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
        AnimatedVisibility(
            visible = highlighted,
            enter = expandHorizontally(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
            ) + fadeIn(animationSpec = tween(140)),
            exit = shrinkHorizontally(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
            ) + fadeOut(animationSpec = tween(90)),
        ) {
            val label = stringResource(destination.labelRes)
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                maxLines = if (label.contains(' ')) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 11.sp,
                    maxFontSize = 16.sp,
                    stepSize = 1.sp,
                ),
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
) {
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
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
    geometry: DockGeometry,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeOverflow = overflow.firstOrNull { it.route == currentRoute }
    val baseIcon = activeOverflow?.icon ?: Icons.Rounded.Menu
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

    Row(
        modifier = modifier
            .heightIn(min = 64.dp)
            .animateContentSize()
            .clip(RoundedCornerShape(corner))
            .frostedGlass(
                hazeState = hazeState,
                shape = RoundedCornerShape(corner),
                tint = tint,
            )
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
            .pointerInput(overflow.size) {
                detectTapGestures(
                    onTap = {
                        menuState.toggle()
                        if (menuState.isOpen) {
                            haptics?.perform(Feel.Rise)
                        } else {
                            haptics?.perform(Feel.Fall)
                        }
                    },
                    onLongPress = {
                        if (!menuState.isOpen) {
                            menuState.openMenu()
                            haptics?.perform(Feel.Rise)
                        }
                    },
                )
            }
            .pointerInput(overflow.size) {
                detectVerticalDragGestures(
                    onDragStart = {
                        if (!menuState.isOpen) {
                            menuState.openMenu()
                            haptics?.perform(Feel.Press)
                        }
                    },
                    onVerticalDrag = { change, _ ->
                        val index = geometry.bandIndexAt(geometry.fabToRoot(change.position).y)
                        if (index != menuState.hoveredIndex) {
                            menuState.setHovered(index)
                            if (index != null) haptics?.perform(Feel.Tick)
                        }
                    },
                    onDragEnd = {
                        val index = menuState.hoveredIndex
                        if (index != null && index in overflow.indices) {
                            menuState.closeMenu()
                            haptics?.perform(Feel.Confirm)
                            onNavigate(overflow[index].route)
                        } else {
                            menuState.closeMenu()
                            haptics?.perform(Feel.Fall)
                        }
                    },
                    onDragCancel = { menuState.closeMenu() },
                )
            }
            .padding(horizontal = if (showLabel) 14.dp else 12.dp),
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
                overflow = TextOverflow.Ellipsis,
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
    onPlaced: (ItemBand) -> Unit,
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
            .onGloballyPositioned {
                val bounds = it.boundsInRoot()
                onPlaced(ItemBand(bounds.top, bounds.bottom))
            }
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

private fun isSelected(destination: NavDestination, currentRoute: String?): Boolean =
    currentRoute == destination.route ||
        (destination == NavDestination.TRANSACTIONS &&
            currentRoute?.startsWith(Routes.TRANSACTIONS) == true)
