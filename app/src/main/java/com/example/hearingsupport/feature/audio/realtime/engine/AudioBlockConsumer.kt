package com.example.hearingsupport.feature.audio.realtime.engine

fun interface AudioBlockConsumer {
    fun onAudioBlock(buffer: ShortArray, size: Int, sampleRate: Int)
}