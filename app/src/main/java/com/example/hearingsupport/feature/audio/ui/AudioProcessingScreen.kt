package com.example.hearingsupport.feature.audio.ui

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
    onOpenWordSettings: () -> Unit
) {
    val vm: AudioProcessingViewModel = hiltViewModel()
    var tab by rememberSaveable { mutableStateOf(AudioTab.Upload) }
    val scroll = rememberScrollState()

    MainScreen(
        title = "Аудиообработка",
        onOpenDrawer = onOpenDrawer,
        titleFontSize = 22.sp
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
                    onLeft = { tab = AudioTab.Upload },
                    onRight = { tab = AudioTab.Realtime }
                )

                if (tab == AudioTab.Upload) {
                    UploadTabHost(vm)
                } else {
                    RealtimeTabHost(
                        vm = vm,
                        onOpenHearingTest = onOpenHearingTest,
                        onOpenWordSettings = onOpenWordSettings
                    )
                }
            }
        }
    }
}