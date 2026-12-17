package io.github.flassuu.talex.ui.navigation

import io.github.flassuu.talex.ui.haptics.Feel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DockGestureMachineTest {

    private val config = DockGestureConfig(
        slopPx = 8f,
        openThresholdPx = 18f,
        fanOpenGapPx = 2f,
        fanCloseGapPx = 10f,
    )

    private val dockTop = 968f

    private fun point(
        dx: Float = 0f,
        dy: Float = 0f,
        rootY: Float = 1000f + dy,
        dockTopY: Float = dockTop,
        onPlus: Boolean = false,
        onFab: Boolean = false,
        onPill: Boolean = false,
        aboveDock: Boolean = rootY < dockTopY,
        slot: Int? = null,
        menu: Int? = null,
        fanHit: FanHit? = null,
    ) = DockPoint(
        rootY = rootY,
        dockTopY = dockTopY,
        dx = dx,
        dy = dy,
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

    private fun List<DockEffect>.closesFan(): Boolean =
        any { it is DockEffect.Fan && !it.open }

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

        val effects = release(machine, point(onPlus = true), held = 600)
        assertTrue(effects.showsQuickAdd())
    }

    // --- The fan ---------------------------------------------------------------

    @Test
    fun anUpwardFlickFromThePlusOpensTheFan() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))

        val effects = machine.onMove(point(dy = -25f, onPlus = true), config)

        assertTrue(effects.opensFan())
        assertTrue(effects.any { it is DockEffect.Haptic && it.feel == Feel.Detach })
        assertTrue(machine.fanOpen)
    }

    @Test
    fun aHorizontalTabSwipeInsideTheRowNeverOpensTheFan() {
        val machine = DockGestureMachine()
        down(machine, point(slot = 0, onPill = true))

        val enteringPlus = machine.onMove(
            point(dx = 40f, dy = -10f, onPlus = true, onPill = true, slot = 0),
            config,
        )
        assertTrue(enteringPlus.any { it is DockEffect.HighlightPlus && it.highlighted })
        assertFalse(enteringPlus.opensFan())

        listOf(-20f, -30f).forEach { dy ->
            val drifting = machine.onMove(
                point(dx = 60f, dy = dy, onPlus = true, onPill = true),
                config,
            )
            assertFalse("dy=$dy", drifting.opensFan())
        }
    }

    @Test
    fun continuingAHorizontalSwipeUpwardsOpensTheFan() {
        val machine = DockGestureMachine()
        down(machine, point(slot = 0, onPill = true))

        machine.onMove(point(dx = 40f, dy = -10f, onPlus = true, onPill = true), config)
        // The finger keeps sliding right while it rises out of the dock row.
        val effects = machine.onMove(
            point(dx = 60f, dy = -40f, onPill = false),
            config,
        )

        assertTrue(effects.opensFan())
        assertEquals(DockMode.Fan, machine.mode)
    }

    @Test
    fun theFanDoesNotOpenWhileTheFormIsReadyToSave() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true), saveReady = true)

        val effects = machine.onMove(point(dy = -60f, onPlus = true), config)

        assertFalse(effects.opensFan())
    }

    @Test
    fun releasingOnASectorOpensThatType() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)

        val effects = release(machine, point(dy = -70f, fanHit = FanHit.Sector(2)))

        assertEquals(2, effects.sector())
        assertTrue(effects.any { it is DockEffect.Haptic && it.feel == Feel.Confirm })
        assertTrue(effects.closesFan())
        assertEquals(DockMode.None, machine.mode)
        assertFalse(machine.fanOpen)
    }

    @Test
    fun releasingInTheDeadZoneUsesTheTapDefault() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -40f, onPlus = true), config)

        val effects = release(machine, point(dy = -40f, fanHit = FanHit.Center))

        assertTrue(effects.showsQuickAdd())
        assertTrue(effects.closesFan())
    }

    @Test
    fun releasingOutsideTheRingCancels() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -60f, onPlus = true), config)

        val effects = release(machine, point(dy = -220f, fanHit = FanHit.Outside))

        assertFalse(effects.showsQuickAdd())
        assertTrue(effects.any { it is DockEffect.Haptic && it.feel == Feel.Fall })
        assertTrue(effects.closesFan())
    }

    // --- Fan back into the dock row --------------------------------------------

    @Test
    fun droppingTheFanBackOntoASlotResumesTheSlotSwipe() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)

        val back = machine.onMove(
            point(dx = 20f, dy = -15f, rootY = 985f, onPill = true, slot = 1),
            config,
        )

        assertTrue(back.closesFan())
        assertTrue(back.any { it == DockEffect.DragOn })
        assertTrue(back.any { it is DockEffect.HighlightSlot && it.index == 1 })
        assertEquals(DockMode.Slots, machine.mode)

        val effects = release(
            machine,
            point(dx = 20f, dy = -15f, rootY = 985f, onPill = true, slot = 1),
            held = 700,
        )
        assertEquals(1, effects.slot())
    }

    @Test
    fun droppingTheFanBackOntoThePlusAddsAnEntry() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)

        val back = machine.onMove(
            point(dy = -10f, rootY = 990f, onPlus = true, onPill = true),
            config,
        )
        assertTrue(back.closesFan())
        assertEquals(DockMode.Plus, machine.mode)

        val effects = release(
            machine,
            point(dy = -10f, rootY = 990f, onPlus = true, onPill = true),
            held = 700,
        )
        assertTrue(effects.showsQuickAdd())
    }

    @Test
    fun theDragStaysAliveWhenTheFanDropsBackOntoThePlus() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)
        machine.onMove(point(dy = -10f, rootY = 990f, onPlus = true), config)

        // Sliding sideways out of the plus resumes the tab swipe with the live
        // highlight, as if the fan had never opened.
        val sideways = machine.onMove(
            point(dx = 40f, dy = -10f, rootY = 990f, onPill = true, slot = 1),
            config,
        )

        assertTrue(sideways.any { it == DockEffect.DragOn })
        assertTrue(sideways.any { it is DockEffect.HighlightSlot && it.index == 1 })
        assertEquals(1, machine.hoveredSlot)

        val effects = release(
            machine,
            point(dx = 40f, dy = -10f, rootY = 990f, onPill = true, slot = 1),
            held = 700,
        )
        assertEquals(1, effects.slot())
    }

    @Test
    fun theOpenFanKeepsNoSlotHovered() {
        val machine = DockGestureMachine()
        down(machine, point(slot = 0, onPill = true))
        machine.onMove(point(dx = 40f, dy = -10f, onPlus = true, onPill = true), config)
        machine.onMove(point(dx = 60f, dy = -40f, onPill = false), config)

        assertTrue(machine.fanOpen)
        assertNull(machine.hoveredSlot)
    }

    @Test
    fun theFanStaysOpenWhileTheFingerStaysAboveTheDock() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)

        // Still above the row, wandering sideways between slices.
        val effects = machine.onMove(
            point(dx = 60f, dy = -80f, fanHit = FanHit.Sector(3)),
            config,
        )

        assertFalse(effects.closesFan())
        assertTrue(effects.any { it is DockEffect.HighlightSector && it.index == 3 })
    }

    // --- The pill slots --------------------------------------------------------

    @Test
    fun draggingAcrossThePillHighlightsAndNavigates() {
        val machine = DockGestureMachine()
        down(machine, point(slot = 0, onPill = true))

        val move = machine.onMove(
            point(dx = 60f, dy = -4f, onPill = true, slot = 1),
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
        machine.onMove(point(dy = -60f, onFab = true), config)

        val hover = machine.onMove(
            point(dy = -90f, menu = 1),
            config,
        )
        assertTrue(hover.any { it is DockEffect.HighlightMenu && it.index == 1 })

        val effects = release(
            machine,
            point(dy = -90f, menu = 1),
            menuOpen = true,
            held = 300,
        )
        assertEquals(1, effects.filterIsInstance<DockEffect.GoMenu>().first().index)
    }

    @Test
    fun aFabGestureNeverOpensTheFan() {
        val machine = DockGestureMachine()
        down(machine, point(onFab = true))

        val effects = machine.onMove(point(dy = -90f, onFab = true), config)

        assertFalse(effects.opensFan())
    }

    @Test
    fun touchingThePillClosesAnOpenSpeedDial() {
        val machine = DockGestureMachine()

        val effects = machine.onDown(
            point(slot = 0, onPill = true),
            menuOpen = true,
            saveReady = false,
        )

        assertTrue(effects.any { it == DockEffect.CloseMenu })
    }

    @Test
    fun aCancelledTouchLeavesNothingOpen() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)

        machine.onCancel()

        assertEquals(DockMode.None, machine.mode)
        assertFalse(machine.fanOpen)
        assertFalse(machine.hintVisible)
    }

    @Test
    fun aFabGlideOntoThePillThenUpOpensTheFanNotTheMenu() {
        val machine = DockGestureMachine()
        down(machine, point(onFab = true))
        // First move while still on the FAB opens the speed-dial.
        machine.onMove(point(dy = 20f, onFab = true), config)
        assertTrue(machine.mode == DockMode.Menu)

        // Slide onto the pill: the speed-dial closes and the row takes over.
        val onPill = machine.onMove(
            point(dx = -80f, dy = 20f, onPill = true, slot = 2),
            config,
        )
        assertTrue(onPill.any { it == DockEffect.CloseMenu })
        assertFalse(machine.mode == DockMode.Menu)

        // Rising out of the dock now opens the fan, not the menu.
        val effects = machine.onMove(
            point(dx = -80f, dy = -80f, rootY = 920f, slot = 2),
            config,
        )
        assertTrue(effects.opensFan())
        assertFalse(effects.any { it == DockEffect.OpenMenu })
    }

    @Test
    fun enteringTheFabFromTheFanClosesTheFanAtItsTopEdgeAndOpensTheSpeedDial() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)

        // The FAB's top edge is still inside the fan close gap; entering it must
        // still close the fan and hand ownership to the speed-dial.
        val toFab = machine.onMove(
            point(dx = 80f, dy = -70f, rootY = dockTop + 2f, onFab = true),
            config,
        )
        assertTrue(toFab.closesFan())
        assertTrue(toFab.any { it == DockEffect.OpenMenu })
        assertEquals(DockMode.Menu, machine.mode)
        assertNull(machine.hoveredSector)

        // Further movement on the FAB keeps menu ownership instead of falling
        // back to Slots and leaving the open menu behind on release.
        val stillOnFab = machine.onMove(
            point(dx = 80f, dy = -50f, rootY = dockTop + 20f, onFab = true),
            config,
        )
        assertFalse(stillOnFab.any { it == DockEffect.OpenMenu })
        assertEquals(DockMode.Menu, machine.mode)

        val effects = release(
            machine,
            point(dx = 80f, dy = -50f, rootY = dockTop + 20f, onFab = true),
            menuOpen = true,
            held = 300,
        )
        assertTrue(effects.any { it == DockEffect.CloseMenu })
        assertEquals(DockMode.None, machine.mode)
    }

    @Test
    fun leavingTheFabAfterEnteringFromTheFanClosesTheSpeedDial() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)
        machine.onMove(point(dx = 80f, dy = -70f, rootY = dockTop + 30f, onFab = true), config)
        assertEquals(DockMode.Menu, machine.mode)

        val away = machine.onMove(
            point(dx = 20f, dy = -10f, rootY = 990f, onPill = true, slot = 1),
            config,
        )
        assertTrue(away.any { it == DockEffect.CloseMenu })
        assertEquals(DockMode.Slots, machine.mode)
        assertEquals(1, machine.hoveredSlot)
    }

    @Test
    fun swipingFromThePlusDirectlyToTheFabOpensTheSpeedDialWithoutASlotHighlight() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))

        val toFab = machine.onMove(
            point(dx = 80f, dy = -20f, rootY = dockTop + 20f, onFab = true),
            config,
        )
        assertTrue(toFab.any { it == DockEffect.OpenMenu })
        assertFalse(toFab.opensFan())
        assertTrue(toFab.any { it == DockEffect.DragOn })
        assertEquals(DockMode.Menu, machine.mode)
        assertNull(machine.hoveredSlot)
        assertNull(machine.hoveredSector)
    }

    @Test
    fun fanDroppedOntoThePlusThenOntoTheFabOpensTheSpeedDial() {
        val machine = DockGestureMachine()
        down(machine, point(onPlus = true))
        machine.onMove(point(dy = -70f, onPlus = true), config)
        assertTrue(machine.fanOpen)

        val ontoPlus = machine.onMove(
            point(dy = -15f, rootY = dockTop + 15f, onPlus = true),
            config,
        )
        assertTrue(ontoPlus.closesFan())
        assertEquals(DockMode.Plus, machine.mode)

        val ontoFab = machine.onMove(
            point(dx = 80f, dy = 5f, rootY = dockTop + 20f, onFab = true),
            config,
        )
        assertTrue(ontoFab.any { it == DockEffect.OpenMenu })
        assertTrue(ontoFab.any { it == DockEffect.DragOn })
        assertEquals(DockMode.Menu, machine.mode)
        assertNull(machine.hoveredSlot)
        assertNull(machine.hoveredSector)
    }

    @Test
    fun draggingBackOntoTheFabReopensTheSpeedDialInsteadOfTheFan() {
        val machine = DockGestureMachine()
        down(machine, point(onFab = true))
        machine.onMove(point(dy = 20f, onFab = true), config)
        // Onto the pill: the speed-dial closes and the row takes over.
        machine.onMove(point(dx = -80f, dy = 20f, onPill = true, slot = 2), config)
        assertFalse(machine.mode == DockMode.Menu)

        // Back onto the FAB: the speed-dial opens again.
        val back = machine.onMove(point(dx = 0f, dy = 20f, onFab = true), config)
        assertTrue(back.any { it == DockEffect.OpenMenu })
        assertTrue(machine.mode == DockMode.Menu)

        // Rising above the FAB keeps the speed-dial, not the fan.
        val up = machine.onMove(point(dx = 0f, dy = -80f, rootY = 920f), config)
        assertFalse(up.opensFan())
        assertTrue(machine.mode == DockMode.Menu)
    }
}
