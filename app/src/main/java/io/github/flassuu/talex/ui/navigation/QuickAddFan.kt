package io.github.flassuu.talex.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CallSplit
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.navigation.QuickAddType
import io.github.flassuu.talex.ui.theme.frostedGlass
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@get:StringRes
internal val QuickAddType.labelRes: Int
    get() = when (this) {
        QuickAddType.EXPENSE -> R.string.entry_type_expense
        QuickAddType.INCOME -> R.string.entry_type_income
        QuickAddType.SPLIT -> R.string.split_label
        QuickAddType.TRANSFER -> R.string.entry_type_transfer
        QuickAddType.REFUND -> R.string.entry_type_refund
    }

internal val QuickAddType.icon: ImageVector
    get() = when (this) {
        QuickAddType.EXPENSE -> Icons.Outlined.SouthWest
        QuickAddType.INCOME -> Icons.Outlined.NorthEast
        QuickAddType.SPLIT -> Icons.Outlined.CallSplit
        QuickAddType.TRANSFER -> Icons.Outlined.SwapHoriz
        QuickAddType.REFUND -> Icons.Rounded.Undo
    }

/**
 * The type accent from `product/ux.md`: red for spending, green for income,
 * blue for a split, violet for a transfer and amber for a refund. Explicit
 * colours rather than dynamic containers, which read grey in a wallpaper palette.
 */
@Composable
internal fun QuickAddType.accent(): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (this) {
        QuickAddType.INCOME -> if (isDark) Color(0xFF7BD88F) else Color(0xFF2E7D32)
        QuickAddType.TRANSFER -> if (isDark) Color(0xFFB39DDB) else Color(0xFF5E35B1)
        QuickAddType.REFUND -> if (isDark) Color(0xFFE0B45C) else Color(0xFF8A5A00)
        QuickAddType.SPLIT -> if (isDark) Color(0xFF9FC4FF) else Color(0xFF1B5FA8)
        QuickAddType.EXPENSE -> if (isDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)
    }
}

/** Inner dead zone around the button. */
internal val FanInnerRadius: Dp = 34.dp

/** The button's own size; the lifted copy keeps the same footprint. */
internal val QuickAddButtonSize: Dp = 48.dp

/**
 * The quick-add fan (ADR-0046, ADR-0054): a half-ring of rounded glass tiles
 * above the dock. The centre button itself lifts out of the dock to the ring's
 * centre, so the slices radiate from the button and the dock below never moves.
 *
 * The animation is owned by the dock ([progress]) so the ring reveal and the
 * button lift are one motion; this layer only draws. [centre] is the lifted
 * button centre in root coordinates and [scrimBottom] is the dock's top edge,
 * so the dimming never touches the dock.
 */
@Composable
internal fun QuickAddFan(
    progress: Animatable<Float, AnimationVector1D>,
    sectors: List<QuickAddType>,
    hoveredIndex: Int?,
    centre: Offset,
    scrimBottom: Float,
    innerRadius: Dp,
    outerRadius: Dp,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val value = progress.value
    if (value <= 0.001f) return
    val density = LocalDensity.current
    val count = sectors.size.coerceAtLeast(1)
    val innerPx = with(density) { innerRadius.toPx() }
    val outerPx = with(density) { outerRadius.toPx() }
    val sweep = FanGeometry.sectorSweep(count)
    // A small angular gap keeps rounded tiles from touching each other.
    val gapDeg = (sweep * 0.045f).coerceAtMost(1.8f)
    val shapeSweep = (sweep - gapDeg * 2).coerceAtLeast(1f)
    val cornerPx = with(density) { 16.dp.toPx() }

    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val surface = scheme.surfaceContainerHigh
    val scrim = Color.Black
    val labelColor = scheme.onSurface

    val accents = sectors.map { it.accent() }
    val labels = sectors.map { stringResource(it.labelRes) }
    val painters: List<Painter> = sectors.map { rememberVectorPainter(it.icon) }
    val measurer = rememberTextMeasurer()
    val hover = sectors.indices.map { index ->
        animateFloatAsState(
            targetValue = if (hoveredIndex == index) 1f else 0f,
            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
            label = "fanHover$index",
        ).value
    }

    val mid = innerPx + (outerPx - innerPx) * 0.56f
    val badgeDiameter = min(with(density) { 42.dp.toPx() }, (outerPx - innerPx) * 0.4f)
    val badgeGap = with(density) { 6.dp.toPx() }
    // The widest a label can be inside its slice without touching the neighbours.
    val labelArc = 2f * sin(Math.toRadians(sweep / 2.0)).toFloat() * mid * 0.84f

    fun measureLabel(text: String): TextLayoutResult {
        var sizeSp = if (count <= 4) 15 else 13
        var layout = measurer.measure(
            AnnotatedString(text),
            TextStyle(
                color = labelColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = sizeSp.sp,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = labelArc.toInt().coerceAtLeast(1)),
        )
        while (layout.hasVisualOverflow && sizeSp > 10) {
            sizeSp -= 1
            layout = measurer.measure(
                AnnotatedString(text),
                TextStyle(
                    color = labelColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = sizeSp.sp,
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = labelArc.toInt().coerceAtLeast(1)),
            )
        }
        return layout
    }

    val layouts = remember(labels, labelArc, labelColor, count) { labels.map(::measureLabel) }

    Box(modifier = modifier) {
        // A modal scrim that stops at the dock top: the form behind is calmed,
        // the dock and the button stay bright and tappable.
        Canvas(Modifier.matchParentSize()) {
            drawRect(
                color = scrim.copy(alpha = 0.30f * value),
                topLeft = Offset.Zero,
                size = Size(size.width, scrimBottom.coerceIn(0f, size.height)),
            )
        }

        // Each slice is frosted glass tinted with its type colour, exactly like
        // the dock, with an accent rim so the shape reads over any content.
        sectors.forEachIndexed { index, _ ->
            val local = (value * count - index).coerceIn(0f, 1f)
            if (local <= 0f) return@forEachIndexed
            val accent = accents[index]
            val highlighted = hover[index]
            val tint = lerp(surface, accent, 0.28f + 0.22f * highlighted)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = local }
                    .frostedGlass(
                        hazeState = hazeState,
                        shape = FanSectorShape(
                            centre = centre,
                            start = 180f + index * sweep + gapDeg,
                            sweep = shapeSweep,
                            inner = innerPx,
                            outer = outerPx,
                            corner = cornerPx,
                        ),
                        tint = tint.copy(alpha = 0.68f),
                        rimColor = accent.copy(alpha = 0.8f),
                        fallbackColor = lerp(surface, accent, 0.42f + 0.18f * highlighted),
                    ),
            )
        }

        Canvas(Modifier.matchParentSize()) {
            sectors.forEachIndexed { index, _ ->
                val local = (value * count - index).coerceIn(0f, 1f)
                if (local <= 0.01f) return@forEachIndexed
                val accent = accents[index]
                val highlighted = hover[index]
                val start = 180f + index * sweep + gapDeg
                val outline = roundedFanPath(
                    centre = centre,
                    inner = innerPx,
                    outer = outerPx,
                    start = start,
                    sweep = shapeSweep,
                    corner = cornerPx,
                )
                // Accent rim; the hovered slice lights up white.
                drawPath(
                    path = outline,
                    color = if (highlighted > 0.35f) {
                        Color.White.copy(alpha = 0.95f * highlighted * local)
                    } else {
                        accent.copy(alpha = 0.55f * local)
                    },
                    style = Stroke(width = (1.4f + 1.6f * highlighted) * density.density),
                )

                val angle = Math.toRadians(FanGeometry.bisectorDegrees(index, count).toDouble())
                val px = centre.x + cos(angle).toFloat() * mid
                val py = centre.y - sin(angle).toFloat() * mid
                val layout = layouts[index]
                val blockHeight = badgeDiameter + badgeGap + layout.size.height
                val top = py - blockHeight / 2f
                val badgeCentre = Offset(px, top + badgeDiameter / 2f)
                val badgeScale = 1f + 0.08f * highlighted
                val badgeColor = if (isDark) {
                    lerp(scheme.surface, accent, 0.72f)
                } else {
                    lerp(scheme.surface, accent, 0.34f)
                }
                val badgeIcon = if (isDark) {
                    lerp(accent, Color.Black, 0.6f)
                } else {
                    accent
                }
                drawCircle(
                    color = badgeColor.copy(alpha = 0.92f * local),
                    radius = badgeDiameter / 2f * badgeScale,
                    center = badgeCentre,
                )
                val iconPx = badgeDiameter * 0.5f * badgeScale
                translate(
                    left = badgeCentre.x - iconPx / 2f,
                    top = badgeCentre.y - iconPx / 2f,
                ) {
                    with(painters[index]) {
                        draw(
                            size = Size(iconPx, iconPx),
                            alpha = local,
                            colorFilter = ColorFilter.tint(badgeIcon),
                        )
                    }
                }
                drawText(
                    textLayoutResult = layout,
                    color = labelColor,
                    topLeft = Offset(
                        x = px - layout.size.width / 2f,
                        y = top + badgeDiameter + badgeGap,
                    ),
                    alpha = local,
                )
            }
        }
    }
}

/**
 * The plus button lifted out of the dock while the fan is open. It follows the
 * shared [progress] from [from] (the dock's own button centre) to [to] (the ring
 * centre), so opening and closing are one continuous motion with the ring; the
 * dock's static button is hidden for exactly this span.
 */
@Composable
internal fun LiftedQuickAddButton(
    progress: Animatable<Float, AnimationVector1D>,
    from: Offset,
    to: Offset,
    modifier: Modifier = Modifier,
) {
    // The caller composes this only while the button is lifted; at t = 0 it sits
    // exactly over the dock's own button, so the hand-over is seamless.
    val t = progress.value
    val density = LocalDensity.current
    val sizePx = with(density) { QuickAddButtonSize.toPx() }
    val x = from.x + (to.x - from.x) * t
    val y = from.y + (to.y - from.y) * t
    val scale = 1f + 0.14f * t
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (x - sizePx / 2f).roundToInt(),
                        (y - sizePx / 2f).roundToInt(),
                    )
                }
                .size(QuickAddButtonSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

/**
 * The rounded annular sector used by one fan slice: a wedge with four quadratic
 * corners so it reads as a soft glass tile instead of a sharp pie slice. Angles
 * use the screen convention (0° right, 90° down), matching `drawArc`.
 */
internal fun roundedFanPath(
    centre: Offset,
    inner: Float,
    outer: Float,
    start: Float,
    sweep: Float,
    corner: Float,
): Path {
    val sweepRad = Math.toRadians(sweep.toDouble())
    val band = (outer - inner).coerceAtLeast(1f)
    val c = corner
        .coerceAtMost(band * 0.42f)
        .coerceAtMost((inner * kotlin.math.sin(sweepRad / 2.0)).toFloat() * 0.8f)
        .coerceAtLeast(0f)
    fun pt(radius: Float, angleDeg: Float): Offset {
        val a = Math.toRadians(angleDeg.toDouble())
        return Offset(
            centre.x + (radius * cos(a)).toFloat(),
            centre.y + (radius * sin(a)).toFloat(),
        )
    }
    val dOuter = Math.toDegrees((c / outer).toDouble()).toFloat()
    val dInner = Math.toDegrees((c / inner.coerceAtLeast(1f)).toDouble()).toFloat()
    val a0 = start
    val a1 = start + sweep
    val path = Path()
    val p0 = pt(outer, a0 + dOuter)
    path.moveTo(p0.x, p0.y)
    path.arcTo(
        rect = Rect(centre.x - outer, centre.y - outer, centre.x + outer, centre.y + outer),
        startAngleDegrees = a0 + dOuter,
        sweepAngleDegrees = sweep - 2f * dOuter,
        forceMoveTo = false,
    )
    val outerEnd = pt(outer, a1)
    val outerEndIn = pt(outer - c, a1)
    path.quadraticBezierTo(outerEnd.x, outerEnd.y, outerEndIn.x, outerEndIn.y)
    val innerEndIn = pt(inner + c, a1)
    path.lineTo(innerEndIn.x, innerEndIn.y)
    val innerEnd = pt(inner, a1)
    val innerEndBack = pt(inner, a1 - dInner)
    path.quadraticBezierTo(innerEnd.x, innerEnd.y, innerEndBack.x, innerEndBack.y)
    path.arcTo(
        rect = Rect(centre.x - inner, centre.y - inner, centre.x + inner, centre.y + inner),
        startAngleDegrees = a1 - dInner,
        sweepAngleDegrees = -(sweep - 2f * dInner),
        forceMoveTo = false,
    )
    val innerStart = pt(inner, a0)
    val innerStartOut = pt(inner + c, a0)
    path.quadraticBezierTo(innerStart.x, innerStart.y, innerStartOut.x, innerStartOut.y)
    val outerStartIn = pt(outer - c, a0)
    path.lineTo(outerStartIn.x, outerStartIn.y)
    val outerStart = pt(outer, a0)
    val outerStartNext = pt(outer, a0 + dOuter)
    path.quadraticBezierTo(outerStart.x, outerStart.y, outerStartNext.x, outerStartNext.y)
    path.close()
    return path
}

/** The rounded annular wedge of one fan slice, used as its Haze clip. */
private class FanSectorShape(
    private val centre: Offset,
    private val start: Float,
    private val sweep: Float,
    private val inner: Float,
    private val outer: Float,
    private val corner: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Generic(
        roundedFanPath(centre, inner, outer, start, sweep, corner),
    )
}

/** The small hint above the button after a hold: "swipe up for types". */
@Composable
internal fun QuickAddFanHint(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        tonalElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.quick_add_fan_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
