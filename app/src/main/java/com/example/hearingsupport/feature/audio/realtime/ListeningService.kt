package com.example.hearingsupport.feature.audio.realtime

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.hearingsupport.domain.repository.HearingEqBand
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.KeywordRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.feature.audio.ui.EqBandUi
import com.example.hearingsupport.feature.audio.ui.EqController
import com.example.hearingsupport.feature.audio.keyword.KeywordEventSinkImpl
import com.example.hearingsupport.feature.audio.keyword.NotificationDispatcher
import com.example.hearingsupport.feature.audio.keyword.ServiceActions
import com.example.hearingsupport.feature.audio.model.KeywordAction
import com.example.hearingsupport.feature.audio.model.KeywordActionProvider
import com.example.hearingsupport.feature.audio.model.KeywordDetection
import com.example.hearingsupport.feature.audio.realtime.engine.Booster
import com.example.hearingsupport.feature.audio.realtime.engine.RealtimeAudioEngine
import com.example.hearingsupport.feature.audio.vosk.VoskKeywordGrammarConsumer
import com.example.hearingsupport.feature.audio.vosk.VoskModelProvider
import com.example.hearingsupport.feature.audio.vosk.VoskRecognizerFactory
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ListeningService : Service() {

    @Inject lateinit var keywordRepository: KeywordRepository
    @Inject lateinit var sessionRepository: SessionRepository
    @Inject lateinit var voskModelProvider: VoskModelProvider
    @Inject lateinit var voskRecognizerFactory: VoskRecognizerFactory
    @Inject lateinit var profileRepository: HearingProfileRepository

    private var engine: RealtimeAudioEngine? = null
    private var keywordConsumer: VoskKeywordGrammarConsumer? = null
    private var booster: Booster? = null
    private var notifications: NotificationDispatcher? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var kwEnabled: Boolean = false
    private var filterEnabled: Boolean = true
    private var cachedProfile: List<EqBandUi> = emptyList()

    private fun toUi(items: List<HearingEqBand>): List<EqBandUi> {
        return items.map {
            EqBandUi(
                it.frequencyHz,
                it.boostDb)
        }
    }

    override fun onCreate() {
        super.onCreate()

        val nm = getSystemService(android.app.NotificationManager::class.java)
        nm.createNotificationChannel(
            android.app.NotificationChannel("listening", "Listening", android.app.NotificationManager.IMPORTANCE_LOW)
        )
        startForeground(
            1,
            NotificationCompat.Builder(this, "listening")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Listening")
                .setContentText("Microphone is active")
                .setOngoing(true)
                .build()
        )

        notifications = NotificationDispatcher(this).also { it.ensureChannels() }

        val eqController = EqController()
        engine = RealtimeAudioEngine(eqController)

        booster = Booster { mult ->
            engine?.setGainMultiplier(mult)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ServiceActions.ACTION_START -> startAll()
            ServiceActions.ACTION_STOP -> {
                stopAll()
                stopSelf()
            }
            ServiceActions.ACTION_SET_KW_ENABLED -> {
                val enabled = intent.getBooleanExtra(ServiceActions.EXTRA_KW_ENABLED, false)
                kwEnabled = enabled
                if (enabled) startKeywords() else stopKeywords()
            }
            ServiceActions.ACTION_SET_FILTER_ENABLED -> {
                val enabled = intent.getBooleanExtra(ServiceActions.EXTRA_FILTER_ENABLED, true)
                filterEnabled = enabled

                serviceScope.launch {
                    if (filterEnabled && cachedProfile.isEmpty()) {
                        val userId = sessionRepository.currentUserId.first() ?: return@launch
                        val domainProfile = profileRepository.getProfile(userId)
                        cachedProfile = toUi(domainProfile)
                    }
                    engine?.applyEq(if (filterEnabled) cachedProfile else emptyList())
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopKeywords()
        serviceScope.cancel()
        engine?.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startKeywords() {
        if (keywordConsumer != null) return
        val engineRef = engine ?: return
        val boosterRef = booster ?: return
        val notificationsRef = notifications ?: return
        kwEnabled = true

        serviceScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch
            val enabled = keywordRepository.getEnabled(userId)

            val phrases = enabled
                .asSequence()
                .filter { it.enabled }
                .map { it.phrase.trim().lowercase().replace('ё', 'е') }
                .filter { it.isNotBlank() }
                .distinct()
                .toList()

            if (phrases.isEmpty()) return@launch

            val model = voskModelProvider.getOrLoad()
            val recognizer = voskRecognizerFactory.createKeywordRecognizer(model, 16000, phrases)
            val actionProvider = ActionProviderFromDomain(enabled)
            val sink = KeywordEventSinkImpl(boosterRef, notificationsRef)

            keywordConsumer = VoskKeywordGrammarConsumer(recognizer, actionProvider, sink).also {
                it.start()
                engineRef.addConsumer(it)
            }
        }
    }

    private fun stopKeywords() {
        keywordConsumer?.let {
            engine?.removeConsumer(it)
            it.stop()
        }
        keywordConsumer = null
    }
    private fun startAll() {
        val engineRef = engine ?: return

        serviceScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch

            val domainProfile = profileRepository.getProfile(userId)
            val uiProfile = toUi(domainProfile)
            cachedProfile = uiProfile

            try {
                engineRef.start(if (filterEnabled) cachedProfile else emptyList())
            } catch (_: SecurityException) {
                stopSelf()
                return@launch
            }

            if (kwEnabled) startKeywords()
        }
    }

    private fun stopAll() {
        stopKeywords()
        booster?.stop()
        engine?.stop()
    }

    private class ActionProviderFromDomain(
        items: List<com.example.hearingsupport.domain.repository.KeywordItem>
    ) : KeywordActionProvider {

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