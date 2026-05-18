package com.example.hearingsupport.feature.audio.realtime.engine

import android.util.Log
import com.example.hearingsupport.domain.repository.SafeListeningLevel
import com.example.hearingsupport.domain.repository.SafeListeningRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.sqrt

class SafeListeningConsumer(
    private val repository: SafeListeningRepository,
    private val scope: CoroutineScope
) : AudioBlockConsumer {
    private var accumulatedSamples = 0L
    private var accumulatedSquares = 0.0

    override fun onAudioBlock(buffer: ShortArray, size: Int, sampleRate: Int) {
        if (size <= 0 || sampleRate <= 0) return

        for (i in 0 until size) {
            val sample = buffer[i].toDouble()
            accumulatedSquares += sample * sample
        }
        accumulatedSamples += size.toLong()

        val fullSeconds = accumulatedSamples / sampleRate
        if (fullSeconds <= 0L) return

        val rms = sqrt(accumulatedSquares / accumulatedSamples.toDouble())
        val estimatedDbA = estimateDbA(rms)
        val level = levelFor(estimatedDbA)
        Log.d("SafeListening", "audio buffer received for safety analysis")
        Log.d("SafeListening", "estimatedDbA=$estimatedDbA")
        Log.d(
            "SafeListening",
            "updateListeningStats dbA=$estimatedDbA durationMs=${fullSeconds * 1000L}"
        )

        accumulatedSamples = 0L
        accumulatedSquares = 0.0

        scope.launch {
            repository.recordListening(level, fullSeconds, estimatedDbA)
            Log.d(
                "SafeListening",
                "safe listening state saved=level=$level seconds=$fullSeconds dbA=$estimatedDbA"
            )
        }
    }

    fun stop() {
    }

    private fun estimateDbA(rms: Double): Float {
        if (rms <= 0.0) return 0f

        val dbFs = 20.0 * log10(rms / Short.MAX_VALUE.toDouble())
        return (FULL_SCALE_ESTIMATED_DBA + dbFs)
            .coerceIn(0.0, FULL_SCALE_ESTIMATED_DBA)
            .toFloat()
    }

    private fun levelFor(estimatedDbA: Float): SafeListeningLevel? {
        return when {
            estimatedDbA >= 95f -> SafeListeningLevel.Db100
            estimatedDbA >= 85f -> SafeListeningLevel.Db90
            estimatedDbA >= 75f -> SafeListeningLevel.Db80
            else -> null
        }
    }

    private companion object {
        const val FULL_SCALE_ESTIMATED_DBA = 100.0
    }
}
