package com.example.hearingsupport.feature.audio.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun UploadProfileToggleButton(
    enabled: Boolean,
    isProfileOn: Boolean,
    onToggle: () -> Unit
) {
    Button(
        onClick = onToggle,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isProfileOn) Color(0xFF111111) else Color.White,
            contentColor = if (isProfileOn) Color.White else Color(0xFF111111),
            disabledContainerColor = Color(0xFF111111).copy(alpha = 0.25f),
            disabledContentColor = Color(0xFF111111).copy(alpha = 0.6f)
        )
    ) {
        Text(
            text = if (isProfileOn) "Профиль слуха включён" else "Профиль слуха выключен"
        )
    }
}