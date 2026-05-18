package com.example.hearingsupport.domain.repository

import kotlinx.coroutines.flow.Flow

data class SafeListeningStats(
    val weekStartMillis: Long,
    val listeningSeconds80: Long,
    val listeningSeconds90: Long,
    val listeningSeconds100: Long,
    val lastEstimatedDbA: Float?
) {
    val hasListeningData: Boolean
        get() = lastEstimatedDbA != null ||
            listeningSeconds80 > 0L ||
            listeningSeconds90 > 0L ||
            listeningSeconds100 > 0L
}

enum class SafeListeningLevel {
    Db80,
    Db90,
    Db100
}

interface SafeListeningRepository {
    val stats: Flow<SafeListeningStats>

    suspend fun recordListening(level: SafeListeningLevel?, seconds: Long, estimatedDbA: Float)
}
