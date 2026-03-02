package com.example.hearingsupport.feature.audio.realtime

import com.example.hearingsupport.domain.repository.KeywordItem
import com.example.hearingsupport.domain.repository.KeywordRepository
import com.example.hearingsupport.feature.audio.vosk.VoskModelProvider
import com.example.hearingsupport.feature.audio.vosk.VoskRecognizerFactory
import org.vosk.Recognizer

class KeywordPipeline(
    private val userIdProvider: () -> Long,
    private val keywordRepository: KeywordRepository,
    private val modelProvider: VoskModelProvider,
    private val recognizerFactory: VoskRecognizerFactory,
    private val notifications: NotificationDispatcher,
    private val booster: Booster
) {
    private var consumer: VoskKeywordGrammarConsumer? = null
    private var recognizer: Recognizer? = null

    suspend fun start(engine: RealtimeAudioEngine, sampleRate: Int) {
        if (consumer != null) return

        notifications.ensureChannels()

        val userId = userIdProvider()
        val enabled = keywordRepository.getEnabled(userId)

        val phrases = enabled
            .asSequence()
            .filter { it.enabled }
            .map { normalize(it.phrase) }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()

        if (phrases.isEmpty()) return

        val model = modelProvider.getOrLoad()
        val rec = recognizerFactory.createKeywordRecognizer(model, sampleRate, phrases)
        recognizer = rec

        val actionProvider = ActionProviderFromDomain(enabled)
        val sink = KeywordEventSinkImpl(booster, notifications)

        consumer = VoskKeywordGrammarConsumer(rec, actionProvider, sink).also {
            it.start()
            engine.addConsumer(it)
        }
    }

    fun stop(engine: RealtimeAudioEngine) {
        consumer?.let {
            engine.removeConsumer(it)
            it.stop()
        }
        consumer = null
        recognizer?.let { runCatching { it.reset() } }
        recognizer = null
    }

    private fun normalize(s: String): String {
        return s.trim().lowercase().replace('ё', 'е')
    }

    private class ActionProviderFromDomain(items: List<KeywordItem>) : KeywordActionProvider {
        private val map = items
            .filter { it.enabled }
            .associateBy { normalize(it.phrase) }

        override fun resolveAction(detection: KeywordDetection): KeywordAction? {
            val e = map[normalize(detection.phrase)] ?: return null
            return KeywordAction(
                keywordId = e.id,
                phrase = e.phrase,
                gainDb = e.gainDb,
                boostDurationMs = e.boostDurationMs,
                notifyMode = e.notifyMode,
                notifyVibrate = e.notifyVibrate,
                notifySoundUri = e.notifySoundUri
            )
        }

        private fun normalize(s: String): String {
            return s.trim().lowercase().replace('ё', 'е')
        }
    }
}