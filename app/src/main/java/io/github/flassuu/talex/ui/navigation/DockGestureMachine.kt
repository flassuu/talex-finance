package io.github.flassuu.talex.ui.navigation

import io.github.flassuu.talex.ui.haptics.Feel
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/** The logical surface the current dock gesture is driving. */
internal enum class DockMode { None, Slots, Menu, Plus, Fan }

/**
 * One pointer position resolved against the measured dock geometry. Coordinates
 * are root pixels; [dx] and [dy] are offsets from the gesture's touch-down,
 * [dockTopY] is the dock row's top edge and [aboveDock] means the finger has
 * left the row upward, into the fan's own space.
 */
internal data class DockPoint(
    val rootY: Float,
    val dockTopY: Float,
    val dx: Float,
    val dy: Float,
    val onPlus: Boolean,
    val onFab: Boolean,
    val onPill: Boolean,
    val aboveDock: Boolean,
    val slotIndex: Int?,
    val menuIndex: Int?,
    val fanHit: FanHit?,
    /** Within the add button's horizontal column, including the air above it. */
    val onPlusColumn: Boolean = false,
)

/** Thresholds for one gesture, in pixels. */
internal data class DockGestureConfig(
    val slopPx: Float,
    val openThresholdPx: Float,
    /** How far above the dock row's top edge the finger must be to open the fan. */
    val fanOpenGapPx: Float,
    /** How far back into the row the finger must drop to close it again. */
    val fanCloseGapPx: Float,
)

/**
 * The side effects a dock gesture asks the shell to perform. The machine never
 * touches Compose or Android state itself, so every transition is unit-tested.
 */
internal sealed interface DockEffect {
    data class Haptic(val feel: Feel) : DockEffect

    data object ArmHold : DockEffect

    data object CancelHold : DockEffect

    data object DragOn : DockEffect

    data object DragOff : DockEffect

    data class HighlightPlus(val highlighted: Boolean) : DockEffect

    data class HighlightSlot(val index: Int?) : DockEffect

    data class HighlightMenu(val index: Int?) : DockEffect

    data object OpenMenu : DockEffect

    data object CloseMenu : DockEffect

    data class Hint(val visible: Boolean) : DockEffect

    data class Fan(val open: Boolean) : DockEffect

    data class HighlightSector(val index: Int?) : DockEffect

    data object QuickAdd : DockEffect

    data class GoSlot(val index: Int) : DockEffect

    data class GoMenu(val index: Int) : DockEffect

    data class GoSector(val index: Int) : DockEffect
}

/**
 * The dock's one continuous gesture (ADR-0046, ADR-0050; `product/ux.md` 7).
 *
 * A single touch can drive four surfaces: the pill slots, the centre add
 * button, the quick-add fan and the `=FABs` speed-dial. The machine owns every
 * decision – mode, hover targets, open and close, haptics and the release
 * action – and returns [DockEffect]s; the composer adapter only resolves
 * geometry and applies them. Keeping the decisions here removes the duplicated
 * inline branches of the gesture handler and makes the transitions testable.
 *
 * Flow: the dock row owns tap, hold, the slot drag and the speed-dial; the fan
 * owns the space above the row's top edge. Sliding the finger out of the row
 * upward turns a tab swipe into the fan, and dropping back into the row closes
 * it and resumes the swipe at the finger, so the two surfaces flow into each
 * other and nothing ever traps the touch.
 */
internal class DockGestureMachine {
    var mode: DockMode = DockMode.None
        private set

    var moved: Boolean = false
        private set

    var plusHovered: Boolean = false
        private set

    var hoveredSlot: Int? = null
        private set

    var hoveredMenu: Int? = null
        private set

    var hintVisible: Boolean = false
        private set

    var fanOpen: Boolean = false
        private set

    var hoveredSector: Int? = null
        private set

    var startedOnPlus: Boolean = false
        private set

    var startedOnFab: Boolean = false
        private set

    private var plusEntryY: Float? = null
    private var saveReady = false
    private var holdArmed = false
    private var leftFabZone = false

    fun onDown(
        point: DockPoint,
        menuOpen: Boolean,
        saveReady: Boolean,
    ): List<DockEffect> =
        buildList {
            reset()
            this@DockGestureMachine.saveReady = saveReady
            startedOnPlus = point.onPlus
            startedOnFab = point.onFab
            plusEntryY = if (point.onPlus) point.rootY else null
            plusHovered = point.onPlus
            hoveredSlot = if (point.onPlus || point.onFab) null else point.slotIndex
            add(DockEffect.DragOff)
            add(DockEffect.Hint(false))
            add(DockEffect.Fan(false))
            add(DockEffect.HighlightSector(null))
            add(DockEffect.HighlightPlus(plusHovered))
            if (startedOnPlus || startedOnFab) {
                holdArmed = true
                add(DockEffect.ArmHold)
            }
            // Touching the pill while the speed-dial is open closes it. The FAB
            // keeps its own tap toggle, handled on release.
            if (menuOpen && !point.onPlus && !point.onFab) {
                add(DockEffect.CloseMenu)
                add(DockEffect.Haptic(Feel.Fall))
            }
        }

    fun onMove(point: DockPoint, config: DockGestureConfig): List<DockEffect> = buildList {
        if (!moved && hypot(point.dx, point.dy) > config.slopPx) {
            moved = true
            add(DockEffect.DragOn)
            if (hintVisible) {
                hintVisible = false
                add(DockEffect.Hint(false))
            }
            add(DockEffect.Haptic(Feel.Press))
            if (holdArmed) {
                holdArmed = false
                add(DockEffect.CancelHold)
            }
        }

        if (mode == DockMode.Fan) {
            moveInFan(point, config, this)
            return@buildList
        }
        if (!moved) return@buildList

        val entryY = plusEntryY ?: point.rootY
        val rise = entryY - point.rootY
        val vertical = abs(point.dy) > abs(point.dx)
        // The fan owns the space above the dock row and the slots own the row
        // itself, so leaving the row upward is the single physical way in: a
        // horizontal tab swipe turns into the fan by continuing up, without
        // lifting the finger. A fast upward flick from the plus opens it a
        // little sooner, and both directions have a small hysteresis band so a
        // finger resting on the boundary cannot flicker between the surfaces.
        // A gesture that started on the FAB owns the speed-dial only until the
        // finger enters the pill (or the plus column): from there on, rising out
        // of the dock opens the fan instead of re-entering the menu.
        if (startedOnFab && (point.onPill || point.onPlus)) leftFabZone = true
        // The speed-dial owns the gesture while the finger is on the FAB or in
        // its open menu (unless it is over the plus column), and for a
        // FAB-started gesture that has not yet entered the pill. Dragging back
        // onto the FAB therefore re-enters the menu instead of pulling the fan.
        val menuZone = point.onFab ||
            (mode == DockMode.Menu && !point.onPlusColumn)
        val fabOwned = menuZone ||
            (startedOnFab && !leftFabZone && !point.onPlusColumn)
        val crossedUp = !fabOwned &&
            point.rootY <= point.dockTopY - config.fanOpenGapPx
        val flickUp = plusHovered && !point.onFab && vertical && rise >= config.openThresholdPx
        if (!saveReady && (mode != DockMode.Menu || leftFabZone || point.onPlusColumn) &&
            (crossedUp || flickUp)
        ) {
            openFan(config, this)
            moveInFan(point, config, this)
            return@buildList
        }

        when {
            point.onPlus -> {
                if (!plusHovered) {
                    plusHovered = true
                    plusEntryY = point.rootY
                    add(DockEffect.HighlightPlus(true))
                    add(DockEffect.Haptic(Feel.TickSoft))
                    if (!holdArmed) {
                        holdArmed = true
                        add(DockEffect.ArmHold)
                    }
                }
                if (mode == DockMode.Menu) {
                    add(DockEffect.CloseMenu)
                    add(DockEffect.Haptic(Feel.Fall))
                }
                mode = DockMode.Slots
                if (hoveredSlot != null) {
                    hoveredSlot = null
                    add(DockEffect.HighlightSlot(null))
                }
            }

            point.onFab -> {
                leavePlus(this)
                // Every entry onto the FAB owns the speed-dial, including one
                // from the plus or the fan. Keep the drag alive so the current
                // dock slot is not highlighted underneath the open menu.
                add(DockEffect.DragOn)
                enterMenu(point, this)
            }

            point.onPill -> {
                leavePlus(this)
                if (mode == DockMode.Menu) {
                    add(DockEffect.CloseMenu)
                    add(DockEffect.Haptic(Feel.Fall))
                }
                mode = DockMode.Slots
                // A drag that arrives back on the row - from the plus, the fan or
                // the speed-dial - keeps its live highlight, exactly as it had
                // before it left the row.
                add(DockEffect.DragOn)
                val slot = point.slotIndex
                if (slot != null && slot != hoveredSlot) {
                    hoveredSlot = slot
                    add(DockEffect.HighlightSlot(slot))
                    add(DockEffect.Haptic(Feel.TickSoft))
                }
            }

            point.aboveDock && !point.onPlusColumn && mode == DockMode.Menu -> {
                leavePlus(this)
                enterMenu(point, this)
            }
        }
    }

    /** Called by the adapter when the platform long-press timeout elapses. */
    fun onHoldTimeout(): List<DockEffect> = buildList {
        if (moved || fanOpen || hintVisible) return@buildList
        when {
            plusHovered -> {
                hintVisible = true
                add(DockEffect.Hint(true))
                add(DockEffect.Haptic(Feel.Press))
            }

            startedOnFab && mode == DockMode.None -> {
                mode = DockMode.Menu
                add(DockEffect.OpenMenu)
                add(DockEffect.Haptic(Feel.Rise))
            }
        }
    }

    fun onRelease(
        point: DockPoint,
        menuOpen: Boolean,
        heldMillis: Long,
        longPressTimeoutMillis: Long,
    ): List<DockEffect> = buildList {
        when {
            mode == DockMode.Fan -> {
                when (val hit = point.fanHit) {
                    is FanHit.Sector -> {
                        add(DockEffect.Haptic(Feel.Confirm))
                        add(DockEffect.GoSector(hit.index))
                    }

                    // Releasing in the dead zone keeps the button's tap default.
                    FanHit.Center -> {
                        add(DockEffect.Haptic(Feel.Tap))
                        add(DockEffect.QuickAdd)
                    }

                    else -> add(DockEffect.Haptic(Feel.Fall))
                }
                add(DockEffect.Fan(false))
                add(DockEffect.HighlightSector(null))
            }

            plusHovered -> {
                add(DockEffect.Haptic(Feel.Tap))
                add(DockEffect.QuickAdd)
            }

            mode == DockMode.Menu -> {
                val index = hoveredMenu
                if (index != null) {
                    add(DockEffect.CloseMenu)
                    add(DockEffect.Haptic(Feel.Tap))
                    add(DockEffect.GoMenu(index))
                } else {
                    add(DockEffect.CloseMenu)
                    add(DockEffect.Haptic(Feel.Fall))
                }
            }

            mode == DockMode.Slots || (mode == DockMode.None && !startedOnFab) -> {
                hoveredSlot?.let { index ->
                    add(DockEffect.Haptic(Feel.Tap))
                    add(DockEffect.GoSlot(index))
                }
            }

            startedOnFab && !moved && mode == DockMode.None -> {
                // A plain hold only peeks the speed-dial; releasing closes it.
                if (heldMillis >= longPressTimeoutMillis || menuOpen) {
                    add(DockEffect.CloseMenu)
                    add(DockEffect.Haptic(Feel.Fall))
                } else {
                    add(DockEffect.OpenMenu)
                    add(DockEffect.Haptic(Feel.Rise))
                }
            }
        }
        if (holdArmed) {
            holdArmed = false
            add(DockEffect.CancelHold)
        }
        add(DockEffect.DragOff)
        add(DockEffect.HighlightSlot(null))
        add(DockEffect.HighlightMenu(null))
        add(DockEffect.Hint(false))
        reset()
    }

    /** The touch was cancelled or lost; leave no surface open behind it. */
    fun onCancel(): List<DockEffect> = buildList {
        if (fanOpen) {
            add(DockEffect.Fan(false))
            add(DockEffect.HighlightSector(null))
        }
        if (mode == DockMode.Menu) add(DockEffect.CloseMenu)
        add(DockEffect.Hint(false))
        add(DockEffect.DragOff)
        add(DockEffect.HighlightMenu(null))
        add(DockEffect.HighlightPlus(false))
        reset()
    }

    private fun enterMenu(point: DockPoint, out: MutableList<DockEffect>) {
        if (mode != DockMode.Menu) {
            mode = DockMode.Menu
            hoveredSlot = null
            out += DockEffect.HighlightSlot(null)
            out += DockEffect.OpenMenu
            out += DockEffect.Haptic(Feel.Rise)
        }
        if (point.menuIndex != hoveredMenu) {
            hoveredMenu = point.menuIndex
            out += DockEffect.HighlightMenu(hoveredMenu)
            if (hoveredMenu != null) out += DockEffect.Haptic(Feel.TickSoft)
        }
    }

    private fun leavePlus(out: MutableList<DockEffect>) {
        plusEntryY = null
        if (plusHovered) {
            plusHovered = false
            out += DockEffect.HighlightPlus(false)
        }
        if (holdArmed) {
            holdArmed = false
            out += DockEffect.CancelHold
        }
    }

    private fun openFan(config: DockGestureConfig, out: MutableList<DockEffect>) {
        mode = DockMode.Fan
        fanOpen = true
        hintVisible = false
        plusHovered = false
        plusEntryY = null
        hoveredSlot = null
        hoveredSector = null
        if (holdArmed) {
            holdArmed = false
            out += DockEffect.CancelHold
        }
        out += DockEffect.CloseMenu
        out += DockEffect.Fan(true)
        out += DockEffect.HighlightSector(null)
        out += DockEffect.Hint(false)
        out += DockEffect.HighlightPlus(false)
        out += DockEffect.DragOff
        // The button detaching from the dock is the transition's haptic.
        out += DockEffect.Haptic(Feel.Detach)
    }

    private fun moveInFan(
        point: DockPoint,
        config: DockGestureConfig,
        out: MutableList<DockEffect>,
    ) {
        // Entering the FAB or the plus closes the fan immediately, even near the
        // top edge of the dock row where the vertical close gap has not been
        // crossed yet. The FAB then owns the speed-dial, so a fan opened from
        // the plus must hand ownership over instead of keeping the plus flag.
        if (point.onFab) {
            closeFan(out)
            plusHovered = false
            plusEntryY = null
            startedOnPlus = false
            out += DockEffect.HighlightPlus(false)
            // The gesture becomes a speed-dial drag: no slot is highlighted.
            out += DockEffect.DragOn
            enterMenu(point, out)
            return
        }
        if (point.rootY > point.dockTopY + config.fanCloseGapPx) {
            // Dropping back into the dock row closes the fan and resumes the row
            // gesture at the finger, so the fan pulls straight back into a slot
            // swipe or onto the add button without losing the touch.
            closeFan(out)
            if (point.onPlus) {
                mode = DockMode.Plus
                plusHovered = true
                plusEntryY = point.rootY
                hoveredSlot = null
                out += DockEffect.HighlightPlus(true)
                // Keep the drag alive so sliding sideways continues the tab
                // swipe exactly where the fan was left.
                out += DockEffect.DragOn
                return
            }
            mode = DockMode.Slots
            plusHovered = false
            plusEntryY = null
            hoveredSlot = point.slotIndex
            out += DockEffect.HighlightPlus(false)
            out += DockEffect.DragOn
            out += DockEffect.HighlightSlot(hoveredSlot)
            if (hoveredSlot != null) out += DockEffect.Haptic(Feel.TickSoft)
            return
        }
        val index = (point.fanHit as? FanHit.Sector)?.index
        if (index != hoveredSector) {
            hoveredSector = index
            out += DockEffect.HighlightSector(index)
            if (index != null) out += DockEffect.Haptic(Feel.TickSoft)
        }
    }

    private fun closeFan(out: MutableList<DockEffect>) {
        if (!fanOpen) return
        fanOpen = false
        hoveredSector = null
        out += DockEffect.Fan(false)
        out += DockEffect.HighlightSector(null)
    }

    private fun reset() {
        mode = DockMode.None
        moved = false
        plusHovered = false
        hoveredSlot = null
        hoveredMenu = null
        hoveredSector = null
        fanOpen = false
        hintVisible = false
        startedOnPlus = false
        startedOnFab = false
        plusEntryY = null
        holdArmed = false
        leftFabZone = false
    }
}

/**
 * Finger height → button lift for the quick-add fan. Outside the ridge the
 * button follows the finger 1:1. Between [hillStart] and the ring centre the
 * curve dips under the finger and catches up past the crest, so the button
 * first resists (trails the finger) and then pops over the dock's rim as the
 * fan detaches - a small physical hill rather than a free slide.
 *
 * [u] is the finger's progress from the dock button (0) to the ring centre (1).
 */
internal fun plusLiftCurve(u: Float): Float {
    val x = u.coerceIn(0f, 1f)
    val hillStart = 0.58f
    if (x <= hillStart) return x
    val v = (x - hillStart) / (1f - hillStart)
    val s = sin(Math.PI * v).toFloat()
    val bump = s * s
    return (x - 0.12f * bump).coerceIn(0f, 1f)
}
