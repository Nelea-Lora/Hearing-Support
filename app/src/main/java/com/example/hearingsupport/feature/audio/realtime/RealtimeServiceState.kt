package com.example.hearingsupport.feature.audio.realtime

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RealtimeServiceState @Inject constructor() {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    private val _isSpeechToTextEnabled = MutableStateFlow(false)
    val isSpeechToTextEnabled: StateFlow<Boolean> = _isSpeechToTextEnabled.asStateFlow()
    private val _speechToTextPartial = MutableStateFlow("")
    val speechToTextPartial: StateFlow<String> = _speechToTextPartial.asStateFlow()
    private val _speechToTextFinal = MutableStateFlow("")
    val speechToTextFinal: StateFlow<String> = _speechToTextFinal.asStateFlow()
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun setRunning(value: Boolean) {
        _isRunning.value = value
    }

    fun setSpeechToTextEnabled(value: Boolean) {
        _isSpeechToTextEnabled.value = value
    }

    fun setSpeechToTextPartial(value: String) {
        _speechToTextPartial.value = value
    }

    fun setSpeechToTextFinal(value: String) {
        _speechToTextFinal.value = value
    }

    fun clearSpeechToTextResults() {
        _speechToTextPartial.value = ""
        _speechToTextFinal.value = ""
    }

    fun resetSpeechToText() {
        _isSpeechToTextEnabled.value = false
        clearSpeechToTextResults()
    }

    fun showMessage(message: String) {
        _messages.tryEmit(message)
    }
}
