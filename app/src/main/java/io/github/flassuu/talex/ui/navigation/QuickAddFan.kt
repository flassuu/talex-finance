package io.github.flassuu.talex.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.navigation.QuickAddType
import io.github.flassuu.talex.ui.motion.TalexMotion
import kotlin.math.cos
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

/** Inner dead zone around the button and the ring thickness. */
internal val FanInnerRadius: Dp = 46.dp

/** Outer radius of the fan; small enough to clear the top edge on a short screen. */
internal val QuickAddFanRadius: Dp = 148.dp

/**
 * The half-ring fan itself: equal sectors above the button, each tinted with its
 * type accent and labelled with the type icon and name. Drawn on a [Canvas];
 * labels are real composables so they follow the theme fonts and scale.
 *
 * The caller positions this square so its centre matches the button centre.
 */
@Composable
internal fun QuickAddFan(
    sectors: List<QuickAddType>,
    visible: Boolean,
    hoveredIndex: Int?,
    outerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible, sectors.size) {
        if (visible) {
            progress.animateTo(1f, TalexMotion.SpatialFast)
        } else {
            progress.animateTo(0f, tween(durationMillis = 120))
        }
    }
    val value = progress.value
    if (!visible && value <= 0.001f) return

    val sweep = FanGeometry.sectorSweep(sectors.size)
    val innerPx = with(density) { FanInnerRadius.toPx() }
    val outerPx = with(density) { outerRadius.toPx() }
    val rim = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f * value)
    val labelMid = innerPx + (outerPx - innerPx) * 0.56f
    val diameter = outerRadius * 2
    // Accents are resolved in composition; Canvas draws outside that context.
    val accents = sectors.map { it.accent() }

    Box(modifier = modifier.requiredSize(diameter)) {
        Canvas(Modifier.matchParentSize()) {
            val centre = Offset(size.width / 2f, size.height / 2f)
            val outerRect = Rect(centre, outerPx)
            val innerRect = Rect(centre, innerPx)
            sectors.forEachIndexed { index, type ->
                // Sectors unroll left to right in a short stagger.
                val local = (value * sectors.size - index).coerceIn(0f, 1f)
                if (local <= 0f) return@forEachIndexed
                val start = 180f + index * sweep
                val accent = accents[index]
                val highlighted = hoveredIndex == index
                val path = Path().apply {
                    addArc(outerRect, start, sweep * local)
                    arcTo(innerRect, start + sweep * local, -sweep * local, false)
                    close()
                }
                drawPath(
                    path = path,
                    color = accent.copy(
                        alpha = (if (highlighted) 0.42f else 0.22f) * local,
                    ),
                )
                // Rim and dividers appear once the wedge is nearly open.
                if (local >= 0.98f) {
                    drawArc(
                        color = if (highlighted) accent.copy(alpha = 0.5f) else rim,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(centre.x - outerPx, centre.y - outerPx),
                        size = Size(outerPx * 2, outerPx * 2),
                        style = Stroke(width = if (highlighted) 2.dp.toPx() else 1.dp.toPx()),
                    )
                    drawArc(
                        color = rim,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(centre.x - innerPx, centre.y - innerPx),
                        size = Size(innerPx * 2, innerPx * 2),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            // Boundary lines at the shared edges of the sectors.
            if (value >= 0.98f && sectors.size > 1) {
                for (edge in 0..sectors.size) {
                    val angle = Math.toRadians((180f + edge * sweep).toDouble())
                    val dx = cos(angle).toFloat()
                    val dy = sin(angle).toFloat()
                    drawLine(
                        color = rim,
                        start = Offset(centre.x + dx * innerPx, centre.y + dy * innerPx),
                        end = Offset(centre.x + dx * outerPx, centre.y + dy * outerPx),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
        }
        sectors.forEachIndexed { index, type ->
            val local = (value * sectors.size - index).coerceIn(0f, 1f)
            if (local <= 0f) return@forEachIndexed
            val angle = Math.toRadians(
                FanGeometry.bisectorDegrees(index, sectors.size).toDouble(),
            )
            // Compose's y axis grows downward, so the physical point is -sin.
            val x = (cos(angle) * labelMid).toFloat()
            val y = (-sin(angle) * labelMid).toFloat()
            val highlighted = hoveredIndex == index
            Column(
                modifier = Modifier
                    .centreAt(x, y)
                    .widthIn(max = 86.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = type.icon,
                    contentDescription = null,
                    tint = type.accent().copy(alpha = (if (highlighted) 1f else 0.85f) * local),
                    modifier = Modifier.size(if (highlighted) 20.dp else 18.dp),
                )
                Text(
                    text = stringResource(type.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(
                        alpha = (if (highlighted) 1f else 0.82f) * local,
                    ),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 9.sp,
                        maxFontSize = 12.sp,
                        stepSize = 1.sp,
                    ),
                )
            }
        }
    }
}

/** Centres the node on ([x], [y]) without needing its measured size up front. */
private fun Modifier.centreAt(x: Float, y: Float): Modifier =
    offset { IntOffset(x.roundToInt(), y.roundToInt()) }
        .graphicsLayer {
            translationX = -size.width / 2f
            translationY = -size.height / 2f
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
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
