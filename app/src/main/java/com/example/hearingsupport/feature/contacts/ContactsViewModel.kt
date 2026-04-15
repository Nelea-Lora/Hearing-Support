package com.example.hearingsupport.feature.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.call.AuthSessionProvider
import com.example.hearingsupport.domain.call.CallCoordinator
import com.example.hearingsupport.domain.call.UsersDirectoryRepository
import com.example.hearingsupport.domain.repository.ContactsRepository
import com.example.hearingsupport.feature.call.CallUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
            _message.value = ENTER_EMAIL_MESSAGE
            return
        }

        if (ownerUserId.isNullOrBlank()) {
            _message.value = UNAUTHORIZED_MESSAGE
            return
        }

        viewModelScope.launch {
            try {
                val remoteUser = usersDirectoryRepository.findUserByEmail(trimmedEmail)

                if (remoteUser == null) {
                    _message.value = USER_NOT_FOUND_MESSAGE
                    return@launch
                }

                if (remoteUser.userId == ownerUserId) {
                    _message.value = CANNOT_ADD_SELF_MESSAGE
                    return@launch
                }

                val existing = repository.findByUserIdOrEmail(
                    ownerUserId = ownerUserId,
                    userId = remoteUser.userId,
                    email = remoteUser.email
                )

                if (existing != null) {
                    _message.value = CONTACT_ALREADY_EXISTS_MESSAGE
                    return@launch
                }

                val finalName = trimmedName.ifBlank { remoteUser.name }

                repository.addContact(
                    ownerUserId = ownerUserId,
                    userId = remoteUser.userId,
                    name = finalName.ifBlank { remoteUser.email },
                    email = remoteUser.email
                )

                _message.value = CONTACT_ADDED_MESSAGE
            } catch (e: Exception) {
                _message.value = e.message ?: ADD_CONTACT_FAILED_MESSAGE
            }
        }
    }

    fun deleteContact(id: Long) {
        val ownerUserId = authSessionProvider.currentUserId()
        if (ownerUserId.isNullOrBlank()) {
            _message.value = UNAUTHORIZED_MESSAGE
            return
        }

        viewModelScope.launch {
            repository.deleteContact(ownerUserId, id)
        }
    }

    fun startCall(contactId: Long) {
        val ownerUserId = authSessionProvider.currentUserId()
        if (ownerUserId.isNullOrBlank()) {
            _message.value = UNAUTHORIZED_MESSAGE
            return
        }

        viewModelScope.launch {
            val contact = repository.getById(ownerUserId, contactId) ?: return@launch
            val calleeUserId = contact.userId

            if (calleeUserId.isBlank()) {
                _message.value = CONTACT_WITHOUT_ACCOUNT_MESSAGE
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

private const val ENTER_EMAIL_MESSAGE = "\u0412\u0432\u0435\u0434\u0438\u0442\u0435 \u043f\u043e\u0447\u0442\u0443"
private const val UNAUTHORIZED_MESSAGE =
    "\u041f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u0435\u043b\u044c \u043d\u0435 \u0430\u0432\u0442\u043e\u0440\u0438\u0437\u043e\u0432\u0430\u043d"
private const val USER_NOT_FOUND_MESSAGE =
    "\u041f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u0435\u043b\u044c \u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d \u0432 \u0441\u0438\u0441\u0442\u0435\u043c\u0435"
private const val CANNOT_ADD_SELF_MESSAGE =
    "\u041d\u0435\u043b\u044c\u0437\u044f \u0434\u043e\u0431\u0430\u0432\u0438\u0442\u044c \u0441\u0430\u043c\u043e\u0433\u043e \u0441\u0435\u0431\u044f"
private const val CONTACT_ALREADY_EXISTS_MESSAGE =
    "\u041a\u043e\u043d\u0442\u0430\u043a\u0442 \u0443\u0436\u0435 \u0434\u043e\u0431\u0430\u0432\u043b\u0435\u043d"
private const val CONTACT_ADDED_MESSAGE =
    "\u041a\u043e\u043d\u0442\u0430\u043a\u0442 \u0434\u043e\u0431\u0430\u0432\u043b\u0435\u043d"
private const val ADD_CONTACT_FAILED_MESSAGE =
    "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0434\u043e\u0431\u0430\u0432\u0438\u0442\u044c \u043a\u043e\u043d\u0442\u0430\u043a\u0442"
private const val CONTACT_WITHOUT_ACCOUNT_MESSAGE =
    "\u0423 \u043a\u043e\u043d\u0442\u0430\u043a\u0442\u0430 \u043d\u0435\u0442 \u0430\u043a\u043a\u0430\u0443\u043d\u0442\u0430 \u0432 \u0441\u0438\u0441\u0442\u0435\u043c\u0435"
