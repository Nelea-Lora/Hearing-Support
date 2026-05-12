package com.example.hearingsupport.feature.call

import androidx.compose.material3.MaterialTheme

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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun LocalizedActiveCallRoute(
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
                text = state.peerName.ifBlank { UNKNOWN_CONTACT },
                fontSize = 28.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = when (state.status) {
                    CallStatus.IDLE -> WAITING
                    CallStatus.RINGING -> if (state.direction == CallDirection.INCOMING) INCOMING_CALL else OUTGOING_CALL
                    CallStatus.CONNECTING -> CONNECTING
                    CallStatus.CONNECTED -> IN_CALL
                    CallStatus.ENDED -> CALL_ENDED
                    CallStatus.ERROR -> state.error ?: ERROR_TEXT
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
                    Text(ACCEPT)
                }

                Button(onClick = { viewModel.hangUp() }) {
                    Text(REJECT)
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
                        Text(if (state.isMicEnabled) MIC_ON else MIC_OFF)
                    }

                    Button(
                        onClick = { viewModel.toggleAudioProcessing() },
                        enabled = state.hasHearingProfile,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(
                            when {
                                !state.hasHearingProfile -> PROFILE_UNAVAILABLE
                                state.isAudioProcessingEnabled -> PROFILE_ON
                                else -> PROFILE_OFF
                            }
                        )
                    }
                }

                Button(onClick = { viewModel.hangUp() }) {
                    Text(END_CALL)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private const val UNKNOWN_CONTACT = "\u041d\u0435\u0438\u0437\u0432\u0435\u0441\u0442\u043d\u044b\u0439 \u043a\u043e\u043d\u0442\u0430\u043a\u0442"
private const val WAITING = "\u041e\u0436\u0438\u0434\u0430\u043d\u0438\u0435"
private const val INCOMING_CALL = "\u0412\u0445\u043e\u0434\u044f\u0449\u0438\u0439 \u0432\u044b\u0437\u043e\u0432"
private const val OUTGOING_CALL = "\u0412\u044b\u0437\u043e\u0432"
private const val CONNECTING = "\u041f\u043e\u0434\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0435"
private const val IN_CALL = "\u0420\u0430\u0437\u0433\u043e\u0432\u043e\u0440"
private const val CALL_ENDED = "\u0417\u0432\u043e\u043d\u043e\u043a \u0437\u0430\u0432\u0435\u0440\u0448\u0451\u043d"
private const val ERROR_TEXT = "\u041e\u0448\u0438\u0431\u043a\u0430"
private const val ACCEPT = "\u041f\u0440\u0438\u043d\u044f\u0442\u044c"
private const val REJECT = "\u041e\u0442\u043a\u043b\u043e\u043d\u0438\u0442\u044c"
private const val MIC_ON = "\u041c\u0438\u043a\u0440\u043e\u0444\u043e\u043d \u0432\u043a\u043b"
private const val MIC_OFF = "\u041c\u0438\u043a\u0440\u043e\u0444\u043e\u043d \u0432\u044b\u043a\u043b"
private const val PROFILE_UNAVAILABLE = "\u041f\u0440\u043e\u0444\u0438\u043b\u044c \u043d\u0435\u0434\u043e\u0441\u0442\u0443\u043f\u0435\u043d"
private const val PROFILE_ON = "\u041f\u0440\u043e\u0444\u0438\u043b\u044c \u0432\u043a\u043b"
private const val PROFILE_OFF = "\u041f\u0440\u043e\u0444\u0438\u043b\u044c \u0432\u044b\u043a\u043b"
private const val END_CALL = "\u0417\u0430\u0432\u0435\u0440\u0448\u0438\u0442\u044c"
