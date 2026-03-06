package com.example.hearingsupport.feature.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.data.local.mappers.toDomain
import com.example.hearingsupport.data.local.mappers.toUi
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.feature.audio.realtime.ListeningServiceController
import com.example.hearingsupport.feature.audio.ui.EqBandUi
import com.example.hearingsupport.feature.audio.ui.EqPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AudioProcessingViewModel @Inject constructor(
    private val profileRepository: HearingProfileRepository,
    private val sessionRepository: SessionRepository,
    private val serviceController: ListeningServiceController
) : ViewModel() {

    private val _userProfile = MutableStateFlow<List<EqBandUi>>(emptyList())
    val userProfile: StateFlow<List<EqBandUi>> = _userProfile.asStateFlow()

    private val _uploadPreset = MutableStateFlow(EqPreset.Off)
    val uploadPreset: StateFlow<EqPreset> = _uploadPreset.asStateFlow()

    private val _realtimePreset = MutableStateFlow(EqPreset.User)
    val realtimePreset: StateFlow<EqPreset> = _realtimePreset.asStateFlow()

    private val _isRealtimeOn = MutableStateFlow(false)
    val isRealtimeOn: StateFlow<Boolean> = _isRealtimeOn.asStateFlow()

    private val _isRealtimeFilterOn = MutableStateFlow(true)
    val isRealtimeFilterOn: StateFlow<Boolean> = _isRealtimeFilterOn.asStateFlow()

    private val _isKeywordsOn = MutableStateFlow(false)
    val isKeywordsOn: StateFlow<Boolean> = _isKeywordsOn.asStateFlow()

    private var currentUserId: Long? = null

    init {
        viewModelScope.launch {
            sessionRepository.currentUserId.collect { userId ->
                currentUserId = userId
                if (userId != null) {
                    val domainProfile = profileRepository.getProfile(userId)
                    _userProfile.value = domainProfile.map { it.toUi() }
                } else {
                    _userProfile.value = emptyList()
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

    fun setRealtimePreset(p: EqPreset) {
        _realtimePreset.value = p
        when (p) {
            EqPreset.User -> Unit
            else -> saveProfile(profileForPreset(p, _userProfile.value))
        }
    }

    fun toggleRealtimeFilter() {
        val next = !_isRealtimeFilterOn.value
        _isRealtimeFilterOn.value = next
        if (_isRealtimeOn.value) serviceController.setFilterEnabled(next)
    }

    fun setRealtimeOn(on: Boolean) {
        _isRealtimeOn.value = on
        if (on) {
            serviceController.start()
            serviceController.setFilterEnabled(_isRealtimeFilterOn.value)
        } else {
            serviceController.stop()
            _isKeywordsOn.value = false
        }
    }

    fun setKeywordsOn(on: Boolean) {
        _isKeywordsOn.value = on
        serviceController.setKeywordsEnabled(on)
    }

    fun saveProfile(uiBands: List<EqBandUi>) {
        val uid = currentUserId ?: return
        viewModelScope.launch {
            val domain = uiBands.map { it.toDomain() }
            profileRepository.saveProfile(uid, domain)
            _userProfile.value = uiBands
        }
    }
}