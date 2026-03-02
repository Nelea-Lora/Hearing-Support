package com.example.hearingsupport.feature.audio.realtime

fun interface AudioBlockConsumer {
    fun onAudioBlock(buffer: ShortArray, size: Int, sampleRate: Int)
}