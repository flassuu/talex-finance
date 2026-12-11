package io.github.flassuu.talex.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.theme.frostedGlass
import io.github.flassuu.talex.core.navigation.QuickAddType
import kotlin.math.cos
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

/**
 * Outer radius of the fan. Kept at roughly three button diameters so the ring
 * stays thumb-reachable and reads as one control rather than a screen overlay.
 */
internal val QuickAddFanRadius: Dp = 176.dp

/**
 * The quick-add fan (ADR-0046): one opaque, scrimmed half-ring drawn in a single
 * full-screen Canvas above the content and below the dock, so the dock covers the
 * ring's bottom edge and the plus stays bright.
 *
 * [centre] is the plus centre in this Canvas's coordinates and [scrimBottom] is
 * the dock's top edge, so the dimming never touches the dock or the button.
 */
@Composable
internal fun QuickAddFan(
    visible: Boolean,
    sectors: List<QuickAddType>,
    hoveredIndex: Int?,
    centre: Offset,
    scrimBottom: Float,
    outerRadius: Dp,
    hazeState: dev.chrisbanes.haze.HazeState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible, sectors.size) {
        if (visible) {
            // A decelerating reveal, not a bouncing spring: a full-screen
            // overlay that overshoots reads as jank.
            progress.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
        } else {
            progress.animateTo(0f, tween(durationMillis = 100, easing = FastOutSlowInEasing))
        }
    }
    val value = progress.value
    if (!visible && value <= 0.001f) return

    val innerPx = with(density) { FanInnerRadius.toPx() }
    val outerPx = with(density) { outerRadius.toPx() }
    val iconPx = with(density) { 20.dp.toPx() }
    val iconGapPx = with(density) { 4.dp.toPx() }
    val labelMid = innerPx + (outerPx - innerPx) * 0.54f
    val sweep = FanGeometry.sectorSweep(sectors.size)

    val accents = sectors.map { it.accent() }
    val labels = sectors.map { stringResource(it.labelRes) }
    val painters: List<Painter> = sectors.map { rememberVectorPainter(it.icon) }
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
    )
    val layouts: List<TextLayoutResult> = labels.map {
        measurer.measure(AnnotatedString(it), labelStyle)
    }
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val rim = MaterialTheme.colorScheme.outlineVariant
    val scrim = Color.Black
    // A short tween per sector so the magnet hover never snaps.
    val hover = sectors.indices.map { index ->
        animateFloatAsState(
            targetValue = if (hoveredIndex == index) 1f else 0f,
            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
            label = "fanHover$index",
        ).value
    }

    Box(modifier = modifier) {
        // A modal scrim that stops at the dock top: the form behind is calmed,
        // the dock and the plus stay bright and tappable.
        Canvas(Modifier.matchParentSize()) {
            drawRect(
                color = scrim.copy(alpha = 0.30f * value),
                topLeft = Offset.Zero,
                size = Size(size.width, scrimBottom.coerceIn(0f, size.height)),
            )
        }

        // Each sector is a frosted shape over the content, exactly like the dock,
        // so only the icons and the outer rim carry the type colour.
        sectors.forEachIndexed { index, _ ->
            val local = (value * sectors.size - index).coerceIn(0f, 1f)
            if (local <= 0f) return@forEachIndexed
            val hovered = hover[index]
            val tint = if (hovered > 0.01f) {
                lerp(surface, accents[index], 0.18f * hovered)
            } else {
                surface
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = local }
                    .frostedGlass(
                        hazeState = hazeState,
                        shape = FanSectorShape(
                            centre = centre,
                            start = 180f + index * sweep,
                            sweep = sweep,
                            inner = innerPx,
                            outer = outerPx,
                        ),
                        tint = tint.copy(alpha = 0.80f),
                        fallbackColor = surface,
                    ),
            )
        }

        Canvas(Modifier.matchParentSize()) {
            sectors.forEachIndexed { index, _ ->
                val local = (value * sectors.size - index).coerceIn(0f, 1f)
                if (local < 0.98f) return@forEachIndexed
                val start = 180f + index * sweep
                val outline = hover[index]
                drawArc(
                    color = if (outline > 0.35f) {
                        Color.White.copy(alpha = 0.92f * outline)
                    } else {
                        accents[index].copy(alpha = 0.85f)
                    },
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(centre.x - outerPx, centre.y - outerPx),
                    size = Size(outerPx * 2, outerPx * 2),
                    style = Stroke(width = (1.2f + 1.8f * outline) * density.density),
                )
                if (outline > 0.35f) {
                    // A light seam along the two radial edges of the picked slice.
                    val light = Color.White.copy(alpha = 0.85f * outline)
                    for (edge in listOf(start, start + sweep)) {
                        val angle = Math.toRadians(edge.toDouble())
                        val dx = cos(angle).toFloat()
                        val dy = sin(angle).toFloat()
                        drawLine(
                            color = light,
                            start = Offset(centre.x + dx * innerPx, centre.y + dy * innerPx),
                            end = Offset(centre.x + dx * outerPx, centre.y + dy * outerPx),
                            strokeWidth = 2f * density.density,
                        )
                    }
                }
            }

            if (value >= 0.98f && sectors.size > 1) {
                for (edge in 0..sectors.size) {
                    val angle = Math.toRadians((180f + edge * sweep).toDouble())
                    val dx = cos(angle).toFloat()
                    val dy = sin(angle).toFloat()
                    drawLine(
                        color = rim.copy(alpha = 0.45f),
                        start = Offset(centre.x + dx * innerPx, centre.y + dy * innerPx),
                        end = Offset(centre.x + dx * outerPx, centre.y + dy * outerPx),
                        strokeWidth = density.density,
                    )
                }
                drawArc(
                    color = rim.copy(alpha = 0.45f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(centre.x - innerPx, centre.y - innerPx),
                    size = Size(innerPx * 2, innerPx * 2),
                    style = Stroke(width = density.density),
                )
            }

            sectors.forEachIndexed { index, _ ->
                val local = (value * sectors.size - index).coerceIn(0f, 1f)
                if (local <= 0f) return@forEachIndexed
                val angle = Math.toRadians(
                    FanGeometry.bisectorDegrees(index, sectors.size).toDouble(),
                )
                val x = centre.x + cos(angle).toFloat() * labelMid
                val y = centre.y - sin(angle).toFloat() * labelMid
                val layout = layouts[index]
                val textTop = y - layout.size.height / 2f
                val iconCentreY = textTop - iconGapPx - iconPx / 2f
                val iconTint = lerp(accents[index], Color.White, 0.15f * hover[index])

                translate(left = x - iconPx / 2f, top = iconCentreY - iconPx / 2f) {
                    with(painters[index]) {
                        draw(
                            size = Size(iconPx, iconPx),
                            alpha = local,
                            colorFilter = ColorFilter.tint(iconTint),
                        )
                    }
                }
                drawText(
                    textLayoutResult = layout,
                    color = Color.White,
                    topLeft = Offset(x - layout.size.width / 2f, textTop),
                    alpha = local,
                )
            }
        }
    }
}

/** An annular sector used as the Haze clip for one fan slice. */
private class FanSectorShape(
    private val centre: Offset,
    private val start: Float,
    private val sweep: Float,
    private val inner: Float,
    private val outer: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path().apply {
            addArc(Rect(centre, outer), start, sweep)
            arcTo(Rect(centre, inner), start + sweep, -sweep, false)
            close()
        }
        return Outline.Generic(path)
    }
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
