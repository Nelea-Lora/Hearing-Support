package com.example.hearingsupport.feature.wordsettings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.repository.KeywordItem
import com.example.hearingsupport.domain.repository.KeywordRepository
import com.example.hearingsupport.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private val sessionRepository: SessionRepository
) : ViewModel() {

    val items: StateFlow<List<KeywordUi>> =
        sessionRepository.currentUserId
            .filterNotNull()
            .flatMapLatest { userId ->
                repo.observe(userId).map { list -> list.map { it.toUi() } } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addPhrase(phrase: String) {
        val p = phrase.trim()
        if (p.isBlank()) return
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
                createdAt = now,
                updatedAt = now
            )
            repo.save(userId, item)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repo.deleteById(id) }
    }

    fun setGainDb(id: Long, gainDb: Float) {
        update(id) { it.copy(gainDb = gainDb, updatedAt = System.currentTimeMillis()) }
    }

    fun setNotifyMode(id: Long, mode: Int) {
        update(id) { it.copy(notifyMode = mode, updatedAt = System.currentTimeMillis()) }
    }

    private fun update(id: Long, f: (KeywordItem) -> KeywordItem) {
        viewModelScope.launch {
            val userId = sessionRepository.currentUserId.first() ?: return@launch
            val current = items.value.firstOrNull { it.id == id } ?: return@launch
            repo.save(userId, f(current.toDomain(userId)))
        }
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
}