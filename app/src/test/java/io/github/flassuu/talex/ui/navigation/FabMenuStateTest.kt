package io.github.flassuu.talex.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class FabMenuStateTest {

    private val layout = FabMenuLayout(
        itemCount = 4,
        bottomItemTop = 1000f,
        itemHeight = 48f,
        gap = 8f,
    )

    @Test
    fun firstItemSitsAtTheBottom() {
        assertEquals(0, layout.indexAt(1000f))
        assertEquals(0, layout.indexAt(960f))
    }

    @Test
    fun indexesGrowUpward() {
        assertEquals(1, layout.indexAt(920f))
        assertEquals(2, layout.indexAt(880f))
        assertEquals(3, layout.indexAt(820f))
    }

    @Test
    fun outsideTheFanIsNull() {
        assertNull(layout.indexAt(1001f))
        assertNull(layout.indexAt(700f))
    }

    @Test
    fun emptyLayoutsReturnNull() {
        assertNull(FabMenuLayout(0, 0f, 48f, 8f).indexAt(0f))
        assertNull(FabMenuLayout(3, 0f, 0f, 0f).indexAt(0f))
    }

    @Test
    fun stateTracksHoverAndCommits() {
        val state = FabMenuState()
        state.updateLayout(layout)
        state.openMenu()

        assertEquals(2, state.hoverAt(880f))
        assertEquals(2, state.hoveredIndex)
        assertEquals(2, state.commitHover())
        assertFalse(state.isOpen)
        assertNull(state.hoveredIndex)
    }

    @Test
    fun closingClearsHover() {
        val state = FabMenuState()
        state.updateLayout(layout)
        state.openMenu()
        state.hoverAt(920f)

        state.closeMenu()

        assertNull(state.hoveredIndex)
        assertFalse(state.isOpen)
    }
}
