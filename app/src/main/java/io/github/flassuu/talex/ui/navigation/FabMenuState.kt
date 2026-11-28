package io.github.flassuu.talex.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.floor

/**
 * Geometry of the upward `=FABs` fan. Item 0 sits closest to the button; the
 * index grows upward. All values are pixels in the same coordinate space.
 */
data class FabMenuLayout(
    val itemCount: Int,
    val bottomItemTop: Float,
    val itemHeight: Float,
    val gap: Float,
) {
    private val step: Float get() = itemHeight + gap

    fun indexAt(pointerY: Float): Int? {
        if (itemCount <= 0 || step <= 0f) return null
        val raw = floor((bottomItemTop - pointerY) / step).toInt()
        return raw.takeIf { it in 0 until itemCount }
    }
}

/** Open/hover state for the `=FABs` speed-dial; hit-testing is pure and tested. */
class FabMenuState(open: Boolean = false) {
    var isOpen by mutableStateOf(open)
        private set

    var hoveredIndex by mutableStateOf<Int?>(null)
        private set

    var layout by mutableStateOf(
        FabMenuLayout(itemCount = 0, bottomItemTop = 0f, itemHeight = 0f, gap = 0f),
    )
        private set

    fun toggle() {
        isOpen = !isOpen
        if (!isOpen) hoveredIndex = null
    }

    fun openMenu() {
        isOpen = true
    }

    fun closeMenu() {
        isOpen = false
        hoveredIndex = null
    }

    fun updateLayout(value: FabMenuLayout) {
        layout = value
    }

    fun setHovered(index: Int?) {
        hoveredIndex = index
    }

    fun hoverAt(pointerY: Float): Int? {
        val index = layout.indexAt(pointerY)
        if (index != hoveredIndex) hoveredIndex = index
        return index
    }

    /** Returns the item the finger was over and closes the menu. */
    fun commitHover(): Int? {
        val index = hoveredIndex
        closeMenu()
        return index
    }
}

@Composable
fun rememberFabMenuState(): FabMenuState = remember { FabMenuState() }
