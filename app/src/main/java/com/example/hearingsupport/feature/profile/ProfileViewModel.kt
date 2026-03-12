package com.example.hearingsupport.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ProfileUiState> =
        sessionRepository.currentUserId
            .filterNotNull()
            .flatMapLatest { userId ->
                flow {
                    val user = userRepository.getUser(userId)
                    emit(
                        ProfileUiState(
                            userId = user?.id,
                            username = user?.username.orEmpty(),
                            email = user?.email.orEmpty(),
                            isLoading = false
                        )
                    )
                }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                ProfileUiState(isLoading = true)
            )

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
        }
    }
}

data class ProfileUiState(
    val userId: Long? = null,
    val username: String = "",
    val email: String = "",
    val isLoading: Boolean = true
)