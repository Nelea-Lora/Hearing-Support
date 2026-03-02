package com.example.hearingsupport.feature.audio.realtime

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.hearingsupport.feature.audio.EqController

class ListeningService : Service() {
    private var engine: RealtimeAudioEngine? = null
    private var keywordConsumer: VoskKeywordGrammarConsumer? = null
    private var booster: Booster? = null
    private var notifications: NotificationDispatcher? = null
    private var kwEnabled: Boolean = false

    override fun onCreate() {
        super.onCreate()

        startForeground(
            1,
            NotificationCompat.Builder(this, "listening")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Listening")
                .setContentText("Microphone is active")
                .setOngoing(true)
                .build()
        )

        if (!hasRecordPermission()) {
            stopSelf()
            return
        }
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
            ServiceActions.ACTION_STOP -> stopAll()
            ServiceActions.ACTION_SET_KW_ENABLED -> {
                kwEnabled = intent.getBooleanExtra(ServiceActions.EXTRA_KW_ENABLED, false)
                if (kwEnabled) startKeywords() else stopKeywords()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopAll()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startAll() {
        if (!hasRecordPermission()) return
        try {
            engine?.start(emptyList())
        } catch (_: SecurityException) {
            stopSelf()
            return
        }
        if (kwEnabled) startKeywords()
    }

    private fun stopAll() {
        stopKeywords()
        booster?.stop()
        booster = null
        engine?.stop()
        engine = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun startKeywords() {
        if (keywordConsumer != null) return
        val actionProvider = createActionProvider()
        val sink = KeywordEventSinkImpl(booster ?: return, notifications ?: return)
        val recognizer = createKeywordRecognizer()
        keywordConsumer = VoskKeywordGrammarConsumer(recognizer, actionProvider, sink).also {
            it.start()
            engine?.addConsumer(it)
        }
    }

    private fun stopKeywords() {
        keywordConsumer?.let {
            engine?.removeConsumer(it)
            it.stop()
        }
        keywordConsumer = null
    }

    private fun hasRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    private fun createKeywordRecognizer(): org.vosk.Recognizer {
        throw IllegalStateException("Provide Vosk recognizer with grammar here")
    }

    private fun createActionProvider(): KeywordActionProvider {
        throw IllegalStateException("Provide KeywordActionProvider backed by Room here")
    }
}