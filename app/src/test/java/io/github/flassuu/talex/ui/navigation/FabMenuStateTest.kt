package io.github.flassuu.talex.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class FabMenuStateTest {

    @Test
    fun closingClearsHover() {
        val state = FabMenuState()
        state.openMenu()
        state.setHovered(1)

        state.closeMenu()

        assertNull(state.hoveredIndex)
        assertFalse(state.isOpen)
    }

    @Test
    fun openingTheFabMenuMovesTheHighlightOffTheActiveSlot() {
        // Opening by tap or hold leaves no drag target, so the menu itself must
        // clear the active slot's highlight and hand focus to the FAB.
        assertEquals(
            -1,
            dockVisualIndex(
                fanOpen = false,
                menuOpen = true,
                dragActive = false,
                dragTarget = null,
                entryFocused = false,
                activeIndex = 1,
            ),
        )
        // Closing the menu restores the active slot.
        assertEquals(
            1,
            dockVisualIndex(
                fanOpen = false,
                menuOpen = false,
                dragActive = false,
                dragTarget = null,
                entryFocused = false,
                activeIndex = 1,
            ),
        )
        // While swiping across the pill with the menu closed the finger still
        // owns the highlight.
        assertEquals(
            2,
            dockVisualIndex(
                fanOpen = false,
                menuOpen = false,
                dragActive = true,
                dragTarget = 2,
                entryFocused = false,
                activeIndex = 0,
            ),
        )
    }

    @Test
    fun slotLayoutFindsTheSlotUnderTheFinger() {
        val layout = DockSlotLayout(
            listOf(
                SlotBounds(0f, 100f),
                SlotBounds(102f, 200f),
                SlotBounds(202f, 300f),
            ),
        )

        assertEquals(0, layout.indexAt(50f))
        assertEquals(1, layout.indexAt(150f))
        assertEquals(2, layout.indexAt(250f))
        assertNull(layout.indexAt(101f))
        assertNull(layout.indexAt(400f))
    }

    @Test
    fun slotLayoutSkipsMissingBounds() {
        val layout = DockSlotLayout(listOf(null, SlotBounds(10f, 20f), null))

        assertNull(layout.indexAt(5f))
        assertEquals(1, layout.indexAt(15f))
    }

    @Test
    fun slotLayoutExpandsToTheNearestCentre() {
        val layout = DockSlotLayout(listOf(SlotBounds(0f, 100f), SlotBounds(102f, 200f)))

        assertEquals(0, layout.indexAt(95f, expand = 20f))
        assertEquals(1, layout.indexAt(150f, expand = 20f))
    }
}
