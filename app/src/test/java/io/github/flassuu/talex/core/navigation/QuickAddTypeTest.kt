package io.github.flassuu.talex.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickAddTypeTest {

    @Test
    fun theDefaultFanMatchesTheSketch() {
        assertEquals(
            listOf(
                QuickAddType.TRANSFER,
                QuickAddType.EXPENSE,
                QuickAddType.INCOME,
                QuickAddType.REFUND,
            ),
            QuickAddType.DEFAULT_ORDER,
        )
    }

    @Test
    fun sanitizeDropsUnknownAndDuplicateKeys() {
        val resolved = QuickAddType.sanitize(
            listOf("INCOME", "nope", "INCOME", "EXPENSE", "SPLIT"),
        )
        assertEquals(
            listOf(QuickAddType.INCOME, QuickAddType.EXPENSE, QuickAddType.SPLIT),
            resolved,
        )
    }

    @Test
    fun sanitizeKeepsTheRequestedOrder() {
        val resolved = QuickAddType.sanitize(listOf("REFUND", "TRANSFER", "SPLIT"))
        assertEquals(
            listOf(QuickAddType.REFUND, QuickAddType.TRANSFER, QuickAddType.SPLIT),
            resolved,
        )
    }

    @Test
    fun sanitizePadsAShortListToTwoSectors() {
        val resolved = QuickAddType.sanitize(listOf("SPLIT"))
        assertEquals(QuickAddType.MIN_SECTORS, resolved.size)
        assertEquals(QuickAddType.SPLIT, resolved.first())
    }

    @Test
    fun sanitizePadsAnEmptyListFromTheDefaultOrder() {
        assertEquals(
            QuickAddType.DEFAULT_ORDER.take(QuickAddType.MIN_SECTORS),
            QuickAddType.sanitize(emptyList()),
        )
    }

    @Test
    fun sanitizeCapsTheListAtFive() {
        val resolved = QuickAddType.sanitize(
            listOf("EXPENSE", "INCOME", "SPLIT", "TRANSFER", "REFUND", "INCOME"),
        )
        assertEquals(QuickAddType.MAX_SECTORS, resolved.size)
        assertEquals(QuickAddType.entries.toSet(), resolved.toSet())
    }

    @Test
    fun everyKeyRoundTrips() {
        QuickAddType.entries.forEach { type ->
            assertEquals(type, QuickAddType.fromKey(type.key))
        }
        assertEquals(null, QuickAddType.fromKey("PIZZA"))
        assertEquals(null, QuickAddType.fromKey(null))
    }
}
