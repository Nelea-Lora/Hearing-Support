package com.example.hearingsupport.feature.soundsettings

data class TrackedSoundUi(
    val id: Long,
    val soundLabel: String,
    val title: String,
    val description: String,
    val isAdded: Boolean,
    val isEnabled: Boolean,
    val notifyMode: Int,
    val gainDb: Float
)
