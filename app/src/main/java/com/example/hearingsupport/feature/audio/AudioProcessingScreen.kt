package com.example.hearingsupport.feature.audio

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.hearingsupport.ui.shell.MainScreen
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.hearingsupport.feature.audio.helpers.UploadTab
import com.example.hearingsupport.feature.audio.helpers.RealtimeTab
import com.example.hearingsupport.feature.audio.helpers.SegmentedTabs
import com.example.hearingsupport.feature.audio.realtime.RealtimeAudioEngine

private enum class AudioTab { Upload, Realtime }

private enum class EqPreset { Off, Muffled, Bright, User }

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun AudioProcessingScreen(
    onOpenDrawer: () -> Unit,
    vm: AudioProfileViewModel
) {
    val userProfile by vm.profile.collectAsState()
    var tab by rememberSaveable { mutableStateOf(AudioTab.Upload) }

    var selectedUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFileLabel by rememberSaveable { mutableStateOf<String?>(null) }

    var isProcessing by rememberSaveable { mutableStateOf(false) }
    var isRealtimeOn by rememberSaveable { mutableStateOf(false) }
    var isRealtimeFilterOn by rememberSaveable { mutableStateOf(true) }

    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }

    val eqController = remember { EqController() }
    val realtimeEngine = remember { RealtimeAudioEngine(eqController) }
    var selectedIsVideo by rememberSaveable { mutableStateOf(false) }

    var lastSessionId by rememberSaveable { mutableIntStateOf(0) }
    var eqPreset by rememberSaveable { mutableStateOf(EqPreset.Off) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isRealtimeOn = granted
    }

    fun profileForPreset(p: EqPreset): List<EqBandUi> = when (p) {
        EqPreset.Off -> emptyList()
        EqPreset.Muffled -> listOf(EqBandUi(250, 12), EqBandUi(8000, -12))
        EqPreset.Bright -> listOf(EqBandUi(250, -12), EqBandUi(8000, 12))
        EqPreset.User -> userProfile
    }

    fun realtimeProfile(): List<EqBandUi> =
        if (isRealtimeFilterOn) profileForPreset(eqPreset) else emptyList()

    fun applyPreset(p: EqPreset) {
        eqPreset = p
        if (lastSessionId != 0) eqController.apply(profileForPreset(p))
    }

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    fun toggleRealtime() {
        if (isRealtimeOn) {
            isRealtimeOn = false
        } else {
            if (hasMicPermission()) isRealtimeOn = true
            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                lastSessionId = audioSessionId
                if (audioSessionId != 0) {
                    eqController.attach(audioSessionId)
                    eqController.apply(profileForPreset(eqPreset))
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
    DisposableEffect(isRealtimeOn) {
        if (isRealtimeOn && hasMicPermission()) {
            try {
                realtimeEngine.start(realtimeProfile())
            } catch (_: SecurityException) {
                isRealtimeOn = false
                realtimeEngine.stop()
            }
        } else {
            realtimeEngine.stop()
        }
        onDispose { realtimeEngine.stop() }
    }
    DisposableEffect(isRealtimeFilterOn, isRealtimeOn) {
        if (isRealtimeOn) {
            realtimeEngine.applyEq(realtimeProfile())
        }
        onDispose { }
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

    val scroll = rememberScrollState()

    MainScreen(
        title = "Аудиообработка",
        onOpenDrawer = onOpenDrawer
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF6F6F6))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 18.dp)
                    .padding(top = 14.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SegmentedTabs(
                    left = "Загрузка файлов",
                    right = "Реальное время",
                    isLeftSelected = tab == AudioTab.Upload,
                    onLeft = {
                        tab = AudioTab.Upload
                        isRealtimeOn = false
                    },
                    onRight = {
                        tab = AudioTab.Realtime
                        isProcessing = false
                    }
                )

                Text(
                    text = "EQ bands: ${eqPreset}, sessionId: $lastSessionId",
                    color = Color(0xFF6B6B6B),
                    style = MaterialTheme.typography.bodyMedium
                )

                if (tab == AudioTab.Upload) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { applyPreset(EqPreset.Off) },
                                enabled = lastSessionId != 0,
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = RoundedCornerShape(28.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White)
                            ) { Text("EQ Off") }

                            Button(
                                onClick = { applyPreset(EqPreset.Muffled) },
                                enabled = lastSessionId != 0,
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = RoundedCornerShape(28.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White)
                            ) { Text("Глухо") }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { applyPreset(EqPreset.Bright) },
                                enabled = lastSessionId != 0,
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = RoundedCornerShape(28.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White)
                            ) { Text("Ярко") }

                            Button(
                                onClick = { applyPreset(EqPreset.User) },
                                enabled = lastSessionId != 0 && userProfile.isNotEmpty(),
                                modifier = Modifier.weight(1f).height(56.dp),
                                shape = RoundedCornerShape(28.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White)
                            ) { Text("Мой тест") }
                        }
                    }
                }

                if (tab == AudioTab.Upload) {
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
                                    eqController.apply(profileForPreset(eqPreset))
                                    player.play()
                                    isProcessing = true
                                }
                            }
                        }
                    )
                } else {
                    RealtimeTab(
                        isRealtimeOn = isRealtimeOn,
                        onToggle = { toggleRealtime() },
                        isFilterOn = isRealtimeFilterOn,
                        onFilterToggle = { isRealtimeFilterOn = !isRealtimeFilterOn },
                        filterEnabled = userProfile.isNotEmpty()
                    )
                }
            }
        }
    }
}
