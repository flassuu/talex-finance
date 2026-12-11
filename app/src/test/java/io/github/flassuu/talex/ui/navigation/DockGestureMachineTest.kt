package io.github.flassuu.talex.ui.navigation

import io.github.flassuu.talex.ui.haptics.Feel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockGestureMachineTest {

    private val config = DockGestureConfig(
        slopPx = 8f,
        openThresholdPx = 18f,
        fanBackDownPx = 8f,
        sectorCount = 4,
    )

    private fun point(
        dx: Float = 0f,
        dy: Float = 0f,
        rootY: Float = 1000f + dy,
        dyFromPlus: Float = dy,
        onPlus: Boolean = false,
        onFab: Boolean = false,
        onPill: Boolean = false,
        aboveDock: Boolean = false,
        slot: Int? = null,
        menu: Int? = null,
        fanHit: FanHit? = null,
    ) = DockPoint(
        rootY = rootY,
        dx = dx,
        dy = dy,
        dyFromPlus = dyFromPlus,
        onPlus = onPlus,
        onFab = onFab,
        onPill = onPill,
        aboveDock = aboveDock,
        slotIndex = slot,
        menuIndex = menu,
        fanHit = fanHit,
    )

    private fun down(
        machine: DockGestureMachine,
        at: DockPoint,
        menuOpen: Boolean = false,
        saveReady: Boolean = false,
    ) = machine.onDown(at, menuOpen, saveReady)

    private fun release(
        machine: DockGestureMachine,
        at: DockPoint,
        menuOpen: Boolean = false,
        held: Long = 120,
        timeout: Long = 400,
    ) = machine.onRelease(at, menuOpen, held, timeout)

    private fun List<DockEffect>.opensFan(): Boolean =
        any { it is DockEffect.Fan && it.open }

    private fun List<DockEffect>.showsQuickAdd(): Boolean = any { it == DockEffect.QuickAdd }

    private fun List<DockEffect>.sector(): Int? =
        filterIsInstance<DockEffect.GoSector>().firstOrNull()?.index

    private fun List<DockEffect>.slot(): Int? =
        filterIsInstance<DockEffect.GoSlot>().firstOrNull()?.index

    // --- The centre add button -------------------------------------------------

    @Test
    fun aTapOnThePlusAddsAnEntry() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))

        val effects = release(machine, point(onPlus = true))

        assertTrue(effects.showsQuickAdd())
        assertEquals(DockMode.None, machine.mode)
    }

    @Test
    fun aStillHoldShowsTheHintAndStillAddsOnRelease() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))

        val hold = machine.onHoldTimeout()
        assertTrue(hold.any { it == DockEffect.Hint(true) })
        assertTrue(hold.any { it is DockEffect.Haptic && it.feel == Feel.Press })

        // The owner's flow: a hold released without movement keeps the tap
        // meaning and opens an expense.
        val effects = release(machine, point(onPlus = true), held = 600)
        assertTrue(effects.showsQuickAdd())
    }

    // --- The fan ---------------------------------------------------------------

    @Test
    fun anUpwardFlickOpensTheFan() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))

        val effects = machine.onMove(point(dy = -20f, onPlus = true), config)

        assertTrue(effects.opensFan())
        assertTrue(effects.any { it is DockEffect.Cascade })
        assertTrue(machine.fanOpen)
    }

    @Test
    fun theOuterSectorsStayReachableWithAHorizontalDominantPull() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))

        // Mostly sideways, but far enough up: the half-ring is 180 degrees, so a
        // strict vertical dominance check would make the outer slices dead.
        val effects = machine.onMove(
            point(dx = -80f, dy = -40f, onPlus = true),
            config,
        )

        assertTrue(effects.opensFan())
    }

    @Test
    fun aHorizontalTabSwipeOverThePlusNeverOpensTheFan() {
        val machine = DockGestureMachine()
        down(machine, point(slot = 0, onPill = true))

        val enteringPlus = machine.onMove(
            point(dx = 40f, dy = -10f, onPlus = true, onPill = true, slot = 0),
            config,
        )
        assertTrue(enteringPlus.any { it is DockEffect.HighlightPlus && it.highlighted })
        assertFalse(enteringPlus.opensFan())

        val drifting = machine.onMove(
            point(dx = 60f, dy = -22f, onPlus = true, onPill = true),
            config,
        )
        assertFalse(drifting.opensFan())

        // A small upward drift inside a tab swipe stays under the fan's arm
        // distance: the swipe keeps driving the slots.
        val moreDrift = machine.onMove(
            point(dx = 60f, dy = -32f, onPlus = true, onPill = true),
            config,
        )
        assertFalse(moreDrift.opensFan())
    }

    @Test
    fun theFanDoesNotOpenWhileTheFormIsReadyToSave() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true), saveReady = true)

        val effects = machine.onMove(point(dy = -40f, onPlus = true), config)

        assertFalse(effects.opensFan())
    }

    @Test
    fun releasingOnASectorOpensThatType() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -60f, dyFromPlus = -60f, onPlus = true), config)

        val effects = release(
            machine,
            point(dyFromPlus = -60f, fanHit = FanHit.Sector(2)),
        )

        assertEquals(2, effects.sector())
        assertTrue(effects.any { it is DockEffect.Haptic && it.feel == Feel.Confirm })
        assertTrue(effects.any { it is DockEffect.Fan && !it.open })
        assertEquals(DockMode.None, machine.mode)
        assertFalse(machine.fanOpen)
    }

    @Test
    fun releasingInTheDeadZoneUsesTheTapDefault() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -40f, dyFromPlus = -40f, onPlus = true), config)

        val effects = release(machine, point(dyFromPlus = -6f, fanHit = FanHit.Center))

        assertTrue(effects.showsQuickAdd())
        assertTrue(effects.any { it is DockEffect.Fan && !it.open })
    }

    @Test
    fun releasingOutsideTheRingCancels() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -40f, dyFromPlus = -40f, onPlus = true), config)

        val effects = release(machine, point(dyFromPlus = -220f, fanHit = FanHit.Outside))

        assertFalse(effects.showsQuickAdd())
        assertTrue(effects.any { it is DockEffect.Haptic && it.feel == Feel.Fall })
        assertTrue(effects.any { it is DockEffect.Fan && !it.open })
    }

    @Test
    fun pullingBackDownOntoASlotClosesTheFanAndPicksTheSlot() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -60f, dyFromPlus = -60f, onPlus = true), config)

        val back = machine.onMove(
            point(dx = 10f, dy = 20f, dyFromPlus = 20f, onPill = true, slot = 1),
            config,
        )

        assertTrue(back.any { it is DockEffect.Fan && !it.open })
        assertEquals(DockMode.Slots, machine.mode)

        val effects = release(
            machine,
            point(dx = 10f, dy = 20f, dyFromPlus = 20f, onPill = true, slot = 1),
            held = 700,
        )
        assertEquals(1, effects.slot())
    }

    @Test
    fun pullingBackDownOntoThePlusAddsAnEntry() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -60f, dyFromPlus = -60f, onPlus = true), config)

        val effects = release(machine, point(dyFromPlus = 0f, fanHit = FanHit.Center))

        assertTrue(effects.showsQuickAdd())
        assertTrue(effects.any { it is DockEffect.Fan && !it.open })
    }

    // --- The pill slots --------------------------------------------------------

    @Test
    fun draggingAcrossThePillHighlightsAndNavigates() {
        val machine = DockGestureMachine()
        down(machine, point(slot = 0, onPill = true))

        val move = machine.onMove(
            point(dx = 60f, dy = 2f, onPill = true, slot = 1),
            config,
        )

        assertTrue(move.any { it is DockEffect.HighlightSlot && it.index == 1 })
        assertTrue(move.any { it is DockEffect.Haptic && it.feel == Feel.TickSoft })

        val effects = release(machine, point(onPill = true, slot = 1), held = 300)
        assertEquals(1, effects.slot())
    }

    @Test
    fun aTapOnASlotNavigatesImmediately() {
        val machine = DockGestureMachine()
        down(machine, point(slot = 2, onPill = true))

        val effects = release(machine, point(slot = 2, onPill = true))

        assertEquals(2, effects.slot())
    }

    // --- The =FABs speed-dial --------------------------------------------------

    @Test
    fun aTapOnTheFabTogglesTheSpeedDial() {
        val machine = DockGestureMachine()
        down(machine, point(onFab = true))

        val opening = release(machine, point(onFab = true))
        assertTrue(opening.any { it == DockEffect.OpenMenu })
        assertTrue(opening.any { it is DockEffect.Haptic && it.feel == Feel.Rise })

        down(machine, point(onFab = true), menuOpen = true)
        val closing = release(machine, point(onFab = true), menuOpen = true)
        assertTrue(closing.any { it == DockEffect.CloseMenu })
    }

    @Test
    fun aPlainHoldOnTheFabPeeksAndClosesOnRelease() {
        val machine = DockGestureMachine()
        down(machine, point(onFab = true))

        val hold = machine.onHoldTimeout()
        assertTrue(hold.any { it == DockEffect.OpenMenu })

        val effects = release(machine, point(onFab = true), menuOpen = true, held = 600)
        assertTrue(effects.any { it == DockEffect.CloseMenu })
        assertFalse(effects.any { it is DockEffect.GoMenu })
    }

    @Test
    fun slidingFromTheFabPicksAMenuItem() {
        val machine = DockGestureMachine()
        down(machine, point(onFab = true))
        machine.onMove(point(dy = -60f, onFab = true, aboveDock = true), config)

        val hover = machine.onMove(
            point(dy = -90f, aboveDock = true, menu = 1),
            config,
        )
        assertTrue(hover.any { it is DockEffect.HighlightMenu && it.index == 1 })

        val effects = release(
            machine,
            point(dy = -90f, aboveDock = true, menu = 1),
            menuOpen = true,
            held = 300,
        )
        assertEquals(1, effects.filterIsInstance<DockEffect.GoMenu>().first().index)
    }

    @Test
    fun touchingThePillClosesAnOpenSpeedDial() {
        val machine = DockGestureMachine()
        down(machine, point(slot = 0, onPill = true), menuOpen = true)

        // The close is emitted by the down itself; assert through the machine's
        // next move so the effect list of the down is inspected directly.
        val effects = machine.onDown(point(slot = 0, onPill = true), menuOpen = true, saveReady = false)
        assertTrue(effects.any { it == DockEffect.CloseMenu })
    }

    @Test
    fun aCancelledTouchLeavesNothingOpen() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -60f, dyFromPlus = -60f, onPlus = true), config)

        machine.onCancel()

        assertEquals(DockMode.None, machine.mode)
        assertFalse(machine.fanOpen)
        assertFalse(machine.hintVisible)
    }
}
