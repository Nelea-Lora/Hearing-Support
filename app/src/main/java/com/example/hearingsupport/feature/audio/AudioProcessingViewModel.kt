package com.example.hearingsupport.feature.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.data.local.mappers.toUi
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.SituationRepository
import com.example.hearingsupport.feature.audio.realtime.ListeningServiceController
import com.example.hearingsupport.feature.audio.realtime.RealtimeServiceState
import com.example.hearingsupport.feature.audio.ui.EqBandUi
import com.example.hearingsupport.feature.audio.ui.EqPreset
import com.example.hearingsupport.feature.situations.ActiveSituationUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AudioProcessingViewModel @Inject constructor(
    private val profileRepository: HearingProfileRepository,
    private val sessionRepository: SessionRepository,
    private val situationRepository: SituationRepository,
    private val serviceController: ListeningServiceController,
    realtimeServiceState: RealtimeServiceState
) : ViewModel() {

    private val _userProfile = MutableStateFlow<List<EqBandUi>>(emptyList())
    val userProfile: StateFlow<List<EqBandUi>> = _userProfile.asStateFlow()

    private val _hasHearingTestResult = MutableStateFlow(false)
    val hasHearingTestResult: StateFlow<Boolean> = _hasHearingTestResult.asStateFlow()

    private val _uploadPreset = MutableStateFlow(EqPreset.Off)
    val uploadPreset: StateFlow<EqPreset> = _uploadPreset.asStateFlow()
    val isRealtimeOn: StateFlow<Boolean> = realtimeServiceState.isRunning
    val isSpeechToTextOn: StateFlow<Boolean> = realtimeServiceState.isSpeechToTextEnabled
    val speechToTextPartial: StateFlow<String> = realtimeServiceState.speechToTextPartial
    val speechToTextFinal: StateFlow<String> = realtimeServiceState.speechToTextFinal

    private val _isRealtimeFilterOn = MutableStateFlow(true)
    val isRealtimeFilterOn: StateFlow<Boolean> = _isRealtimeFilterOn.asStateFlow()
    private val _isKeywordsOn = MutableStateFlow(false)
    private val _activeSituation = MutableStateFlow<ActiveSituationUi?>(null)
    private var currentUserId: Long? = null
    private var activeSituationJob: Job? = null

    init {
        viewModelScope.launch {
            sessionRepository.currentUserId.collect { userId ->
                currentUserId = userId
                activeSituationJob?.cancel()

                if (userId != null) {
                    val domainProfile = profileRepository.getProfile(userId)
                    _userProfile.value = domainProfile.map { it.toUi() }
                    _hasHearingTestResult.value = domainProfile.isNotEmpty()

                    activeSituationJob = viewModelScope.launch {
                        situationRepository.observeActive(userId).collect { situation ->
                            _activeSituation.value = situation?.let {
                                ActiveSituationUi(
                                    id = it.id,
                                    title = it.title,
                                    volume = it.volume
                                )
                            }

                            if (isRealtimeOn.value) {
                                serviceController.setSituationVolume(situation?.volume ?: 1f)
                            }
                        }
                    }
                } else {
                    _userProfile.value = emptyList()
                    _hasHearingTestResult.value = false
                    _activeSituation.value = null
                    serviceController.setSituationVolume(1f)
                }
            }
        }
    }

    fun profileForPreset(p: EqPreset, userProfile: List<EqBandUi>): List<EqBandUi> {
        return when (p) {
            EqPreset.Off -> emptyList()
            EqPreset.Muffled -> listOf(EqBandUi(250, 12), EqBandUi(8000, -12))
            EqPreset.Bright -> listOf(EqBandUi(250, -12), EqBandUi(8000, 12))
            EqPreset.User -> userProfile
        }
    }

    fun setUploadPreset(p: EqPreset) {
        _uploadPreset.value = p
    }

    fun toggleRealtimeFilter() {
        if (!_hasHearingTestResult.value) return

        val next = !_isRealtimeFilterOn.value
        _isRealtimeFilterOn.value = next
        if (isRealtimeOn.value) {
            serviceController.setFilterEnabled(next)
        }
    }

    fun setRealtimeOn(on: Boolean) {
        if (on && !_hasHearingTestResult.value) return

        if (on) {
            serviceController.start()
            serviceController.setFilterEnabled(_isRealtimeFilterOn.value)
            serviceController.setSituationVolume(_activeSituation.value?.volume ?: 1f)
        } else {
            serviceController.stop()
            _isKeywordsOn.value = false
        }
    }

    fun toggleSpeechToText() {
        if (!isRealtimeOn.value) return
        serviceController.setSpeechToTextEnabled(!isSpeechToTextOn.value)
    }
}
