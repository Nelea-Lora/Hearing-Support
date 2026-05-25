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
import androidx.compose.material.icons.outlined.Headphones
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
    isSpeechToTextOn: Boolean,
    speechToTextPartial: String,
    speechToTextFinal: String,
    onSpeechToTextToggle: () -> Unit,
    isFilterOn: Boolean,
    onFilterToggle: () -> Unit,
    filterEnabled: Boolean,
    hasHearingTestResult: Boolean,
    isHeadphonesConnected: Boolean,
    onOpenHearingTest: () -> Unit,
    onOpenWordSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onPrimary,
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
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = REALTIME_TITLE,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!isRealtimeOn) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = if (isHeadphonesConnected) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Headphones,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isHeadphonesConnected) HEADPHONES_HINT_TITLE else HEADPHONES_REQUIRED_TITLE,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isHeadphonesConnected) HEADPHONES_HINT_TEXT else HEADPHONES_REQUIRED_TEXT,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            val infinite = rememberInfiniteTransition(label = "mic")
            val glow by infinite.animateFloat(
                initialValue = 0.75f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "glow"
            )

            Surface(
                color = if (isHeadphonesConnected || isRealtimeOn) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.clickable(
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
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(64.dp)
                            .alpha(if (isRealtimeOn) glow else 1f)
                    )
                }
            }

            Text(
                text = if (isRealtimeOn) STOP_HINT_TEXT else START_HINT_TEXT,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )

            if (!hasHearingTestResult) {
                Text(
                    text = HEARING_TEST_RECOMMENDED_TEXT,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    Text(OPEN_HEARING_TEST_TEXT)
                }
            }

            Button(
                onClick = onFilterToggle,
                enabled = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFilterOn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                    contentColor = if (isFilterOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            ) {
                Text(if (isFilterOn) FILTER_ENABLED_TEXT else FILTER_DISABLED_TEXT)
            }

            if (!filterEnabled) {
                Text(
                    text = FILTER_REQUIRES_TEST_TEXT,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp)
                )
            }

            OutlinedButton(
                onClick = onOpenWordSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(OPEN_WORD_SETTINGS_TEXT)
            }

            OutlinedButton(
                onClick = onOpenSoundSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(OPEN_SOUND_SETTINGS_TEXT)
            }

            Button(
                onClick = onSpeechToTextToggle,
                enabled = isRealtimeOn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSpeechToTextOn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                    contentColor = if (isSpeechToTextOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    if (isSpeechToTextOn) {
                        STOP_SPEECH_TO_TEXT_TEXT
                    } else {
                        START_SPEECH_TO_TEXT_TEXT
                    }
                )
            }

            Text(
                text = if (isRealtimeOn) {
                    SPEECH_TO_TEXT_RUNNING_HINT_TEXT
                } else {
                    SPEECH_TO_TEXT_DISABLED_HINT_TEXT
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = SPEECH_TO_TEXT_RESULT_TITLE,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    SpeechToTextResultField(
                        label = SPEECH_TO_TEXT_PARTIAL_LABEL,
                        text = speechToTextPartial,
                        placeholder = SPEECH_TO_TEXT_PARTIAL_PLACEHOLDER
                    )

                    SpeechToTextResultField(
                        label = SPEECH_TO_TEXT_FINAL_LABEL,
                        text = speechToTextFinal,
                        placeholder = SPEECH_TO_TEXT_FINAL_PLACEHOLDER
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeechToTextResultField(
    label: String,
    text: String,
    placeholder: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.onPrimary
        ) {
            Text(
                text = text.ifBlank { placeholder },
                color = if (text.isBlank()) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

private const val REALTIME_TITLE =
    "\u0420\u0435\u0436\u0438\u043c \u0440\u0435\u0430\u043b\u044c\u043d\u043e\u0433\u043e \u0432\u0440\u0435\u043c\u0435\u043d\u0438"
private const val HEADPHONES_HINT_TITLE =
    "\u0418\u0441\u043f\u043e\u043b\u044c\u0437\u0443\u0439\u0442\u0435 \u043d\u0430\u0443\u0448\u043d\u0438\u043a\u0438"
private const val HEADPHONES_HINT_TEXT =
    "\u0414\u043b\u044f \u043a\u043e\u0440\u0440\u0435\u043a\u0442\u043d\u043e\u0439 \u0440\u0430\u0431\u043e\u0442\u044b \u043d\u0430\u0434\u0435\u043d\u044c\u0442\u0435 \u043d\u0430\u0443\u0448\u043d\u0438\u043a\u0438 \u043f\u0435\u0440\u0435\u0434 \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0435\u043c \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0438 \u0437\u0432\u0443\u043a\u0430."
private const val HEADPHONES_REQUIRED_TITLE =
    "\u041d\u0430\u0443\u0448\u043d\u0438\u043a\u0438 \u043d\u0435 \u043f\u043e\u0434\u043a\u043b\u044e\u0447\u0435\u043d\u044b"
private const val HEADPHONES_REQUIRED_TEXT =
    "\u041f\u043e\u0434\u043a\u043b\u044e\u0447\u0438\u0442\u0435 \u043d\u0430\u0443\u0448\u043d\u0438\u043a\u0438, \u0447\u0442\u043e\u0431\u044b \u0432\u043a\u043b\u044e\u0447\u0438\u0442\u044c \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0443 \u0437\u0432\u0443\u043a\u0430 \u0432 \u0440\u0435\u0430\u043b\u044c\u043d\u043e\u043c \u0432\u0440\u0435\u043c\u0435\u043d\u0438."
private const val STOP_HINT_TEXT =
    "\u041d\u0430\u0436\u043c\u0438\u0442\u0435 \u043d\u0430 \u0437\u043d\u0430\u0447\u043e\u043a \u043c\u0438\u043a\u0440\u043e\u0444\u043e\u043d\u0430, \u0447\u0442\u043e\u0431\u044b \u043e\u0441\u0442\u0430\u043d\u043e\u0432\u0438\u0442\u044c \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0443."
private const val START_HINT_TEXT =
    "\u041d\u0430\u0436\u043c\u0438\u0442\u0435 \u043d\u0430 \u0437\u043d\u0430\u0447\u043e\u043a \u043c\u0438\u043a\u0440\u043e\u0444\u043e\u043d\u0430, \u0447\u0442\u043e\u0431\u044b \u043d\u0430\u0447\u0430\u0442\u044c \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0443."
private const val HEARING_TEST_RECOMMENDED_TEXT =
    "\u0414\u043b\u044f \u043f\u0435\u0440\u0441\u043e\u043d\u0430\u043b\u0438\u0437\u0438\u0440\u043e\u0432\u0430\u043d\u043d\u043e\u0439 \u043d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0438 \u0436\u0435\u043b\u0430\u0442\u0435\u043b\u044c\u043d\u043e \u043f\u0440\u043e\u0439\u0442\u0438 \u0442\u0435\u0441\u0442 \u0441\u043b\u0443\u0445\u0430. \u0411\u0430\u0437\u043e\u0432\u0430\u044f \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0430, \u0434\u0435\u0442\u0435\u043a\u0446\u0438\u044f \u0441\u043b\u043e\u0432, \u0437\u0432\u0443\u043a\u043e\u0432 \u0438 \u043f\u0435\u0440\u0435\u0432\u043e\u0434 \u0440\u0435\u0447\u0438 \u0432 \u0442\u0435\u043a\u0441\u0442 \u0434\u043e\u0441\u0442\u0443\u043f\u043d\u044b."
private const val OPEN_HEARING_TEST_TEXT =
    "\u041f\u0435\u0440\u0435\u0439\u0442\u0438 \u043a \u0442\u0435\u0441\u0442\u0443 \u0441\u043b\u0443\u0445\u0430"
private const val FILTER_ENABLED_TEXT =
    "\u041f\u0440\u043e\u0444\u0438\u043b\u044c \u0441\u043b\u0443\u0445\u0430 \u0432\u043a\u043b\u044e\u0447\u0451\u043d"
private const val FILTER_DISABLED_TEXT =
    "\u041f\u0440\u043e\u0444\u0438\u043b\u044c \u0441\u043b\u0443\u0445\u0430 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d"
private const val FILTER_REQUIRES_TEST_TEXT =
    "\u0414\u043b\u044f \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u044f \u0438\u043d\u0434\u0438\u0432\u0438\u0434\u0443\u0430\u043b\u044c\u043d\u043e\u0439 \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0438 \u0437\u0432\u0443\u043a\u0430 \u043d\u0435\u043e\u0431\u0445\u043e\u0434\u0438\u043c\u043e \u043f\u0440\u043e\u0439\u0442\u0438 \u0442\u0435\u0441\u0442 \u0441\u043b\u0443\u0445\u0430."
private const val OPEN_WORD_SETTINGS_TEXT =
    "\u041f\u0435\u0440\u0435\u0439\u0442\u0438 \u043a \u043d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0435 \u0441\u043b\u043e\u0432"
private const val OPEN_SOUND_SETTINGS_TEXT =
    "\u041f\u0435\u0440\u0435\u0439\u0442\u0438 \u043a \u043d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0435 \u0437\u0432\u0443\u043a\u043e\u0432"
private const val START_SPEECH_TO_TEXT_TEXT =
    "\u0412\u043a\u043b\u044e\u0447\u0438\u0442\u044c \u0440\u0430\u0441\u043f\u043e\u0437\u043d\u0430\u0432\u0430\u043d\u0438\u0435 \u0440\u0435\u0447\u0438"
private const val STOP_SPEECH_TO_TEXT_TEXT =
    "\u041e\u0441\u0442\u0430\u043d\u043e\u0432\u0438\u0442\u044c \u0440\u0430\u0441\u043f\u043e\u0437\u043d\u0430\u0432\u0430\u043d\u0438\u0435 \u0440\u0435\u0447\u0438"
private const val SPEECH_TO_TEXT_RUNNING_HINT_TEXT =
    "\u0420\u0430\u0441\u043f\u043e\u0437\u043d\u0430\u0432\u0430\u043d\u0438\u0435 \u0440\u0435\u0447\u0438 \u0438\u0441\u043f\u043e\u043b\u044c\u0437\u0443\u0435\u0442 \u0442\u043e\u0442 \u0436\u0435 \u0430\u0443\u0434\u0438\u043e\u043f\u043e\u0442\u043e\u043a, \u0447\u0442\u043e \u0438 \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0430 \u0432 \u0440\u0435\u0430\u043b\u044c\u043d\u043e\u043c \u0432\u0440\u0435\u043c\u0435\u043d\u0438."
private const val SPEECH_TO_TEXT_DISABLED_HINT_TEXT =
    "\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u043a\u043b\u044e\u0447\u0438\u0442\u0435 \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0443 \u0432 \u0440\u0435\u0430\u043b\u044c\u043d\u043e\u043c \u0432\u0440\u0435\u043c\u0435\u043d\u0438, \u0447\u0442\u043e\u0431\u044b \u0437\u0430\u043f\u0443\u0441\u0442\u0438\u0442\u044c \u043f\u0435\u0440\u0435\u0432\u043e\u0434 \u0440\u0435\u0447\u0438 \u0432 \u0442\u0435\u043a\u0441\u0442."
private const val SPEECH_TO_TEXT_RESULT_TITLE =
    "\u041f\u0435\u0440\u0435\u0432\u043e\u0434 \u0440\u0435\u0447\u0438 \u0432 \u0442\u0435\u043a\u0441\u0442"
private const val SPEECH_TO_TEXT_PARTIAL_LABEL =
    "\u0422\u0435\u043a\u0443\u0449\u0438\u0439 \u0444\u0440\u0430\u0433\u043c\u0435\u043d\u0442"
private const val SPEECH_TO_TEXT_FINAL_LABEL =
    "\u041f\u043e\u0441\u043b\u0435\u0434\u043d\u044f\u044f \u0444\u0438\u043d\u0430\u043b\u044c\u043d\u0430\u044f \u0444\u0440\u0430\u0437\u0430"
private const val SPEECH_TO_TEXT_PARTIAL_PLACEHOLDER =
    "\u0427\u0430\u0441\u0442\u0438\u0447\u043d\u044b\u0439 \u0440\u0435\u0437\u0443\u043b\u044c\u0442\u0430\u0442 \u043f\u043e\u044f\u0432\u0438\u0442\u0441\u044f \u0437\u0434\u0435\u0441\u044c \u043f\u043e\u0441\u043b\u0435 \u043d\u0430\u0447\u0430\u043b\u0430 \u0440\u0435\u0447\u0438."
private const val SPEECH_TO_TEXT_FINAL_PLACEHOLDER =
    "\u0424\u0438\u043d\u0430\u043b\u044c\u043d\u0430\u044f \u0444\u0440\u0430\u0437\u0430 \u043f\u043e\u044f\u0432\u0438\u0442\u0441\u044f \u043f\u043e\u0441\u043b\u0435 \u0437\u0430\u0432\u0435\u0440\u0448\u0435\u043d\u0438\u044f \u0447\u0430\u0441\u0442\u0438 \u0440\u0435\u0447\u0438."
