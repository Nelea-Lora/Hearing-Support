package com.example.hearingsupport.feature.audio.upload

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.hearingsupport.feature.audio.AudioProcessingViewModel
import com.example.hearingsupport.feature.audio.EqController
import com.example.hearingsupport.feature.audio.EqPreset
import com.example.hearingsupport.feature.audio.ui.UploadTab

@OptIn(UnstableApi::class)
@Composable
fun UploadTabHost(
    vm: AudioProcessingViewModel
) {
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    val eqController = remember { EqController() }

    var selectedUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFileLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedIsVideo by rememberSaveable { mutableStateOf(false) }
    var isProcessing by rememberSaveable { mutableStateOf(false) }
    var lastSessionId by rememberSaveable { mutableIntStateOf(0) }

    val userProfile by vm.userProfile.collectAsState()
    val preset by vm.uploadPreset.collectAsState()

    fun applyPresetToPlayer(p: EqPreset) {
        vm.setUploadPreset(p)
        if (lastSessionId != 0) {
            val profile = vm.profileForPreset(p, userProfile)
            eqController.apply(profile)
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                lastSessionId = audioSessionId
                if (audioSessionId != 0) {
                    eqController.attach(audioSessionId)
                    val profile = vm.profileForPreset(preset, userProfile)
                    eqController.apply(profile)
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            eqController.release()
            player.release()
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUriString = uri.toString()
            selectedFileLabel = uri.lastPathSegment ?: "media"
            val mime = context.contentResolver.getType(uri)
            selectedIsVideo = mime?.startsWith("video/") == true
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            player.pause()
            isProcessing = false
        }
    }

    UploadTab(
        selectedFileLabel = selectedFileLabel,
        isProcessing = isProcessing,
        isVideo = selectedIsVideo,
        player = player,
        onPickClick = { picker.launch(arrayOf("audio/*", "video/*")) },
        onStartStop = {
            if (selectedUriString != null) {
                if (isProcessing) {
                    player.pause()
                    player.seekTo(0)
                    isProcessing = false
                } else {
                    val profile = vm.profileForPreset(preset, userProfile)
                    eqController.apply(profile)
                    player.play()
                    isProcessing = true
                }
            }
        }
    )

    UploadEqButtons(
        lastSessionId = lastSessionId,
        onPreset = { applyPresetToPlayer(it) }
    )
}