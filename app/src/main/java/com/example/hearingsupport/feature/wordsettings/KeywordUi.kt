package com.example.hearingsupport.feature.wordsettings

data class KeywordUi(
    val id: Long,
    val phrase: String,
    val enabled: Boolean,
    val gainDb: Float,
    val boostDurationMs: Long,
    val notifyMode: Int,
    val notifyVibrate: Boolean,
    val situationId: Long?,
    val createdAt: Long
)