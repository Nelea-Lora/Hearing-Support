package com.example.hearingsupport.feature.audio.vosk

import com.example.hearingsupport.feature.audio.realtime.engine.AudioBlockConsumer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.vosk.Recognizer

class VoskAsrTextConsumer(
    private val recognizer: Recognizer,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) : AudioBlockConsumer {
    private val ch = Channel<ShortArray>(capacity = Channel.Factory.BUFFERED)
    private var job: Job? = null

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()
    private val _finalText = MutableStateFlow("")
    val finalText: StateFlow<String> = _finalText.asStateFlow()

    fun start() {
        if (job != null) return
        job = scope.launch {
            for (buf in ch) {
                val ok = recognizer.acceptWaveForm(buf, buf.size)
                if (!ok) {
                    val p = recognizer.partialResult ?: ""
                    _partialText.value = extractPartial(p)
                } else {
                    val r = recognizer.result ?: ""
                    val final = extractText(r)
                    if (final.isNotBlank()) {
                        _finalText.value = final
                        _partialText.value = ""
                    }
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        _partialText.value = ""
        _finalText.value = ""
        runCatching { recognizer.reset() }
    }

    override fun onAudioBlock(buffer: ShortArray, size: Int, sampleRate: Int) {
        val copy = ShortArray(size)
        System.arraycopy(buffer, 0, copy, 0, size)
        ch.trySend(copy)
    }

    private fun extractPartial(json: String): String {
        return runCatching {
            val o = JSONObject(json)
            o.optString("partial", "")
        }.getOrDefault("")
    }

    private fun extractText(json: String): String {
        return runCatching {
            val o = JSONObject(json)
            o.optString("text", "")
        }.getOrDefault("")
    }
}
