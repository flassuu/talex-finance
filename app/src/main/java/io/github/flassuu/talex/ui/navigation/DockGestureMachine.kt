package io.github.flassuu.talex.ui.navigation

import io.github.flassuu.talex.ui.haptics.Feel
import kotlin.math.abs
import kotlin.math.hypot

/** The logical surface the current dock gesture is driving. */
internal enum class DockMode { None, Slots, Menu, Plus, Fan }

/**
 * One pointer position resolved against the measured dock geometry. Coordinates
 * are root pixels; [dx] and [dy] are offsets from the gesture's touch-down and
 * [dyFromPlus] is the offset from the centre of the add button.
 */
internal data class DockPoint(
    val rootY: Float,
    val dx: Float,
    val dy: Float,
    val dyFromPlus: Float,
    val onPlus: Boolean,
    val onFab: Boolean,
    val onPill: Boolean,
    val aboveDock: Boolean,
    val slotIndex: Int?,
    val menuIndex: Int?,
    val fanHit: FanHit?,
)

/** Thresholds for one gesture, in pixels. */
internal data class DockGestureConfig(
    val slopPx: Float,
    val openThresholdPx: Float,
    val fanBackDownPx: Float,
    val sectorCount: Int,
) {
    /**
     * A pull this far above the entry point opens the fan even when it is not
     * vertical-dominant. The outer sectors of the half-ring sit almost
     * horizontally, so a strict vertical check alone would make them
     * unreachable; a small upward drift inside a tab swipe stays below this.
     */
    val fanArmPx: Float get() = openThresholdPx * 2f
}

/**
 * The side effects a dock gesture asks the shell to perform. The machine never
 * touches Compose or Android state itself, so every transition is unit-tested.
 */
internal sealed interface DockEffect {
    data class Haptic(val feel: Feel) : DockEffect

    data class Cascade(val count: Int) : DockEffect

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
 * Flow: touch down on the plus or a slot, then either swipe horizontally
 * (slots), hold (hint), pull up (fan) or move onto the FAB (speed-dial). Pulling
 * the finger back down out of the fan closes it and hands the gesture back to
 * the slot row, so nothing ever traps the touch.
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
    private var fanOrigin: DockMode? = null
    private var saveReady = false
    private var holdArmed = false

    fun onDown(point: DockPoint, menuOpen: Boolean, saveReady: Boolean): List<DockEffect> =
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
        if (plusHovered && rise >= config.openThresholdPx &&
            (vertical || rise >= config.fanArmPx) && !saveReady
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
                enterMenu(point, this)
            }

            point.onPill -> {
                leavePlus(this)
                if (mode == DockMode.Menu) {
                    add(DockEffect.CloseMenu)
                    add(DockEffect.Haptic(Feel.Fall))
                }
                mode = DockMode.Slots
                val slot = point.slotIndex
                if (slot != null && slot != hoveredSlot) {
                    hoveredSlot = slot
                    add(DockEffect.HighlightSlot(slot))
                    add(DockEffect.Haptic(Feel.TickSoft))
                }
            }

            point.aboveDock && (startedOnFab || mode == DockMode.Menu) -> {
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
        fanOrigin = if (startedOnPlus) DockMode.Plus else DockMode.Slots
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
        out += DockEffect.Fan(true)
        out += DockEffect.HighlightSector(null)
        out += DockEffect.Hint(false)
        out += DockEffect.HighlightPlus(false)
        out += DockEffect.DragOff
        // A rising tick per slice: the ring reveals like the speed-dial does.
        out += DockEffect.Cascade(config.sectorCount)
    }

    private fun moveInFan(
        point: DockPoint,
        config: DockGestureConfig,
        out: MutableList<DockEffect>,
    ) {
        if (point.dyFromPlus > config.fanBackDownPx) {
            // Pulling back down returns to whatever the finger is over: the plus,
            // a pill slot or, failing both, the surface that started the fan.
            val origin = when {
                point.onPlus -> DockMode.Plus
                point.onPill -> DockMode.Slots
                else -> fanOrigin ?: DockMode.Plus
            }
            fanOpen = false
            hoveredSector = null
            fanOrigin = null
            out += DockEffect.Fan(false)
            out += DockEffect.HighlightSector(null)
            plusHovered = point.onPlus
            plusEntryY = if (point.onPlus) point.rootY else null
            out += DockEffect.HighlightPlus(plusHovered)
            if (origin == DockMode.Slots) {
                mode = DockMode.Slots
                hoveredSlot = if (point.onPlus) null else point.slotIndex
                out += DockEffect.DragOn
                out += DockEffect.HighlightSlot(hoveredSlot)
            } else {
                mode = DockMode.Plus
                hoveredSlot = null
                out += DockEffect.DragOff
            }
            return
        }
        val index = (point.fanHit as? FanHit.Sector)?.index
        if (index != hoveredSector) {
            hoveredSector = index
            out += DockEffect.HighlightSector(index)
            if (index != null) out += DockEffect.Haptic(Feel.TickSoft)
        }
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
        fanOrigin = null
        holdArmed = false
    }
}
