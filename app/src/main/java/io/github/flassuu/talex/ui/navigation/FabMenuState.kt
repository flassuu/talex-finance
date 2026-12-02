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

/** A horizontal hit zone for one dock slot, in root pixels. */
data class SlotBounds(val left: Float, val right: Float)

/**
 * Root-coordinate hit-testing for the pill slots. Pure so it can be unit
 * tested without a device (the dock previously measured in local coordinates,
 * which caused the wrong slot to be picked on long, wrapped labels).
 */
data class DockSlotLayout(val slots: List<SlotBounds?>) {
    /**
     * Resolves the slot under [x]. [expand] widens every zone a little so a
     * swipe switches before the finger fully reaches the next slot; when two
     * expanded zones overlap, the nearest centre wins.
     */
    fun indexAt(x: Float, expand: Float = 0f): Int? {
        var best: Int? = null
        var bestDistance = Float.MAX_VALUE
        slots.forEachIndexed { index, bounds ->
            if (bounds != null && x >= bounds.left - expand && x <= bounds.right + expand) {
                val distance = kotlin.math.abs(x - (bounds.left + bounds.right) / 2f)
                if (distance < bestDistance) {
                    bestDistance = distance
                    best = index
                }
            }
        }
        return best
    }
}

/** The vertical band of one speed-dial item, in root pixels. */
data class ItemBand(val top: Float, val bottom: Float)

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

    /**
     * Root-coordinate bands of the rendered items, indexed by overflow index.
     * Measuring the real bounds fixes the off-by-one that generic layout
     * arithmetic produced when the menu sat above the button.
     */
    var itemBands: List<ItemBand?> by mutableStateOf(emptyList())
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

    fun updateItemBands(bands: List<ItemBand?>) {
        itemBands = bands
    }

    fun setHovered(index: Int?) {
        hoveredIndex = index
    }

    fun hoverAt(pointerY: Float): Int? {
        val index = layout.indexAt(pointerY)
        if (index != hoveredIndex) hoveredIndex = index
        return index
    }

    /** Resolves the item under a root Y coordinate from the measured bands. */
    fun hoverAtRootY(y: Float): Int? {
        val index = itemBands.indexOfFirst { it != null && y >= it.top && y <= it.bottom }
            .takeIf { it >= 0 }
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
