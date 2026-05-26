package com.example.hearingsupport.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.call.CallCoordinator
import com.example.hearingsupport.domain.call.UsersDirectoryRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import com.example.hearingsupport.domain.repository.User
import com.example.hearingsupport.domain.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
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
    private val sessionRepository: SessionRepository,
    private val usersDirectoryRepository: UsersDirectoryRepository,
    private val firebaseAuth: FirebaseAuth,
    private val callCoordinator: CallCoordinator
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.currentUserId.collect { id ->
                if (id == null) {
                    callCoordinator.clearForLogout()
                    _state.update { it.copy(currentUser = null) }
                } else {
                    val user = userRepository.getUser(id)
                    _state.update { it.copy(currentUser = user) }
                    if (firebaseAuth.currentUser != null) {
                        callCoordinator.startIncomingObserver()
                    }
                }
            }
        }
    }

    fun setEmail(v: String) = _state.update { it.copy(email = v, error = null) }
    fun setUsername(v: String) = _state.update { it.copy(username = v, error = null) }
    fun setPassword(v: String) = _state.update { it.copy(password = v, error = null) }

    fun register() {
        val s = _state.value
        val email = s.email.trim().lowercase()
        val username = s.username.trim()
        val password = s.password

        if (email.isBlank() || username.isBlank() || password.isBlank()) {
            _state.update { it.copy(error = "Введите email, username и пароль") }
            return
        }

        if (password.length < 6) {
            _state.update { it.copy(error = "Пароль должен содержать минимум 6 символов") }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            try {
                if (userRepository.existsByEmail(email)) {
                    throw IllegalStateException("Аккаунт с таким email уже существует")
                }

                val firebaseUid = ensureFirebaseRegistration(
                    email = email,
                    password = password
                )

                userRepository.register(
                    email = email,
                    username = username,
                    password = password
                )

                usersDirectoryRepository.upsertUser(
                    userId = firebaseUid,
                    name = username,
                    email = email
                )

                _state.update {
                    it.copy(
                        isLoading = false,
                        password = ""
                    )
                }
            } catch (e: Throwable) {
                val errorMessage = when {
                    e.message?.contains("Password should be at least 6 characters", true) == true ->
                        "Пароль должен содержать минимум 6 символов"
                    e.message?.contains("email address is badly formatted", true) == true ->
                        "Некорректный email"
                    e.message?.contains("email address is already in use", true) == true ->
                        "Аккаунт с таким email уже существует"
                    else ->
                        e.message ?: "Ошибка регистрации"
                }

                _state.update {
                    it.copy(
                        isLoading = false,
                        error = errorMessage
                    )
                }
            }
        }
    }

    fun login() {
        val s = _state.value
        val email = s.email.trim().lowercase()
        val password = s.password

        if (email.isBlank() || password.isBlank()) {
            _state.update { it.copy(error = "Введите email и пароль") }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            try {
                val localUserId = userRepository.login(
                    email = email,
                    password = password
                )

                val localUser = userRepository.getUser(localUserId)
                    ?: throw IllegalStateException("Локальный пользователь не найден")

                val firebaseUid = ensureFirebaseLogin(
                    email = email,
                    password = password
                )

                usersDirectoryRepository.upsertUser(
                    userId = firebaseUid,
                    name = localUser.username,
                    email = localUser.email
                )

                _state.update {
                    it.copy(
                        isLoading = false,
                        password = ""
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Login failed"
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            callCoordinator.clearForLogout()
            sessionRepository.setCurrentUserId(null)
            firebaseAuth.signOut()
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    private suspend fun ensureFirebaseRegistration(
        email: String,
        password: String
    ): String {
        val result = firebaseAuth
            .createUserWithEmailAndPassword(email, password)
            .await()

        return result.user?.uid
            ?: throw IllegalStateException("Не удалось создать Firebase пользователя")
    }

    private suspend fun ensureFirebaseLogin(
        email: String,
        password: String
    ): String {
        val result = firebaseAuth
            .signInWithEmailAndPassword(email, password)
            .await()

        return result.user?.uid
            ?: throw IllegalStateException("Не удалось войти в Firebase")
    }
}
