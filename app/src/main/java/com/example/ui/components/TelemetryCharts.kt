package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TealBorderSubtle
import com.example.ui.theme.TealSurfaceElevated
import java.util.Locale

data class ChartDataPoint(
    val label: String,
    val value: Double,
)

@Composable
fun MileageTrendChart(
    points: List<ChartDataPoint>,
    averageLineValue: Double?,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return

    val minVal = (points.minOf { it.value } * 0.88).coerceAtLeast(0.0)
    val maxVal = (points.maxOf { it.value } * 1.12).coerceAtLeast(minVal + 1.0)
    val range = (maxVal - minVal).coerceAtLeast(0.1)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = String.format(Locale.US, "MAX %.1f km/L", points.maxOf { it.value }),
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
            )
            if (averageLineValue != null) {
                Text(
                    text = String.format(Locale.US, "AVG %.1f km/L", averageLineValue),
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalAmber,
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            val padH = 12.dp.toPx()
            val padV = 14.dp.toPx()
            val w = (size.width - padH * 2f).coerceAtLeast(10f)
            val h = (size.height - padV * 2f).coerceAtLeast(10f)

            // Horizontal reference lines
            for (i in 0..3) {
                val y = padV + h * (i / 3f)
                drawLine(
                    color = TealBorderSubtle,
                    start = Offset(padH, y),
                    end = Offset(size.width - padH, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Average dashed line
            if (averageLineValue != null) {
                val avgNorm = ((averageLineValue - minVal) / range).toFloat().coerceIn(0f, 1f)
                val avgY = padV + h * (1f - avgNorm)
                drawLine(
                    color = SignalAmber.copy(alpha = 0.7f),
                    start = Offset(padH, avgY),
                    end = Offset(size.width - padH, avgY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) {
                    size.width / 2f
                } else {
                    padH + w * (idx.toFloat() / (points.size - 1).toFloat())
                }
                val norm = ((pt.value - minVal) / range).toFloat().coerceIn(0f, 1f)
                val y = padV + h * (1f - norm)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, padV + h)
                    lineTo(coords.first().x, padV + h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(ElectricCyan.copy(alpha = 0.30f), Color.Transparent),
                        startY = padV,
                        endY = padV + h,
                    ),
                )
                drawPath(
                    path = linePath,
                    color = ElectricCyan,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            coords.forEach { pt ->
                drawCircle(
                    color = ElectricCyan.copy(alpha = 0.28f),
                    radius = 9.dp.toPx(),
                    center = pt,
                )
                drawCircle(
                    color = ElectricCyan,
                    radius = 4.5.dp.toPx(),
                    center = pt,
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.dp.toPx(),
                    center = pt,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val labelsToShow = if (points.size > 6) {
                listOf(points.first().label, points[points.size / 2].label, points.last().label)
            } else {
                points.map { it.label }
            }
            labelsToShow.forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun TelemetryBarChart(
    bars: List<ChartDataPoint>,
    accentColor: Color = DeepTeal,
    highlightColor: Color = ElectricCyan,
    modifier: Modifier = Modifier,
) {
    if (bars.isEmpty()) return
    val maxVal = bars.maxOf { it.value }.coerceAtLeast(0.1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            val count = bars.size
            val slotW = size.width / count.toFloat()
            val barW = (slotW * 0.56f).coerceIn(12.dp.toPx(), 42.dp.toPx())
            val maxBarH = size.height - 10.dp.toPx()

            bars.forEachIndexed { i, item ->
                val frac = (item.value / maxVal).toFloat().coerceIn(0.03f, 1f)
                val barH = maxBarH * frac
                val x = i * slotW + (slotW - barW) / 2f
                val y = size.height - barH

                // Background rail
                drawRoundRect(
                    color = TealSurfaceElevated,
                    topLeft = Offset(x, 10.dp.toPx()),
                    size = Size(barW, maxBarH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )

                // Active bar
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(highlightColor, accentColor),
                        startY = y,
                        endY = size.height,
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            bars.forEach { item ->
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
