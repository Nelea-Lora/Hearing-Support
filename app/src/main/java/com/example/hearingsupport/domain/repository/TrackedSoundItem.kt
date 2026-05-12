package com.example.hearingsupport.domain.repository

data class TrackedSoundItem(
    val id: Long,
    val userId: Long,
    val soundLabel: String,
    val isEnabled: Boolean,
    val notifyMode: Int,
    val gainDb: Float
)
