package com.example.hearingsupport.feature.audio.realtime

data class KeywordAction(
    val keywordId: Long,
    val phrase: String,
    val gainDb: Float,
    val boostDurationMs: Long,
    val notifyMode: Int,
    val notifyVibrate: Boolean,
    val notifySoundUri: String?
)

data class KeywordDetection(
    val phrase: String,
    val confidence: Float?
)

interface KeywordActionProvider {
    fun resolveAction(detection: KeywordDetection): KeywordAction?
}

interface KeywordEventSink {
    fun onKeywordDetected(action: KeywordAction, confidence: Float?)
}