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
