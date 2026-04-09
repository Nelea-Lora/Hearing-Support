package com.example.hearingsupport.feature.call

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun ActiveCallRoute(
    viewModel: ActiveCallViewModel = hiltViewModel(),
    onBackAfterEnd: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.acceptIncoming()
        }
    }

    LaunchedEffect(state.status) {
        if (state.status == CallStatus.ENDED) {
            onBackAfterEnd()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.peerName.ifBlank { "Неизвестный контакт" },
                fontSize = 28.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = when (state.status) {
                    CallStatus.IDLE -> "Ожидание"
                    CallStatus.RINGING -> if (state.direction == CallDirection.INCOMING) "Входящий вызов" else "Вызов"
                    CallStatus.CONNECTING -> "Подключение"
                    CallStatus.CONNECTED -> "Разговор"
                    CallStatus.ENDED -> "Звонок завершён"
                    CallStatus.ERROR -> state.error ?: "Ошибка"
                },
                fontSize = 18.sp
            )
        }

        if (state.direction == CallDirection.INCOMING && state.status == CallStatus.RINGING) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                    Text("Принять")
                }

                Button(onClick = { viewModel.hangUp() }) {
                    Text("Отклонить")
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { viewModel.toggleMic() }) {
                        Text(
                            if (state.isMicEnabled) "Микрофон вкл" else "Микрофон выкл"
                        )
                    }

                    Button(onClick = { viewModel.toggleAudioProcessing() }) {
                        Text(
                            if (state.isAudioProcessingEnabled) "Профиль вкл" else "Профиль выкл"
                        )
                    }
                }

                Button(onClick = { viewModel.hangUp() }) {
                    Text("Завершить")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
