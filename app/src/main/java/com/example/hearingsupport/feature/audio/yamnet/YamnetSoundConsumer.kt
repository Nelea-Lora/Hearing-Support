package com.example.hearingsupport.feature.audio.yamnet

import com.example.hearingsupport.feature.audio.realtime.engine.AudioBlockConsumer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

class YamnetSoundConsumer(
    private val classifier: YamnetClassifier,
    private val onPredictions: (List<YamnetPrediction>) -> Unit,
    private val windowSizeSamples: Int = 15_600,
    private val hopSizeSamples: Int = 7_800,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) : AudioBlockConsumer {
    private val channel = Channel<ShortArray>(capacity = Channel.Factory.BUFFERED)
    private val ringBuffer = FloatArray(windowSizeSamples)
    private var writeIndex = 0
    private var totalSamples = 0
    private var samplesSinceLastInference = 0
    private var hasRunInitialInference = false
    private var job: Job? = null

    fun start() {
        if (job != null) return

        job = scope.launch {
            for (buffer in channel) {
                processBuffer(buffer)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        writeIndex = 0
        totalSamples = 0
        samplesSinceLastInference = 0
        hasRunInitialInference = false
    }

    override fun onAudioBlock(buffer: ShortArray, size: Int, sampleRate: Int) {
        if (sampleRate != 16_000 || size <= 0) {
            return
        }

        val copy = ShortArray(size)
        System.arraycopy(buffer, 0, copy, 0, size)
        channel.trySend(copy)
    }

    private fun processBuffer(buffer: ShortArray) {
        for (sample in buffer) {
            ringBuffer[writeIndex] = sample / Short.MAX_VALUE.toFloat()
            writeIndex = (writeIndex + 1) % windowSizeSamples

            if (totalSamples < windowSizeSamples) {
                totalSamples++
            }

            if (totalSamples == windowSizeSamples && !hasRunInitialInference) {
                hasRunInitialInference = true
                onPredictions(classifier.classify(snapshotWindow()))
                continue
            }

            if (totalSamples >= windowSizeSamples) {
                samplesSinceLastInference++
                if (samplesSinceLastInference >= hopSizeSamples) {
                    samplesSinceLastInference = 0
                    onPredictions(classifier.classify(snapshotWindow()))
                }
            }
        }
    }

    private fun snapshotWindow(): FloatArray {
        val ordered = FloatArray(windowSizeSamples)
        val tailSize = windowSizeSamples - writeIndex

        System.arraycopy(ringBuffer, writeIndex, ordered, 0, tailSize)
        if (writeIndex > 0) {
            System.arraycopy(ringBuffer, 0, ordered, tailSize, writeIndex)
        }

        return ordered
    }
}
