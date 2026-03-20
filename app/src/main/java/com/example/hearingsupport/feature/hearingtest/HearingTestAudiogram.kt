package com.example.hearingsupport.feature.hearingtest

import androidx.compose.ui.graphics.nativeCanvas
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun AudiogramChart(
    thresholds: List<HearingThresholdUi>,
    modifier: Modifier = Modifier,
    lineColor: Color = Color(0xFF111111),
    heardPointColor: Color = Color(0xFF111111),
    gridColor: Color = Color(0x22000000),
    labelColor: Color = Color(0x99000000)
) {
    val items = remember(thresholds) {
        thresholds.sortedBy { it.frequencyHz }
    }

    val density = LocalDensity.current
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
    ) {
        val leftPad = 16.dp.toPx()
        val rightPad = 16.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 30.dp.toPx()

        val plot = Rect(
            left = leftPad,
            top = topPad,
            right = size.width - rightPad,
            bottom = size.height - bottomPad
        )

        val n = items.size
        if (n == 0) return@Canvas

        val xs = FloatArray(n) { i ->
            if (n == 1) (plot.left + plot.right) / 2f
            else plot.left + (plot.width * i / (n - 1).toFloat())
        }

        fun yFor(t: HearingThresholdUi): Float {
            val v = t.lowerGain.coerceIn(0f, 1f)
            return plot.top + v * plot.height
        }

        val yTicks = 5
        for (i in 0..yTicks) {
            val y = plot.top + plot.height * i / yTicks.toFloat()
            drawLine(
                color = gridColor,
                start = Offset(plot.left, y),
                end = Offset(plot.right, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        for (i in 0 until n) {
            drawLine(
                color = gridColor,
                start = Offset(xs[i], plot.top),
                end = Offset(xs[i], plot.bottom),
                strokeWidth = 1.dp.toPx()
            )
        }

        val path = Path()
        items.forEachIndexed { i, t ->
            val p = Offset(xs[i], yFor(t))
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx())
        )

        val r = 4.dp.toPx()
        items.forEachIndexed { i, t ->
            val p = Offset(xs[i], yFor(t))
            drawCircle(
                color = heardPointColor,
                radius = r,
                center = p
            )
        }

        val sp = with(density) { 12.dp.toPx() }
        labelPaint.textSize = sp
        labelPaint.color = android.graphics.Color.argb(
            (labelColor.alpha * 255).toInt(),
            (labelColor.red * 255).toInt(),
            (labelColor.green * 255).toInt(),
            (labelColor.blue * 255).toInt()
        )

        drawIntoCanvas { canvas ->
            val yText = size.height - 10.dp.toPx()
            items.forEachIndexed { i, t ->
                val text = if (shouldShowFrequencyLabel(t.frequencyHz)) {
                    formatFrequencyLabel(t.frequencyHz)
                } else {
                    ""
                }

                if (text.isNotEmpty()) {
                    canvas.nativeCanvas.drawText(
                        text,
                        xs[i],
                        yText,
                        labelPaint
                    )
                }
            }
        }

        val border = 1.dp.toPx()
        drawLine(Color(0x33000000), Offset(plot.left, plot.top), Offset(plot.right, plot.top), border)
        drawLine(Color(0x33000000), Offset(plot.left, plot.bottom), Offset(plot.right, plot.bottom), border)
        drawLine(Color(0x33000000), Offset(plot.left, plot.top), Offset(plot.left, plot.bottom), border)
        drawLine(Color(0x33000000), Offset(plot.right, plot.top), Offset(plot.right, plot.bottom), border)
    }
}
private fun formatFrequencyLabel(frequencyHz: Int): String {
    return when {
        frequencyHz >= 1000 && frequencyHz % 1000 == 0 -> "${frequencyHz / 1000}k"
        frequencyHz >= 1000 -> {
            val value = frequencyHz / 1000f
            val rounded = (value * 10).toInt() / 10f
            if (rounded % 1f == 0f) "${rounded.toInt()}k" else "${rounded}k"
        }
        else -> frequencyHz.toString()
    }
}

private fun shouldShowFrequencyLabel(frequencyHz: Int): Boolean {
    return frequencyHz in setOf(125, 500, 1000, 2000, 4000, 8000, 12000)
}
