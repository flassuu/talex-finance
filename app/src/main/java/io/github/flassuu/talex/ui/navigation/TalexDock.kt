package io.github.flassuu.talex.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.navigation.QuickAddType
import io.github.flassuu.talex.ui.component.NavDestination
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.haptics.TalexHaptics
import io.github.flassuu.talex.ui.motion.TalexMotion
import io.github.flassuu.talex.ui.theme.LocalFrostedTintAlpha
import io.github.flassuu.talex.ui.theme.frostedGlass
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** An overflow destination shown in the `=FABs` speed-dial. */
data class DockDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private fun NavDestination.toDockDestination(): DockDestination =
    DockDestination(route = route, labelRes = labelRes, icon = icon)

/** Extra destinations that live outside [NavDestination]. */
val dockExtras: List<DockDestination> = emptyList()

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
 * The shell's dock scroll state, so a screen can bring the dock back when the
 * user changes a setting while it was hidden by a scroll.
 */
val LocalDockScrollState = staticCompositionLocalOf<DockScrollState?> { null }

/**
 * Hit-testing geometry measured in root coordinates. Measuring the real bounds
 * avoids the off-by-one that layout arithmetic produced when the speed-dial sat
 * above the button.
 */
private class DockGeometry {
    var dockCoordinates: LayoutCoordinates? = null
    var dock: Rect? = null
    var pill: Rect? = null
    var plus: Rect? = null
    var fab: Rect? = null
    val slots = arrayOfNulls<Rect>(3)
    val bands = HashMap<Int, ItemBand>()

    fun dockToRoot(position: Offset): Offset {
        val coordinates = dockCoordinates ?: return position
        return if (coordinates.isAttached) coordinates.localToRoot(position) else position
    }

    fun slotLayout(): DockSlotLayout =
        DockSlotLayout(slots.map { rect -> rect?.let { SlotBounds(it.left, it.right) } })

    fun bandIndexAt(y: Float, expand: Float = 0f): Int? {
        var best: Int? = null
        var bestDistance = Float.MAX_VALUE
        bands.forEach { (index, band) ->
            if (y >= band.top - expand && y <= band.bottom + expand) {
                val distance = kotlin.math.abs(y - (band.top + band.bottom) / 2f)
                if (distance < bestDistance) {
                    bestDistance = distance
                    best = index
                }
            }
        }
        return best
    }
}

private enum class DockDragMode { NONE, SLOTS, MENU, PLUS, FAN }

/**
 * The transient state of the quick-add fan: the hold hint, the open ring and the
 * sector under the finger (ADR-0046). The dock owns it, the centre button's
 * gesture drives it and the fan overlay renders it above the dock.
 */
private class FanMenuState {
    var hintVisible by mutableStateOf(false)
    var isOpen by mutableStateOf(false)
    var hovered by mutableStateOf<Int?>(null)

    fun close() {
        hintVisible = false
        isOpen = false
        hovered = null
    }
}

/**
 * The two-island floating dock: a pill with three configurable slots around the
 * quick-add button, plus a detached `=FABs` speed-dial (`product/ux.md` 7).
 *
 * One drag handler spans the whole dock, so the finger can move from a slot to
 * the speed-dial and back without lifting. A tap or long-press on the FAB is
 * handled by the FAB itself.
 */
@Composable
fun TalexFloatingDock(
    currentRoute: String?,
    selectedRoute: String? = currentRoute,
    slots: List<String>,
    fabRoutes: List<String> = emptyList(),
    hazeState: HazeState,
    dockScroll: DockScrollState,
    onNavigate: (String) -> Unit,
    onQuickAdd: () -> Unit,
    fanSectors: List<QuickAddType> = QuickAddType.DEFAULT_ORDER,
    onFanSelect: (QuickAddType) -> Unit = {},
    calculatorOpen: Boolean = false,
    saveReady: Boolean = false,
    modifier: Modifier = Modifier,
    extras: List<DockDestination> = dockExtras,
) {
    val destinations = remember(slots) {
        val configured = slots.mapNotNull { NavDestination.fromRoute(it) }
        if (configured.size >= 3) configured.take(3) else NavDestination.defaults
    }
    val overflow = remember(slots, fabRoutes, extras) {
        val inSlots = slots.toSet()
        fabRoutes
            .mapNotNull { NavDestination.fromRoute(it) }
            .filter { it.route !in inSlots }
            .map { it.toDockDestination() } + extras
    }
    val menuState = rememberFabMenuState()
    val fan = remember { FanMenuState() }
    val geometry = remember { DockGeometry() }
    val haptics = LocalTalexHaptics.current
    val density = LocalDensity.current
    // The fan overlay is positioned from the measured plus centre, so the dock
    // root's own origin is measured once and subtracted.
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    // The gesture handler below is keyed by the route lists; read the live
    // callbacks so a drag ending on a tab or the add button never replays a
    // callback captured on an earlier screen.
    val currentOnQuickAdd by rememberUpdatedState(onQuickAdd)
    val currentOnNavigate by rememberUpdatedState(onNavigate)
    val currentOnFanSelect by rememberUpdatedState(onFanSelect)
    val currentSaveReady by rememberUpdatedState(saveReady)
    val gestureScope = rememberCoroutineScope()
    val activeIndex = destinations.indexOfFirst { isSelected(it, selectedRoute) }
    val dockVisible = dockScroll.visible || menuState.isOpen
    var dragActive by remember { mutableStateOf(false) }
    var dragTarget by remember { mutableStateOf<Int?>(null) }
    var plusHovered by remember { mutableStateOf(false) }
    val dockAlpha by animateFloatAsState(
        targetValue = if (calculatorOpen) 0f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "dockAlpha",
    )
    val dockScale by animateFloatAsState(
        targetValue = if (calculatorOpen) 0.94f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "dockScale",
    )
    // While dragging, `dragTarget == null` means "no slot highlighted" (over the
    // FAB or the add button).
    val visualIndex = if (dragActive) (dragTarget ?: -1) else activeIndex

    LaunchedEffect(menuState.isOpen) {
        if (!menuState.isOpen) geometry.bands.clear()
    }
    // Close the menu on actions that are not about it: a route change, the
    // calculator opening, or the dock hiding on scroll.
    LaunchedEffect(currentRoute) {
        if (menuState.isOpen) {
            menuState.closeMenu()
            haptics?.perform(Feel.Fall)
        }
    }
    LaunchedEffect(calculatorOpen) {
        if (calculatorOpen && menuState.isOpen) {
            menuState.closeMenu()
            haptics?.perform(Feel.Fall)
        }
    }
    LaunchedEffect(dockScroll.visible) {
        if (!dockScroll.visible && menuState.isOpen) {
            menuState.closeMenu()
            haptics?.perform(Feel.Fall)
        }
    }
    // The fan is transient, but a route change, the calculator or a hidden dock
    // must never leave it floating over the new screen.
    LaunchedEffect(currentRoute, calculatorOpen, dockScroll.visible) {
        if (fan.isOpen || fan.hintVisible) fan.close()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOrigin = it.boundsInRoot().topLeft },
    ) {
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
        // The fan is drawn above the content but below the dock, so the dock
        // covers the ring's bottom edge and the scrim stops at its top. The
        // plus centre is measured, never derived from layout arithmetic.
        val plus = geometry.plus
        if (plus != null) {
            // The ring sits fully above the dock: its diameter is the dock's top
            // edge, not the plus centre that lives inside the pill.
            val dockTop = (geometry.dock?.top ?: plus.top) - overlayOrigin.y
            val centre = Offset(
                x = plus.center.x - overlayOrigin.x,
                y = dockTop - with(density) { 4.dp.toPx() },
            )
            val scrimBottom = dockTop.coerceAtLeast(0f)
            QuickAddFan(
                visible = fan.isOpen,
                sectors = fanSectors,
                hoveredIndex = fan.hovered,
                centre = centre,
                scrimBottom = scrimBottom,
                outerRadius = QuickAddFanRadius,
                hazeState = hazeState,
                modifier = Modifier.matchParentSize(),
            )
            QuickAddFanHint(
                visible = fan.hintVisible && !fan.isOpen,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            centre.x.roundToInt(),
                            (centre.y - with(density) { 54.dp.toPx() }).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        translationX = -size.width / 2f
                        translationY = -size.height
                    },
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
                        .graphicsLayer {
                            alpha = dockAlpha
                            scaleX = dockScale
                            scaleY = dockScale
                        }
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
                            overflow.forEachIndexed { overflowIndex, destination ->
                                AnimatedVisibility(
                                    visible = menuState.isOpen,
                                    enter = fadeIn(
                                        animationSpec = tween(
                                            durationMillis = 140,
                                            delayMillis = (overflow.lastIndex - overflowIndex) * 40,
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
                                            haptics?.perform(Feel.Tap)
                                            onNavigate(destination.route)
                                        },
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                geometry.dockCoordinates = it
                                geometry.dock = it.boundsInRoot()
                            }
                            .pointerInput(destinations, overflow, fanSectors.size) {
                                if (calculatorOpen) return@pointerInput
                                val slotExpand = 14.dp.toPx()
                                val menuExpand = 12.dp.toPx()
                                val openThreshold = 18.dp.toPx()
                                val fanGapPx = with(density) { 4.dp.toPx() }
                                val innerPx = with(density) { FanInnerRadius.toPx() }
                                val outerPx = with(density) { QuickAddFanRadius.toPx() }
                                fun fanCentrePx(): Offset? {
                                    val p = geometry.plus ?: return null
                                    val top = geometry.dock?.top ?: p.top
                                    return Offset(p.center.x, top - fanGapPx)
                                }
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startRoot = geometry.dockToRoot(down.position)
                                    val startOnFab = geometry.fab?.contains(startRoot) == true
                                    val startOnPlus = geometry.plus?.contains(startRoot) == true
                                    // Touching the pill while the menu is open closes it.
                                    if (!startOnFab && !startOnPlus && menuState.isOpen) {
                                        menuState.closeMenu()
                                        haptics?.perform(Feel.Fall)
                                    }

                                    var mode = DockDragMode.NONE
                                    var hoveredSlot =
                                        geometry.slotLayout().indexAt(startRoot.x, slotExpand)
                                    var hoveredMenu: Int? = null
                                    var moved = false
                                    var fanHover: Int? = null
                                    var hoverArmJob: Job? = null
                                    var fanOrigin: DockDragMode? = null
                                    var plusEntryY: Float? = null
                                    plusHovered = startOnPlus
                                    fan.close()
                                    val armJob = if (startOnPlus) {
                                        gestureScope.launch {
                                            delay(viewConfiguration.longPressTimeoutMillis)
                                            if (!moved && mode != DockDragMode.FAN) {
                                                fan.hintVisible = true
                                                plusHovered = true
                                                haptics?.perform(Feel.Press)
                                            }
                                        }
                                    } else {
                                        null
                                    }

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes
                                            .firstOrNull { it.id == down.id } ?: break
                                        val root = geometry.dockToRoot(change.position)
                                        val dx = root.x - startRoot.x
                                        val dy = root.y - startRoot.y
                                        if (!moved &&
                                            (root - startRoot).getDistance() >
                                            viewConfiguration.touchSlop
                                        ) {
                                            moved = true
                                            dragActive = true
                                            fan.hintVisible = false
                                            armJob?.cancel()
                                            haptics?.perform(Feel.Press)
                                        }

                                        // The plus opens the fan on an upward drag. From a
                                        // slot, the drag first reaches the plus, so the
                                        // upward move is measured from that entry point.
                                        val upwardFromPlus = plusHovered &&
                                            plusEntryY?.let { root.y - it < -openThreshold } == true
                                        val upwardFromStart = startOnPlus &&
                                            dy < -openThreshold && abs(dy) > abs(dx)
                                        if ((upwardFromStart || upwardFromPlus) &&
                                            mode != DockDragMode.FAN &&
                                            !currentSaveReady
                                        ) {
                                            fanOrigin = if (startOnPlus) {
                                                DockDragMode.PLUS
                                            } else {
                                                DockDragMode.SLOTS
                                            }
                                            mode = DockDragMode.FAN
                                            hoverArmJob?.cancel()
                                            hoverArmJob = null
                                            fan.isOpen = true
                                            fan.hintVisible = false
                                            plusHovered = false
                                            plusEntryY = null
                                            // The dock stops previewing a slot while
                                            // the ring is the active surface.
                                            dragActive = false
                                            dragTarget = null
                                            haptics?.perform(Feel.TickSoft)
                                        }

                                        if (mode == DockDragMode.FAN) {
                                            val centre = fanCentrePx() ?: startRoot
                                            val plusY = geometry.plus?.center?.y ?: centre.y
                                            val backDown = root.y >
                                                plusY + with(density) { 8.dp.toPx() }
                                            if (backDown) {
                                                // Pulling the finger back down closes the
                                                // fan and returns to what started it: the
                                                // slot slide or the plus.
                                                fan.isOpen = false
                                                fan.hovered = null
                                                fan.hintVisible = false
                                                mode = fanOrigin ?: DockDragMode.PLUS
                                                plusHovered =
                                                    geometry.plus?.contains(root) == true
                                                plusEntryY = null
                                                if (mode == DockDragMode.SLOTS) {
                                                    val slot = geometry.slotLayout()
                                                        .indexAt(root.x, slotExpand)
                                                    hoveredSlot = slot
                                                    dragTarget = if (plusHovered) null else slot
                                                    dragActive = true
                                                } else {
                                                    hoveredSlot = null
                                                    dragTarget = null
                                                    dragActive = false
                                                }
                                                fanOrigin = null
                                                change.consume()
                                            } else {
                                            val index = (
                                                FanGeometry.classify(
                                                    root.x - centre.x,
                                                    root.y - centre.y,
                                                    innerPx,
                                                    outerPx,
                                                    fanSectors.size,
                                                ) as? FanHit.Sector
                                                )?.index
                                            if (index != fanHover) {
                                                fanHover = index
                                                fan.hovered = index
                                                if (index != null) {
                                                    haptics?.perform(Feel.TickSoft)
                                                }
                                            }
                                            change.consume()
                                            }
                                        } else if (moved) {
                                            val slot = geometry.slotLayout()
                                                .indexAt(root.x, slotExpand)
                                            val overFab = geometry.fab?.contains(root) == true
                                            val overPill = geometry.pill?.contains(root) == true
                                            val overPlus = geometry.plus?.contains(root) == true
                                            val aboveDock = geometry.dock?.let {
                                                root.y < it.top
                                            } == true

                                            when {
                                                overPlus -> {
                                                    if (!plusHovered) {
                                                        plusHovered = true
                                                        plusEntryY = root.y
                                                        haptics?.perform(Feel.TickSoft)
                                                    }
                                                    if (mode == DockDragMode.MENU) {
                                                        menuState.closeMenu()
                                                        haptics?.perform(Feel.Fall)
                                                    }
                                                    mode = DockDragMode.SLOTS
                                                    hoveredSlot = null
                                                    dragTarget = null
                                                    if (!startOnPlus && !fan.isOpen &&
                                                        hoverArmJob == null
                                                    ) {
                                                        hoverArmJob = gestureScope.launch {
                                                            delay(
                                                                viewConfiguration
                                                                    .longPressTimeoutMillis,
                                                            )
                                                            if (plusHovered && !fan.isOpen) {
                                                                fan.hintVisible = true
                                                                haptics?.perform(Feel.Press)
                                                            }
                                                        }
                                                    }
                                                }

                                                overFab -> {
                                                    plusEntryY = null
                                                    plusHovered = false
                                                    hoverArmJob?.cancel()
                                                    hoverArmJob = null
                                                    fan.hintVisible = false
                                                    if (mode != DockDragMode.MENU) {
                                                        mode = DockDragMode.MENU
                                                        hoveredSlot = null
                                                        dragTarget = null
                                                        if (!menuState.isOpen) {
                                                            menuState.openMenu()
                                                            haptics?.perform(Feel.Rise)
                                                        }
                                                    }
                                                    val index = geometry.bandIndexAt(
                                                        root.y,
                                                        menuExpand,
                                                    )
                                                    if (index != hoveredMenu) {
                                                        hoveredMenu = index
                                                        menuState.setHovered(index)
                                                        if (index != null) {
                                                            haptics?.perform(Feel.TickSoft)
                                                        }
                                                    }
                                                }

                                                overPill -> {
                                                    plusEntryY = null
                                                    plusHovered = false
                                                    hoverArmJob?.cancel()
                                                    hoverArmJob = null
                                                    fan.hintVisible = false
                                                    if (mode == DockDragMode.MENU) {
                                                        menuState.closeMenu()
                                                        haptics?.perform(Feel.Fall)
                                                    }
                                                    mode = DockDragMode.SLOTS
                                                    if (slot != null) {
                                                        if (slot != hoveredSlot) {
                                                            haptics?.perform(Feel.TickSoft)
                                                        }
                                                        hoveredSlot = slot
                                                        dragTarget = slot
                                                    }
                                                }

                                                aboveDock && (startOnFab ||
                                                    mode == DockDragMode.MENU) -> {
                                                    plusEntryY = null
                                                    plusHovered = false
                                                    hoverArmJob?.cancel()
                                                    hoverArmJob = null
                                                    fan.hintVisible = false
                                                    if (mode != DockDragMode.MENU) {
                                                        mode = DockDragMode.MENU
                                                        hoveredSlot = null
                                                        dragTarget = null
                                                        if (!menuState.isOpen) {
                                                            menuState.openMenu()
                                                            haptics?.perform(Feel.Rise)
                                                        }
                                                    }
                                                    val index = geometry.bandIndexAt(
                                                        root.y,
                                                        menuExpand,
                                                    )
                                                    if (index != hoveredMenu) {
                                                        hoveredMenu = index
                                                        menuState.setHovered(index)
                                                        if (index != null) {
                                                            haptics?.perform(Feel.TickSoft)
                                                        }
                                                    }
                                                }
                                            }
                                            change.consume()
                                        }

                                        if (!change.pressed) {
                                            if (mode == DockDragMode.FAN) {
                                                val centre = fanCentrePx() ?: startRoot
                                                val hit = FanGeometry.classify(
                                                    root.x - centre.x,
                                                    root.y - centre.y,
                                                    innerPx,
                                                    outerPx,
                                                    fanSectors.size,
                                                )
                                                when (hit) {
                                                    FanHit.Center -> {
                                                        haptics?.perform(Feel.TickSoft)
                                                    }

                                                    is FanHit.Sector -> {
                                                        val type = fanSectors.getOrNull(hit.index)
                                                        if (type != null) {
                                                            haptics?.perform(Feel.Tap)
                                                            currentOnFanSelect(type)
                                                        }
                                                    }

                                                    FanHit.Outside ->
                                                        haptics?.perform(Feel.TickSoft)
                                                }
                                            } else {
                                                when {
                                                    plusHovered -> {
                                                        haptics?.perform(Feel.Tap)
                                                        currentOnQuickAdd()
                                                    }

                                                    mode == DockDragMode.MENU -> {
                                                        val index = hoveredMenu
                                                        if (index != null &&
                                                            index in overflow.indices
                                                        ) {
                                                            menuState.closeMenu()
                                                            haptics?.perform(Feel.Tap)
                                                            currentOnNavigate(
                                                                overflow[index].route,
                                                            )
                                                        } else {
                                                            menuState.closeMenu()
                                                            haptics?.perform(Feel.Fall)
                                                        }
                                                    }

                                                    mode == DockDragMode.SLOTS ||
                                                        (mode == DockDragMode.NONE &&
                                                            !startOnFab) -> {
                                                        hoveredSlot?.let { index ->
                                                            if (index in destinations.indices) {
                                                                haptics?.perform(Feel.Tap)
                                                                currentOnNavigate(
                                                                    destinations[index].route,
                                                                )
                                                            }
                                                        }
                                                    }

                                                    startOnFab && !moved -> {
                                                        // A hold on the FAB peeks the menu;
                                                        // releasing without a choice closes it.
                                                        val held = change.uptimeMillis -
                                                            down.uptimeMillis
                                                        if (held >= viewConfiguration
                                                                .longPressTimeoutMillis &&
                                                            menuState.isOpen
                                                        ) {
                                                            menuState.closeMenu()
                                                            haptics?.perform(Feel.Fall)
                                                        }
                                                    }
                                                }
                                            }
                                            dragActive = false
                                            dragTarget = null
                                            plusHovered = false
                                            armJob?.cancel()
                                            hoverArmJob?.cancel()
                                            fan.close()
                                            break
                                        }
                                    }
                                    armJob?.cancel()
                                    fan.close()
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .frostedGlass(hazeState = hazeState, shape = CircleShape)
                                .onGloballyPositioned { geometry.pill = it.boundsInRoot() }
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
                                    highlighted = visualIndex == 0,
                                    onActivate = {
                                        haptics?.perform(Feel.Tap)
                                        onNavigate(destinations[0].route)
                                    },
                                    modifier = Modifier
                                        .weight(slotWeight(visualIndex == 0))
                                        .widthIn(min = 44.dp)
                                        .onGloballyPositioned { geometry.slots[0] = it.boundsInRoot() },
                                )
                                DockSlot(
                                    destination = destinations[1],
                                    selected = activeIndex == 1,
                                    highlighted = visualIndex == 1,
                                    onActivate = {
                                        haptics?.perform(Feel.Tap)
                                        onNavigate(destinations[1].route)
                                    },
                                    modifier = Modifier
                                        .weight(slotWeight(visualIndex == 1))
                                        .widthIn(min = 44.dp)
                                        .onGloballyPositioned { geometry.slots[1] = it.boundsInRoot() },
                                )
                            }
                            QuickAddButton(
                                onClick = onQuickAdd,
                                calculatorOpen = calculatorOpen,
                                saveReady = saveReady,
                                highlighted = plusHovered,
                                fanOpen = fan.isOpen,
                                modifier = Modifier.onGloballyPositioned {
                                    geometry.plus = it.boundsInRoot()
                                },
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DockSlot(
                                    destination = destinations[2],
                                    selected = activeIndex == 2,
                                    highlighted = visualIndex == 2,
                                    onActivate = {
                                        haptics?.perform(Feel.Tap)
                                        onNavigate(destinations[2].route)
                                    },
                                    modifier = Modifier
                                        .weight(slotWeight(visualIndex == 2))
                                        .widthIn(min = 44.dp)
                                        .onGloballyPositioned { geometry.slots[2] = it.boundsInRoot() },
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        FabIsland(
                            currentRoute = selectedRoute,
                            overflow = overflow,
                            menuState = menuState,
                            hazeState = hazeState,
                            haptics = haptics,
                            dragging = dragActive,
                            modifier = Modifier
                                .widthIn(min = 64.dp, max = maxFabWidth)
                                .onGloballyPositioned { geometry.fab = it.boundsInRoot() },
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
        animationSpec = tween(durationMillis = 180),
        label = "slotWeight",
    )
    return weight
}

@Composable
private fun DockSlot(
    destination: NavDestination,
    selected: Boolean,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = selected,
) {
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
    // On entry the content starts light and darkens exactly while the container
    // fades in; on exit it snaps light at once, so it never fades out as dark
    // text over the frosted pill.
    val contentProgress = remember { Animatable(if (highlighted) 1f else 0f) }
    LaunchedEffect(highlighted) {
        if (highlighted) {
            contentProgress.animateTo(1f, tween(durationMillis = 160))
        } else {
            contentProgress.snapTo(0f)
        }
    }
    val contentColor = lerp(
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.onPrimaryContainer,
        contentProgress.value,
    )
    val label = stringResource(destination.labelRes)

    Row(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                contentDescription = label
                onClick {
                    onActivate()
                    true
                }
            }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
        AnimatedVisibility(
            visible = highlighted,
            enter = expandHorizontally(animationSpec = tween(160)) +
                fadeIn(animationSpec = tween(120)),
            exit = shrinkHorizontally(animationSpec = tween(120)) +
                fadeOut(animationSpec = tween(80)),
        ) {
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
    calculatorOpen: Boolean,
    saveReady: Boolean,
    highlighted: Boolean,
    fanOpen: Boolean,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = when {
            highlighted -> 1.16f
            fanOpen -> 0.92f
            else -> 1f
        },
        animationSpec = TalexMotion.SpatialFast,
        label = "plusScale",
    )
    // The dock's unified gesture owns the touch handling; the button itself is
    // visual plus the accessibility action.
    val currentOnClick by rememberUpdatedState(onClick)
    val addLabel = stringResource(R.string.cd_add)
    val saveLabel = stringResource(R.string.save_action)
    val actionLabel = if (saveReady) saveLabel else addLabel

    Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
        if (!calculatorOpen) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .semantics {
                        role = Role.Button
                        contentDescription = actionLabel
                        onClick(label = actionLabel) {
                            currentOnClick()
                            true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = saveReady,
                    transitionSpec = {
                        (scaleIn(initialScale = 0.82f) + fadeIn()) togetherWith
                            (scaleOut(targetScale = 0.82f) + fadeOut())
                    },
                    label = "quickAddIcon",
                ) { ready ->
                    Icon(
                        imageVector = if (ready) Icons.Outlined.Check else Icons.Outlined.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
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
    dragging: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeOverflow = overflow.firstOrNull { it.route == currentRoute }
    val baseIcon = activeOverflow?.icon ?: Icons.Rounded.Menu
    val showLabel = !menuState.isOpen && !dragging && activeOverflow != null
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
        MaterialTheme.colorScheme.primary.copy(
            alpha = (LocalFrostedTintAlpha.current + 0.2f).coerceAtMost(1f),
        )
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(
            alpha = (LocalFrostedTintAlpha.current + 0.13f).coerceAtMost(1f),
        )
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
                    MaterialTheme.colorScheme.secondaryContainer.copy(
                        alpha = (LocalFrostedTintAlpha.current + 0.18f).coerceAtMost(1f),
                    )
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                        alpha = LocalFrostedTintAlpha.current,
                    )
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
