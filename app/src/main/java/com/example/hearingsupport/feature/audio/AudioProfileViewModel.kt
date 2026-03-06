package com.example.hearingsupport.feature.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.data.local.mappers.toDomain
import com.example.hearingsupport.data.local.mappers.toUi
import com.example.hearingsupport.domain.repository.HearingProfileRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.feature.audio.ui.EqBandUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AudioProfileViewModel @Inject constructor(
    private val profileRepository: HearingProfileRepository,
    private val sessionRepository: SessionRepository
) : ViewModel(){

    private val _profile = MutableStateFlow<List<EqBandUi>>(emptyList())
    val profile: StateFlow<List<EqBandUi>> = _profile.asStateFlow()
    private var currentUserId: Long? = null

    init{
        viewModelScope.launch {
            sessionRepository.currentUserId.collect { userId ->
                currentUserId = userId
               if(userId != null)
               {
                   val domainProfile = profileRepository . getProfile (userId)
                   _profile.value = domainProfile.map { it.toUi() }
               }
               else{
                   _profile.value = emptyList()
               }
            }
        }
    }

    fun saveProfile(uiBands: List<EqBandUi>) {
        val uid = currentUserId ?: return

        viewModelScope.launch {
            val domain = uiBands.map {
                it.toDomain()
            }
            profileRepository.saveProfile(uid, domain)
            _profile.value = uiBands
        }
    }
}