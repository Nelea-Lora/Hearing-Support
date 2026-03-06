package com.example.hearingsupport.feature.audio.vosk

import com.example.hearingsupport.feature.audio.model.KeywordActionProvider
import com.example.hearingsupport.feature.audio.model.KeywordDetection
import com.example.hearingsupport.feature.audio.model.KeywordEventSink
import com.example.hearingsupport.feature.audio.realtime.engine.AudioBlockConsumer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.vosk.Recognizer

class VoskKeywordGrammarConsumer(
    private val recognizer: Recognizer,
    private val actionProvider: KeywordActionProvider,
    private val eventSink: KeywordEventSink,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) : AudioBlockConsumer {
    private val ch = Channel<ShortArray>(capacity = Channel.Factory.BUFFERED)
    private var job: Job? = null

    fun start() {
        if (job != null) return
        job = scope.launch {
            for (buf in ch) {
                val ok = recognizer.acceptWaveForm(buf, buf.size)
                if (ok) {
                    val json = recognizer.result ?: ""
                    val text = extractText(json)
                    val conf = extractConfidence(json)
                    if (text.isNotBlank()) {
                        val action = actionProvider.resolveAction(KeywordDetection(text, conf))
                        if (action != null) eventSink.onKeywordDetected(action, conf)
                    }
                } else {
                    val json = recognizer.partialResult ?: ""
                    val text = extractPartial(json)
                    val conf = extractPartialConfidence(json)
                    if (text.isNotBlank()) {
                        val action = actionProvider.resolveAction(KeywordDetection(text, conf))
                        if (action != null) eventSink.onKeywordDetected(action, conf)
                    }
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        runCatching { recognizer.reset() }
    }

    override fun onAudioBlock(buffer: ShortArray, size: Int, sampleRate: Int) {
        val copy = ShortArray(size)
        System.arraycopy(buffer, 0, copy, 0, size)
        ch.trySend(copy)
    }

    private fun extractText(json: String): String {
        return runCatching {
            val o = JSONObject(json)
            o.optString("text", "")
        }.getOrDefault("")
    }

    private fun extractConfidence(json: String): Float? {
        return runCatching {
            val o = JSONObject(json)
            val r = o.optJSONObject("result") ?: return@runCatching null
            null
        }.getOrDefault(null)
    }

    private fun extractPartial(json: String): String {
        return runCatching {
            val o = JSONObject(json)
            o.optString("partial", "")
        }.getOrDefault("")
    }

    private fun extractPartialConfidence(json: String): Float? {
        return runCatching { null }.getOrDefault(null)
    }
}