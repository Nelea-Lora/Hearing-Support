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
fun AppAwareActiveCallRoute(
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
                text = state.peerName.ifBlank { "ÐÐµÐ¸Ð·Ð²ÐµÑÑ‚Ð½Ñ‹Ð¹ ÐºÐ¾Ð½Ñ‚Ð°ÐºÑ‚" },
                fontSize = 28.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = when (state.status) {
                    CallStatus.IDLE -> "ÐžÐ¶Ð¸Ð´Ð°Ð½Ð¸Ðµ"
                    CallStatus.RINGING -> if (state.direction == CallDirection.INCOMING) "Ð’Ñ…Ð¾Ð´ÑÑ‰Ð¸Ð¹ Ð²Ñ‹Ð·Ð¾Ð²" else "Ð’Ñ‹Ð·Ð¾Ð²"
                    CallStatus.CONNECTING -> "ÐŸÐ¾Ð´ÐºÐ»ÑŽÑ‡ÐµÐ½Ð¸Ðµ"
                    CallStatus.CONNECTED -> "Ð Ð°Ð·Ð³Ð¾Ð²Ð¾Ñ€"
                    CallStatus.ENDED -> "Ð—Ð²Ð¾Ð½Ð¾Ðº Ð·Ð°Ð²ÐµÑ€ÑˆÑ‘Ð½"
                    CallStatus.ERROR -> state.error ?: "ÐžÑˆÐ¸Ð±ÐºÐ°"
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
                    Text("ÐŸÑ€Ð¸Ð½ÑÑ‚ÑŒ")
                }

                Button(onClick = { viewModel.hangUp() }) {
                    Text("ÐžÑ‚ÐºÐ»Ð¾Ð½Ð¸Ñ‚ÑŒ")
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
                            if (state.isMicEnabled) "ÐœÐ¸ÐºÑ€Ð¾Ñ„Ð¾Ð½ Ð²ÐºÐ»" else "ÐœÐ¸ÐºÑ€Ð¾Ñ„Ð¾Ð½ Ð²Ñ‹ÐºÐ»"
                        )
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
                                !state.hasHearingProfile -> "ÐŸÑ€Ð¾Ñ„Ð¸Ð»ÑŒ Ð½ÐµÐ´Ð¾ÑÑ‚ÑƒÐ¿ÐµÐ½"
                                state.isAudioProcessingEnabled -> "ÐŸÑ€Ð¾Ñ„Ð¸Ð»ÑŒ Ð²ÐºÐ»"
                                else -> "ÐŸÑ€Ð¾Ñ„Ð¸Ð»ÑŒ Ð²Ñ‹ÐºÐ»"
                            }
                        )
                    }
                }

                Button(onClick = { viewModel.hangUp() }) {
                    Text("Ð—Ð°Ð²ÐµÑ€ÑˆÐ¸Ñ‚ÑŒ")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
