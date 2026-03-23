package com.example.hearingsupport.feature.audio.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun RealtimeTab(
    isRealtimeOn: Boolean,
    onToggle: () -> Unit,
    isFilterOn: Boolean,
    onFilterToggle: () -> Unit,
    filterEnabled: Boolean,
    hasHearingTestResult: Boolean,
    onOpenHearingTest: () -> Unit,
    onOpenWordSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = null,
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "Режим реального времени",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF111111)
                )
            }

            val infinite = rememberInfiniteTransition(label = "mic")
            val glow by infinite.animateFloat(
                initialValue = 0.75f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "glow"
            )

            Surface(
                color = if (hasHearingTestResult) Color(0xFF111111) else Color(0xFF999999),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.clickable(
                    enabled = hasHearingTestResult,
                    onClick = onToggle
                )
            ) {
                Box(
                    modifier = Modifier.size(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRealtimeOn) Icons.Outlined.Stop else Icons.Outlined.Mic,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(64.dp)
                            .alpha(if (isRealtimeOn) glow else 1f)
                    )
                }
            }

            Text(
                text = if (isRealtimeOn) {
                    "Нажмите на значок микрофона, чтобы остановить обработку"
                } else {
                    "Нажмите на значок микрофона для начала обработки"
                },
                color = Color(0xFF6B6B6B),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )

            if (!hasHearingTestResult) {
                Text(
                    text = "Перед включением обработки необходимо пройти тест слуха",
                    color = Color(0xFFB00020),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp)
                )

                OutlinedButton(
                    onClick = onOpenHearingTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Text("Перейти к тесту слуха")
                }
            }

            Button(
                onClick = onFilterToggle,
                enabled = filterEnabled && hasHearingTestResult,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFilterOn) Color(0xFF111111) else Color.White,
                    contentColor = if (isFilterOn) Color.White else Color(0xFF111111),
                    disabledContainerColor = Color(0xFF111111).copy(alpha = 0.25f),
                    disabledContentColor = Color(0xFF111111).copy(alpha = 0.6f)
                )
            ) {
                Text(if (isFilterOn) "Профиль слуха выключен" else "Профиль слуха включён")
            }
            OutlinedButton(
                onClick = onOpenWordSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text("Перейти к настройке слов")
            }
        }
    }
}