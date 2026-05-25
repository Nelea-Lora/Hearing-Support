package com.example.hearingsupport.feature.audio.realtime

import android.app.Service
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.hearingsupport.domain.repository.HearingEqBand
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.KeywordItem
import com.example.hearingsupport.domain.repository.KeywordRepository
import com.example.hearingsupport.domain.repository.SafeListeningRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.SituationRepository
import com.example.hearingsupport.domain.repository.TrackedSoundItem
import com.example.hearingsupport.domain.repository.TrackedSoundRepository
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
import com.example.hearingsupport.feature.audio.realtime.engine.SafeListeningConsumer
import com.example.hearingsupport.feature.audio.vosk.VoskAsrTextConsumer
import com.example.hearingsupport.feature.audio.vosk.VoskKeywordGrammarConsumer
import com.example.hearingsupport.feature.audio.vosk.VoskModelProvider
import com.example.hearingsupport.feature.audio.vosk.VoskRecognizerFactory
import com.example.hearingsupport.feature.audio.yamnet.TrackedSoundEventSinkImpl
import com.example.hearingsupport.feature.audio.yamnet.YamnetClassifier
import com.example.hearingsupport.feature.audio.yamnet.YamnetPrediction
import com.example.hearingsupport.feature.audio.yamnet.YamnetSoundCatalog
import com.example.hearingsupport.feature.audio.yamnet.YamnetSoundConsumer
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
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
    @Inject lateinit var trackedSoundRepository: TrackedSoundRepository
    @Inject lateinit var sessionRepository: SessionRepository
    @Inject lateinit var voskModelProvider: VoskModelProvider
    @Inject lateinit var voskRecognizerFactory: VoskRecognizerFactory
    @Inject lateinit var yamnetClassifier: YamnetClassifier
    @Inject lateinit var profileRepository: HearingProfileRepository
    @Inject lateinit var situationRepository: SituationRepository
    @Inject lateinit var realtimeServiceState: RealtimeServiceState
    @Inject lateinit var safeListeningRepository: SafeListeningRepository
    @Inject lateinit var headphonesMonitor: HeadphonesMonitor

    private var situationObserverJob: Job? = null
    private var engine: RealtimeAudioEngine? = null
    private var safeListeningConsumer: SafeListeningConsumer? = null
    private var keywordConsumer: VoskKeywordGrammarConsumer? = null
    private var speechToTextConsumer: VoskAsrTextConsumer? = null
    private var trackedSoundConsumer: YamnetSoundConsumer? = null
    private var booster: Booster? = null
    private var notifications: NotificationDispatcher? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var kwEnabled: Boolean = true
    private var speechToTextEnabled: Boolean = false
    private var filterEnabled: Boolean = true
    private var cachedProfile: List<EqBandUi> = emptyList()
    private var keywordObserverJob: Job? = null
    private var keywordRestartJob: Job? = null
    private var trackedSoundObserverJob: Job? = null
    private var trackedSoundRestartJob: Job? = null
    private var speechToTextStartJob: Job? = null
    private var speechToTextStateJob: Job? = null
    private var audioManager: AudioManager? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var cachedKeywordItems: List<KeywordItem> = emptyList()
    private var cachedTrackedSounds: List<TrackedSoundItem> = emptyList()
    private var situationVolume: Float = 1f
    private var keywordBoostMultiplier: Float = 1f
    private val lastTrackedSoundAtMs = mutableMapOf<Long, Long>()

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
        registerAudioDeviceCallback()

        val eqController = EqController()
        engine = RealtimeAudioEngine(eqController)
        safeListeningConsumer = SafeListeningConsumer(safeListeningRepository, serviceScope).also {
            engine?.addOutputConsumer(it)
            Log.d("SafeListening", "SafeListeningConsumer attached to output audio chain")
        }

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

            ServiceActions.ACTION_SET_SPEECH_TO_TEXT_ENABLED -> {
                val enabled = intent.getBooleanExtra(
                    ServiceActions.EXTRA_SPEECH_TO_TEXT_ENABLED,
                    false
                )
                speechToTextEnabled = enabled

                if (enabled) {
                    startSpeechToText()
                } else {
                    stopSpeechToText()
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
        unregisterAudioDeviceCallback()
        stopKeywords()
        stopTrackedSounds()
        stopSpeechToText()
        safeListeningConsumer?.stop()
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

    private fun stopSpeechToTextConsumer() {
        speechToTextStartJob?.cancel()
        speechToTextStartJob = null
        speechToTextStateJob?.cancel()
        speechToTextStateJob = null

        val current = speechToTextConsumer ?: return
        engine?.removeConsumer(current)
        current.stop()
        speechToTextConsumer = null
    }

    private fun stopSpeechToText() {
        speechToTextEnabled = false
        stopSpeechToTextConsumer()
        realtimeServiceState.resetSpeechToText()
    }

    private fun stopTrackedSoundConsumer() {
        val current = trackedSoundConsumer ?: return
        engine?.removeConsumer(current)
        current.stop()
        trackedSoundConsumer = null
    }

    private fun stopTrackedSounds() {
        trackedSoundRestartJob?.cancel()
        trackedSoundRestartJob = null
        stopTrackedSoundConsumer()
    }

    private fun startAll() {
        val engineRef = engine ?: return

        serviceScope.launch {
            if (!headphonesMonitor.hasHeadphonesConnected()) {
                realtimeServiceState.setRunning(false)
                realtimeServiceState.showMessage(HEADPHONES_REQUIRED_MESSAGE)
                stopSelf()
                return@launch
            }

            val userId = sessionRepository.currentUserId.first() ?: run {
                realtimeServiceState.setRunning(false)
                return@launch
            }

            val domainProfile = profileRepository.getProfile(userId)
            val uiProfile = toUi(domainProfile)
            cachedProfile = uiProfile
            if (cachedProfile.isEmpty()) {
                filterEnabled = false
            }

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
            startTrackedSoundObserver()

            if (kwEnabled) {
                restartKeywords(cachedKeywordItems)
            }

            restartTrackedSounds(cachedTrackedSounds)

            if (speechToTextEnabled) {
                startSpeechToText()
            }
        }
    }

    private fun stopAll() {
        realtimeServiceState.setRunning(false)
        keywordObserverJob?.cancel()
        keywordObserverJob = null
        trackedSoundObserverJob?.cancel()
        trackedSoundObserverJob = null
        situationObserverJob?.cancel()
        situationObserverJob = null
        stopKeywords()
        stopTrackedSounds()
        stopSpeechToText()
        booster?.stop()
        keywordBoostMultiplier = 1f
        situationVolume = 1f
        lastTrackedSoundAtMs.clear()
        safeListeningConsumer?.stop()
        engine?.stop()
    }

    private fun registerAudioDeviceCallback() {
        val manager = getSystemService(AudioManager::class.java)
        audioManager = manager
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                handleAudioDevicesChanged()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                handleAudioDevicesChanged()
            }
        }
        audioDeviceCallback = callback
        manager.registerAudioDeviceCallback(callback, null)
    }

    private fun unregisterAudioDeviceCallback() {
        val manager = audioManager ?: return
        val callback = audioDeviceCallback ?: return
        manager.unregisterAudioDeviceCallback(callback)
        audioDeviceCallback = null
        audioManager = null
    }

    private fun handleAudioDevicesChanged() {
        if (!realtimeServiceState.isRunning.value) return
        if (hasHeadphonesConnected()) return

        realtimeServiceState.showMessage(HEADPHONES_DISCONNECTED_MESSAGE)
        stopAll()
        stopSelf()
    }

    private fun hasHeadphonesConnected(): Boolean {
        val manager = audioManager ?: return headphonesMonitor.hasHeadphonesConnected()
        return manager
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .any { it.isHeadphonesOutput() }
    }

    private fun AudioDeviceInfo.isHeadphonesOutput(): Boolean {
        return when (type) {
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_USB_HEADSET -> true
            else -> {
                val isHearingAid = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    type == AudioDeviceInfo.TYPE_HEARING_AID
                val isBleHeadset = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    type == AudioDeviceInfo.TYPE_BLE_HEADSET
                isHearingAid || isBleHeadset
            }
        }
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

    private fun normalizeTrackedSounds(source: List<TrackedSoundItem>): List<TrackedSoundItem> {
        return source
            .asSequence()
            .filter { it.isEnabled }
            .filter { YamnetSoundCatalog.findByStoredLabel(it.soundLabel) != null }
            .distinctBy { it.soundLabel }
            .toList()
    }

    private fun restartTrackedSounds(items: List<TrackedSoundItem>) {
        trackedSoundRestartJob?.cancel()
        trackedSoundRestartJob = serviceScope.launch {
            stopTrackedSoundConsumer()

            if (items.isEmpty()) return@launch

            val engineRef = engine ?: return@launch
            val notificationsRef = notifications ?: return@launch
            val boosterRef = booster ?: return@launch
            val sink = TrackedSoundEventSinkImpl(boosterRef, notificationsRef)

            trackedSoundConsumer = YamnetSoundConsumer(
                classifier = yamnetClassifier,
                onPredictions = { predictions ->
                    handleTrackedSoundPredictions(items, predictions, sink)
                }
            ).also { consumer ->
                consumer.start()
                engineRef.addConsumer(consumer)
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

    private fun startTrackedSoundObserver() {
        if (trackedSoundObserverJob != null) return

        trackedSoundObserverJob = serviceScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch

            trackedSoundRepository.observe(userId)
                .map { normalizeTrackedSounds(it) }
                .distinctUntilChanged()
                .collectLatest { updated ->
                    cachedTrackedSounds = updated
                    restartTrackedSounds(updated)
                }
        }
    }

    private fun handleTrackedSoundPredictions(
        selectedSounds: List<TrackedSoundItem>,
        predictions: List<YamnetPrediction>,
        sink: TrackedSoundEventSinkImpl
    ) {
        if (selectedSounds.isEmpty() || predictions.isEmpty()) {
            return
        }

        val scoresByLabel = predictions.associate { it.label to it.score }
        val now = System.currentTimeMillis()

        selectedSounds.forEach { item ->
            val metadata = YamnetSoundCatalog.findByStoredLabel(item.soundLabel) ?: return@forEach
            val bestScore = metadata.matchLabels.maxOfOrNull { label ->
                scoresByLabel[label] ?: 0f
            } ?: 0f

            if (bestScore < metadata.scoreThreshold) {
                return@forEach
            }

            if (isTrackedSoundOnCooldown(item.id, now)) {
                return@forEach
            }

            lastTrackedSoundAtMs[item.id] = now
            sink.onSoundDetected(item, metadata)
        }
    }

    private fun isTrackedSoundOnCooldown(soundId: Long, now: Long): Boolean {
        val lastSeen = lastTrackedSoundAtMs[soundId] ?: return false
        return now - lastSeen < TRACKED_SOUND_COOLDOWN_MS
    }

    private fun startSpeechToText() {
        if (!speechToTextEnabled) return
        if (speechToTextConsumer != null) return
        if (speechToTextStartJob != null) return

        val engineRef = engine ?: return
        realtimeServiceState.setSpeechToTextEnabled(true)
        realtimeServiceState.clearSpeechToTextResults()

        speechToTextStartJob = serviceScope.launch {
            try {
                val model = voskModelProvider.getOrLoad()
                if (!speechToTextEnabled) return@launch
                val recognizer = voskRecognizerFactory.createTextRecognizer(model, 16000)

                speechToTextConsumer = VoskAsrTextConsumer(recognizer).also { consumer ->
                    consumer.start()
                    engineRef.addConsumer(consumer)

                    speechToTextStateJob = launch {
                        launch {
                            consumer.partialText.collectLatest { partial ->
                                realtimeServiceState.setSpeechToTextPartial(partial)
                            }
                        }
                        launch {
                            consumer.finalText.collectLatest { final ->
                                if (final.isNotBlank()) {
                                    realtimeServiceState.setSpeechToTextFinal(final)
                                }
                            }
                        }
                    }
                }
            } catch (_: CancellationException) {
            } catch (e: Throwable) {
                speechToTextEnabled = false
                realtimeServiceState.resetSpeechToText()
                Log.e("ListeningService", "Failed to start speech-to-text recognition", e)
            } finally {
                speechToTextStartJob = null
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

    private companion object {
        const val TRACKED_SOUND_COOLDOWN_MS = 6_000L
        const val HEADPHONES_REQUIRED_MESSAGE =
            "Подключите наушники, чтобы включить обработку звука в реальном времени."
        const val HEADPHONES_DISCONNECTED_MESSAGE =
            "Наушники отключены. Обработка звука в реальном времени остановлена."
    }
}
