package com.example.hearingsupport.feature.audio.ui

import androidx.compose.material3.MaterialTheme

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
            containerColor = if (isProfileOn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
            contentColor = if (isProfileOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    ) {
        Text(
            text = if (isProfileOn) "Профиль слуха включён" else "Профиль слуха выключен"
        )
    }
}