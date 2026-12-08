package io.github.flassuu.talex.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs

/**
 * Lightweight charts drawn with Compose Canvas. They deliberately avoid a chart
 * dependency and cover the four analytics views: income vs expenses, cash flow,
 * category shares and the net-worth trend.
 */

/** Two bars per bucket, for example income and expenses. Both values are positive. */
@Composable
fun GroupedBarChart(
    values: List<Pair<Long, Long>>,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    if (values.isEmpty()) return
    val firstColor = MaterialTheme.colorScheme.primary
    val secondColor = MaterialTheme.colorScheme.tertiary
    Canvas(modifier = modifier.chartSemantics(contentDescription)) {
        val max = values.maxOf { maxOf(it.first, it.second) }.coerceAtLeast(1L)
        val slot = size.width / values.size
        val barWidth = (slot * 0.34f).coerceAtLeast(1f)
        values.forEachIndexed { index, pair ->
            val slotStart = index * slot
            val firstHeight = (pair.first.toFloat() / max) * size.height
            val secondHeight = (pair.second.toFloat() / max) * size.height
            drawRect(
                color = firstColor,
                topLeft = Offset(slotStart + slot * 0.10f, size.height - firstHeight),
                size = Size(barWidth, firstHeight),
            )
            drawRect(
                color = secondColor,
                topLeft = Offset(slotStart + slot * 0.52f, size.height - secondHeight),
                size = Size(barWidth, secondHeight),
            )
        }
    }
}

/** One signed bar per bucket. Positive bars grow up from the zero line, negative down. */
@Composable
fun SignedBarChart(
    values: List<Long>,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    if (values.isEmpty()) return
    val positiveColor = MaterialTheme.colorScheme.primary
    val negativeColor = MaterialTheme.colorScheme.error
    val zeroLineColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier.chartSemantics(contentDescription)) {
        val maxPositive = values.maxOfOrNull { it.coerceAtLeast(0L) } ?: 0L
        val maxNegative = values.maxOfOrNull { (-it).coerceAtLeast(0L) } ?: 0L
        val total = (maxPositive + maxNegative).coerceAtLeast(1L)
        val zeroY = size.height * (maxPositive.toFloat() / total)
        val slot = size.width / values.size
        val barWidth = (slot * 0.6f).coerceAtLeast(1f)
        drawLine(
            color = zeroLineColor,
            start = Offset(0f, zeroY),
            end = Offset(size.width, zeroY),
            strokeWidth = 2f,
        )
        values.forEachIndexed { index, value ->
            val left = index * slot + (slot - barWidth) / 2f
            val height = (abs(value).toFloat() / total) * size.height
            if (value >= 0) {
                drawRect(positiveColor, Offset(left, zeroY - height), Size(barWidth, height))
            } else {
                drawRect(negativeColor, Offset(left, zeroY), Size(barWidth, height))
            }
        }
    }
}

/** A smoothed line for a trend such as net worth over time. */
@Composable
fun LineChart(
    values: List<Long>,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    if (values.size < 2) return
    val color = MaterialTheme.colorScheme.primary
    val fill = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier.chartSemantics(contentDescription)) {
        val min = values.min()
        val max = values.max()
        val range = (max - min).coerceAtLeast(1L)
        val stepX = size.width / (values.size - 1)

        fun yFor(value: Long): Float =
            size.height - ((value - min).toFloat() / range) * size.height

        // A faint baseline marks the minimum so a flat series still reads as a line.
        drawLine(baselineColor, Offset(0f, size.height), Offset(size.width, size.height), 1f)

        val line = Path()
        val area = Path()
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = yFor(value)
            if (index == 0) {
                line.moveTo(x, y)
                area.moveTo(x, size.height)
                area.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                area.lineTo(x, y)
            }
        }
        area.lineTo(size.width, size.height)
        area.close()
        drawPath(area, color = fill)
        drawPath(line, color = color, style = Stroke(width = 4f))
    }
}

/** A horizontal share bar used by the category breakdown. */
@Composable
fun CategoryShareBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val fill = color
    Canvas(modifier = modifier.chartSemantics(contentDescription)) {
        drawRect(track, size = size)
        drawRect(
            color = fill,
            size = Size(size.width * fraction.coerceIn(0f, 1f), size.height),
        )
    }
}

/** A circular (donut) breakdown of positive category totals (8.9). */
@Composable
fun DonutChart(
    values: List<Long>,
    modifier: Modifier = Modifier,
    colors: List<Color> = emptyList(),
    contentDescription: String? = null,
) {
    if (values.isEmpty() || values.sum() <= 0L) return
    val themePalette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.outline,
    )
    val palette = colors.ifEmpty { themePalette }
    Canvas(modifier = modifier.chartSemantics(contentDescription)) {
        val total = values.sum().coerceAtLeast(1L)
        val strokeWidth = size.minDimension * 0.18f
        val inset = strokeWidth / 2f
        var start = -90f
        values.forEachIndexed { index, value ->
            val sweep = 360f * value / total
            drawArc(
                color = palette[index % palette.size],
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                style = Stroke(width = strokeWidth),
            )
            start += sweep
        }
    }
}

/** Attaches a TalkBack summary to a Canvas chart, or leaves it decorative. */
private fun Modifier.chartSemantics(description: String?): Modifier =
    if (description == null) this else semantics { contentDescription = description }
