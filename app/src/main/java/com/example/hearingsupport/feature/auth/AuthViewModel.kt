package com.example.hearingsupport.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.User
import com.example.hearingsupport.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val email: String = "",
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val currentUser: User? = null
) {
    val isLoggedIn: Boolean get() = currentUser != null
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.currentUserId.collect { id ->
                if (id == null) {
                    _state.update { it.copy(currentUser = null) }
                } else {
                    val user = userRepository.getUser(id)
                    _state.update { it.copy(currentUser = user) }
                }
            }
        }
    }

    fun setEmail(v: String) = _state.update { it.copy(email = v, error = null) }
    fun setUsername(v: String) = _state.update { it.copy(username = v, error = null) }
    fun setPassword(v: String) = _state.update { it.copy(password = v, error = null) }

    fun register() {
        val s = _state.value
        if (s.email.isBlank() || s.username.isBlank() || s.password.isBlank()) {
            _state.update { it.copy(error = "Введите email, username и пароль") }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            try {
                userRepository.register(
                    email = s.email,
                    username = s.username,
                    password = s.password
                )
                _state.update { it.copy(isLoading = false, password = "") }
            } catch (e: Throwable) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Register failed") }
            }
        }
    }

    fun login() {
        val s = _state.value
        if (s.email.isBlank() || s.password.isBlank()) {
            _state.update { it.copy(error = "Введите email и пароль") }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            try {
                userRepository.login(
                    email = s.email,
                    password = s.password
                )
                _state.update { it.copy(isLoading = false, password = "") }
            } catch (e: Throwable) {
                _state.update { it.copy(isLoading = false, error = e.message ?: "Login failed") }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionRepository.setCurrentUserId(null)
        }
    }
    fun clearError() = _state.update { it.copy(error = null) }
}
