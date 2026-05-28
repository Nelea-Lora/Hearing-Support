package com.example.hearingsupport.data.remote

import android.content.Context
import android.util.Log
import com.example.hearingsupport.BuildConfig
import com.example.hearingsupport.domain.call.AgoraCallManager
import com.example.hearingsupport.feature.call.CallStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.IAudioFrameObserver
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import io.agora.rtc2.audio.AudioParams
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class DefaultAgoraCallManager @Inject constructor(
    @ApplicationContext context: Context,
    private val callPlaybackAudioProcessor: CallPlaybackAudioProcessor,
    private val callSpeechToTextProcessor: CallSpeechToTextProcessor
) : AgoraCallManager {

    private val appContext = context

    private val _connectionState = MutableStateFlow(CallStatus.IDLE)
    override val connectionState: StateFlow<CallStatus> = _connectionState.asStateFlow()
    override val isAudioProcessingEnabled: StateFlow<Boolean> = callPlaybackAudioProcessor.isEnabled
    override val transcriptionText: StateFlow<String> = callSpeechToTextProcessor.transcriptionText
    override val isTranscriptionActive: StateFlow<Boolean> = callSpeechToTextProcessor.isActive
    override val transcriptionError: StateFlow<String?> = callSpeechToTextProcessor.error
    private val _lastErrorMessage = MutableStateFlow<String?>(null)
    override val lastErrorMessage: StateFlow<String?> = _lastErrorMessage.asStateFlow()

    private var rtcEngine: RtcEngine? = null
    private var currentChannelName: String? = null
    private var audioFrameObserverRegistered = false
    @Volatile
    private var lastBeforeMixingFrameAtMs = 0L
    @Volatile
    private var hasLoggedBeforeMixingSource = false
    @Volatile
    private var hasLoggedPlaybackFallbackSource = false

    private val eventHandler = object : IRtcEngineEventHandler() {
        override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
            Log.d("AGORA_DEBUG", "onJoinChannelSuccess channel=$channel uid=$uid elapsed=$elapsed")
            clearError()
            _connectionState.value = CallStatus.CONNECTED
        }

        override fun onUserJoined(uid: Int, elapsed: Int) {
            Log.d("AGORA_DEBUG", "onUserJoined uid=$uid elapsed=$elapsed")
            clearError()
            _connectionState.value = CallStatus.CONNECTED
        }

        override fun onConnectionStateChanged(state: Int, reason: Int) {
            Log.d("AGORA_DEBUG", "onConnectionStateChanged state=$state reason=$reason")
            when (state) {
                Constants.CONNECTION_STATE_CONNECTING -> {
                    clearError()
                    _connectionState.value = CallStatus.CONNECTING
                }
                Constants.CONNECTION_STATE_CONNECTED -> {
                    clearError()
                    _connectionState.value = CallStatus.CONNECTED
                }
                Constants.CONNECTION_STATE_RECONNECTING -> {
                    clearError()
                    _connectionState.value = CallStatus.CONNECTING
                }
                Constants.CONNECTION_STATE_FAILED -> {
                    setFatalError("Agora connection failed reason=$reason")
                }
            }
        }

        override fun onError(err: Int) {
            val message = "Agora error code=$err"
            if (err in FATAL_AGORA_ERROR_CODES) {
                Log.e("AGORA_DEBUG", message)
                setFatalError(message)
            } else {
                Log.w("AGORA_DEBUG", "Non-fatal $message")
            }
        }
    }

    private val audioFrameObserver = object : IAudioFrameObserver {
        override fun onRecordAudioFrame(
            channelId: String?,
            type: Int,
            samplesPerSec: Int,
            bytesPerSample: Int,
            channels: Int,
            samplesPerChannel: Int,
            buffer: ByteBuffer?,
            renderTimeMs: Long,
            avsyncType: Int
        ): Boolean = true

        override fun onPlaybackAudioFrame(
            channelId: String?,
            type: Int,
            samplesPerSec: Int,
            bytesPerSample: Int,
            channels: Int,
            samplesPerChannel: Int,
            buffer: ByteBuffer?,
            renderTimeMs: Long,
            avsyncType: Int
        ): Boolean {
            val now = System.currentTimeMillis()
            if (now - lastBeforeMixingFrameAtMs < BEFORE_MIXING_PRIORITY_WINDOW_MS) {
                return true
            }
            if (!hasLoggedPlaybackFallbackSource) {
                Log.d("AGORA_DEBUG", "Using playback audio frame fallback for processed call audio")
                hasLoggedPlaybackFallbackSource = true
            }
            callSpeechToTextProcessor.onAgoraAudioFrame(
                samplesPerSec = samplesPerSec,
                bytesPerSample = bytesPerSample,
                channels = channels,
                samplesPerChannel = samplesPerChannel,
                buffer = buffer
            )
            callPlaybackAudioProcessor.onPlaybackAudioFrame(
                samplesPerSec = samplesPerSec,
                bytesPerSample = bytesPerSample,
                channels = channels,
                samplesPerChannel = samplesPerChannel,
                buffer = buffer
            )
            return true
        }

        override fun onMixedAudioFrame(
            channelId: String?,
            type: Int,
            samplesPerSec: Int,
            bytesPerSample: Int,
            channels: Int,
            samplesPerChannel: Int,
            buffer: ByteBuffer?,
            renderTimeMs: Long,
            avsyncType: Int
        ): Boolean = true

        override fun onEarMonitoringAudioFrame(
            type: Int,
            samplesPerSec: Int,
            bytesPerSample: Int,
            channels: Int,
            samplesPerChannel: Int,
            buffer: ByteBuffer?,
            renderTimeMs: Long,
            avsyncType: Int
        ): Boolean = true

        override fun onPlaybackAudioFrameBeforeMixing(
            channelId: String?,
            uid: Int,
            type: Int,
            samplesPerSec: Int,
            bytesPerSample: Int,
            channels: Int,
            samplesPerChannel: Int,
            buffer: ByteBuffer?,
            renderTimeMs: Long,
            avsyncType: Int,
            rtpTimestamp: Int,
            ntpTimestampMs: Long
        ): Boolean {
            lastBeforeMixingFrameAtMs = System.currentTimeMillis()
            if (!hasLoggedBeforeMixingSource) {
                Log.d("AGORA_DEBUG", "Using before-mixing audio frames for processed call audio")
                hasLoggedBeforeMixingSource = true
            }
            callSpeechToTextProcessor.onAgoraAudioFrame(
                samplesPerSec = samplesPerSec,
                bytesPerSample = bytesPerSample,
                channels = channels,
                samplesPerChannel = samplesPerChannel,
                buffer = buffer
            )
            callPlaybackAudioProcessor.onPlaybackAudioFrame(
                samplesPerSec = samplesPerSec,
                bytesPerSample = bytesPerSample,
                channels = channels,
                samplesPerChannel = samplesPerChannel,
                buffer = buffer
            )
            return true
        }

        override fun getObservedAudioFramePosition(): Int {
            return Constants.POSITION_PLAYBACK or POSITION_BEFORE_MIXING
        }

        override fun getRecordAudioParams(): AudioParams = playbackAudioParams()

        override fun getPlaybackAudioParams(): AudioParams = playbackAudioParams()

        override fun getMixedAudioParams(): AudioParams = playbackAudioParams()

        override fun getEarMonitoringAudioParams(): AudioParams = playbackAudioParams()
    }

    override suspend fun joinCall(channelName: String, token: String?, uid: Int) {
        val engine = ensureRtcEngine()

        if (channelName.length >= 64) {
            val message = "channelName must be shorter than 64 bytes"
            setFatalError(message)
            throw IllegalArgumentException(message)
        }
        if (currentChannelName == channelName) return
        if (currentChannelName != null) {
            engine.leaveChannel()
            currentChannelName = null
        }
        val options = ChannelMediaOptions().apply {
            clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
            channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
            publishMicrophoneTrack = true
            autoSubscribeAudio = true
        }

        clearError()
        _connectionState.value = CallStatus.CONNECTING

        val result = engine.joinChannel(token, channelName, uid, options)
        if (result != 0) {
            val message = "joinChannel failed code=$result"
            setFatalError(message)
            throw IllegalStateException(message)
        }

        currentChannelName = channelName
    }

    override fun setMicEnabled(enabled: Boolean) {
        rtcEngine?.muteLocalAudioStream(!enabled)
    }

    override fun setAudioProcessingEnabled(enabled: Boolean) {
        callPlaybackAudioProcessor.setEnabled(enabled)
        if (enabled) {
            callPlaybackAudioProcessor.warmUpProfile()
        }
        rtcEngine?.let { applyPlaybackMode(it, enabled) }
    }

    override fun startTranscription() {
        callSpeechToTextProcessor.start()
    }

    override fun stopTranscription() {
        callSpeechToTextProcessor.stop()
    }

    override fun hangUp() {
        rtcEngine?.let { applyPlaybackMode(it, false) }
        callSpeechToTextProcessor.stop()
        callPlaybackAudioProcessor.release()
        rtcEngine?.leaveChannel()
        rtcEngine = null
        currentChannelName = null
        audioFrameObserverRegistered = false
        lastBeforeMixingFrameAtMs = 0L
        hasLoggedBeforeMixingSource = false
        hasLoggedPlaybackFallbackSource = false
        clearError()
        RtcEngine.destroy()
        _connectionState.value = CallStatus.ENDED
    }

    private fun ensureRtcEngine(): RtcEngine {
        rtcEngine?.let { return it }

        val appId = BuildConfig.AGORA_APP_ID.trim()

        Log.d("AGORA_DEBUG", "AGORA_APP_ID=$appId")
        Log.d("AGORA_DEBUG", "AGORA_TEMP_TOKEN_EMPTY=${BuildConfig.AGORA_TEMP_TOKEN.isBlank()}")
        Log.d("AGORA_DEBUG", "AGORA_TEMP_CHANNEL=${BuildConfig.AGORA_TEMP_CHANNEL}")

        if (appId.isBlank()) {
            val message = "AGORA_APP_ID не задан"
            setFatalError(message)
            throw IllegalStateException(message)
        }

        val config = RtcEngineConfig().apply {
            mContext = appContext
            mAppId = appId
            mEventHandler = eventHandler
        }

        val engine = RtcEngine.create(config)
        engine.enableAudio()
        engine.setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION)
        engine.setClientRole(Constants.CLIENT_ROLE_BROADCASTER)
        val observerResult = engine.registerAudioFrameObserver(audioFrameObserver)
        audioFrameObserverRegistered = observerResult == 0
        Log.d("AGORA_DEBUG", "registerAudioFrameObserver result=$observerResult")
        applyPlaybackMode(engine, isAudioProcessingEnabled.value)
        callPlaybackAudioProcessor.warmUpProfile()
        rtcEngine = engine
        return engine
    }

    private fun applyPlaybackMode(engine: RtcEngine, processedPlaybackEnabled: Boolean) {
        val canUseProcessedPlayback = processedPlaybackEnabled && audioFrameObserverRegistered
        val volume = if (canUseProcessedPlayback) 0 else 100
        val result = engine.adjustPlaybackSignalVolume(volume)
        Log.d(
            "AGORA_DEBUG",
            "adjustPlaybackSignalVolume enabled=$processedPlaybackEnabled active=$canUseProcessedPlayback volume=$volume result=$result"
        )
        if (!canUseProcessedPlayback) {
            callPlaybackAudioProcessor.release()
        }
    }

    private fun playbackAudioParams(): AudioParams {
        return AudioParams(
            16000,
            1,
            Constants.RAW_AUDIO_FRAME_OP_MODE_READ_ONLY,
            512
        )
    }

    private fun clearError() {
        _lastErrorMessage.value = null
    }

    private fun setFatalError(message: String) {
        _lastErrorMessage.value = message
        _connectionState.value = CallStatus.ERROR
    }

    private companion object {
        const val POSITION_BEFORE_MIXING = 1 shl 3
        const val BEFORE_MIXING_PRIORITY_WINDOW_MS = 1_000L
        val FATAL_AGORA_ERROR_CODES = setOf(17, 101, 102, 109, 110)
    }
}
