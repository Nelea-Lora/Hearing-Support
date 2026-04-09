package com.example.hearingsupport.feature.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.call.AuthSessionProvider
import com.example.hearingsupport.domain.call.CallCoordinator
import com.example.hearingsupport.domain.call.UsersDirectoryRepository
import com.example.hearingsupport.domain.repository.ContactsRepository
import com.example.hearingsupport.feature.call.CallUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ContactsViewModel @Inject constructor(
    private val repository: ContactsRepository,
    private val usersDirectoryRepository: UsersDirectoryRepository,
    private val authSessionProvider: AuthSessionProvider,
    private val callCoordinator: CallCoordinator
) : ViewModel() {

    private val ownerUserIdFlow = MutableStateFlow(authSessionProvider.currentUserId())

    @OptIn(ExperimentalCoroutinesApi::class)
    val contacts: StateFlow<List<ContactUi>> = ownerUserIdFlow
        .flatMapLatest { ownerUserId ->
            if (ownerUserId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeContacts(ownerUserId).map { list ->
                    list.map {
                        ContactUi(
                            id = it.id,
                            userId = it.userId,
                            name = it.name,
                            email = it.email
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val callState: StateFlow<CallUiState> = callCoordinator.uiState

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun startIncomingObserver() {
        callCoordinator.startIncomingObserver()
    }

    fun addContact(name: String, email: String) {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim().lowercase()
        val ownerUserId = authSessionProvider.currentUserId()

        if (trimmedEmail.isBlank()) {
            _message.value = "Введите почту"
            return
        }

        if (ownerUserId.isNullOrBlank()) {
            _message.value = "Пользователь не авторизован"
            return
        }

        viewModelScope.launch {
            try {
                val remoteUser = usersDirectoryRepository.findUserByEmail(trimmedEmail)

                if (remoteUser == null) {
                    _message.value = "Пользователь не найден в системе"
                    return@launch
                }

                if (remoteUser.userId == ownerUserId) {
                    _message.value = "Нельзя добавить самого себя"
                    return@launch
                }

                val existing = repository.findByUserIdOrEmail(
                    ownerUserId = ownerUserId,
                    userId = remoteUser.userId,
                    email = remoteUser.email
                )

                if (existing != null) {
                    _message.value = "Контакт уже добавлен"
                    return@launch
                }

                val finalName = trimmedName.ifBlank { remoteUser.name }

                repository.addContact(
                    ownerUserId = ownerUserId,
                    userId = remoteUser.userId,
                    name = finalName.ifBlank { remoteUser.email },
                    email = remoteUser.email
                )

                _message.value = "Контакт добавлен"
            } catch (e: Exception) {
                _message.value = e.message ?: "Не удалось добавить контакт"
            }
        }
    }

    fun deleteContact(id: Long) {
        val ownerUserId = authSessionProvider.currentUserId()
        if (ownerUserId.isNullOrBlank()) {
            _message.value = "Пользователь не авторизован"
            return
        }

        viewModelScope.launch {
            repository.deleteContact(ownerUserId, id)
        }
    }

    fun startCall(contactId: Long) {
        val ownerUserId = authSessionProvider.currentUserId()
        if (ownerUserId.isNullOrBlank()) {
            _message.value = "Пользователь не авторизован"
            return
        }

        viewModelScope.launch {
            val contact = repository.getById(ownerUserId, contactId) ?: return@launch
            val calleeUserId = contact.userId

            if (calleeUserId.isBlank()) {
                _message.value = "У контакта нет аккаунта в системе"
                return@launch
            }

            callCoordinator.startOutgoingCall(
                calleeUserId = calleeUserId,
                calleeName = contact.name
            )
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}