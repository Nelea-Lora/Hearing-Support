package com.example.hearingsupport.feature.call

import androidx.compose.material3.MaterialTheme

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

        Spacer(modifier = Modifier.height(28.dp))

        CallSpeechToTextBlock(
            text = state.transcriptionText,
            isActive = state.isTranscriptionActive,
            error = state.transcriptionError,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .weight(1f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (state.direction == CallDirection.INCOMING && state.status == CallStatus.RINGING) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallIconButton(
                    icon = Icons.Outlined.Call,
                    contentDescription = ACCEPT,
                    onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )

                CallIconButton(
                    icon = Icons.Outlined.CallEnd,
                    contentDescription = REJECT,
                    onClick = { viewModel.hangUp() },
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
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
                    CallIconButton(
                        icon = if (state.isMicEnabled) Icons.Outlined.Mic else Icons.Outlined.MicOff,
                        contentDescription = if (state.isMicEnabled) MIC_ON else MIC_OFF,
                        onClick = { viewModel.toggleMic() },
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )

                    CallIconButton(
                        icon = Icons.Outlined.CallEnd,
                        contentDescription = END_CALL,
                        onClick = { viewModel.hangUp() },
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        AudioProfileControl(
            enabled = state.hasHearingProfile,
            active = state.isAudioProcessingEnabled,
            onClick = { viewModel.toggleAudioProcessing() },
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun CallIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(72.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun CallSpeechToTextBlock(
    text: String,
    isActive: Boolean,
    error: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (isActive) SPEECH_TO_TEXT_TITLE else SPEECH_TO_TEXT_WAITING_TITLE,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = error ?: text.ifBlank { SPEECH_TO_TEXT_PLACEHOLDER },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (error != null) {
                        MaterialTheme.colorScheme.error
                    } else if (text.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun AudioProfileControl(
    enabled: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (active) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = when {
                    !enabled -> PROFILE_UNAVAILABLE
                    active -> PROFILE_ON
                    else -> PROFILE_OFF
                },
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center
            )
        }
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
private const val SPEECH_TO_TEXT_TITLE =
    "\u0420\u0435\u0447\u044c \u0432 \u0442\u0435\u043a\u0441\u0442"
private const val SPEECH_TO_TEXT_WAITING_TITLE =
    "\u0420\u0435\u0447\u044c \u0432 \u0442\u0435\u043a\u0441\u0442"
private const val SPEECH_TO_TEXT_PLACEHOLDER =
    "\u0420\u0430\u0441\u043f\u043e\u0437\u043d\u0430\u043d\u043d\u044b\u0439 \u0442\u0435\u043a\u0441\u0442 \u043f\u043e\u044f\u0432\u0438\u0442\u0441\u044f \u0437\u0434\u0435\u0441\u044c"
