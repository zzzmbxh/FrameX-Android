package com.framex.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

@Composable
fun FpsHistorySparkline(
    values: List<Int>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2 || size.width <= 0f || size.height <= 0f) return@Canvas
        val samples = values.takeLast(36)
        val minValue = (samples.minOrNull() ?: 0).toFloat().coerceAtLeast(0f)
        val maxValue = (samples.maxOrNull() ?: 60).toFloat().coerceAtLeast(minValue + 1f)
        val range = (maxValue - minValue).coerceAtLeast(1f)
        val pad = 3.dp.toPx()
        val chartHeight = size.height - pad * 2f
        val points = samples.mapIndexed { index, value ->
            val x = size.width * index / (samples.size - 1).toFloat()
            val normalized = ((value - minValue) / range).coerceIn(0f, 1f)
            Offset(x, size.height - pad - normalized * chartHeight)
        }
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val fill = Path().apply {
            moveTo(points.first().x, size.height)
            lineTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, size.height)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF67E8F9).copy(alpha = 0.24f), Color.Transparent)
            )
        )
        drawPath(
            path = line,
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF38BDF8), Color(0xFF6EE7B7))
            ),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        val last = points.last()
        drawCircle(Color(0xFF6EE7B7), radius = 3.dp.toPx(), center = last)
        drawCircle(Color.White.copy(alpha = 0.9f), radius = 1.2.dp.toPx(), center = last)
    }
}
