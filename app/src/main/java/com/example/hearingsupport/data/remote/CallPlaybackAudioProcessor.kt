package com.example.hearingsupport.data.remote

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.hearingsupport.data.local.mappers.toUi
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.feature.audio.ui.EqBandUi
import com.example.hearingsupport.feature.audio.ui.EqController
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Singleton
class CallPlaybackAudioProcessor @Inject constructor(
    private val profileRepository: HearingProfileRepository,
    private val sessionRepository: SessionRepository
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val eqController = EqController()
    private val lock = Any()

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private var cachedProfile: List<EqBandUi> = emptyList()
    private var loadedProfileUserId: Long? = null
    private var track: AudioTrack? = null
    private var currentSampleRate = 0
    private var currentChannels = 0
    private var scratchBuffer = ShortArray(0)
    private var gainMultiplier = 1f
    private var hasLoggedFrameConfig = false
    private var hasLoggedFrameSwap = false
    private var hasLoggedWriteFailure = false
    private var lastInvalidTrackConfig: Pair<Int, Int>? = null

    fun setEnabled(enabled: Boolean) {
        if (_isEnabled.value == enabled) return

        _isEnabled.value = enabled
        if (enabled) {
            warmUpProfile()
        } else {
            releaseTrack()
        }
    }

    fun warmUpProfile() {
        if (!_isEnabled.value) return

        scope.launch {
            val profile = loadProfile()
            synchronized(lock) {
                cachedProfile = profile
                if (track != null) {
                    eqController.apply(cachedProfile)
                }
            }
        }
    }

    fun setGainMultiplier(multiplier: Float) {
        gainMultiplier = multiplier.coerceAtLeast(0f)
    }

    fun onPlaybackAudioFrame(
        samplesPerSec: Int,
        bytesPerSample: Int,
        channels: Int,
        samplesPerChannel: Int,
        buffer: ByteBuffer?
    ) {
        if (!_isEnabled.value || buffer == null) return
        if (bytesPerSample != PCM_16_BIT_BYTES) return

        val (normalizedSampleRate, normalizedSamplesPerChannel) =
            normalizeFrameShape(samplesPerSec, samplesPerChannel)

        synchronized(lock) {
            if (!hasLoggedFrameConfig) {
                Log.d(
                    "AGORA_DEBUG",
                    "Processed playback frame sampleRate=$normalizedSampleRate channels=$channels samplesPerChannel=$normalizedSamplesPerChannel bytesPerSample=$bytesPerSample"
                )
                hasLoggedFrameConfig = true
            }

            val audioTrack = ensureTrack(normalizedSampleRate, channels) ?: return
            val channelCount = channels.coerceAtLeast(1)
            val expectedSamples = channelCount * normalizedSamplesPerChannel
            if (expectedSamples <= 0) return

            if (scratchBuffer.size < expectedSamples) {
                scratchBuffer = ShortArray(expectedSamples)
            }

            val frameBuffer = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            frameBuffer.rewind()
            val shortBuffer = frameBuffer.asShortBuffer()
            val sampleCount = minOf(expectedSamples, shortBuffer.remaining())
            if (sampleCount <= 0) return

            shortBuffer.get(scratchBuffer, 0, sampleCount)

            if (gainMultiplier != 1f) {
                for (i in 0 until sampleCount) {
                    val scaled = (scratchBuffer[i].toInt() * gainMultiplier).toInt()
                    scratchBuffer[i] = scaled
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }

            val written = audioTrack.write(
                scratchBuffer,
                0,
                sampleCount,
                AudioTrack.WRITE_NON_BLOCKING
            )
            if (written <= 0 && !hasLoggedWriteFailure) {
                Log.w(
                    "AGORA_DEBUG",
                    "Processed call track write failed result=$written sampleCount=$sampleCount playState=${audioTrack.playState} state=${audioTrack.state}"
                )
                hasLoggedWriteFailure = true
            }
        }
    }

    fun release() {
        releaseTrack()
    }

    private suspend fun loadProfile(): List<EqBandUi> {
        val userId = sessionRepository.currentUserId.first()
        if (userId == null) {
            loadedProfileUserId = null
            return emptyList()
        }

        loadedProfileUserId = userId
        return profileRepository.getProfile(userId).map { it.toUi() }
    }

    private fun ensureTrack(sampleRate: Int, channels: Int): AudioTrack? {
        val normalizedChannels = when (channels) {
            2 -> 2
            else -> 1
        }

        if (
            track != null &&
            currentSampleRate == sampleRate &&
            currentChannels == normalizedChannels
        ) {
            return track
        }

        releaseTrack()

        val channelMask = if (normalizedChannels == 2) {
            AudioFormat.CHANNEL_OUT_STEREO
        } else {
            AudioFormat.CHANNEL_OUT_MONO
        }

        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            channelMask,
            AudioFormat.ENCODING_PCM_16BIT
        )

        if (minBufferSize <= 0) {
            val config = sampleRate to normalizedChannels
            if (lastInvalidTrackConfig != config) {
                Log.w(
                    "AGORA_DEBUG",
                    "Unable to create processed call track, sampleRate=$sampleRate channels=$normalizedChannels invalidBufferSize=$minBufferSize"
                )
                lastInvalidTrackConfig = config
            }
            return null
        }

        lastInvalidTrackConfig = null

        val playbackTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelMask)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minBufferSize * 2)
            .build()

        if (playbackTrack.state != AudioTrack.STATE_INITIALIZED) {
            Log.w("AGORA_DEBUG", "Processed call track is not initialized")
            playbackTrack.release()
            return null
        }

        playbackTrack.setVolume(1f)
        playbackTrack.play()
        eqController.attach(playbackTrack.audioSessionId)
        eqController.apply(cachedProfile)

        track = playbackTrack
        currentSampleRate = sampleRate
        currentChannels = normalizedChannels
        return playbackTrack
    }

    private fun releaseTrack() {
        synchronized(lock) {
            try {
                track?.pause()
                track?.flush()
                track?.stop()
            } catch (_: IllegalStateException) {
            }

            track?.release()
            track = null
            currentSampleRate = 0
            currentChannels = 0
            hasLoggedFrameConfig = false
            hasLoggedFrameSwap = false
            hasLoggedWriteFailure = false
            lastInvalidTrackConfig = null
            eqController.release()
        }
    }

    private fun normalizeFrameShape(
        sampleRate: Int,
        samplesPerChannel: Int
    ): Pair<Int, Int> {
        val sampleRateLooksInvalid = sampleRate !in VALID_SAMPLE_RATES
        val frameSizeLooksLikeSampleRate = samplesPerChannel in VALID_SAMPLE_RATES
        return if (sampleRateLooksInvalid && frameSizeLooksLikeSampleRate) {
            if (!hasLoggedFrameSwap) {
                Log.w(
                    "AGORA_DEBUG",
                    "Swapping playback frame params sampleRate=$sampleRate samplesPerChannel=$samplesPerChannel"
                )
                hasLoggedFrameSwap = true
            }
            samplesPerChannel to sampleRate
        } else {
            sampleRate to samplesPerChannel
        }
    }

    private companion object {
        const val PCM_16_BIT_BYTES = 2
        val VALID_SAMPLE_RATES = setOf(8000, 16000, 32000, 44100, 48000)
    }
}
