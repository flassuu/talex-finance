package io.github.flassuu.talex.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class PlusReleaseTest {

    private val timeout = 400L
    private val threshold = 18f

    private fun decide(
        opened: Boolean = false,
        hit: FanHit? = null,
        distance: Float = 0f,
        elapsed: Long = 100L,
        moved: Boolean = false,
    ) = decidePlusRelease(
        opened = opened,
        hit = hit,
        distancePx = distance,
        elapsedMillis = elapsed,
        longPressTimeoutMillis = timeout,
        moved = moved,
        openThresholdPx = threshold,
    )

    @Test
    fun aQuickStillReleaseIsATap() {
        assertEquals(PlusRelease.Tap, decide(elapsed = 100, moved = false))
    }

    @Test
    fun aStillHoldPastTheTimeoutOpensTheSheet() {
        assertEquals(PlusRelease.LongPress, decide(elapsed = 420, moved = false))
    }

    @Test
    fun aLongHoldWithTinyJitterStillOpensTheSheet() {
        assertEquals(
            PlusRelease.LongPress,
            decide(distance = 10f, elapsed = 500, moved = true),
        )
    }

    @Test
    fun aShortDragThatNeverLeftTheSlopIsStillATap() {
        // Under the touch slop nothing counts as a drag, even after 100 ms.
        assertEquals(PlusRelease.Tap, decide(distance = 4f, elapsed = 150, moved = false))
    }

    @Test
    fun aDragThatNeverOpenedTheFanIsCancelled() {
        assertEquals(
            PlusRelease.Cancel,
            decide(distance = 40f, elapsed = 100, moved = true),
        )
    }

    @Test
    fun aLongHoldThatAlsoDraggedTooFarIsCancelled() {
        assertEquals(
            PlusRelease.Cancel,
            decide(distance = 40f, elapsed = 600, moved = true),
        )
    }

    @Test
    fun anOpenFanDispatchesTheHit() {
        assertEquals(
            PlusRelease.Fan(FanHit.Sector(2)),
            decide(opened = true, hit = FanHit.Sector(2), distance = 90f, elapsed = 200, moved = true),
        )
        assertEquals(
            PlusRelease.Fan(FanHit.Center),
            decide(opened = true, hit = FanHit.Center, distance = 10f, elapsed = 200, moved = true),
        )
    }

    @Test
    fun anOpenFanWithoutAHitCancelsOutside() {
        assertEquals(
            PlusRelease.Fan(FanHit.Outside),
            decide(opened = true, hit = null, distance = 300f, moved = true),
        )
    }

    @Test
    fun anOpenFanTakesPriorityOverTheLongPressTimeout() {
        // Releasing on a sector after a very long hold still selects the sector.
        assertEquals(
            PlusRelease.Fan(FanHit.Sector(1)),
            decide(opened = true, hit = FanHit.Sector(1), distance = 90f, elapsed = 2000, moved = true),
        )
    }
}
