package com.example.hearingsupport.feature.audio.upload

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.hearingsupport.feature.audio.EqPreset

@Composable
fun UploadEqButtons(
    lastSessionId: Int,
    onPreset: (EqPreset) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = { onPreset(EqPreset.Off) },
            enabled = lastSessionId != 0,
            modifier = Modifier.weight(1f).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White)
        ) { Text("EQ Off") }

        Button(
            onClick = { onPreset(EqPreset.Muffled) },
            enabled = lastSessionId != 0,
            modifier = Modifier.weight(1f).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White)
        ) { Text("Глухо") }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = { onPreset(EqPreset.Bright) },
            enabled = lastSessionId != 0,
            modifier = Modifier.weight(1f).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White)
        ) { Text("Ярко") }

        Button(
            onClick = { onPreset(EqPreset.User) },
            enabled = lastSessionId != 0,
            modifier = Modifier.weight(1f).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White)
        ) { Text("Мой тест") }
    }
}