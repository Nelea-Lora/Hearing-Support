package com.example.hearingsupport.feature.audio.realtime.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.pow

class Booster(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default),
    private val onGainMultiplierChanged: (Float) -> Unit
) {
    private val token = AtomicInteger(0)
    private var job: Job? = null

    fun boost(gainDb: Float, durationMs: Long) {
        val current = token.incrementAndGet()
        job?.cancel()
        onGainMultiplierChanged(dbToLinear(gainDb))

        job = scope.launch {
            delay(durationMs)
            if (token.get() == current) onGainMultiplierChanged(1f)
        }
    }

    fun stop() {
        token.incrementAndGet()
        job?.cancel()
        job = null
        onGainMultiplierChanged(1f)
        scope.cancel()
    }

    private fun dbToLinear(db: Float): Float {
        return 10f.pow(db / 20f)
    }
}