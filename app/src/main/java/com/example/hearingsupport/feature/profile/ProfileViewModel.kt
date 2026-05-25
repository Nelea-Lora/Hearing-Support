package com.example.hearingsupport.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState(isLoading = true))
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.currentUserId
                .filterNotNull()
                .collect { userId ->
                    _uiState.update { it.copy(isLoading = true) }
                    val user = userRepository.getUser(userId)
                    _uiState.value = ProfileUiState(
                        userId = user?.id,
                        username = user?.username.orEmpty(),
                        email = user?.email.orEmpty(),
                        isLoading = false
                    )
                }
        }
    }

    fun saveProfile(username: String, email: String) {
        val name = username.trim()
        val mail = email.trim().lowercase()
        if (name.isBlank() || mail.isBlank()) return

        viewModelScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch
            userRepository.updateProfile(
                id = userId,
                username = name,
                email = mail
            )
            _uiState.update {
                it.copy(
                    username = name,
                    email = mail,
                    isLoading = false
                )
            }
        }
    }
}

data class ProfileUiState(
    val userId: Long? = null,
    val username: String = "",
    val email: String = "",
    val isLoading: Boolean = true
)
