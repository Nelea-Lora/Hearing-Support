package com.example.hearingsupport.feature.audio.realtime

class SpeechMode(val value: Int) {
    companion object {
        val TEXT = SpeechMode(0)
        val KEYWORDS = SpeechMode(1)
    }
}

data class Detection(val phrase: String, val confidence: Float?, val mode: Int)