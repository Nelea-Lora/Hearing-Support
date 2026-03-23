package com.example.hearingsupport.feature.wordsettings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.KeywordItem
import com.example.hearingsupport.domain.repository.KeywordRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WordSettingsViewModel @Inject constructor(
    private val repo: KeywordRepository,
    private val sessionRepository: SessionRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val currentSituationId: Long? = savedStateHandle.get<Long>("situationId")

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages

    val items: StateFlow<List<KeywordUi>> =
        sessionRepository.currentUserId
            .filterNotNull()
            .flatMapLatest { userId ->
                repo.observe(userId).map { list ->
                    list
                        .filter { it.situationId == currentSituationId }
                        .map { it.toUi() }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addPhrase(phrase: String) {
        addPhraseToSituation(phrase, currentSituationId)
    }

    fun addPhraseToDictionary(phrase: String) {
        addPhraseToSituation(phrase, null)
    }

    fun addPhraseToSituation(phrase: String, situationId: Long?) {
        val p = normalizePhrase(phrase)
        if (p.isBlank()) {
            viewModelScope.launch {
                _messages.emit("Введите слово")
            }
            return
        }

        val exists = items.value.any {
            normalizePhrase(it.phrase) == p && it.situationId == situationId
        }
        if (exists) {
            viewModelScope.launch {
                _messages.emit("Такое слово уже добавлено")
            }
            return
        }

        viewModelScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch
            val now = System.currentTimeMillis()
            val item = KeywordItem(
                id = 0,
                userId = userId,
                phrase = p,
                enabled = true,
                sensitivity = 90,
                gainDb = 6f,
                boostDurationMs = 2000L,
                notifyMode = 1,
                notifyVibrate = true,
                notifySoundUri = null,
                situationId = situationId,
                createdAt = now,
                updatedAt = now
            )
            repo.save(userId, item)
            _messages.emit("Слово добавлено")
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repo.deleteById(id)
        }
    }

    fun setGainDb(id: Long, gainDb: Float) {
        update(id) { it.copy(gainDb = gainDb, updatedAt = System.currentTimeMillis()) }
    }

    private fun update(id: Long, f: (KeywordItem) -> KeywordItem) {
        viewModelScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch
            val current = items.value.firstOrNull { it.id == id } ?: return@launch
            repo.save(userId, f(current.toDomain(userId)))
        }
    }

    private fun normalizePhrase(value: String): String {
        return value.trim().lowercase().replace('ё', 'е')
    }

    private fun KeywordItem.toUi(): KeywordUi {
        return KeywordUi(
            id = id,
            phrase = phrase,
            enabled = enabled,
            gainDb = gainDb,
            boostDurationMs = boostDurationMs,
            notifyMode = notifyMode,
            notifyVibrate = notifyVibrate,
            situationId = situationId,
            createdAt = createdAt
        )
    }

    private fun KeywordUi.toDomain(userId: Long): KeywordItem {
        val now = System.currentTimeMillis()
        return KeywordItem(
            id = id,
            userId = userId,
            phrase = phrase,
            enabled = enabled,
            sensitivity = 90,
            gainDb = gainDb,
            boostDurationMs = boostDurationMs,
            notifyMode = notifyMode,
            notifyVibrate = notifyVibrate,
            notifySoundUri = null,
            situationId = situationId,
            createdAt = createdAt,
            updatedAt = now
        )
    }

    fun setAlertOption(id: Long, option: WordAlertOption) {
        update(id) {
            val now = System.currentTimeMillis()
            when (option) {
                WordAlertOption.NONE -> it.copy(
                    notifyMode = 0,
                    notifyVibrate = false,
                    updatedAt = now
                )
                WordAlertOption.VIBRATION -> it.copy(
                    notifyMode = 0,
                    notifyVibrate = true,
                    updatedAt = now
                )
                WordAlertOption.MESSAGE -> it.copy(
                    notifyMode = 1,
                    notifyVibrate = false,
                    updatedAt = now
                )
            }
        }
    }

    fun isDictionaryMode(): Boolean {
        return currentSituationId == null
    }

    fun getCurrentSituationId(): Long? {
        return currentSituationId
    }
}