package com.example.hearingsupport.feature.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hearingsupport.ui.shell.MainScreen

@Composable
fun HomeScreen(onOpenDrawer: () -> Unit) {
    MainScreen(title = "Главная", onOpenDrawer = onOpenDrawer) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(150.dp),
                shape = RoundedCornerShape(32.dp),
                color = Color.Transparent
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    shape = RoundedCornerShape(32.dp),
                    color = Color.Transparent
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .padding(0.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF2B2B2B), Color(0xFFBFBFBF))
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(modifier = Modifier.align(Alignment.CenterStart)) {
                            Text(
                                text = "Hearing Support",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Начните с теста слуха — так приложение сможет подобрать подходящие параметры обработки звука.",
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.widthIn(max = 320.dp)
                            )
                        }
                    }
                }
            }

            InfoCard(
                title = "С чего начать",
                text = "Сначала пройдите тест слуха. После него настройки станут точнее для речи, музыки и шумных мест.",
                icon = Icons.Outlined.Info
            )

            InfoCard(
                title = "Что даёт приложение",
                text = "Помогает лучше разбирать речь в транспорте и кафе, снижает раздражающие шумы и делает звук более комфортным в течение дня.",
                icon = Icons.Outlined.Tune
            )
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFF2F2F2),
                modifier = Modifier.size(52.dp)
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF111111)
                    )
                }
            }

            Spacer(modifier = Modifier.size(14.dp))

            Column {
                Text(
                    text = title,
                    color = Color(0xFF111111),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = text,
                    color = Color(0xFF6B6B6B)
                )
            }
        }
    }
}
