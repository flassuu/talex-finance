package io.github.flassuu.talex.ui.navigation

import kotlin.math.atan2
import kotlin.math.hypot

/** The part of the quick-add fan under a finger (ADR-0046). */
sealed interface FanHit {
    /** Inside the inner dead zone around the button. */
    data object Center : FanHit

    /** Outside the ring, including the whole lower half below the button. */
    data object Outside : FanHit

    data class Sector(val index: Int) : FanHit
}

/**
 * The pure geometry of the half-ring fan: equal sectors spanning `180°` above
 * the button, ordered left to right. Kept free of Compose so the hit test can be
 * unit-tested.
 *
 * Angles are standard math angles in degrees: `0` points right, `90` up and
 * `180` left. The fan occupies `0..180`.
 */
object FanGeometry {
    const val SPAN_DEGREES = 180f

    fun sectorSweep(count: Int): Float = SPAN_DEGREES / count.coerceAtLeast(1)

    /** The bisector of [index], in math degrees. */
    fun bisectorDegrees(index: Int, count: Int): Float =
        SPAN_DEGREES - (index + 0.5f) * sectorSweep(count)

    /**
     * Maps a math angle to a sector index, or `null` when it is below the
     * button. Index `0` is the far-left sector, the last index the far-right.
     */
    fun indexForAngle(angleDegrees: Float, count: Int): Int? {
        if (count <= 0) return null
        if (angleDegrees < 0f || angleDegrees > SPAN_DEGREES) return null
        val raw = ((SPAN_DEGREES - angleDegrees) / sectorSweep(count)).toInt()
        return raw.coerceIn(0, count - 1)
    }

    /**
     * Classifies a finger position relative to the button centre. [dx] and [dy]
     * are pixels with the screen convention (`dy` grows downward).
     */
    fun classify(
        dx: Float,
        dy: Float,
        innerRadius: Float,
        outerRadius: Float,
        count: Int,
    ): FanHit {
        val distance = hypot(dx, dy)
        if (distance < innerRadius) return FanHit.Center
        if (distance > outerRadius) return FanHit.Outside
        val angle = Math.toDegrees(atan2(-dy.toDouble(), dx.toDouble())).toFloat()
        val index = indexForAngle(angle, count) ?: return FanHit.Outside
        return FanHit.Sector(index)
    }
}

/** What a release of the plus button should do, decided from the gesture state. */
internal sealed interface PlusRelease {
    data object Tap : PlusRelease

    data object LongPress : PlusRelease

    data class Fan(val hit: FanHit) : PlusRelease

    data object Cancel : PlusRelease
}

/**
 * The release decision for the centre button (ADR-0046), kept pure so the tap,
 * long-press and fan branches are covered by unit tests:
 *
 * - an open fan dispatches the sector under the finger;
 * - a hold of at least the platform long-press timeout inside the fan's opening
 *   threshold opens the quick-add sheet;
 * - a short release that never left the touch slop is a tap;
 * - anything else (a drag that did not open the fan) is cancelled.
 */
internal fun decidePlusRelease(
    opened: Boolean,
    hit: FanHit?,
    distancePx: Float,
    elapsedMillis: Long,
    longPressTimeoutMillis: Long,
    moved: Boolean,
    openThresholdPx: Float,
): PlusRelease {
    if (opened) {
        return PlusRelease.Fan(hit ?: FanHit.Outside)
    }
    if (elapsedMillis >= longPressTimeoutMillis && distancePx <= openThresholdPx) {
        return PlusRelease.LongPress
    }
    return if (!moved) PlusRelease.Tap else PlusRelease.Cancel
}
