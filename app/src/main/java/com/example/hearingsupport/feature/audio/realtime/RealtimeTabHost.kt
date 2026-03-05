package com.example.hearingsupport.feature.audio.realtime

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.hearingsupport.feature.audio.AudioProcessingViewModel
import com.example.hearingsupport.feature.audio.ui.RealtimeTab

@Composable
fun RealtimeTabHost(
    vm: AudioProcessingViewModel
) {
    val context = LocalContext.current
    val isRealtimeOn by vm.isRealtimeOn.collectAsState()
    val isFilterOn by vm.isRealtimeFilterOn.collectAsState()
    val userProfile by vm.userProfile.collectAsState()

    fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.setRealtimeOn(true)
    }

    fun toggleRealtime() {
        if (isRealtimeOn) vm.setRealtimeOn(false)
        else {
            if (hasMicPermission()) vm.setRealtimeOn(true)
            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    RealtimeTab(
        isRealtimeOn = isRealtimeOn,
        onToggle = { toggleRealtime() },
        isFilterOn = isFilterOn,
        onFilterToggle = { vm.toggleRealtimeFilter() },
        filterEnabled = userProfile.isNotEmpty()
    )
}