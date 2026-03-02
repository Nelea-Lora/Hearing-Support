package com.example.hearingsupport.domain.repository

data class KeywordItem(
    val id: Long,
    val userId: Long,
    val phrase: String,
    val enabled: Boolean,
    val sensitivity: Int,
    val gainDb: Float,
    val boostDurationMs: Long,
    val notifyMode: Int,
    val notifyVibrate: Boolean,
    val notifySoundUri: String?,
    val createdAt: Long,
    val updatedAt: Long
)