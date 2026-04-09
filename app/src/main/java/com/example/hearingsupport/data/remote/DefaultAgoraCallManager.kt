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
    private val callPlaybackAudioProcessor: CallPlaybackAudioProcessor
) : AgoraCallManager {

    private val appContext = context

    private val _connectionState = MutableStateFlow(CallStatus.IDLE)
    override val connectionState: StateFlow<CallStatus> = _connectionState.asStateFlow()
    override val isAudioProcessingEnabled: StateFlow<Boolean> = callPlaybackAudioProcessor.isEnabled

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
            _connectionState.value = CallStatus.CONNECTED
        }

        override fun onUserJoined(uid: Int, elapsed: Int) {
            Log.d("AGORA_DEBUG", "onUserJoined uid=$uid elapsed=$elapsed")
            _connectionState.value = CallStatus.CONNECTED
        }

        override fun onConnectionStateChanged(state: Int, reason: Int) {
            Log.d("AGORA_DEBUG", "onConnectionStateChanged state=$state reason=$reason")
            when (state) {
                Constants.CONNECTION_STATE_CONNECTING -> {
                    _connectionState.value = CallStatus.CONNECTING
                }
                Constants.CONNECTION_STATE_CONNECTED -> {
                    _connectionState.value = CallStatus.CONNECTED
                }
                Constants.CONNECTION_STATE_RECONNECTING -> {
                    _connectionState.value = CallStatus.CONNECTING
                }
                Constants.CONNECTION_STATE_FAILED -> {
                    _connectionState.value = CallStatus.ERROR
                }
            }
        }

        override fun onError(err: Int) {
            Log.e("AGORA_DEBUG", "Agora error code=$err channel=$currentChannelName")
            _connectionState.value = CallStatus.ERROR
        }
//        override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
//            _connectionState.value = CallStatus.CONNECTING
//        }
//
//        override fun onUserJoined(uid: Int, elapsed: Int) {
//            _connectionState.value = CallStatus.CONNECTED
//        }
//
//        override fun onUserOffline(uid: Int, reason: Int) {
//            _connectionState.value = CallStatus.ENDED
//        }
//
//        override fun onConnectionStateChanged(state: Int, reason: Int) {
//            when (state) {
//                Constants.CONNECTION_STATE_CONNECTING -> _connectionState.value = CallStatus.CONNECTING
//                Constants.CONNECTION_STATE_CONNECTED -> {
//                    if (_connectionState.value != CallStatus.CONNECTED) {
//                        _connectionState.value = CallStatus.CONNECTING
//                    }
//                }
//                Constants.CONNECTION_STATE_DISCONNECTED -> {
//                    if (_connectionState.value != CallStatus.ENDED) {
//                        _connectionState.value = CallStatus.ENDED
//                    }
//                }
//                Constants.CONNECTION_STATE_FAILED -> _connectionState.value = CallStatus.ERROR
//            }
//        }
//
//        override fun onError(err: Int) {
//            _connectionState.value = CallStatus.ERROR
//        }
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

//    override suspend fun joinCall(channelName: String, token: String?, uid: Int) {
//        val engine = ensureRtcEngine()
//
//        if (currentChannelName == channelName) {
//            return
//        }
//
//        if (currentChannelName != null) {
//            engine.leaveChannel()
//            currentChannelName = null
//        }
//
//        val options = ChannelMediaOptions().apply {
//            clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
//            channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
//            publishMicrophoneTrack = true
//            autoSubscribeAudio = true
//        }
//
//        _connectionState.value = CallStatus.CONNECTING
//        engine.joinChannel(token, channelName, uid, options)
//        currentChannelName = channelName
//    }
    override suspend fun joinCall(channelName: String, token: String?, uid: Int) {
        if (!isAudioProcessingEnabled.value) {
            callPlaybackAudioProcessor.setEnabled(true)
        }

        val engine = ensureRtcEngine()

        if (channelName.length >= 64) {
            _connectionState.value = CallStatus.ERROR
            throw IllegalArgumentException("channelName must be shorter than 64 bytes")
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

        _connectionState.value = CallStatus.CONNECTING

        Log.d(
            "AGORA_DEBUG",
            "joinChannel channel=$channelName uid=$uid tokenEmpty=${token.isNullOrBlank()} tokenLength=${token?.length ?: 0}"
        )

        val result = engine.joinChannel(token, channelName, uid, options)

        if (result != 0) {
            _connectionState.value = CallStatus.ERROR
            throw IllegalStateException("joinChannel failed code=$result")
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

    override fun hangUp() {
        rtcEngine?.let { applyPlaybackMode(it, false) }
        callPlaybackAudioProcessor.release()
        rtcEngine?.leaveChannel()
        rtcEngine = null
        currentChannelName = null
        audioFrameObserverRegistered = false
        lastBeforeMixingFrameAtMs = 0L
        hasLoggedBeforeMixingSource = false
        hasLoggedPlaybackFallbackSource = false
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
            throw IllegalStateException("AGORA_APP_ID не задан")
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

    private companion object {
        const val POSITION_BEFORE_MIXING = 1 shl 3
        const val BEFORE_MIXING_PRIORITY_WINDOW_MS = 1_000L
    }
}
