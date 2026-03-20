package com.example.hearingsupport.feature.audio.realtime

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.hearingsupport.domain.repository.HearingEqBand
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.KeywordItem
import com.example.hearingsupport.domain.repository.KeywordRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.SituationRepository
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ListeningService : Service() {

    @Inject lateinit var keywordRepository: KeywordRepository
    @Inject lateinit var sessionRepository: SessionRepository
    @Inject lateinit var voskModelProvider: VoskModelProvider
    @Inject lateinit var voskRecognizerFactory: VoskRecognizerFactory
    @Inject lateinit var profileRepository: HearingProfileRepository
    @Inject lateinit var situationRepository: SituationRepository
    @Inject lateinit var realtimeServiceState: RealtimeServiceState

    private var situationObserverJob: Job? = null
    private var engine: RealtimeAudioEngine? = null
    private var keywordConsumer: VoskKeywordGrammarConsumer? = null
    private var booster: Booster? = null
    private var notifications: NotificationDispatcher? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var kwEnabled: Boolean = true
    private var filterEnabled: Boolean = true
    private var cachedProfile: List<EqBandUi> = emptyList()
    private var keywordObserverJob: Job? = null
    private var keywordRestartJob: Job? = null
    private var cachedKeywordItems: List<KeywordItem> = emptyList()
    private var situationVolume: Float = 1f
    private var keywordBoostMultiplier: Float = 1f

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
            keywordBoostMultiplier = mult
            applyOutputGain()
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
                if (enabled) {
                    restartKeywords(cachedKeywordItems)
                } else {
                    stopKeywords()
                }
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
            ServiceActions.ACTION_SET_SITUATION_VOLUME -> {
                val volume = intent.getFloatExtra(ServiceActions.EXTRA_SITUATION_VOLUME, 1f)
                situationVolume = volume.coerceAtLeast(0f)
                applyOutputGain()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        realtimeServiceState.setRunning(false)
        stopKeywords()
        serviceScope.cancel()
        engine?.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopKeywordConsumer() {
        val current = keywordConsumer ?: return
        engine?.removeConsumer(current)
        current.stop()
        keywordConsumer = null
    }

    private fun stopKeywords() {
        keywordRestartJob?.cancel()
        keywordRestartJob = null
        stopKeywordConsumer()
    }
    private fun startAll() {
        val engineRef = engine ?: return

        serviceScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: run {
                realtimeServiceState.setRunning(false)
                return@launch
            }

            val domainProfile = profileRepository.getProfile(userId)
            val uiProfile = toUi(domainProfile)
            cachedProfile = uiProfile

            startSituationObserver(userId)

            try {
                engineRef.start(if (filterEnabled) cachedProfile else emptyList())
                realtimeServiceState.setRunning(true)
                applyOutputGain()
            } catch (_: SecurityException) {
                realtimeServiceState.setRunning(false)
                stopSelf()
                return@launch
            }

            startKeywordObserver()

            if (kwEnabled) {
                restartKeywords(cachedKeywordItems)
            }
        }
    }

    private fun stopAll() {
        realtimeServiceState.setRunning(false)
        keywordObserverJob?.cancel()
        keywordObserverJob = null
        situationObserverJob?.cancel()
        situationObserverJob = null
        stopKeywords()
        booster?.stop()
        keywordBoostMultiplier = 1f
        situationVolume = 1f
        engine?.stop()
    }

    private class ActionProviderFromDomain(
        items: List<KeywordItem>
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

    private fun normalizeKeywordItems(source: List<KeywordItem>): List<KeywordItem> {
        return source
            .asSequence()
            .filter { it.enabled }
            .map {
                it.copy(
                    phrase = it.phrase.trim().lowercase().replace('ё', 'е')
                )
            }
            .filter { it.phrase.isNotBlank() }
            .distinctBy { it.phrase }
            .toList()
    }

    private fun restartKeywords(items: List<KeywordItem>) {
        keywordRestartJob?.cancel()
        keywordRestartJob = serviceScope.launch {
            stopKeywordConsumer()

            if (!kwEnabled) return@launch
            if (items.isEmpty()) return@launch

            val engineRef = engine ?: return@launch
            val boosterRef = booster ?: return@launch
            val notificationsRef = notifications ?: return@launch

            val phrases = items.map { it.phrase }
            if (phrases.isEmpty()) return@launch

            try {
                val model = voskModelProvider.getOrLoad()
                val recognizer = voskRecognizerFactory.createKeywordRecognizer(model, 16000, phrases)
                val actionProvider = ActionProviderFromDomain(items)
                val sink = KeywordEventSinkImpl(boosterRef, notificationsRef)

                keywordConsumer = VoskKeywordGrammarConsumer(recognizer, actionProvider, sink).also {
                    it.start()
                    engineRef.addConsumer(it)
                }
            } catch (e: Throwable) {
                Log.e("ListeningService", "Failed to start keyword recognition", e)
            }
        }
    }

    private fun startKeywordObserver() {
        if (keywordObserverJob != null) return

        keywordObserverJob = serviceScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch

            combine(
                keywordRepository.observe(userId),
                situationRepository.observeActive(userId).map { it?.id }.distinctUntilChanged()
            ) { keywords, activeSituationId ->
                keywords.filter { item ->
                    item.situationId == null || item.situationId == activeSituationId
                }
            }
                .map { normalizeKeywordItems(it) }
                .distinctUntilChanged()
                .collectLatest { updated ->
                    cachedKeywordItems = updated

                    if (!kwEnabled) {
                        stopKeywords()
                        return@collectLatest
                    }

                    restartKeywords(updated)
                }
        }
    }
    private fun applyOutputGain() {
        val total = (situationVolume * keywordBoostMultiplier).coerceAtLeast(0f)
        Log.d(
            "ListeningService",
            "applyOutputGain situation=$situationVolume keyword=$keywordBoostMultiplier total=$total"
        )
        engine?.setGainMultiplier(total)
    }

    private fun startSituationObserver(userId: Long) {
        if (situationObserverJob != null) return

        situationObserverJob = serviceScope.launch {
            situationRepository.observeActive(userId)
                .distinctUntilChanged()
                .collectLatest { active ->
                    situationVolume = active?.volume ?: 1f
                    Log.d("ListeningService", "active situation=${active?.title} volume=$situationVolume")
                    applyOutputGain()
                }
        }
    }
}