package io.github.flassuu.talex.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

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

/** Open/hover state for the `=FABs` speed-dial. Hit-testing lives in `DockGeometry`. */
class FabMenuState(open: Boolean = false) {
    var isOpen by mutableStateOf(open)
        private set

    var hoveredIndex by mutableStateOf<Int?>(null)
        private set

    fun openMenu() {
        isOpen = true
    }

    fun closeMenu() {
        isOpen = false
        hoveredIndex = null
    }

    fun setHovered(index: Int?) {
        hoveredIndex = index
    }
}

@Composable
fun rememberFabMenuState(): FabMenuState = remember { FabMenuState() }
