package com.example.hearingsupport.feature.hearingtest

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

class TonePlayer {
    private val sampleRate = 44100
    private var track: AudioTrack? = null
    private var running = false
    private var thread: Thread? = null

    fun start(frequencyHz: Int, gain: Float) {
        stop()

        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 10)

        val t = AudioTrack(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
            bufferSize,
            AudioTrack.MODE_STREAM,
            AudioManager.AUDIO_SESSION_ID_GENERATE
        )

        track = t
        running = true
        t.play()

        val g = gain.coerceIn(0f, 0.35f)

        thread = Thread {
            val buf = ShortArray(bufferSize / 2)
            var phase = 0.0
            val step = 2.0 * PI * frequencyHz.toDouble() / sampleRate.toDouble()
            while (running) {
                for (i in buf.indices) {
                    val v = sin(phase) * g
                    buf[i] = (v * Short.MAX_VALUE).toInt().toShort()
                    phase += step
                    if (phase >= 2.0 * PI) phase -= 2.0 * PI
                }
                t.write(buf, 0, buf.size)
            }
        }.also { it.start() }
    }

    fun stop() {
        running = false
        thread?.join(120)
        thread = null
        track?.run {
            try { pause() } catch (_: Throwable) {}
            try { flush() } catch (_: Throwable) {}
            try { stop() } catch (_: Throwable) {}
            try { release() } catch (_: Throwable) {}
        }
        track = null
    }

    fun release() {
        stop()
    }
}
