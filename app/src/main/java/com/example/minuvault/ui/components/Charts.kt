package com.example.minuvault.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared "premium" deceleration curve from the design spec. */
val ChartEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private const val CHART_ANIM_MS = 900
private const val FULL_SWEEP = 360f
private const val TOP_OF_CIRCLE = -90f
private const val SEGMENT_GAP_DEGREES = 5f
private const val AREA_TOP_ALPHA = 0.28f
private const val RANGE_LOW_PAD = 0.92f
private const val RANGE_HIGH_PAD = 1.04f
private const val SMOOTHING = 6f

data class DonutSegment(val fraction: Float, val color: Color)

/**
 * Donut allocation chart: rounded-cap segments with small gaps sweeping in
 * on first display, and a center slot for the total label.
 */
@Composable
fun DonutChart(
    segments: List<DonutSegment>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 15.dp,
    trackColor: Color,
    center: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(segments) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(CHART_ANIM_MS, easing = ChartEasing))
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = FULL_SWEEP,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke),
            )
            var startFraction = 0f
            segments.filter { it.fraction > 0f }.forEach { segment ->
                val sweep = (segment.fraction * FULL_SWEEP - SEGMENT_GAP_DEGREES) * progress.value
                if (sweep > 0f) {
                    drawArc(
                        color = segment.color,
                        startAngle = TOP_OF_CIRCLE + startFraction * FULL_SWEEP + SEGMENT_GAP_DEGREES / 2,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                startFraction += segment.fraction
            }
        }
        center()
    }
}

/**
 * Area trend chart: a smooth cubic bezier line over a vertical gradient fill
 * that fades into the surrounding dark surface, revealed left-to-right, with
 * a ringed dot marking the latest point.
 */
@Composable
fun AreaTrendChart(
    values: List<Double>,
    lineColor: Color,
    dotRingColor: Color,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(values) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(CHART_ANIM_MS, easing = ChartEasing))
    }

    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val lowest = values.min() * RANGE_LOW_PAD
        val highest = (values.max() * RANGE_HIGH_PAD).coerceAtLeast(lowest + 1.0)
        val xPad = 12.dp.toPx()
        val yTopPad = 8.dp.toPx()
        val yBottomPad = 12.dp.toPx()
        val usableHeight = size.height - yTopPad - yBottomPad

        val points = values.mapIndexed { index, value ->
            Offset(
                x = xPad + index * (size.width - 2 * xPad) / (values.size - 1),
                y = yTopPad + usableHeight * (1f - ((value - lowest) / (highest - lowest)).toFloat()),
            )
        }

        val line = smoothPathThrough(points)
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        clipRect(right = size.width * progress.value) {
            drawPath(
                path = area,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = AREA_TOP_ALPHA), Color.Transparent),
                    endY = size.height,
                ),
            )
            drawPath(
                path = line,
                color = lineColor,
                style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        if (progress.value == 1f) {
            drawCircle(dotRingColor, radius = 7.5.dp.toPx(), center = points.last())
            drawCircle(lineColor, radius = 4.5.dp.toPx(), center = points.last())
        }
    }
}

/** Catmull-Rom style smoothing: cubic beziers whose tangents follow neighbors. */
private fun smoothPathThrough(points: List<Offset>): Path = Path().apply {
    moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        val previous = points[i - 1]
        val current = points[i]
        val beforePrevious = points.getOrElse(i - 2) { previous }
        val next = points.getOrElse(i + 1) { current }
        cubicTo(
            previous.x + (current.x - beforePrevious.x) / SMOOTHING,
            previous.y + (current.y - beforePrevious.y) / SMOOTHING,
            current.x - (next.x - previous.x) / SMOOTHING,
            current.y - (next.y - previous.y) / SMOOTHING,
            current.x,
            current.y,
        )
    }
}
