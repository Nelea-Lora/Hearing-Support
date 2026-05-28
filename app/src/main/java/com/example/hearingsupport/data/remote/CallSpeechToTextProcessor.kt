package com.example.hearingsupport.data.remote

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.hearingsupport.feature.audio.vosk.VoskAsrTextConsumer
import com.example.hearingsupport.feature.audio.vosk.VoskModelProvider
import com.example.hearingsupport.feature.audio.vosk.VoskRecognizerFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Singleton
class CallSpeechToTextProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val voskModelProvider: VoskModelProvider,
    private val voskRecognizerFactory: VoskRecognizerFactory
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()

    private val _transcriptionText = MutableStateFlow("")
    val transcriptionText: StateFlow<String> = _transcriptionText.asStateFlow()

    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var consumer: VoskAsrTextConsumer? = null
    private var startJob: Job? = null
    private var finalTextJob: Job? = null
    private var accumulatedText = ""
    private var scratchBuffer = ShortArray(0)
    private var hasLoggedFirstFrame = false

    fun start() {
        synchronized(lock) {
            if (consumer != null || startJob != null) return
        }

        if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            val message = "Нет разрешения RECORD_AUDIO для транскрипции звонка"
            Log.w(TAG, message)
            _error.value = message
            return
        }

        Log.d(TAG, "Starting call STT from Agora audio frames")
        Log.d(TAG, "Agora owns the microphone; call STT will not start a second AudioRecord")
        _error.value = null
        _transcriptionText.value = ""
        accumulatedText = ""

        startJob = scope.launch {
            try {
                val model = try {
                    voskModelProvider.getOrLoad()
                } catch (error: Throwable) {
                    val message = "Модель Vosk не найдена или не загружена"
                    Log.e(TAG, message, error)
                    _error.value = message
                    return@launch
                }

                val recognizer = voskRecognizerFactory.createTextRecognizer(model, SAMPLE_RATE)
                val newConsumer = VoskAsrTextConsumer(recognizer, scope).also { it.start() }

                synchronized(lock) {
                    consumer = newConsumer
                    hasLoggedFirstFrame = false
                }
                _isActive.value = true

                finalTextJob = launch {
                    newConsumer.finalText.collectLatest { final ->
                        if (final.isBlank()) return@collectLatest
                        accumulatedText = appendFinalText(accumulatedText, final)
                        _transcriptionText.value = accumulatedText
                        Log.d(TAG, "Final result: $final")
                    }
                }
            } catch (error: Throwable) {
                val message = error.message ?: "Не удалось запустить транскрипцию звонка"
                Log.e(TAG, "Failed to start call STT", error)
                _error.value = message
                stop()
            } finally {
                startJob = null
            }
        }
    }

    fun stop() {
        val hadActiveState = _isActive.value || consumer != null || startJob != null
        startJob?.cancel()
        startJob = null
        finalTextJob?.cancel()
        finalTextJob = null

        synchronized(lock) {
            consumer?.stop()
            consumer = null
            scratchBuffer = ShortArray(0)
            hasLoggedFirstFrame = false
        }

        _isActive.value = false
        if (hadActiveState) {
            Log.d(TAG, "Call STT stopped")
        }
    }

    fun onAgoraAudioFrame(
        samplesPerSec: Int,
        bytesPerSample: Int,
        channels: Int,
        samplesPerChannel: Int,
        buffer: ByteBuffer?
    ) {
        val activeConsumer = consumer ?: return
        if (buffer == null || bytesPerSample != PCM_16_BIT_BYTES) return

        val (sampleRate, normalizedSamplesPerChannel) =
            normalizeFrameShape(samplesPerSec, samplesPerChannel)
        if (sampleRate != SAMPLE_RATE) return

        val channelCount = channels.coerceAtLeast(1)
        val expectedSamples = channelCount * normalizedSamplesPerChannel
        if (expectedSamples <= 0) return

        val monoBuffer = synchronized(lock) {
            if (!hasLoggedFirstFrame) {
                Log.d(
                    TAG,
                    "Receiving Agora audio frames sampleRate=$sampleRate channels=$channels samplesPerChannel=$normalizedSamplesPerChannel"
                )
                hasLoggedFirstFrame = true
            }

            if (scratchBuffer.size < normalizedSamplesPerChannel) {
                scratchBuffer = ShortArray(normalizedSamplesPerChannel)
            }

            val frameBuffer = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            frameBuffer.rewind()
            val shortBuffer = frameBuffer.asShortBuffer()
            val availableSamples = minOf(expectedSamples, shortBuffer.remaining())
            if (availableSamples <= 0) {
                return@synchronized ShortArray(0)
            }

            if (channelCount == 1) {
                shortBuffer.get(scratchBuffer, 0, minOf(normalizedSamplesPerChannel, availableSamples))
            } else {
                var outputIndex = 0
                var inputIndex = 0
                while (
                    outputIndex < normalizedSamplesPerChannel &&
                    inputIndex + channelCount <= availableSamples
                ) {
                    var mixed = 0
                    repeat(channelCount) {
                        mixed += shortBuffer.get().toInt()
                    }
                    scratchBuffer[outputIndex] = (mixed / channelCount).toShort()
                    outputIndex += 1
                    inputIndex += channelCount
                }
            }

            scratchBuffer.copyOf(normalizedSamplesPerChannel)
        }

        if (monoBuffer.isEmpty()) return
        activeConsumer.onAudioBlock(monoBuffer, monoBuffer.size, sampleRate)
    }

    private fun appendFinalText(current: String, final: String): String {
        return if (current.isBlank()) final else "$current\n$final"
    }

    private fun normalizeFrameShape(
        sampleRate: Int,
        samplesPerChannel: Int
    ): Pair<Int, Int> {
        val sampleRateLooksInvalid = sampleRate !in VALID_SAMPLE_RATES
        val frameSizeLooksLikeSampleRate = samplesPerChannel in VALID_SAMPLE_RATES
        return if (sampleRateLooksInvalid && frameSizeLooksLikeSampleRate) {
            samplesPerChannel to sampleRate
        } else {
            sampleRate to samplesPerChannel
        }
    }

    private companion object {
        const val TAG = "CALL_STT"
        const val SAMPLE_RATE = 16000
        const val PCM_16_BIT_BYTES = 2
        val VALID_SAMPLE_RATES = setOf(8000, 16000, 32000, 44100, 48000)
    }
}
