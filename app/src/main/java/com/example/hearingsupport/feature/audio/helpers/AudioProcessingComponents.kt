package com.example.hearingsupport.feature.audio.helpers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun SegmentedTabs(
    left: String,
    right: String,
    isLeftSelected: Boolean,
    onLeft: () -> Unit,
    onRight: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SegmentButton(
                text = left,
                selected = isLeftSelected,
                onClick = onLeft,
                modifier = Modifier.weight(1f)
            )
            SegmentButton(
                text = right,
                selected = !isLeftSelected,
                onClick = onRight,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SegmentButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) Color(0xFF111111) else Color.Transparent
    val fg = if (selected) Color.White else Color(0xFF777777)

    Button(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg)
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

fun Modifier.dashedRoundedBorder(
    radius: androidx.compose.ui.unit.Dp,
    color: Color,
    strokeWidth: androidx.compose.ui.unit.Dp
): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .drawBehind {
            val w = strokeWidth.toPx()
            val inset = w / 2f
            drawRect(
                color = color,
                topLeft = Offset(inset, inset),
                size = Size(size.width - w, size.height - w),
                style = Stroke(
                    width = w,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
                )
            )
        }
}