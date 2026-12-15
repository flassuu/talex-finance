package io.github.flassuu.talex.ui.navigation

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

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

    /**
     * The rounded outline of one fan tile, in root pixels, using screen angles
     * (0° right, 90° down; the fan spans 180°..360°). Kept here so the shape can
     * be unit-tested without Android.
     *
     * The tile is bounded by the inner and outer arcs and by two straight edges
     * parallel to the slice's radial edges, each inset by half of [gap]. That
     * gives a constant perpendicular [gap] between neighbouring tiles instead of
     * an angular gap that is narrow near the centre and wide at the rim. The four
     * corners are exact fillets of radius [corner] (clamped when the slice is too
     * small for it), sampled into points so the whole outline is a plain polygon
     * that can be drawn or tested.
     */
    fun tileOutline(
        centre: Offset,
        inner: Float,
        outer: Float,
        startDegrees: Float,
        sweepDegrees: Float,
        gap: Float,
        corner: Float,
        arcStepDegrees: Float = 2.5f,
    ): List<Offset> {
        val r = inner.coerceAtLeast(1f)
        val bigR = outer.coerceAtLeast(r + 1f)
        val halfSweep = Math.toRadians(sweepDegrees.toDouble()) / 2.0
        val g = (gap.toDouble() / 2.0).coerceIn(0.0, r * sin(halfSweep) * 0.35)

        // Outer corners can be generous, but the inner corners sit on a much
        // smaller circle: a smaller fillet there keeps the tip a clean arc instead
        // of pinching the tile into a neck. Each radius shrinks until its fillet
        // fits inside the slice.
        var cOuter = corner.toDouble().coerceAtMost((bigR - r) * 0.45)
        while (cOuter > 0.5) {
            val dO = asin(((g + cOuter) / (bigR - cOuter).coerceAtLeast(1.0)).coerceIn(0.0, 1.0))
            if (dO <= halfSweep * 0.82) break
            cOuter -= 0.5
        }
        if (cOuter < 0.5) cOuter = 0.0
        var cInner = (corner * 0.35).coerceAtMost((bigR - r) * 0.4)
        while (cInner > 0.5) {
            val di = asin(((g + cInner) / (r + cInner)).coerceIn(0.0, 1.0))
            if (di <= halfSweep * 0.7) break
            cInner -= 0.5
        }
        if (cInner < 0.5) cInner = 0.0

        val a0 = Math.toRadians(startDegrees.toDouble())
        val a1 = Math.toRadians((startDegrees + sweepDegrees).toDouble())
        val d0 = startDegrees.toDouble()
        val d1 = (startDegrees + sweepDegrees).toDouble()
        val outerStart = fillet(centre, a0, side = 1, onOuter = true, r = r, bigR = bigR, g = g, c = cOuter)
        val outerEnd = fillet(centre, a1, side = -1, onOuter = true, r = r, bigR = bigR, g = g, c = cOuter)
        val innerStart = fillet(centre, a0, side = 1, onOuter = false, r = r, bigR = bigR, g = g, c = cInner)
        val innerEnd = fillet(centre, a1, side = -1, onOuter = false, r = r, bigR = bigR, g = g, c = cInner)

        val outerStep = Math.toDegrees(asin(((g + cOuter) / (bigR - cOuter).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)))
        val innerStep = Math.toDegrees(asin(((g + cInner) / (r + cInner)).coerceIn(0.0, 1.0)))

        val points = mutableListOf<Offset>()
        fun append(list: List<Offset>) {
            list.forEach { p ->
                if (points.isEmpty() || points.last().x != p.x || points.last().y != p.y) {
                    points += p
                }
            }
        }

        // Outer arc, left to right, then the outer-end fillet, the end edge,
        // and the inner-end fillet.
        append(arc(centre, bigR, d0 + outerStep, d1 - outerStep, arcStepDegrees))
        append(filletArc(outerEnd, cOuter, arcStepDegrees, fromFoot = false))
        points += innerEnd.foot
        append(filletArc(innerEnd, cInner, arcStepDegrees, fromFoot = true))
        // Inner arc, right to left, then the inner-start fillet, the start edge,
        // and the outer-start fillet back to the first point.
        append(arc(centre, r, d1 - innerStep, d0 + innerStep, arcStepDegrees))
        append(filletArc(innerStart, cInner, arcStepDegrees, fromFoot = false))
        points += outerStart.foot
        append(filletArc(outerStart, cOuter, arcStepDegrees, fromFoot = true))

        // Near-duplicate points (an arc starting at the same place a fillet ended)
        // become zero-length segments; a stroked path joins those with a miter
        // spike, which read as a thicker blob at the corners.
        val minStep = 0.05f
        val cleaned = mutableListOf<Offset>()
        points.forEach { p ->
            val last = cleaned.lastOrNull()
            if (last == null || hypot(p.x - last.x, p.y - last.y) >= minStep) {
                cleaned += p
            }
        }
        if (cleaned.size > 1) {
            val first = cleaned.first()
            val last = cleaned.last()
            if (hypot(first.x - last.x, first.y - last.y) < minStep) cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned
    }

    /** Fillet data at one corner: tangent point on the arc, foot on the edge line. */
    private class Fillet(val onArc: Offset, val foot: Offset, val centre: Offset)

    private fun fillet(
        centre: Offset,
        angleRad: Double,
        side: Int,
        onOuter: Boolean,
        r: Float,
        bigR: Float,
        g: Double,
        c: Double,
    ): Fillet {
        val d = Offset(cos(angleRad).toFloat(), sin(angleRad).toFloat())
        val inward = Offset(
            (-sin(angleRad) * side).toFloat(),
            (cos(angleRad) * side).toFloat(),
        )
        val filletRadius = if (onOuter) (bigR - c).coerceAtLeast(1.0) else r + c
        val delta = asin(((g + c) / filletRadius).coerceIn(0.0, 1.0))
        val theta = angleRad + side * delta
        val f = Offset(
            centre.x + (cos(theta) * filletRadius).toFloat(),
            centre.y + (sin(theta) * filletRadius).toFloat(),
        )
        val arcRadius = if (onOuter) bigR else r
        val onArc = Offset(
            centre.x + (cos(theta) * arcRadius).toFloat(),
            centre.y + (sin(theta) * arcRadius).toFloat(),
        )
        val along = (f.x - centre.x) * d.x + (f.y - centre.y) * d.y
        val gF = g.toFloat()
        val foot = Offset(
            centre.x + d.x * along + inward.x * gF,
            centre.y + d.y * along + inward.y * gF,
        )
        return Fillet(onArc = onArc, foot = foot, centre = f)
    }

    private fun arc(
        centre: Offset,
        radius: Float,
        fromDeg: Double,
        toDeg: Double,
        stepDeg: Float,
    ): List<Offset> {
        val sweep = toDeg - fromDeg
        val steps = max(2, ceil(abs(sweep) / stepDeg.toDouble()).toInt())
        return (0..steps).map { i ->
            val a = Math.toRadians(fromDeg + sweep * i / steps)
            Offset(
                centre.x + (cos(a) * radius).toFloat(),
                centre.y + (sin(a) * radius).toFloat(),
            )
        }
    }

    /**
     * Samples the short fillet arc around [f], excluding its first point. By
     * default it starts at the arc tangent point and ends at the edge foot;
     * [fromFoot] starts at the foot instead.
     */
    private fun filletArc(
        fillet: Fillet,
        radius: Double,
        stepDeg: Float,
        fromFoot: Boolean,
    ): List<Offset> {
        if (radius <= 0.0) return emptyList()
        val a = if (fromFoot) fillet.foot else fillet.onArc
        val b = if (fromFoot) fillet.onArc else fillet.foot
        val startAngle = atan2((a.y - fillet.centre.y).toDouble(), (a.x - fillet.centre.x).toDouble())
        val endAngle = atan2((b.y - fillet.centre.y).toDouble(), (b.x - fillet.centre.x).toDouble())
        var delta = endAngle - startAngle
        while (delta > PI) delta -= 2 * PI
        while (delta < -PI) delta += 2 * PI
        val steps = max(2, ceil(abs(Math.toDegrees(delta)) / stepDeg).toInt())
        return (1..steps).map { i ->
            val angle = startAngle + delta * i / steps
            Offset(
                fillet.centre.x + (cos(angle) * radius).toFloat(),
                fillet.centre.y + (sin(angle) * radius).toFloat(),
            )
        }
    }
}
