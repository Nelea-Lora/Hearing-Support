package com.example.hearingsupport.feature.audio.realtime.engine

import android.Manifest
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import com.example.hearingsupport.feature.audio.ui.EqBandUi
import com.example.hearingsupport.feature.audio.ui.EqController
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class RealtimeAudioEngine(
    private val eqController: EqController
) {
    private val channelIn = AudioFormat.CHANNEL_IN_MONO
    private val channelOut = AudioFormat.CHANNEL_OUT_MONO
    private val format = AudioFormat.ENCODING_PCM_16BIT

    private var record: AudioRecord? = null
    private var track: AudioTrack? = null
    private var thread: Thread? = null
    private val running = AtomicBoolean(false)

    private val consumers = CopyOnWriteArrayList<AudioBlockConsumer>()
    private val outputConsumers = CopyOnWriteArrayList<AudioBlockConsumer>()
    private val gainMultiplier = AtomicReference(1f)

    fun setGainMultiplier(multiplier: Float) {
        gainMultiplier.set(multiplier.coerceAtLeast(0f))
    }

    fun addConsumer(consumer: AudioBlockConsumer) {
        consumers.add(consumer)
    }

    fun removeConsumer(consumer: AudioBlockConsumer) {
        consumers.remove(consumer)
    }

    fun addOutputConsumer(consumer: AudioBlockConsumer) {
        outputConsumers.add(consumer)
    }

    fun removeOutputConsumer(consumer: AudioBlockConsumer) {
        outputConsumers.remove(consumer)
    }

    fun applyEq(profile: List<EqBandUi>) {
        eqController.apply(profile)
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun start(profile: List<EqBandUi>) {
        if (running.get()) return

        val sampleRate = 16000

        val minRec = AudioRecord.getMinBufferSize(sampleRate, channelIn, format)
        val minPlay = AudioTrack.getMinBufferSize(sampleRate, channelOut, format)

        val outAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val inFormat = AudioFormat.Builder()
            .setEncoding(format)
            .setSampleRate(sampleRate)
            .setChannelMask(channelIn)
            .build()

        val outFormat = AudioFormat.Builder()
            .setEncoding(format)
            .setSampleRate(sampleRate)
            .setChannelMask(channelOut)
            .build()

        val r = AudioRecord.Builder()
            .setAudioSource(MediaRecorder.AudioSource.MIC)
            .setAudioFormat(inFormat)
            .setBufferSizeInBytes(minRec)
            .build()

        val t = AudioTrack.Builder()
            .setAudioAttributes(outAttr)
            .setAudioFormat(outFormat)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minPlay)
            .build()

        if (r.state != AudioRecord.STATE_INITIALIZED || t.state != AudioTrack.STATE_INITIALIZED) {
            r.release()
            t.release()
            return
        }

        record = r
        track = t

        track?.play()
        record?.startRecording()

        track?.audioSessionId?.let {
            eqController.attach(it)
            eqController.apply(profile)
        }

        running.set(true)

        thread = Thread {
            val block = 512
            val inputBuffer = ShortArray(block)
            val outputBuffer = ShortArray(block)

            while (running.get()) {
                val read = record?.read(inputBuffer, 0, inputBuffer.size) ?: 0
                if (read > 0) {
                    for (i in 0 until read) {
                        outputBuffer[i] = inputBuffer[i]
                    }

                    for (c in consumers) {
                        c.onAudioBlock(outputBuffer, read, sampleRate)
                    }

                    val mult = gainMultiplier.get()
                    for (i in 0 until read) {
                        val scaled = (outputBuffer[i].toInt() * mult).toInt()
                        outputBuffer[i] = scaled
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }

                    for (c in outputConsumers) {
                        c.onAudioBlock(outputBuffer, read, sampleRate)
                    }

                    track?.write(outputBuffer, 0, read)
                }
            }
        }.also { it.start() }
    }

    fun stop() {
        running.set(false)

        try {
            record?.stop()
        } catch (_: IllegalStateException) {
        }

        try {
            track?.pause()
            track?.flush()
            track?.stop()
        } catch (_: IllegalStateException) {
        }

        thread?.join(400)
        thread = null

        record?.release()
        record = null

        track?.release()
        track = null

        eqController.release()
    }
}
