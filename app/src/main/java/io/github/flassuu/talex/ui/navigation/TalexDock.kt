package io.github.flassuu.talex.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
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
import io.github.flassuu.talex.ui.motion.TalexMotion
import io.github.flassuu.talex.ui.motion.motionScaledDelay
import io.github.flassuu.talex.ui.motion.rememberReducedMotion
import io.github.flassuu.talex.ui.theme.LocalFrostedTintAlpha
import io.github.flassuu.talex.ui.theme.frostedGlass
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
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
    // The entry form makes the add button the screen's action, so the dock shows
    // no section and the plus carries the focus just like when the fan is open.
    val entryFocused = currentRoute == Routes.ENTRY_NEW || currentRoute == Routes.ENTRY_EDIT
    val reducedMotion = rememberReducedMotion()
    // The ring reveal follows the fan state; the lifted button follows the
    // finger through [liftTarget], so it is pulled instead of played. Both are
    // springs, so retargeting mid-gesture stays continuous.
    val fanProgress = remember { Animatable(0f) }
    val liftProgress = remember { Animatable(0f) }
    var plusLifted by remember { mutableStateOf(false) }
    val liftTarget = remember { MutableStateFlow(0f) }
    LaunchedEffect(fan.isOpen) {
        if (fan.isOpen) {
            fanProgress.animateTo(
                targetValue = 1f,
                animationSpec = if (reducedMotion) {
                    tween(120)
                } else {
                    spring(dampingRatio = 0.72f, stiffness = 620f)
                },
            )
        } else {
            fanProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (reducedMotion) {
                    tween(100)
                } else {
                    spring(dampingRatio = 0.9f, stiffness = 680f)
                },
            )
        }
    }
    LaunchedEffect(reducedMotion) {
        liftTarget.collectLatest { target ->
            if (target > 0f) plusLifted = true
            if (reducedMotion) {
                liftProgress.snapTo(target)
            } else {
                liftProgress.animateTo(
                    targetValue = target,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 1100f),
                )
            }
            if (target <= 0f) plusLifted = false
        }
    }
    var dragActive by remember { mutableStateOf(false) }
    var dragTarget by remember { mutableStateOf<Int?>(null) }
    var plusHovered by remember { mutableStateOf(false) }
    // One physical spring owns the plus size in every scenario, so the hand-over
    // between the dock button and the lifted copy never changes its size.
    val plusScale by animateFloatAsState(
        targetValue = when {
            fan.isOpen -> 1.28f
            plusHovered -> 1.16f
            // On the entry form the plus is the focused action, but the moment a
            // glide starts it steps back to its normal size.
            entryFocused && !dragActive -> 1.16f
            else -> 1f
        },
        animationSpec = TalexMotion.SpatialFast,
        label = "plusScale",
    )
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
    // add button, the FAB or the fan). The open fan takes the whole dock's focus:
    // no section is highlighted and the plus itself expands. The open overflow
    // menu hands the highlight to the FAB the same way.
    val visualIndex = dockVisualIndex(
        fanOpen = fan.isOpen,
        menuOpen = menuState.isOpen,
        dragActive = dragActive,
        dragTarget = dragTarget,
        entryFocused = entryFocused,
        activeIndex = activeIndex,
    )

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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // The ring spans the standard content width (the 16 dp screen margins)
        // and never rises past the top of the shell; it adapts to the screen and
        // to the number of sectors.
        val fanRadius = minOf(
            (maxWidth - 32.dp) / 2,
            (maxHeight - 160.dp).coerceAtLeast(120.dp),
        )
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
            // The dock layer fills the shell, so measured root coordinates are
            // already the canvas coordinates.
            val dockTop = geometry.dock?.top ?: plus.top
            // The ring is anchored on the lifted plus, half a gap above the
            // dock's top edge, so the tiles rest at the same distance from the
            // dock as they do from each other.
            val gapPx = with(density) { FanGap.toPx() }
            val centre = Offset(x = plus.center.x, y = dockTop - gapPx / 2f)
            val scrimBottom = dockTop.coerceAtLeast(0f)
            QuickAddFan(
                progress = fanProgress,
                open = fan.isOpen,
                sectors = fanSectors,
                hoveredIndex = fan.hovered,
                centre = centre,
                scrimBottom = scrimBottom,
                innerRadius = FanInnerRadius,
                outerRadius = fanRadius,
                gap = FanGap,
                corner = FanTileCorner,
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
                    // The speed-dial items arrive one by one from the FAB upward
                    // on an M3 spring and leave in the reverse order; the column
                    // stays mounted so the exit stagger can finish.
                    Column(
                        modifier = Modifier
                            .heightIn(max = menuMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        overflow.forEachIndexed { overflowIndex, destination ->
                            var shown by remember(overflowIndex, overflow.size) {
                                mutableStateOf(false)
                            }
                            LaunchedEffect(menuState.isOpen, overflow.size) {
                                if (!menuState.isOpen) {
                                    shown = false
                                } else {
                                    // Same fixed speed and stagger as the fan tiles.
                                    // Hover changes must not restart this delay.
                                    motionScaledDelay(((overflow.lastIndex - overflowIndex) * 22).toLong())
                                    shown = true
                                }
                            }
                            LaunchedEffect(
                                menuState.isOpen,
                                menuState.hoveredIndex == overflowIndex,
                            ) {
                                // Hovering an item that is still waiting for its
                                // turn shows it at once; it stays revealed for the
                                // rest of the open menu.
                                if (menuState.isOpen && menuState.hoveredIndex == overflowIndex) {
                                    shown = true
                                }
                            }
                            AnimatedVisibility(
                                visible = shown,
                                enter = fadeIn(
                                    tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                ) + slideInVertically(
                                    animationSpec = tween(
                                        durationMillis = 140,
                                        easing = FastOutSlowInEasing,
                                    ),
                                    initialOffsetY = { it / 2 },
                                ) + scaleIn(
                                    initialScale = 0.86f,
                                    animationSpec = tween(
                                        durationMillis = 140,
                                        easing = FastOutSlowInEasing,
                                    ),
                                ),
                                exit = fadeOut(
                                    tween(durationMillis = 90, easing = FastOutSlowInEasing),
                                ) + scaleOut(
                                    targetScale = 0.86f,
                                    animationSpec = tween(
                                        durationMillis = 90,
                                        easing = FastOutSlowInEasing,
                                    ),
                                ) + slideOutVertically(
                                    targetOffsetY = { it / 3 },
                                    animationSpec = tween(
                                        durationMillis = 90,
                                        easing = FastOutSlowInEasing,
                                    ),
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
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                geometry.dockCoordinates = it
                                geometry.dock = it.boundsInRoot()
                            }
                            .pointerInput(destinations, overflow.size, fanSectors.size, fanRadius, entryFocused) {
                                if (calculatorOpen) return@pointerInput
                                val innerPx = FanInnerRadius.toPx()
                                val outerPx = fanRadius.toPx()
                                val slotExpand = 18.dp.toPx()
                                val menuExpand = 12.dp.toPx()
                                val gapPx = FanGap.toPx()
                                val config = DockGestureConfig(
                                    slopPx = viewConfiguration.touchSlop,
                                    openThresholdPx = 18.dp.toPx(),
                                    fanOpenGapPx = 2.dp.toPx(),
                                    fanCloseGapPx = 10.dp.toPx(),
                                )
                                val machine = DockGestureMachine()

                                fun fanCentrePx(): Offset? {
                                    val p = geometry.plus ?: return null
                                    val top = geometry.dock?.top ?: p.top
                                    return Offset(p.center.x, top - gapPx / 2f)
                                }

                                // Resolves the measured dock geometry into the
                                // facts the pure gesture machine consumes.
                                fun pointAt(root: Offset, start: Offset): DockPoint {
                                    val centre = fanCentrePx()
                                    val hit = centre?.let {
                                        FanGeometry.classify(
                                            root.x - it.x,
                                            root.y - it.y,
                                            innerPx,
                                            outerPx,
                                            fanSectors.size,
                                        )
                                    }
                                    return DockPoint(
                                        rootY = root.y,
                                        dockTopY = geometry.dock?.top ?: root.y,
                                        dx = root.x - start.x,
                                        dy = root.y - start.y,
                                        onPlus = geometry.plus?.contains(root) == true,
                                        onFab = geometry.fab?.contains(root) == true,
                                        onPill = geometry.pill?.contains(root) == true,
                                        aboveDock = geometry.dock?.let { root.y < it.top } == true,
                                        slotIndex = geometry.slotLayout()
                                            .indexAt(root.x, slotExpand),
                                        menuIndex = geometry.bandIndexAt(root.y, menuExpand),
                                        fanHit = hit,
                                        onPlusColumn = geometry.plus?.let { plus ->
                                            root.x >= plus.left && root.x <= plus.right
                                        } == true,
                                    )
                                }

                                var holdJob: Job? = null
                                fun apply(effects: List<DockEffect>) {
                                    effects.forEach { effect ->
                                        when (effect) {
                                            is DockEffect.Haptic -> haptics?.perform(effect.feel)
                                            DockEffect.ArmHold -> {
                                                holdJob?.cancel()
                                                holdJob = gestureScope.launch {
                                                    delay(viewConfiguration.longPressTimeoutMillis)
                                                    apply(machine.onHoldTimeout())
                                                }
                                            }
                                            DockEffect.CancelHold -> {
                                                holdJob?.cancel()
                                                holdJob = null
                                            }
                                            DockEffect.DragOn -> dragActive = true
                                            DockEffect.DragOff -> {
                                                dragActive = false
                                                dragTarget = null
                                            }
                                            is DockEffect.HighlightPlus -> plusHovered = effect.highlighted
                                            is DockEffect.HighlightSlot -> dragTarget = effect.index
                                            is DockEffect.HighlightMenu ->
                                                menuState.setHovered(effect.index)
                                            DockEffect.OpenMenu -> menuState.openMenu()
                                            DockEffect.CloseMenu -> menuState.closeMenu()
                                            is DockEffect.Hint -> fan.hintVisible = effect.visible
                                            is DockEffect.Fan -> {
                                                fan.isOpen = effect.open
                                                if (!effect.open) fan.hovered = null
                                            }
                                            is DockEffect.HighlightSector -> fan.hovered = effect.index
                                            DockEffect.QuickAdd -> currentOnQuickAdd()
                                            is DockEffect.GoSlot -> destinations.getOrNull(effect.index)
                                                ?.let { currentOnNavigate(it.route) }
                                            is DockEffect.GoMenu -> overflow.getOrNull(effect.index)
                                                ?.let { currentOnNavigate(it.route) }
                                            is DockEffect.GoSector -> fanSectors.getOrNull(effect.index)
                                                ?.let { currentOnFanSelect(it) }
                                        }
                                    }
                                }

                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startRoot = geometry.dockToRoot(down.position)
                                    // The lifted button is pulled by the finger:
                                    // its progress is the finger's height between
                                    // the dock's button and the ring centre.
                                    fun updateLift(root: Offset) {
                                        val plusCentre = geometry.plus?.center
                                        if (plusCentre == null) {
                                            liftTarget.value = 0f
                                            return
                                        }
                                        val dockTop = geometry.dock?.top ?: plusCentre.y
                                        val fanY = dockTop - gapPx / 2f
                                        val vertical = abs(root.y - startRoot.y) >
                                            abs(root.x - startRoot.x)
                                        // The speed-dial owns the finger once it is
                                        // over the FAB or its menu; the plus stays put.
                                        val overFab = geometry.fab?.contains(root) == true
                                        val tracking = machine.fanOpen ||
                                            (machine.moved && !machine.startedOnFab &&
                                                machine.mode != DockMode.Menu && !overFab &&
                                                vertical && root.y < plusCentre.y)
                                        val u = (plusCentre.y - root.y) /
                                            (plusCentre.y - fanY).coerceAtLeast(1f)
                                        liftTarget.value = if (tracking) {
                                            plusLiftCurve(u)
                                        } else {
                                            0f
                                        }
                                    }
                                    apply(
                                        machine.onDown(
                                            point = pointAt(startRoot, startRoot),
                                            menuOpen = menuState.isOpen,
                                            saveReady = currentSaveReady,
                                        ),
                                    )
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes
                                            .firstOrNull { it.id == down.id } ?: break
                                        val root = geometry.dockToRoot(change.position)
                                        if (change.pressed) {
                                            apply(machine.onMove(pointAt(root, startRoot), config))
                                            updateLift(root)
                                            if (machine.moved || machine.fanOpen) change.consume()
                                        } else {
                                            apply(
                                                machine.onRelease(
                                                    point = pointAt(root, startRoot),
                                                    menuOpen = menuState.isOpen,
                                                    heldMillis = change.uptimeMillis -
                                                        down.uptimeMillis,
                                                    longPressTimeoutMillis = viewConfiguration
                                                        .longPressTimeoutMillis,
                                                ),
                                            )
                                            liftTarget.value = 0f
                                            break
                                        }
                                    }
                                    liftTarget.value = 0f
                                    // A lost or cancelled touch must not leave a
                                    // surface open behind the finger.
                                    if (machine.mode != DockMode.None) apply(machine.onCancel())
                                    holdJob?.cancel()
                                    holdJob = null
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
                                scale = plusScale,
                                highlighted = plusHovered,
                                lifted = plusLifted,
                                fanSectors = fanSectors,
                                onFanSelect = currentOnFanSelect,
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
                            currentRoute = if (entryFocused) null else selectedRoute,
                            overflow = overflow,
                            menuState = menuState,
                            hazeState = hazeState,
                            // The speed-dial label collapses while the fan is open too,
                            // so the active destination's full name never shows there.
                            dragging = dragActive || fan.isOpen,
                            modifier = Modifier
                                .widthIn(min = 64.dp, max = maxFabWidth)
                                .onGloballyPositioned { geometry.fab = it.boundsInRoot() },
                        )
                    }
                }
            }
        }
        // The lifted button rides above the dock while the fan is open: the dock
        // itself stays in place and its static button is hidden for that span.
        if (plusLifted) {
            val from = geometry.plus
            val dockTop = geometry.dock?.top
            if (from != null && dockTop != null) {
                val gapPx = with(density) { FanGap.toPx() }
                LiftedQuickAddButton(
                    progress = liftProgress,
                    from = from.center,
                    to = Offset(from.center.x, dockTop - gapPx / 2f),
                    scale = plusScale,
                    morph = fanProgress,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}

/**
 * Which pill slot owns the highlight. While the fan or the overflow menu is
 * open no slot is highlighted: the highlight lives on the plus or the FAB.
 * Returns `-1` for "no slot".
 */
internal fun dockVisualIndex(
    fanOpen: Boolean,
    menuOpen: Boolean,
    dragActive: Boolean,
    dragTarget: Int?,
    entryFocused: Boolean,
    activeIndex: Int,
): Int = when {
    fanOpen || menuOpen -> -1
    dragActive -> dragTarget ?: -1
    entryFocused -> -1
    else -> activeIndex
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
    // The icon never rests enlarged: whenever the slot becomes highlighted -
    // by a tab change or as soon as the finger swipes onto it - it gives a
    // short spring bounce (the entered one pops up, the left one dips) and
    // settles back to its normal size.
    val iconScale = remember { Animatable(1f) }
    val reducedMotion = rememberReducedMotion()
    var wasHighlighted by remember { mutableStateOf(highlighted) }
    LaunchedEffect(highlighted) {
        if (wasHighlighted == highlighted) return@LaunchedEffect
        wasHighlighted = highlighted
        val entered = highlighted
        if (reducedMotion) {
            iconScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (entered) {
            // The pop-to-large phase runs twice as fast (stiffness x4); the
            // settle back keeps its calm speed.
            iconScale.animateTo(1.24f, spring(dampingRatio = 0.5f, stiffness = 2800f))
            iconScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 520f))
        } else {
            iconScale.animateTo(0.88f, spring(dampingRatio = 0.6f, stiffness = 700f))
            iconScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 520f))
        }
    }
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
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                },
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
    scale: Float,
    highlighted: Boolean,
    lifted: Boolean,
    fanSectors: List<QuickAddType>,
    onFanSelect: (QuickAddType) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The plus glyph gives the same spring bounce as the dock slot icons when
    // the finger presses or glides onto it.
    val glyphScale = remember { Animatable(1f) }
    val reducedMotion = rememberReducedMotion()
    var wasHighlighted by remember { mutableStateOf(highlighted) }
    LaunchedEffect(highlighted) {
        if (wasHighlighted == highlighted) return@LaunchedEffect
        wasHighlighted = highlighted
        if (reducedMotion) {
            glyphScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (highlighted) {
            glyphScale.animateTo(1.24f, spring(dampingRatio = 0.5f, stiffness = 2800f))
            glyphScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 520f))
        } else {
            glyphScale.animateTo(0.88f, spring(dampingRatio = 0.6f, stiffness = 700f))
            glyphScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 520f))
        }
    }
    // The dock's unified gesture owns the touch handling; the button itself is
    // visual plus the accessibility action.
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnFanSelect by rememberUpdatedState(onFanSelect)
    val addLabel = stringResource(R.string.cd_add)
    val saveLabel = stringResource(R.string.save_action)
    val actionLabel = if (saveReady) saveLabel else addLabel
    // ADR-0046: the fan is an accelerator, never the only path. TalkBack gets
    // one explicit action per configured sector, so every type stays reachable
    // without the gesture.
    val fanActions = fanSectors.map { type ->
        CustomAccessibilityAction(
            label = stringResource(R.string.quick_add_fan_action, stringResource(type.labelRes)),
        ) {
            currentOnFanSelect(type)
            true
        }
    }

    Box(
        modifier = modifier
            .size(QuickAddButtonSize)
            .semantics {
                role = Role.Button
                contentDescription = actionLabel
                customActions = fanActions
                onClick(label = actionLabel) {
                    currentOnClick()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (!calculatorOpen && !lifted) {
            Box(
                modifier = Modifier
                    .size(QuickAddButtonSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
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
                        modifier = Modifier.graphicsLayer {
                            scaleX = glyphScale.value
                            scaleY = glyphScale.value
                        },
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
    dragging: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeOverflow = overflow.firstOrNull { it.route == currentRoute }
    val baseIcon = activeOverflow?.icon ?: Icons.Rounded.Menu
    val showLabel = !menuState.isOpen && !dragging && activeOverflow != null
    // A 64 dp box needs a 32 dp corner to read as a true circle when open.
    val corner by animateDpAsState(
        targetValue = if (menuState.isOpen) 32.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 680f),
        label = "fabCorner",
    )
    val rotation by animateFloatAsState(
        targetValue = if (menuState.isOpen) 90f else 0f,
        animationSpec = TalexMotion.SpatialFast,
        label = "fabRotation",
    )
    // The open FAB takes the highlight from the pill: it pops up a little on
    // both tap and slide entry while no dock slot stays highlighted.
    val highlightScale by animateFloatAsState(
        targetValue = if (menuState.isOpen) 1.06f else 1f,
        animationSpec = TalexMotion.SpatialFast,
        label = "fabHighlightScale",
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
            .graphicsLayer {
                scaleX = highlightScale
                scaleY = highlightScale
            }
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
