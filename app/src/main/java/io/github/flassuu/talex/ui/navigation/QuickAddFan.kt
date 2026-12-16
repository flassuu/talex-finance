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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import io.github.flassuu.talex.ui.motion.motionScaledDelay
import io.github.flassuu.talex.ui.theme.frostedGlass
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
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
        QuickAddType.EXPENSE -> Icons.Outlined.NorthEast
        QuickAddType.INCOME -> Icons.Outlined.SouthWest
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

/** Inner dead zone around the lifted button: the tiles start here. */
internal val FanInnerRadius: Dp = 37.dp

/** The constant gap between the tiles, and between the ring and the dock. */
internal val FanGap: Dp = 6.dp

/** Corner radius of each glass tile. */
internal val FanTileCorner: Dp = 16.dp

/** The button's own size; the lifted copy keeps the same footprint. */
internal val QuickAddButtonSize: Dp = 48.dp

/**
 * The quick-add fan (ADR-0046, ADR-0055): a half-ring of rounded glass tiles
 * above the dock. The centre button itself lifts out of the dock to the ring's
 * centre, pulled by the finger, so the slices radiate from the button and the
 * dock below never moves.
 *
 * [progress] drives the ring reveal and the scrim; [liftProgress] drives the
 * button, so the two can stay independent. [centre] is the lifted button centre
 * in root coordinates and [scrimBottom] is the dock's top edge, so the dimming
 * never touches the dock.
 */
@Composable
internal fun QuickAddFan(
    progress: Animatable<Float, AnimationVector1D>,
    open: Boolean,
    sectors: List<QuickAddType>,
    hoveredIndex: Int?,
    centre: Offset,
    scrimBottom: Float,
    innerRadius: Dp,
    outerRadius: Dp,
    gap: Dp,
    corner: Dp,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val value = progress.value
    val density = LocalDensity.current
    val count = sectors.size.coerceAtLeast(1)
    // Every tile fades in at its own fixed speed, staggered from the left, and
    // fades out together on close. A hovered tile shows at once.
    val reveals = remember(count) { List(count) { Animatable(0f) } }
    LaunchedEffect(open, count) {
        if (open) {
            repeat(count) { index ->
                launch {
                    motionScaledDelay(index * 22L)
                    reveals[index].animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                    )
                }
            }
        } else {
            repeat(count) { index ->
                launch {
                    reveals[index].animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
    }
    val revealValues = reveals.map { it.value }
    val anyVisible = value > 0.001f || revealValues.any { it > 0.001f }
    if (!anyVisible) return
    val innerPx = with(density) { innerRadius.toPx() }
    val outerPx = with(density) { outerRadius.toPx() }
    val gapPx = with(density) { gap.toPx() }
    val cornerPx = with(density) { corner.toPx() }
    val sweep = FanGeometry.sectorSweep(count)

    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val surface = scheme.surfaceContainerHigh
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

    // The rounded tile outlines, one per slice, in root pixels.
    val outlines = remember(centre, innerPx, outerPx, count, gapPx, cornerPx) {
        List(count) { index ->
            FanGeometry.tileOutline(
                centre = centre,
                inner = innerPx,
                outer = outerPx,
                startDegrees = 180f + index * sweep,
                sweepDegrees = sweep,
                gap = gapPx,
                corner = cornerPx,
            )
        }
    }

    val blockMid = innerPx + (outerPx - innerPx) * 0.62f
    val badgeDiameter = min(
        with(density) {
            when {
                count >= 5 -> 34.dp.toPx()
                count == 4 -> 38.dp.toPx()
                else -> 42.dp.toPx()
            }
        },
        (outerPx - innerPx) * 0.4f,
    )
    val badgeGap = with(density) { 5.dp.toPx() }
    val slicePadding = with(density) { 4.dp.toPx() }

    fun widthAt(radius: Float): Float =
        (2f * sin(Math.toRadians(sweep / 2.0)).toFloat() * radius * 0.9f - slicePadding)
            .coerceAtLeast(1f)

    fun fitLabel(text: String, maxWidthPx: Float): TextLayoutResult {
        var sizeSp = if (count <= 4) 15 else 13
        var layout: TextLayoutResult
        while (true) {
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
                constraints = Constraints(maxWidth = maxWidthPx.toInt().coerceAtLeast(1)),
            )
            if (!layout.hasVisualOverflow || sizeSp <= 9) break
            sizeSp -= 1
        }
        return layout
    }

    val layoutData = remember(labels, centre, blockMid, sweep, badgeDiameter, badgeGap) {
        labels.mapIndexed { index, text ->
            val angle = Math.toRadians(FanGeometry.bisectorDegrees(index, count).toDouble())
            val px = centre.x + cos(angle).toFloat() * blockMid
            val py = centre.y - sin(angle).toFloat() * blockMid
            // The label sits below the badge, closer to the centre where the
            // slice is narrower; measure the width at the label's own radius.
            var width = widthAt(blockMid)
            var layout = fitLabel(text, width)
            repeat(2) {
                val totalHeight = badgeDiameter + badgeGap + layout.size.height
                val top = py - totalHeight / 2f
                val labelY = top + badgeDiameter + badgeGap + layout.size.height / 2f
                val radius = hypot(px - centre.x, labelY - centre.y)
                val next = widthAt(radius)
                if (next < width - 1f) {
                    width = next
                    layout = fitLabel(text, width)
                }
            }
            Triple(Offset(px, py), layout, index)
        }
    }

    Box(modifier = modifier) {
        // A modal scrim that stops at the dock top: the form behind is calmed,
        // the dock and the button stay bright and tappable.
        Canvas(Modifier.matchParentSize()) {
            drawRect(
                color = Color.Black.copy(alpha = 0.30f * value),
                topLeft = Offset.Zero,
                size = Size(size.width, scrimBottom.coerceIn(0f, size.height)),
            )
        }

        // Each tile is frosted glass tinted with its type colour, exactly like
        // the dock, with an accent rim so the shape reads over any content.
        sectors.forEachIndexed { index, _ ->
            // A tile the finger already hovers is drawn at once, even while its
            // own fade is still starting.
            val local = if (hoveredIndex == index) 1f else revealValues[index]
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
                        shape = FanSectorShape(outlines[index]),
                        tint = tint.copy(alpha = 0.68f),
                        rimColor = Color.Transparent,
                        fallbackColor = lerp(surface, accent, 0.42f + 0.18f * highlighted),
                    ),
            )
        }

        Canvas(Modifier.matchParentSize()) {
            sectors.forEachIndexed { index, _ ->
                val local = if (hoveredIndex == index) 1f else revealValues[index]
                if (local <= 0.01f) return@forEachIndexed
                val accent = accents[index]
                val highlighted = hover[index]
                // Accent rim; the hovered tile glows in a brighter shade of the
                // same type colour, and its badge disc brightens with it.
                val glow = lerp(accent, Color.White, if (isDark) 0.35f else 0.25f)
                drawPath(
                    path = outlines[index].toPath(),
                    color = lerp(
                        accent.copy(alpha = 0.55f * local),
                        glow.copy(alpha = 0.98f * local),
                        highlighted,
                    ),
                    style = Stroke(
                        width = (1.4f + 1.8f * highlighted) * density.density,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round,
                    ),
                )

                val (anchor, layout, _) = layoutData[index]
                val blockHeight = badgeDiameter + badgeGap + layout.size.height
                val top = anchor.y - blockHeight / 2f
                val badgeCentre = Offset(anchor.x, top + badgeDiameter / 2f)
                val badgeScale = 1f + 0.08f * highlighted
                val badgeBase = if (isDark) {
                    lerp(scheme.surface, accent, 0.72f)
                } else {
                    lerp(scheme.surface, accent, 0.34f)
                }
                // Hover brightens the badge disc; the glyph keeps its colour.
                val badgeColor = lerp(badgeBase, glow, highlighted)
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
                        x = anchor.x - layout.size.width / 2f,
                        y = top + badgeDiameter + badgeGap,
                    ),
                    alpha = local,
                )
            }
        }
    }
}

private fun List<Offset>.toPath(): Path {
    val path = Path()
    if (isEmpty()) return path
    path.moveTo(first().x, first().y)
    for (i in 1 until size) path.lineTo(get(i).x, get(i).y)
    path.close()
    return path
}

/**
 * The plus button lifted out of the dock while the fan is open. It follows
 * [progress] from [from] (the dock's own button centre) to [to] (the ring
 * centre); the caller drives that progress from the finger, so the button is
 * pulled rather than played. The dock's static button is hidden for exactly this
 * span.
 */
@Composable
internal fun LiftedQuickAddButton(
    progress: Animatable<Float, AnimationVector1D>,
    from: Offset,
    to: Offset,
    scale: Float,
    morph: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
) {
    // The caller composes this only while the button is lifted; at t = 0 it sits
    // exactly over the dock's own button, so the hand-over is seamless. Its size
    // comes from the dock's shared spring, so it never jumps between states.
    val t = progress.value
    val density = LocalDensity.current
    val sizePx = with(density) { QuickAddButtonSize.toPx() }
    val x = from.x + (to.x - from.x) * t
    val y = from.y + (to.y - from.y) * t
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
            PlusToRingMorph(
                morph = morph.value,
                color = MaterialTheme.colorScheme.onPrimary,
                holeColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(QuickAddButtonSize),
            )
        }
    }
}

/**
 * The icon inside the lifted button. As the fan opens, the plus simply shrinks
 * away; then a ring grows from its centre to a little over two fifths of the
 * button while keeping the same stroke thickness as the other icons at every
 * radius, with the button colour cut out of its middle. The reverse plays as
 * the fan closes.
 */
@Composable
private fun PlusToRingMorph(
    morph: Float,
    color: Color,
    holeColor: Color,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val buttonPx = with(density) { QuickAddButtonSize.toPx() }
    val thicknessPx = with(density) { 2.dp.toPx() }
    val ringOuterPx = buttonPx * 0.42f / 2f
    val plusScale = (1f - morph / 0.45f).coerceIn(0f, 1f)
    val ringPhase = ((morph - 0.4f) / 0.6f).coerceIn(0f, 1f)
    val ringEase = 1f - (1f - ringPhase) * (1f - ringPhase) * (1f - ringPhase)
    val ringRadius = ringOuterPx * ringEase

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (plusScale > 0f) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = plusScale
                        scaleY = plusScale
                        alpha = plusScale
                    },
            )
        }
        if (ringRadius > 0.01f) {
            Canvas(Modifier.matchParentSize()) {
                val centre = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = color, radius = ringRadius, center = centre)
                val hole = (ringRadius - thicknessPx).coerceAtLeast(0f)
                if (hole > 0.01f) {
                    drawCircle(color = holeColor, radius = hole, center = centre)
                }
            }
        }
    }
}

/** The rounded outline of one fan tile, used as its Haze clip. */
private class FanSectorShape(private val outline: List<Offset>) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Generic(outline.toPath())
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
