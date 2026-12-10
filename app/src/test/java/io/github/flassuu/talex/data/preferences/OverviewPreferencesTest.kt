package io.github.flassuu.talex.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class OverviewPreferencesTest {

    @Test
    fun theDefaultOrderMatchesTheShippedHierarchy() {
        assertEquals(
            listOf(
                OverviewBlock.NET_WORTH,
                OverviewBlock.CAPITAL,
                OverviewBlock.CAPITAL_PROFILE,
                OverviewBlock.CASH_FLOW,
                OverviewBlock.CATEGORIES,
            ),
            OverviewPreferences.DEFAULT_ORDER,
        )
    }

    @Test
    fun sanitizeKeepsTheRequestedOrderAndAppendsMissingBlocks() {
        val order = OverviewPreferences.sanitizeOrder(
            listOf(OverviewBlock.CATEGORIES, OverviewBlock.NET_WORTH),
        )
        assertEquals(OverviewBlock.CATEGORIES, order.first())
        assertEquals(OverviewBlock.NET_WORTH, order[1])
        assertEquals(OverviewBlock.entries.toSet(), order.toSet())
        assertEquals(OverviewBlock.entries.size, order.size)
    }

    @Test
    fun sanitizeDropsDuplicates() {
        val order = OverviewPreferences.sanitizeOrder(
            listOf(
                OverviewBlock.CAPITAL,
                OverviewBlock.CAPITAL,
                OverviewBlock.CASH_FLOW,
            ),
        )
        assertEquals(order.size, order.toSet().size)
        assertEquals(OverviewBlock.CAPITAL, order.first())
    }

    @Test
    fun anEmptyOrderFallsBackToTheDefaults() {
        assertEquals(
            OverviewPreferences.DEFAULT_ORDER,
            OverviewPreferences.sanitizeOrder(emptyList()),
        )
    }

    @Test
    fun visibleFiltersTheHiddenSet() {
        val layout = OverviewLayout(
            order = OverviewPreferences.DEFAULT_ORDER,
            hidden = setOf(OverviewBlock.CAPITAL, OverviewBlock.CATEGORIES),
        )
        assertEquals(
            listOf(OverviewBlock.NET_WORTH, OverviewBlock.CAPITAL_PROFILE, OverviewBlock.CASH_FLOW),
            layout.visible,
        )
    }

    @Test
    fun everyKeyRoundTrips() {
        OverviewBlock.entries.forEach { block ->
            assertEquals(block, OverviewBlock.fromKey(block.key))
        }
        assertEquals(null, OverviewBlock.fromKey("pizza"))
        assertEquals(null, OverviewBlock.fromKey(null))
    }
}
