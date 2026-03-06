package com.example.hearingsupport.feature.audio.vosk

import org.json.JSONArray
import org.vosk.Model
import org.vosk.Recognizer

class VoskRecognizerFactory {
    fun createTextRecognizer(model: Model, sampleRate: Int): Recognizer {
        return Recognizer(model, sampleRate.toFloat())
    }

    fun createKeywordRecognizer(model: Model, sampleRate: Int, phrases: List<String>): Recognizer {
        val json = JSONArray(phrases).toString()
        return Recognizer(model, sampleRate.toFloat(), json)
    }
}