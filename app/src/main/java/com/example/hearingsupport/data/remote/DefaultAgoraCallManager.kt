package com.example.hearingsupport.data.remote

import android.content.Context
import android.util.Log
import com.example.hearingsupport.BuildConfig
import com.example.hearingsupport.domain.call.AgoraCallManager
import com.example.hearingsupport.feature.call.CallStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class DefaultAgoraCallManager @Inject constructor(
    @ApplicationContext context: Context
) : AgoraCallManager {

    private val appContext = context

    private val _connectionState = MutableStateFlow(CallStatus.IDLE)
    override val connectionState: StateFlow<CallStatus> = _connectionState.asStateFlow()

    private var rtcEngine: RtcEngine? = null
    private var currentChannelName: String? = null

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

    override fun hangUp() {
        rtcEngine?.leaveChannel()
        rtcEngine = null
        currentChannelName = null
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
        rtcEngine = engine
        return engine
    }
}
