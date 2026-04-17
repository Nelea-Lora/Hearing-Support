package com.example.hearingsupport.feature.audio.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hearingsupport.feature.audio.AudioProcessingViewModel

@Composable
fun RealtimeTabHost(
    vm: AudioProcessingViewModel,
    onOpenHearingTest: () -> Unit,
    onOpenWordSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit
) {
    val context = LocalContext.current
    val isRealtimeOn by vm.isRealtimeOn.collectAsStateWithLifecycle()
    val isSpeechToTextOn by vm.isSpeechToTextOn.collectAsStateWithLifecycle()
    val speechToTextPartial by vm.speechToTextPartial.collectAsStateWithLifecycle()
    val speechToTextFinal by vm.speechToTextFinal.collectAsStateWithLifecycle()
    val isFilterOn by vm.isRealtimeFilterOn.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val hasHearingTestResult by vm.hasHearingTestResult.collectAsStateWithLifecycle()

    fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.setRealtimeOn(true)
    }

    fun toggleRealtime() {
        if (!hasHearingTestResult) return

        if (isRealtimeOn) {
            vm.setRealtimeOn(false)
        } else {
            if (hasMicPermission()) {
                vm.setRealtimeOn(true)
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    RealtimeTab(
        isRealtimeOn = isRealtimeOn,
        onToggle = { toggleRealtime() },
        isSpeechToTextOn = isSpeechToTextOn,
        speechToTextPartial = speechToTextPartial,
        speechToTextFinal = speechToTextFinal,
        onSpeechToTextToggle = { vm.toggleSpeechToText() },
        isFilterOn = isFilterOn,
        onFilterToggle = { vm.toggleRealtimeFilter() },
        filterEnabled = userProfile.isNotEmpty(),
        hasHearingTestResult = hasHearingTestResult,
        onOpenHearingTest = onOpenHearingTest,
        onOpenWordSettings = onOpenWordSettings,
        onOpenSoundSettings = onOpenSoundSettings
    )
}
