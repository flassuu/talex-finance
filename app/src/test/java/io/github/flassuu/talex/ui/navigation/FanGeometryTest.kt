package io.github.flassuu.talex.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FanGeometryTest {

    private val inner = 46f
    private val outer = 148f

    @Test
    fun fourSectorsSplitTheHalfRingEvenly() {
        assertEquals(45f, FanGeometry.sectorSweep(4), 0.001f)
        assertEquals(157.5f, FanGeometry.bisectorDegrees(0, 4), 0.001f)
        assertEquals(112.5f, FanGeometry.bisectorDegrees(1, 4), 0.001f)
        assertEquals(67.5f, FanGeometry.bisectorDegrees(2, 4), 0.001f)
        assertEquals(22.5f, FanGeometry.bisectorDegrees(3, 4), 0.001f)
    }

    @Test
    fun fiveSectorsUseThirtySixDegrees() {
        assertEquals(36f, FanGeometry.sectorSweep(5), 0.001f)
        assertEquals(162f, FanGeometry.bisectorDegrees(0, 5), 0.001f)
        assertEquals(18f, FanGeometry.bisectorDegrees(4, 5), 0.001f)
    }

    @Test
    fun theExtremesAndTheTopResolveToTheirSectors() {
        // Straight up is the boundary between Expense and Income; it belongs to
        // the sector on its right, which is Income in the default fan.
        assertEquals(2, FanGeometry.indexForAngle(90f, 4))
        assertEquals(0, FanGeometry.indexForAngle(180f, 4))
        assertEquals(3, FanGeometry.indexForAngle(0f, 4))
        assertEquals(1, FanGeometry.indexForAngle(120f, 4))
        assertEquals(2, FanGeometry.indexForAngle(60f, 4))
    }

    @Test
    fun belowTheButtonHasNoSector() {
        assertNull(FanGeometry.indexForAngle(-10f, 4))
        assertNull(FanGeometry.indexForAngle(190f, 4))
        assertEquals(
            FanHit.Outside,
            FanGeometry.classify(0f, 80f, inner, outer, 4),
        )
    }

    @Test
    fun theDeadZoneAroundTheButtonIsTheCentre() {
        assertEquals(FanHit.Center, FanGeometry.classify(0f, 0f, inner, outer, 4))
        assertEquals(FanHit.Center, FanGeometry.classify(20f, -20f, inner, outer, 4))
    }

    @Test
    fun beyondTheOuterRadiusIsOutside() {
        assertEquals(FanHit.Outside, FanGeometry.classify(0f, -200f, inner, outer, 4))
    }

    @Test
    fun theDefaultFanSelectsTheTypeUnderTheFinger() {
        // Left to right: Transfer, Expense, Income, Refund.
        assertEquals(FanHit.Sector(0), FanGeometry.classify(-90f, -60f, inner, outer, 4))
        assertEquals(FanHit.Sector(1), FanGeometry.classify(-40f, -95f, inner, outer, 4))
        assertEquals(FanHit.Sector(2), FanGeometry.classify(40f, -95f, inner, outer, 4))
        assertEquals(FanHit.Sector(3), FanGeometry.classify(90f, -60f, inner, outer, 4))
    }

    @Test
    fun hitTestIsBoundedByTheRing() {
        // Same direction as the first sector, but too close and too far.
        assertEquals(FanHit.Center, FanGeometry.classify(-20f, -20f, inner, outer, 4))
        assertEquals(FanHit.Outside, FanGeometry.classify(-140f, -140f, inner, outer, 4))
    }

    @Test
    fun everySectorIsReachableAtItsBisector() {
        listOf(2, 3, 4, 5).forEach { count ->
            for (index in 0 until count) {
                val angle = Math.toRadians(FanGeometry.bisectorDegrees(index, count).toDouble())
                val radius = (inner + outer) / 2f
                val dx = (Math.cos(angle) * radius).toFloat()
                val dy = -(Math.sin(angle) * radius).toFloat()
                assertEquals(
                    "count=$count index=$index",
                    FanHit.Sector(index),
                    FanGeometry.classify(dx, dy, inner, outer, count),
                )
            }
        }
    }
}
