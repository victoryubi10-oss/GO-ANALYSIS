package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BearishRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LemonGreen

@Composable
fun SparklineChart(
    points: List<Float>,
    isPositive: Boolean,
    modifier: Modifier = Modifier,
) {
    val lineColor = if (isPositive) LemonGreen else BearishRed
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val min = points.minOrNull() ?: 0f
        val max = points.maxOrNull() ?: 1f
        val range = (max - min).takeIf { it > 0.0001f } ?: 1f
        val stepX = size.width / (points.size - 1)
        val path = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, v ->
            val x = idx * stepX
            val normalized = (v - min) / range
            val y = size.height - (normalized * size.height * 0.82f) - size.height * 0.09f
            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                startY = 0f,
                endY = size.height,
            ),
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun MarketDetailChart(
    basePoints: List<Float>,
    timeframe: String,
    isPositive: Boolean,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(172.dp),
) {
    val lineColor = if (isPositive) LemonGreen else BearishRed
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val accentDot = ElectricBlue

    val expanded = androidx.compose.runtime.remember(basePoints, timeframe) {
        if (basePoints.size < 2) return@remember basePoints
        val tfSeed = timeframe.hashCode()
        val result = mutableListOf<Float>()
        for (i in 0 until basePoints.size - 1) {
            val a = basePoints[i]
            val b = basePoints[i + 1]
            val mid1 = a + (b - a) * 0.33f + ((tfSeed + i * 17) % 5 - 2) * (kotlin.math.abs(b - a) * 0.25f)
            val mid2 = a + (b - a) * 0.66f - ((tfSeed + i * 31) % 5 - 2) * (kotlin.math.abs(b - a) * 0.22f)
            result.add(a)
            result.add(mid1)
            result.add(mid2)
        }
        result.add(basePoints.last())
        result
    }

    Canvas(modifier = modifier) {
        if (expanded.size < 2) return@Canvas
        // Draw subtle horizontal guide lines
        for (line in 1..3) {
            val y = size.height * (line / 4f)
            drawLine(
                color = gridColor.copy(alpha = 0.55f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val min = expanded.minOrNull() ?: 0f
        val max = expanded.maxOrNull() ?: 1f
        val range = (max - min).takeIf { it > 0.0001f } ?: 1f
        val stepX = size.width / (expanded.size - 1)

        val linePath = Path()
        val fillPath = Path()
        var lastX = 0f
        var lastY = 0f

        expanded.forEachIndexed { idx, v ->
            val x = idx * stepX
            val normalized = (v - min) / range
            val y = size.height - (normalized * size.height * 0.78f) - size.height * 0.11f
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastX = x
            lastY = y
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
                startY = 0f,
                endY = size.height,
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(color = accentDot.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = Offset(lastX, lastY))
        drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(lastX, lastY))
    }
}

@Composable
fun AllocationDonutChart(
    slices: List<Pair<String, Float>>,
    colors: List<Color>,
    centerLabel: String,
    centerSublabel: String,
    sizeDp: Dp = 148.dp,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val total = slices.sumOf { it.second.toDouble() }.toFloat()
            val strokePx = 18.dp.toPx()
            val pad = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            if (total <= 0f) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            } else {
                var startAngle = -90f
                slices.forEachIndexed { idx, (_, value) ->
                    val sweep = (value / total) * 360f
                    if (sweep > 0.5f) {
                        drawArc(
                            color = colors[idx % colors.size],
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                        )
                        startAngle += sweep
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = centerSublabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ConfidenceGauge(
    percent: Int,
    bias: String,
    sizeDp: Dp = 92.dp,
) {
    val activeColor = when (bias) {
        "BULLISH" -> LemonGreen
        "BEARISH" -> BearishRed
        else -> ElectricBlue
    }
    val track = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 9.dp.toPx()
            val pad = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = track,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = activeColor,
                startAngle = 140f,
                sweepAngle = (percent.coerceIn(0, 100) / 100f) * 260f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = activeColor,
            )
            Text(
                text = "CONF",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
