package com.example.hearingsupport.feature.audio.ui

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.hearingsupport.feature.audio.AudioProcessingViewModel
import com.example.hearingsupport.ui.shell.MainScreen

@Composable
fun AudioProcessingScreen(
    onOpenDrawer: () -> Unit,
    onOpenHearingTest: () -> Unit,
    onOpenWordSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit
) {
    val vm: AudioProcessingViewModel = hiltViewModel()
    var tab by rememberSaveable { mutableStateOf(AudioTab.Upload) }
    val scroll = rememberScrollState()

    MainScreen(
        title = SCREEN_TITLE,
        onOpenDrawer = onOpenDrawer,
        titleFontSize = 22.sp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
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
                    left = UPLOAD_TAB_TITLE,
                    right = REALTIME_TAB_TITLE,
                    isLeftSelected = tab == AudioTab.Upload,
                    onLeft = { tab = AudioTab.Upload },
                    onRight = { tab = AudioTab.Realtime }
                )

                if (tab == AudioTab.Upload) {
                    UploadTabHost(vm)
                } else {
                    RealtimeTabHost(
                        vm = vm,
                        onOpenHearingTest = onOpenHearingTest,
                        onOpenWordSettings = onOpenWordSettings,
                        onOpenSoundSettings = onOpenSoundSettings
                    )
                }
            }
        }
    }
}

private const val SCREEN_TITLE = "\u0410\u0443\u0434\u0438\u043e\u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0430"
private const val UPLOAD_TAB_TITLE = "\u0417\u0430\u0433\u0440\u0443\u0437\u043a\u0430 \u0444\u0430\u0439\u043b\u043e\u0432"
private const val REALTIME_TAB_TITLE =
    "\u0420\u0435\u0430\u043b\u044c\u043d\u043e\u0435 \u0432\u0440\u0435\u043c\u044f"
